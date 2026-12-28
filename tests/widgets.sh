#!/usr/bin/env bash
set -euo pipefail
sed '/^screen initial/,$d' tests/selection.sh >/tmp/seed.sh
source /tmp/seed.sh
gesture tap '캘린더'
adb shell input swipe 400 1640 400 600 450
sleep 1
screen menu
gesture tap '홈 화면 위젯'
sleep 2
screen widgets
verify '홈 화면 위젯'
adb shell input swipe 400 1830 400 520 420
sleep 1
screen month
gesture tap '할 일 위젯 추가'
sleep 1
screen pin
adb emu kill
