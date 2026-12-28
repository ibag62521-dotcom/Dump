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
adb shell screenrecord --time-limit 32 --bit-rate 3000000 --size 540x1170 /sdcard/tour.mp4 >/tmp/tourlog 2>&1 &
movie=$!
sleep 1
adb shell "input tap $amount; sleep .18; input tap $task; sleep .12; input tap $memo; sleep .1; input tap $event"
sleep 1
screen final-edit
verify '기록 편집' '알림' '17:00'
adb shell "input keyevent BACK; sleep 1; input tap $sun; sleep .4; input tap $tue; sleep .16; input tap $sat; sleep .6; input tap $cal; sleep .45; input tap $inbox; sleep .1; input tap $home; sleep .65; input tap $cal"
sleep 2
screen after-tabs
verify 1 27 '오늘'
first=$(point 1)
last=$(point 27)
adb shell "input tap $last; sleep .55; input tap $first"
sleep 1
screen calendar
wait "$movie" && adb pull /sdcard/tour.mp4 tour.mp4 || cat /tmp/tourlog
dump_ui /tmp/finish.xml
grep -q '월 1일' /tmp/finish.xml || { cat /tmp/finish.xml; exit 1; }
echo 'Smoke: rapid classification, weekday, navigation and month grid transitions ended on correct targets'
adb emu kill
