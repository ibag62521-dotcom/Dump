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
verify '홈 화면 위젯'
adb shell input swipe 400 1830 400 520 420
sleep 1
screen month
adb shell input keyevent BACK
sleep 1
gesture tap '캘린더 연동'
screen access
adb shell input keyevent BACK
adb shell pm grant app.isol.dump android.permission.READ_CALENDAR
adb shell pm grant app.isol.dump android.permission.WRITE_CALENDAR
adb shell "content insert --uri 'content://com.android.calendar/calendars?caller_is_syncadapter=true&account_name=DumpTest&account_type=LOCAL' --bind account_name:s:DumpTest --bind account_type:s:LOCAL --bind name:s:DumpTest --bind calendar_displayName:s:개인 --bind calendar_access_level:i:700 --bind ownerAccount:s:DumpTest --bind sync_events:i:1 --bind visible:i:1 --bind calendar_timezone:s:UTC"
sleep 1
gesture tap '캘린더 연동'
sleep 1
screen targets
gesture tap '개인'
gesture tap '기존 기록도 보내기'
screen sync
gesture tap '연동 시작'
sleep 4
adb shell content query --uri content://com.android.calendar/events --projection _id:title:dtstart:calendar_id | tee /tmp/events
grep -q 스터디 /tmp/events
grep -q '강아지' /tmp/events
! grep -Eq '커피|책 반납' /tmp/events || exit 1
echo 'Smoke: selected calendar received events only'
id=$(sed -n 's/.*_id=\([0-9]*\), title=스터디.*/\1/p' /tmp/events | head -1)
test -n "$id"
adb shell content update --uri "content://com.android.calendar/events/$id" --bind title:s:팀플
adb shell input keyevent HOME
sleep 2
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 5
screen imported
verify '팀플'
echo 'Smoke: external change reflected in Dump'
adb shell content delete --uri "content://com.android.calendar/events/$id"
adb shell input keyevent HOME
sleep 1
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 4
gesture tap '보관함'
verify '팀플'
echo 'Smoke: external deletion archived the item'
gesture tap '홈'
gesture tap '강아지 돌보러 가기'
gesture tap '삭제'
gesture tap '삭제'
sleep 10
adb shell content query --uri content://com.android.calendar/events --projection title:deleted | tee /tmp/remaining
if grep -q '강아지.*deleted=0' /tmp/remaining; then exit 1; fi
echo 'Smoke: local deletion removed the linked event after undo period'
adb emu kill
