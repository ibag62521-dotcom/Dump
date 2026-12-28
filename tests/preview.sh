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
click_description '화면 설정'
adb exec-out screencap -p > palette.png
dump_ui /tmp/colors.xml
for label in 레드 오렌지 그린 민트 블루 퍼플 핑크 그래파이트; do grep -q "$label" /tmp/colors.xml; done
click_label '민트'
click_label '적용'
sleep 2
adb exec-out screencap -p > mint.png
adb shell am force-stop app.isol.dump
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 2
click_description '화면 설정'
dump_ui /tmp/checkmint.xml
python3 - <<'PY'
from xml.etree import ElementTree as ET
root=ET.parse('/tmp/checkmint.xml')
assert root.find(".//node[@text='민트']/..").get('selected')=='true'
PY
echo 'Theme choice survived process restart'
click_label '블루'
click_label '라이트'
click_label '적용'
sleep 2
adb exec-out screencap -p > blue.png
click_label '커피'
adb exec-out screencap -p > expense.png
dump_ui /tmp/edit.xml
grep -q 'text="4500"' /tmp/edit.xml
! grep -q '4,500원' /tmp/edit.xml || exit 1
adb shell input keyevent BACK
sleep 1
click_label '인박스'
adb exec-out screencap -p > inbox.png
click_label '보관함'
adb exec-out screencap -p > archive.png
click_label '캘린더'
adb exec-out screencap -p > calendar.png
click_description '화면 설정'
click_label '퍼플'
click_label '다크'
click_label '적용'
sleep 2
click_label '홈'
adb exec-out screencap -p > violet.png
click_description '화면 설정'
adb exec-out screencap -p > violet-picker.png
click_label '그린'
click_description '닫기'
sleep 1
adb exec-out screencap -p > uncommitted.png
click_description '일정 추가'
dump_ui /tmp/new.xml
grep -q '시간 추가' /tmp/new.xml
! grep -q '시간 선택' /tmp/new.xml || exit 1
adb exec-out screencap -p > event.png
adb shell input keyevent BACK
sleep 1
adb shell am force-stop app.isol.dump
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 2
click_label '커피'
click_label '보관함으로'
sleep 2
click_label '보관함'
sleep 4
dump_ui /tmp/saved.xml
grep -q '커피' /tmp/saved.xml
! grep -q '보관됨' /tmp/saved.xml || exit 1
adb exec-out screencap -p > saved.png
click_description '검색'
adb shell input text 4500
sleep 1
dump_ui /tmp/search.xml
grep -q '보관됨' /tmp/search.xml
adb exec-out screencap -p > search.png
echo 'Archive status is only displayed in mixed search results'
adb emu kill
