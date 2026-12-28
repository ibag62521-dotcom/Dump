#!/usr/bin/env bash
set -euo pipefail
sed '/^screen initial/,$d' tests/selection.sh > /tmp/start-scope.sh
source /tmp/start-scope.sh
gesture tap '커피'
gesture tap '보관함으로'
sleep 1
gesture tap '여행 준비물'
gesture tap '보관함으로'
gesture tap '보관함'
gesture hold '여행 준비물'
gesture tap '전체 선택'
verify '2개 선택' '전체 해제'
screen archive
adb shell input keyevent BACK
sleep 1
verify '보관함' '여행 준비물' '커피'
! grep -q '선택 삭제' /tmp/current.xml || exit 1
echo 'Smoke: back exited selection and left archived data untouched'
gesture tap '캘린더'
gesture hold '강아지 돌보러 가기'
gesture tap '책 반납'
verify '2개 선택' '전체 해제'
screen calendar
gesture tap '선택 취소'
gesture tap '검색'
adb shell input text "$(adb shell date +%Y | tr -d '\r')"
sleep 2
screen hits
gesture hold '커피'
verify '1개 선택'
gesture tap '강아지 돌보러 가기'
screen search
verify '2개 선택' '전체 선택'
gesture tap '선택 삭제'
gesture tap '삭제'
sleep 1
screen searchundo
adb shell input tap 874 1804
sleep 2
gesture tap '보관함'
verify '여행 준비물' '커피'
gesture tap '인박스'
verify '책 반납' '강아지 돌보러 가기'
echo 'Smoke: calendar and search support multi-select, grouped undo preserved archive state'
adb emu kill
