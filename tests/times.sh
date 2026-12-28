#!/usr/bin/env bash
set -euo pipefail
sed '/^# Use the app/,$d' tests/device.sh > /tmp/setup.sh
source /tmp/setup.sh
adb shell pm grant app.isol.dump android.permission.POST_NOTIFICATIONS
adb shell am force-stop app.isol.dump
end=$(adb shell date -u +%Y-%m-%d | tr -d '\r')
input=$(date -ud "$end +3 days" '+%-m월 %-d일까지 강아지보러 가야해 1시랑 5시에')
adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '$input'"
sleep 4
adb exec-out screencap -p > parsed.png
dump_ui /tmp/parsed.xml
grep -q '강아지 보러 가기  ·  1시 · 5시' /tmp/parsed.xml || { cat /tmp/parsed.xml; exit 1; }
click_label '일정 2개 확인'
sleep 1
adb exec-out screencap -p > choices.png
click_label '오늘부터 매일'
click_label '오후' 0
click_label '오후' 1
adb exec-out screencap -p > daily.png
click_label '일정 8개 저장'
sleep 2
dump_ui /tmp/today.xml
adb exec-out screencap -p > saved.png
for label in '13:00' '17:00' '강아지 보러 가기'; do grep -q "$label" /tmp/today.xml; done
click_label '인박스'
dump_ui /tmp/inbox.xml
adb exec-out screencap -p > result.png
grep -q 'text="8개"' /tmp/inbox.xml || { cat /tmp/inbox.xml; exit 1; }
echo "Smoke: shared trailing time pair with end date, AM/PM selection and eight saved entries passed"
adb emu kill
