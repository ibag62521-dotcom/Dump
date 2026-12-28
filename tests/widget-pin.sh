#!/usr/bin/env bash
set -euo pipefail
sed '/^screen initial/,$d' tests/selection.sh | sed '/^click_label/d; s/for item in .*/for item in "오늘 커피 4500원짜리 먹었어" "할 일: 책 반납" "일정: 오후 5시 강아지 돌보러 가기" "일정: 오후 8시 스터디"; do/; s/^  sleep 2/  sleep 4/' >/tmp/seed.sh
source /tmp/seed.sh
trap 'adb logcat -d -b crash | tail -40; screen error' ERR
gesture tap '캘린더'
adb shell input swipe 400 1640 400 600 450
sleep 1
screen menu
gesture tap '홈 화면 위젯'
sleep 2
screen widgets
gesture tap '할 일 위젯 추가'
sleep 2
screen pin
launcher_dump(){
  adb shell uiautomator dump /sdcard/launcher.xml
  adb exec-out cat /sdcard/launcher.xml > /tmp/current.xml
  python3 - <<'PY'
import xml.etree.ElementTree as ET
print([n.get('text') for n in ET.parse('/tmp/current.xml').iter() if n.get('text')])
PY
}
launcher_dump
button=$(python3 - <<'PY'
import xml.etree.ElementTree as ET
print(next((n.get('text') for n in ET.parse('/tmp/current.xml').iter() if (n.get('text') or '').lower() in ('add','add to home screen','add automatically') and n.get('clickable')=='true'),'Add to home screen'))
PY
)
python3 /tmp/gui.py tap "$button"
sleep 4
screen launcher
launcher_dump
# Some launchers return to the gallery. Its preview also contains the task.
adb shell input keyevent HOME
sleep 3
launcher_dump
if grep -q '홈 화면 위젯' /tmp/current.xml; then exit 1; fi
if ! grep -q '책 반납' /tmp/current.xml; then adb shell input swipe 1000 900 100 900 380; sleep 2; launcher_dump; fi
screen pinned
python3 /tmp/gui.py tap '책 반납'
sleep 3
screen checked
launcher_dump
grep -q '완료 해제' /tmp/current.xml
echo 'Smoke: pinned home widget and marked task complete from the launcher'
adb emu kill
