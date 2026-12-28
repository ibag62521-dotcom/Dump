#!/usr/bin/env bash
set -euo pipefail
sed '/^# Use the app/,$d' tests/device.sh > /tmp/setup.sh
source /tmp/setup.sh
click_label '저장'
sleep 1
adb shell pm grant app.isol.dump android.permission.POST_NOTIFICATIONS
adb shell am force-stop app.isol.dump
adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '1시 5시에 돌보러 가야하고 다시 와야해'"
sleep 3
click_label '일정 2개 확인'
click_label '오후' 0
click_label '오후' 1
click_label '일정 2개 저장'
sleep 3
click_label '돌보러 가기'
click_label '삭제'
dump_ui /tmp/confirm.xml
read -r x y < <(python3 - <<'PY'
from xml.etree import ElementTree as ET
import re
node=ET.parse('/tmp/confirm.xml').find(".//node[@text='삭제']")
a,b,c,d=map(int,re.findall('[0-9]+',node.get('bounds')))
print((a+c)//2,(b+d)//2)
PY
)
adb shell settings put global animator_duration_scale 2
sleep 1
adb shell screenrecord --time-limit 9 --bit-rate 3000000 --size 540x1170 /sdcard/swap.mp4 >/tmp/movie.log 2>&1 &
movie=$!
sleep 1
adb shell "input tap $x $y; sleep 3.4; input tap 874 1804"
wait "$movie" && adb pull /sdcard/swap.mp4 swap.mp4 || cat /tmp/movie.log
adb shell settings put global animator_duration_scale 0
sleep 2
adb exec-out screencap -p > restored.png
dump_ui /tmp/returned.xml
python3 - <<'PY'
from xml.etree import ElementTree as ET
t=[n.get('text') for n in ET.parse('/tmp/returned.xml').iter()]
print(t)
assert all(t.count(x)==1 for x in ('돌보러 가기','돌아오기','13:00','17:00','할 일','지출'))
print('Smoke: each restored time, title and section appears once')
PY
adb emu kill
