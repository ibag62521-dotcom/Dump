#!/usr/bin/env bash
set -euo pipefail
# Reuse the standard emulator initialization, app signing and UI helpers.
sed '/^# Use the app/,$d' tests/device.sh > /tmp/launch.sh
source /tmp/launch.sh
save_entry(){
  for try in 1 2 3; do
    dump_ui /tmp/pending.xml
    if grep -q 'text="저장"' /tmp/pending.xml; then
      click_label '저장'
      return
    fi
    adb shell am force-stop app.isol.dump
    adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '$1'"
    sleep 2
  done
  return 1
}
save_entry '오늘 커피 4500원짜리 먹었어'
sleep 1
adb exec-out screencap -p > coffee.png
adb shell pm grant app.isol.dump android.permission.POST_NOTIFICATIONS
for entry in '일정: 오후 3시 팀 프로젝트 회의' '할 일: 영어 단어 복습' '할 일: 오후 6시 도서관 책 반납' '메모: 발표 자료에 인터뷰 인용하기'; do
  adb shell am force-stop app.isol.dump
  adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '$entry'"
  sleep 2
  save_entry "$entry" 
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
click_description(){
  dump_ui /tmp/current.xml
  python3 - "$1" <<'PYTAP'
import re,sys,subprocess
from xml.etree import ElementTree as ET
nodes=ET.parse('/tmp/current.xml').iter()
if sys.argv[1]=='other-day':
    n=next(n for n in nodes if '요일' in n.get('content-desc','') and n.get('selected')=='false')
else:
    n=next(n for n in nodes if n.get('content-desc')==sys.argv[1])
a,b,c,d=map(int,re.findall('[0-9]+',n.get('bounds')))
subprocess.check_call(['adb','shell','input','tap',str((a+c)//2),str((b+d)//2)])
PYTAP
  sleep 1
}
click_description other-day
adb exec-out screencap -p > another-day.png
dump_ui /tmp/other.xml
! grep -q '팀 프로젝트 회의' /tmp/other.xml || exit 1
click_label '홈'
dump_ui /tmp/today.xml
grep -q '팀 프로젝트 회의' /tmp/today.xml
click_description '일정 추가'
dump_ui /tmp/new.xml
grep -q '시간 추가' /tmp/new.xml
adb shell am force-stop app.isol.dump
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 2
click_description '지출 추가'
dump_ui /tmp/new-cost.xml
grep -q '금액 (원)' /tmp/new-cost.xml
adb emu kill
