#!/usr/bin/env bash
set -euo pipefail
sed '/^# Use the app/,$d' tests/device.sh > /tmp/setup.sh
source /tmp/setup.sh
adb shell pm grant app.isol.dump android.permission.POST_NOTIFICATIONS
click_label '저장'
for item in '할 일: 책 반납' '일정: 오후 5시 강아지 돌보러 가기' '메모: 여행 준비물'; do
  adb shell am force-stop app.isol.dump
  adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '$item'"
  sleep 2
  click_label '저장'
done
sleep 1
cat >/tmp/gui.py <<'PY'
import xml.etree.ElementTree as ET,re,sys,subprocess
nodes=list(ET.parse('/tmp/current.xml').iter())
def point(name):
    matches=[n for n in nodes if name in (n.get('text'),n.get('content-desc'))]
    assert matches,(name,[n.get('text') for n in nodes])
    a,b,c,d=map(int,re.findall('[0-9]+',matches[0].get('bounds')))
    return str((a+c)//2)+' '+str((b+d)//2)
cmd,what=sys.argv[1:3]
if cmd=='point':print(point(what));sys.exit()
p=point(what)
subprocess.check_call(['adb','shell','input '+('swipe '+p+' '+p+' 800' if cmd=='hold' else 'tap '+p)])
PY
gesture(){
  dump_ui /tmp/current.xml
  python3 /tmp/gui.py "$1" "$2"
  sleep 1
}
verify(){
  dump_ui /tmp/current.xml
  for label in "$@"; do grep -q "text=\"$label\"" /tmp/current.xml || { cat /tmp/current.xml; return 1; }; done
}
screen(){ adb exec-out screencap -p > "$1.png"; }
screen initial
gesture hold '커피'
screen held
gesture tap '강아지 돌보러 가기'
screen selection
verify '2개 선택' '전체 선택'
gesture tap '선택 삭제'
screen confirm
gesture tap '취소'
verify '2개 선택'
gesture tap '전체 선택'
verify '4개 선택' '전체 해제'
gesture tap '전체 해제'
gesture hold '강아지 돌보러 가기'
gesture tap '커피'
gesture tap '선택 삭제'
gesture tap '삭제'
screen undo
adb shell input tap 874 1804
sleep 2
screen restored
verify '강아지 돌보러 가기' '17:00' '커피' '4,500원' '책 반납' '여행 준비물'
echo 'Smoke: long press, selection toggle, confirm, cancel, all and undo passed'
gesture tap '인박스'
gesture hold '책 반납'
gesture tap '여행 준비물'
screen inbox
gesture tap '선택 삭제'
gesture tap '삭제'
sleep 1
adb shell am force-stop app.isol.dump
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 2
verify '강아지 돌보러 가기' '17:00' '커피' '4,500원'
! grep -Eq '책 반납|여행 준비물' /tmp/current.xml || exit 1
echo 'Smoke: deleted exactly two selected entries across restart'
gesture tap '화면 설정'
verify '기기 설정' '그린' '다크' '블루'
screen settings
green=$(python3 /tmp/gui.py point 그린)
blue=$(python3 /tmp/gui.py point 블루)
dark=$(python3 /tmp/gui.py point 다크)
system=$(python3 /tmp/gui.py point '기기 설정')
adb shell settings put global animator_duration_scale 2
sleep 1
adb shell screenrecord --time-limit 8 --bit-rate 3500000 --size 540x1170 /sdcard/appearance.mp4 > /tmp/movielog 2>&1 &
movie=$!
sleep 1
adb shell "input tap $green; sleep .5; input tap $blue; sleep .6; input tap $dark; sleep .5; input tap $system; sleep .15; input tap $dark; sleep .2; input tap $system"
wait "$movie" && adb pull /sdcard/appearance.mp4 appearance.mp4 || cat /tmp/movielog
screen final-settings
adb emu kill
