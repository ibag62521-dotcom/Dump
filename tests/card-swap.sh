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
adb shell settings put global animator_duration_scale 3
sleep 1
click_label '삭제'
for n in 1 2 3 4; do
  adb exec-out screencap -p > delete-$n.png
  sleep .12
done
adb shell settings put global animator_duration_scale 1
adb shell input tap 874 1804
sleep 1
adb exec-out screencap -p > restored.png
dump_ui /tmp/returned.xml
python3 - <<'PY'
from xml.etree import ElementTree as ET
t=[n.get('text') for n in ET.parse('/tmp/returned.xml').iter()]
print(t)
assert all(t.count(x)==1 for x in ('돌보러 가기','돌아오기','13:00','17:00','할 일','지출'))
PY
adb emu kill
