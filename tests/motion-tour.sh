#!/usr/bin/env bash
set -euo pipefail
sed '/^screen initial/,$d' tests/selection.sh >/tmp/seed.sh
source /tmp/seed.sh
screen home
verify '월' '화' '일' '캘린더'
point(){ python3 /tmp/gui.py point "$1"; }
sun=$(point 일)
tue=$(point 화)
sat=$(point 토)
cal=$(point 캘린더)
inbox=$(point 인박스)
home=$(point 홈)
gesture tap '캘린더'
verify 1 27
gesture tap '홈'
gesture tap '강아지 돌보러 가기'
verify '기록 편집' '알림'
event=$(point 일정)
memo=$(point 메모)
amount=$(point 지출)
task=$(point '할 일')
screen original-edit
adb shell settings put global animator_duration_scale 1
sleep 1
read -r x y < <(python3 /tmp/gui.py point '기록 편집')
handle=$((y-91))
echo "Handle at $handle"
for length in 431 431 680; do
  adb shell input swipe 540 "$handle" 540 "$((handle+110))" 420
  sleep 2
  verify '기록 편집'
  adb shell input swipe 540 "$handle" 540 "$((handle+length))" 380
  sleep 2
  screen "after$length"
  adb logcat -d -s DumpTest:I
  dump_ui /tmp/closed.xml
  if grep -q '오늘' /tmp/closed.xml; then
      echo "Closed on $length"
      gesture tap '강아지 돌보러 가기'
      verify '기록 편집'
  else
      echo "Stayed open on $length"; exit 1
  fi
done
adb emu kill
