#!/usr/bin/env bash
set -euo pipefail
sed -e '/^# Use the app/,$d' -e '/^adb install /a adb shell pm grant app.isol.dump android.permission.POST_NOTIFICATIONS' -e 's/오늘 커피 4500원짜리 먹었어/오늘 4500짜리 커피 샀고 10시에 애니 봐야해/' tests/device.sh > /tmp/setup.sh
source /tmp/setup.sh
# Do not issue BACK on a stale keyboard state. The composer scrolls above the IME.
dump_ui /tmp/quick.xml
if ! grep -q '기록 2개 확인' /tmp/quick.xml; then
  adb shell am force-stop app.isol.dump
  adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '오늘 4500짜리 커피 샀고 10시에 애니 봐야해'"
  sleep 3
fi
dump_ui /tmp/two.xml
for label in 지출 일정 커피 '애니 보기' '4,500원' '10시'; do grep -q "text=\"$label\"" /tmp/two.xml; done
adb exec-out screencap -p > split.png
click_label '기록 2개 확인'
dump_ui /tmp/split.xml
adb exec-out screencap -p > review.png
for label in 커피 '애니 보기' '10시' '오전' '오후'; do grep -q "text=\"$label\"" /tmp/split.xml; done
click_label '기록 2개 저장'
dump_ui /tmp/stay.xml
grep -q '기록 확인' /tmp/stay.xml
click_label '오후'
click_label '기록 2개 저장'
sleep 2
adb shell am force-stop app.isol.dump
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 2
dump_ui /tmp/both.xml
adb exec-out screencap -p > both.png
python3 - <<'PY'
from xml.etree import ElementTree as ET
texts=[n.get('text') for n in ET.parse('/tmp/both.xml').iter()]
print(texts)
assert all(texts.count(s)==1 for s in ('커피','4,500원','애니 보기','22:00'))
PY
echo 'Smoke: one expense, one timed event, no duplicates after restart'
read -r x y < <(python3 - <<'POINT'
import re
from xml.etree import ElementTree as ET
target=ET.parse('/tmp/both.xml').find(".//node[@text='애니 보기']")
a,b,c,d=map(int,re.findall('[0-9]+',target.get('bounds')))
print((a+c)//2,(b+d)//2)
POINT
)
# The initial home screen ran with animations turned off for UIAutomator.
# Relaunch with normal motion and prove that the waves move before editing.
adb shell settings put global animator_duration_scale 1
adb shell am force-stop app.isol.dump
adb shell am start -W -n app.isol.dump/.MainActivity
# A cold start can still display the splash screen after am start -W.
# Wait for the default red home card before measuring its motion.
for attempt in {1..20}; do
  sleep 1
  adb exec-out screencap -p > pre1.png
  if python3 - <<'CHECK'
from PIL import Image
r,g,b=Image.open('pre1.png').convert('RGB').getpixel((300,595))
raise SystemExit(0 if r>g+55 and r>b+55 else 1)
CHECK
  then break; fi
done
sleep 1
adb exec-out screencap -p > pre1.png
sleep 2
adb exec-out screencap -p > pre2.png
adb shell input tap "$x" "$y"
sleep 2
dump_ui /tmp/open.xml
grep -q '기록 편집' /tmp/open.xml
adb exec-out screencap -p > blur1.png
sleep 2
adb exec-out screencap -p > blur2.png
click_label '알림'
sleep 1
adb shell input keyevent BACK
sleep 2
adb exec-out screencap -p > blur3.png
adb shell input keyevent BACK
sleep 2
adb exec-out screencap -p > wave1.png
sleep 2
adb exec-out screencap -p > wave2.png
python3 - <<'PY'
from PIL import Image,ImageChops
def changed(a,b):
    def card(p):return Image.open(p+'.png').convert('RGB').crop((30,505,1050,938))
    return ImageChops.difference(card(a),card(b)).getbbox()
for name in ['blur2','blur3']:
    print(name,changed('blur1',name))
    assert not changed('blur1',name)
print('motion before and after',changed('pre1','pre2'),changed('wave1','wave2'))
assert changed('pre1','pre2') and changed('wave1','wave2')
# Inspect the transition across the former card border, not just temporal stability.
img=Image.open('blur1.png').convert('RGB')
def gradient(x,y):
    return max(abs(a-b) for a,b in zip(img.getpixel((x,y)),img.getpixel((x,y+8))))
peak=max(gradient(x,y) for x in range(10,1070,5) for y in range(400,950,2))
print('Smoke: maximum 8-pixel background gradient',peak)
assert peak<20
print('Smoke: background stable under editor and nested settings, waves resume on close')
PY
adb emu kill
