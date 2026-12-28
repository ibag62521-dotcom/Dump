#!/usr/bin/env bash
set -euo pipefail
# Reuse the standard emulator initialization, app signing and UI helpers.
sed '/^click_label .저장./,$d' tests/device.sh > /tmp/launch.sh
source /tmp/launch.sh
click_label '저장'
sleep 1
adb exec-out screencap -p > coffee.png
adb shell pm grant app.isol.dump android.permission.POST_NOTIFICATIONS
for entry in '일정: 오후 3시 팀 프로젝트 회의' '할 일: 영어 단어 복습' '할 일: 오후 6시 도서관 책 반납' '메모: 발표 자료에 인터뷰 인용하기'; do
  adb shell am force-stop app.isol.dump
  adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '$entry'"
  sleep 2
  if adb shell dumpsys input_method | grep -q 'mInputShown=true'; then adb shell input keyevent BACK; sleep 1; fi
  click_label '저장'
done
sleep 2
adb exec-out screencap -p > light.png
adb shell cmd uimode night yes
sleep 2
adb shell am force-stop app.isol.dump
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 3
adb exec-out screencap -p > dark.png
dump_ui /tmp/home.xml
python3 - <<'PY'
from xml.etree import ElementTree as ET
nodes=list(ET.parse('/tmp/home.xml').iter())
texts=[n.get('text') for n in nodes]
print(texts)
assert 'Dump' not in texts
for label in ['오늘','팀 프로젝트 회의','할 일','지출','커피','4,500원','빠른 기록']:
    assert label in texts,label
PY
eval "$(declare -f click_label | sed 's/click_label/click_description/;s/get("text")/get("content-desc")/g')"
click_description '일정 추가'
dump_ui /tmp/new.xml
grep -q '시간 추가' /tmp/new.xml
adb shell input keyevent BACK
sleep 1
if adb shell dumpsys window | grep 'mCurrentFocus' | grep -q '기록'; then adb shell input keyevent BACK; fi
sleep 1
adb shell am force-stop app.isol.dump
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 2
click_description '지출 추가'
dump_ui /tmp/new-cost.xml
grep -q '금액 (원)' /tmp/new-cost.xml
adb emu kill
