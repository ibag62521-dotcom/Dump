#!/usr/bin/env bash
set -euo pipefail
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/build-tools/35.0.0:$PATH"
export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
system='system-images;android-35;google_apis;x86_64'
if [[ "${1:-}" != 'test' ]]; then
sudo chmod 666 /dev/kvm
timeout 240 sdkmanager "$system" emulator "build-tools;35.0.0" | tr "\r" "\n" | tail -4
echo no | avdmanager create avd --name dump --package "$system" --device pixel_6
if [[ "${1:-}" == 'prepare' ]]; then exit 0; fi
fi
if [[ ! -f "$ANDROID_AVD_HOME/dump.ini" ]]; then
  ini=$(find "$HOME" -name dump.ini -print -quit)
  test -n "$ini"
  export ANDROID_AVD_HOME="$(dirname "$ini")"
fi
emulator -list-avds | grep -Fx dump
adb start-server
emulator -avd dump -no-window -no-boot-anim -no-snapshot -noaudio -gpu auto -camera-back none -camera-front none -cores 2 >/tmp/emulator.log 2>&1 &
pid=$!
trap 'tail -20 /tmp/emulator.log; timeout 10 adb logcat -d -b crash | tail -50' ERR
sleep 4
kill -0 "$pid"
timeout 55 adb wait-for-device
for i in {1..60}; do
  kill -0 "$pid"
  if timeout 5 adb shell getprop sys.boot_completed | grep -q 1; then break; fi
  sleep 2
done
timeout 10 adb shell getprop sys.boot_completed | grep -q 1
sleep 10
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell input keyevent 82
adb shell settings put system screen_off_timeout 600000
adb shell settings put global animator_duration_scale 0
adb shell wm size 1080x2340
adb shell wm density 420
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
if [[ -n "${SIGNED_APK:-}" ]]; then
  cp "$SIGNED_APK" /tmp/test.apk
else
keytool -genkeypair -keystore /tmp/check.p12 -alias check -storepass ephemeral -keyalg RSA -dname "CN=Ephemeral" -validity 2
apksigner sign --ks /tmp/check.p12 --ks-pass pass:ephemeral --out /tmp/test.apk out/Dump-unsigned.apk
fi
initial=/tmp/test.apk
if [[ -f /tmp/previous.apk ]]; then initial=/tmp/previous.apk; fi
adb install "$initial"
if [[ -z "${SIGNED_APK:-}" ]]; then bash tests/notifications.sh; fi
adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '오늘 커피 4500원짜리 먹었어'"
sleep 5
adb shell wm dismiss-keyguard
dump_ui(){
  for n in 1 2 3 4; do
    adb shell rm -f /sdcard/ui.xml
    timeout 18 adb shell uiautomator dump /sdcard/ui.xml || true
    if adb exec-out cat /sdcard/ui.xml > "$1" && grep -q 'app.isol.dump' "$1"; then return 0; fi
    adb shell dumpsys window | grep 'mCurrentFocus' || true
    sleep 3
  done
  return 1
}
  click_label() {
    dump_ui /tmp/current.xml
    python3 - "$1" "${2:-0}" <<'PY'
import re,sys,subprocess
from xml.etree import ElementTree as ET
nodes=ET.parse('/tmp/current.xml')
matches=[n for n in nodes.iter() if n.get("text")==sys.argv[1] or n.get("class")==sys.argv[1]]
if not matches: matches=[n for n in nodes.iter() if n.get("content-desc")==sys.argv[1]]
assert matches, [(n.get("text"),n.get("content-desc")) for n in nodes.iter()]
a,b,c,d=map(int,re.findall('[0-9]+',matches[int(sys.argv[2])].get('bounds')))
subprocess.check_call(['adb','shell','input','tap',str((a+c)//2),str((b+d)//2)])
PY
    sleep 1
  }
  enter_minutes() {
    click_label 'android.widget.EditText'
    adb shell input keyevent KEYCODE_MOVE_END
    for i in 1 2 3 4; do adb shell input keyevent KEYCODE_DEL; done
    adb shell input text "$1"
    sleep 1
    if adb shell dumpsys input_method | grep -q 'mInputShown=true'; then adb shell input keyevent BACK; sleep 1; fi
    click_label '적용'
  }
# Use the app's share entry point for exact Korean input, independent of the device keyboard.
# A stale keyboard state can make BACK dismiss the composer itself.
# The sheet resizes to keep Save accessible while the keyboard is open.
dump_ui /tmp/ui.xml
# A cold emulator may dismiss the first share sheet during unlock. Retry only
# on the empty home screen, never when an editor is already open.
if ! grep -q 'android.widget.EditText' /tmp/ui.xml && grep -q '지출 추가' /tmp/ui.xml; then
  adb shell am force-stop app.isol.dump
  adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '오늘 커피 4500원짜리 먹었어'"
  sleep 3
  dump_ui /tmp/ui.xml
fi
adb exec-out screencap -p > editor.png
grep -q '오늘 커피 4500원짜리 먹었어' /tmp/ui.xml
grep -q 'text="4500"' /tmp/ui.xml
if [[ "$initial" == /tmp/test.apk ]]; then
  grep -q '저장 제목  ·  커피' /tmp/ui.xml
fi
click_label '저장'
sleep 2
dump_ui /tmp/before.xml
grep -q '4,500원' /tmp/before.xml
adb exec-out screencap -p > before.png
adb shell dumpsys package app.isol.dump | grep versionCode
adb install -r /tmp/test.apk
adb shell dumpsys package app.isol.dump | grep versionCode
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 2
adb exec-out screencap -p > home.png
dump_ui /tmp/after.xml
python3 - <<'PY'
from xml.etree import ElementTree as ET
texts=[n.get("text") for n in ET.parse('/tmp/after.xml').iter()]
print(texts)
assert '커피' in texts and '4,500원' in texts and '오늘' in texts
assert 'Dump' not in texts and texts.count('4,500원')==1
assert all(day in texts for day in '월화수목금토일')
actions=[n.get("content-desc") for n in ET.parse('/tmp/after.xml').iter()]
assert '일정 추가' in actions and '지출 추가' in actions
# The emulator runs at 420 dpi. Check the real tap bounds after installation.
import re
def rect(key,label):
    node=next(n for n in ET.parse('/tmp/after.xml').iter() if n.get(key)==label)
    return tuple(map(int,re.findall(r'\d+',node.get('bounds'))))
quick=rect('text','빠른 기록')
mic=rect('content-desc','마이크')
assert abs(mic[2]-mic[0]-(mic[3]-mic[1]))<=1 and mic[2]-mic[0]>=126,mic
assert 22<=mic[0]-quick[2]<=25,(quick,mic)
schedule=rect('content-desc','일정 추가')
assert schedule[1]>rect('text','오늘')[1] and schedule[3]<rect('text','할 일')[1],schedule
assert schedule[3]<rect('text','4,500원')[1],schedule
print('Smoke: separate quick entry and voice controls; empty schedule below dates and above all categories')
assert not any('짜리 먹었어' in (text or '') for text in texts)
print('Smoke: coffee title and 4,500 won persisted')
PY
# Check the requested home spacing against the prior 1.9.1 signed APK.
# The coordinate comparison is version-specific; future upgrades keep the new insets.
if [[ -f /tmp/previous.apk ]] && aapt2 dump badging /tmp/previous.apk | grep -q "versionCode='27'"; then
  python3 - <<'PYUI'
import re
from xml.etree import ElementTree as ET
def bounds(path,label):
    nodes=[n for n in ET.parse(path).iter() if n.get('text')==label]
    assert len(nodes)==1,(path,label,len(nodes))
    return tuple(map(int,re.findall(r'\d+',nodes[0].get('bounds'))))
old_title=bounds('/tmp/before.xml','커피')
new_title=bounds('/tmp/after.xml','커피')
old_value=bounds('/tmp/before.xml','4,500원')
new_value=bounds('/tmp/after.xml','4,500원')
# 420 dpi = 2.625 px/dp; allow a little rounding.
assert 10<=old_title[0]-new_title[0]<=17,(old_title,new_title)
assert 23<=old_value[2]-new_value[2]<=30,(old_value,new_value)
print('Smoke: home title moved 5dp toward icon; value moved 10dp inward',old_title,new_title,old_value,new_value)
PYUI
fi
# Drag the selected lens across a tab boundary and switch back with a tap.
python3 - <<'PYTABS'
import re,subprocess
from xml.etree import ElementTree as ET
nodes=ET.parse('/tmp/after.xml')
def tab_center(label):
    tab=next(n for n in nodes.iter() if n.get('text')==label)
    l,t,r,b=map(int,re.findall(r'\d+',tab.get('bounds')))
    return str((l+r)//2),str((t+b)//2)
subprocess.check_call(['adb','shell','input','swipe',*tab_center('홈'),*tab_center('인박스'),'360'])
PYTABS
sleep 1
dump_ui /tmp/dragged-inbox.xml
grep -q '카테고리별' /tmp/dragged-inbox.xml
adb exec-out screencap -p > glass-inbox.png
click_label '홈'
echo 'Smoke: selected lens drag and tap return passed'
# Verify the automatic icon of an existing entry, an explicit override and both inbox modes.
grep -q '커피잔 아이콘' /tmp/after.xml
click_label '커피'
# Check the actual text area, label and tab bounds in the editor, including
# a six-line scrolling draft. Close without saving before the picker test.
python3 tests/organizer_ui.py
click_label '커피'
click_label '지출 아이콘 변경 · 커피잔'
dump_ui /tmp/icons.xml
grep -q '자동 추천' /tmp/icons.xml
click_label '테이크아웃 컵'
adb exec-out screencap -p > expense-picker.png
click_label '적용'
click_label '저장'
sleep 1
click_label '인박스'
dump_ui /tmp/date-mode.xml
grep -q '테이크아웃 컵 아이콘' /tmp/date-mode.xml
grep -q '식음료' /tmp/date-mode.xml
adb exec-out screencap -p > inbox-dates.png
click_label '카테고리별'
dump_ui /tmp/by-category.xml
grep -q '접기' /tmp/by-category.xml
adb exec-out screencap -p > inbox-categories.png
click_label '식음료'
dump_ui /tmp/folded.xml
grep -q '펼치기' /tmp/folded.xml
if grep -q 'text="커피"' /tmp/folded.xml; then exit 1; fi
click_label '식음료'
dump_ui /tmp/open-category.xml
grep -q 'text="커피"' /tmp/open-category.xml
adb shell am force-stop app.isol.dump
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 2
click_label '인박스'
dump_ui /tmp/remembered.xml
grep -q '접기' /tmp/remembered.xml
grep -q '테이크아웃 컵 아이콘' /tmp/remembered.xml
click_label '날짜별'
click_label '홈'
echo 'Smoke: legacy automatic icon, manual override, date/category switch, collapse and restart passed'
# Verify the real quick-record preview and persisted task title after upgrade.
adb shell am force-stop app.isol.dump
adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '나 강아지 보러가야해'"
sleep 3
dump_ui /tmp/task-title-preview.xml
grep -q '저장 제목  ·  강아지 보러 가기' /tmp/task-title-preview.xml
adb exec-out screencap -p > task-title-preview.png
click_label '저장'
sleep 2
dump_ui /tmp/task-title-saved.xml
grep -q 'text="강아지 보러 가기"' /tmp/task-title-saved.xml
! grep -q '나 강아지 보러가야해' /tmp/task-title-saved.xml
adb exec-out screencap -p > task-title-saved.png
echo 'Smoke: concise task title persisted'
if [[ -n "${SIGNED_APK:-}" ]]; then
  python3 - <<'PYUI'
import re,subprocess
from xml.etree import ElementTree as ET
nodes=[n for n in ET.parse('/tmp/task-title-saved.xml').iter() if n.get('text')=='강아지 보러 가기']
assert len(nodes)==1
x0,y0,x1,y1=map(int,re.findall(r'\d+',nodes[0].get('bounds')))
x,y=(x0+x1)//2,(y0+y1)//2
subprocess.check_call(['adb','shell','input','swipe',str(x),str(y),str(x),str(y),'700'])
PYUI
  sleep 1
  dump_ui /tmp/home-selection-spacing.xml
  grep -q '1개 선택' /tmp/home-selection-spacing.xml
  adb exec-out screencap -p > home-selection-spacing.png
  python3 - <<'PYUI'
import re
from xml.etree import ElementTree as ET
def xy(path,label):
    n=next(n for n in ET.parse(path).iter() if n.get('text')==label)
    return tuple(map(int,re.findall(r'\d+',n.get('bounds'))))
for label in ('강아지 보러 가기','커피','4,500원'):
    a=xy('/tmp/task-title-saved.xml',label);b=xy('/tmp/home-selection-spacing.xml',label)
    assert abs(a[0]-b[0])<=2 and abs(a[2]-b[2])<=2,(label,a,b)
print('Smoke: entering home multi-selection preserves horizontal row anchors')
PYUI
  click_label '선택 취소'
fi
if [[ -n "${SIGNED_APK:-}" ]]; then
  # The signed-upgrade fixture includes one expense. Check the real overview
  # and its date filter before opening the four-record quick-entry preview.
  click_label '모아보기'
  dump_ui /tmp/spend-month.xml
  grep -q '이번 달 지출 합계' /tmp/spend-month.xml
  grep -q '테이크아웃 컵 아이콘' /tmp/spend-month.xml
  grep -q '지출 1건' /tmp/spend-month.xml
  grep -q '4,500원' /tmp/spend-month.xml
  adb exec-out screencap -p > spending-month.png
  click_label '오늘'
  dump_ui /tmp/spend-today.xml
  grep -q '오늘 지출 합계' /tmp/spend-today.xml
  grep -q '지출 1건' /tmp/spend-today.xml
  click_label '전체'
  dump_ui /tmp/spend-all.xml
  grep -q '전체 지출 합계' /tmp/spend-all.xml
  grep -q '4,500원' /tmp/spend-all.xml
  adb shell input keyevent BACK
  sleep 1
  click_label '커피'
  click_label '보관함으로'
  sleep 2
  click_label '모아보기'
  dump_ui /tmp/spend-archived.xml
  grep -q '지출 1건' /tmp/spend-archived.xml
  grep -q '보관됨' /tmp/spend-archived.xml
  grep -q '테이크아웃 컵 아이콘' /tmp/spend-archived.xml
  grep -q '4,500원' /tmp/spend-archived.xml
  adb shell input keyevent BACK
  echo 'Smoke: spending periods and archived expense preserved in total'
  adb shell am force-stop app.isol.dump
  adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '커피 4500원, 빵 3000원, 택시비 1.2만원, 간식 2000원'"
  sleep 3
  dump_ui /tmp/more.xml
  grep -q '+ 1개 더 보기' /tmp/more.xml
  adb exec-out screencap -p > batch-more.png
  click_label '+ 1개 더 보기  ›'
  dump_ui /tmp/more-review.xml
  grep -q '기록 확인' /tmp/more-review.xml
  echo 'Smoke: overflow chip opens batch review'
  if ! grep -q '기록 4개 저장' /tmp/more-review.xml; then
    adb shell input swipe 500 1750 500 800 460
    sleep 1
  fi
  click_label '기록 4개 저장'
  sleep 2
  adb shell am force-stop app.isol.dump
fi
adb shell cmd uimode night yes
sleep 3
adb shell am force-stop app.isol.dump
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 3
adb exec-out screencap -p > dark.png
if [[ -n "${SIGNED_APK:-}" ]]; then
  # Exclude the archived coffee but retain the new four-item batch and the task.
  click_label '인박스'
  adb exec-out screencap -p > grouped-dates.png
  click_label '카테고리별'
  dump_ui /tmp/batch-categories.xml
  for label in '식음료' '9,500원' '교통' '12,000원' '할 일'; do
    grep -q "text=\"$label\"" /tmp/batch-categories.xml || { cat /tmp/batch-categories.xml; exit 1; }
  done
  adb exec-out screencap -p > grouped-categories.png
  click_label '날짜별'
  click_label '홈'
  echo 'Smoke: food and transport totals matched, archived expense excluded'
  # Verify the opt-in full-screen test from the foreground.
  adb shell pm grant app.isol.dump android.permission.POST_NOTIFICATIONS
  dump_ui /tmp/alert-entry.xml
  python3 - <<'PYALERT'
from xml.etree import ElementTree as ET
import re,subprocess
node=ET.parse('/tmp/alert-entry.xml').find(".//node[@content-desc='알림 설정']")
assert node is not None
a,b,c,d=map(int,re.findall('[0-9]+',node.get('bounds')))
subprocess.check_call(['adb','shell','input','tap',str((a+c)//2),str((b+d)//2)])
PYALERT
  sleep 1
  adb exec-out screencap -p > default-reminders.png
  adb shell settings put global animator_duration_scale 1
  click_label '조용히'
  click_label '일반'
  click_label '팝업'
  click_label '전체 화면'
  adb shell settings put global animator_duration_scale 0
  click_label '소리와 진동'
  scroll_to_label(){
    for attempt in 1 2 3 4; do
      dump_ui /tmp/alert-scroll.xml
      if python3 - "$1" <<'PYLEG'
import sys
from xml.etree import ElementTree as ET
sys.exit(0 if any(n.get('text')==sys.argv[1] for n in ET.parse('/tmp/alert-scroll.xml').iter()) else 1)
PYLEG
      then return 0; fi
      adb shell input swipe 500 1710 500 800 400
      sleep 1
    done
    return 1
  }
  scroll_to_label '전체 화면 전용 알림음'
  adb exec-out screencap -p > full-alert-settings.png
  click_label '전체 화면 전용 알림음'
  sleep 2
  timeout 15 adb shell uiautomator dump /sdcard/ringtone.xml >/dev/null
  adb exec-out cat /sdcard/ringtone.xml > /tmp/ringtone.xml
  grep -q '전체 화면 전용 알림음' /tmp/ringtone.xml
  adb shell input keyevent BACK
  sleep 1
  scroll_to_label '미리 듣기'
  dump_ui /tmp/volume-control.xml
  python3 - <<'PYGAIN'
from xml.etree import ElementTree as ET
import re,subprocess
node=ET.parse('/tmp/volume-control.xml').find(".//node[@class='android.widget.SeekBar']")
assert node is not None
a,b,c,d=map(int,re.findall('[0-9]+',node.get('bounds')))
subprocess.check_call(['adb','shell','input','tap',str(a+(c-a)*2//5),str((b+d)//2)])
PYGAIN
  sleep 1
  dump_ui /tmp/volume-adjusted.xml
  python3 - <<'PYVOL'
from xml.etree import ElementTree as ET
import re
texts=[n.get('text') or '' for n in ET.parse('/tmp/volume-adjusted.xml').iter()]
assert any(re.fullmatch(r'[1-9][0-9]?%',t) for t in texts),texts
PYVOL
  adb logcat -c
  click_label '미리 듣기'
  sleep 2
  adb logcat -d -s DumpFullSound:I | grep -E 'Playback started at [1-9][0-9]? percent'
  adb exec-out screencap -p > full-alert-volume.png
  echo 'Smoke: adjusted Dump-only volume and preview playback'
  scroll_to_label '테스트 알림 보내기'
  click_label '테스트 알림 보내기'
  sleep 1
  # A foreground preview must open without tapping a heads-up banner.
  sleep 2
  adb shell dumpsys activity activities > /tmp/foreground-alert.txt
  grep -E '(mResumedActivity|topResumedActivity).*FullScreenAlert' /tmp/foreground-alert.txt
  adb shell dumpsys notification --noredact > /tmp/full-preview-notifications.txt
  if grep -E 'NotificationRecord.*pkg=app.isol.dump .*tag=dump\.(test\.|0 )' /tmp/full-preview-notifications.txt; then
    echo 'Unexpected notification during full-screen preview'; exit 1
  fi
  dump_ui /tmp/full-alert.xml
  grep -q '테스트 알림' /tmp/full-alert.xml
  grep -q '10분 후 다시 알림' /tmp/full-alert.xml
  grep -q '확인' /tmp/full-alert.xml
  adb exec-out screencap -p > full-alert-dark.png
  click_label '확인'
  echo 'Smoke: fullscreen mode, dedicated sound picker and notification alert screen'
  adb shell am force-stop app.isol.dump
  adb shell am start -W -n app.isol.dump/.MainActivity
  sleep 2
  click_label '캘린더'
  dump_ui /tmp/minimal-calendar.xml
  grep -Eq '월 [0-9]+일' /tmp/minimal-calendar.xml
  adb exec-out screencap -p > minimal-calendar.png
  # The floating glass dock is drawn over the scroll view. UIAutomator can
  # report a calendar link that is behind it; that is not a tappable link yet.
  # Scroll until the whole target is above the quick-record bar (microphone).
  for tries in 1 2 3 4 5 6; do
    dump_ui /tmp/calendar-widget-entry.xml
    if python3 - <<'PYWIDGET'
from xml.etree import ElementTree as ET
import re,sys
nodes=list(ET.parse('/tmp/calendar-widget-entry.xml').iter('node'))
def bounds(n):
    return tuple(map(int,re.findall(r'\d+',n.get('bounds',''))))
target=next((n for n in nodes if n.get('text')=='홈 화면 위젯'),None)
mic=next((n for n in nodes if n.get('content-desc')=='마이크'),None)
if target is None or mic is None:
    print('Widget entry: target or dock not visible',flush=True)
    sys.exit(1)
x,y,r,b=bounds(target)
dock_top=bounds(mic)[1]-24
print('Widget entry bounds:',(x,y,r,b),'clear above:',dock_top,flush=True)
sys.exit(0 if r>x and b>y and b<=dock_top else 1)
PYWIDGET
    then break; fi
    adb shell input swipe 500 1700 500 700 450
    sleep 1
    if [[ "$tries" == 6 ]]; then
      adb exec-out screencap -p > widget-entry-not-clear.png
      echo 'Widget entry could not scroll clear of dock' >&2
      exit 1
    fi
  done
  adb exec-out screencap -p > widget-entry-clear.png
  click_label '홈 화면 위젯'
  for tries in 1 2 3 4 5; do
    dump_ui /tmp/month-widget-gallery.xml
    if grep -q '월간 달력 위젯 추가' /tmp/month-widget-gallery.xml; then break; fi
    adb shell input swipe 500 1800 500 700 450
    sleep 1
  done
  grep -q '월간 달력 위젯 추가' /tmp/month-widget-gallery.xml
  adb exec-out screencap -p > month-widget-gallery.png
  echo 'Smoke: calendar widget gallery displays resized layout'
  # Test fresh popup deliveries without changing Android cooldown or DND policy.
  adb shell am force-stop app.isol.dump
  adb shell am start -W -n app.isol.dump/.MainActivity
  sleep 2
  adb shell appops set app.isol.dump SCHEDULE_EXACT_ALARM allow
  dump_ui /tmp/popup-entry.xml
  python3 - <<'PYPOP'
from xml.etree import ElementTree as ET
import re,subprocess
n=ET.parse('/tmp/popup-entry.xml').find(".//node[@content-desc='알림 설정']")
assert n is not None
a,b,c,d=map(int,re.findall('[0-9]+',n.get('bounds')))
subprocess.check_call(['adb','shell','input','tap',str((a+c)//2),str((b+d)//2)])
PYPOP
  sleep 1
  click_label '팝업'
  adb logcat -c
  click_label '알림 시점'
  dump_ui /tmp/popup-wheel.xml
  grep -q '미리 알림' /tmp/popup-wheel.xml
  grep -q '분 직접 입력' /tmp/popup-wheel.xml
  adb exec-out screencap -p > reminder-wheel.png
  adb logcat -d -s DumpSheet:I | grep -E 'Wheel opened: hidden=[1-9][0-9]* visible=0'
  enter_minutes 0
  adb logcat -d -s DumpSheet:I | grep -E 'Wheel closed: restored=[1-9][0-9]*'
  dump_ui /tmp/restored-alert-settings.xml
  grep -q '알림 시점' /tmp/restored-alert-settings.xml
  echo 'Smoke: reminder wheel hides every visible parent and restores alert settings'
  scroll_to_label '테스트 알림 보내기'
  click_label '테스트 알림 보내기'
  sleep 2
  adb shell dumpsys notification --noredact | grep -E 'NotificationRecord.*pkg=app.isol.dump.*tag=dump.test.' > /tmp/popup-first.txt
  cat /tmp/popup-first.txt
  adb exec-out screencap -p > popup-first.png
  click_label '테스트 알림 보내기'
  sleep 2
  adb shell dumpsys notification --noredact | grep -E 'NotificationRecord.*pkg=app.isol.dump.*tag=dump.test.' > /tmp/popup-second.txt
  cat /tmp/popup-second.txt
  python3 - <<'PYTAGS'
import re
def tags(path):return set(re.findall(r'tag=(dump\.test\.[^ ]+)',open(path).read()))
a,b=tags('/tmp/popup-first.txt'),tags('/tmp/popup-second.txt')
assert len(a)==len(b)==1 and a!=b,(a,b)
print('Smoke: two active test notifications with distinct tags')
PYTAGS
  adb exec-out screencap -p > popup-second.png
  scroll_to_label '기기 알림 설정'
  click_label '기기 알림 설정'
  dump_ui /tmp/device-permissions.xml
  grep -q '앱 알림 권한 관리' /tmp/device-permissions.xml
  adb exec-out screencap -p > device-alert-permissions.png
  adb shell input keyevent BACK
  sleep 1
  scroll_to_label '저장'
  click_label '저장'
  # Let test notifications expire while the real schedule is entered.
  # Choose the next minute at least 120 seconds away, including midnight rollover.
  read -r scheduled_day scheduled_time due < <(python3 - <<'PYDUE'
from datetime import datetime,timezone,timedelta
import subprocess
now=int(subprocess.check_output(['adb','shell','date','+%s']).decode().strip())
z=subprocess.check_output(['adb','shell','date','+%z']).decode().strip()
offset=(1 if z[0]=='+' else -1)*(int(z[1:3])*60+int(z[3:5]))
due=((now+179)//60)*60
t=datetime.fromtimestamp(due,timezone(timedelta(minutes=offset)))
print(t.strftime('%Y-%m-%d %H:%M'),due)
PYDUE
)
  adb logcat -c
  adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '일정: $scheduled_day $scheduled_time 예약 알림 검증'"
  sleep 3
  dump_ui /tmp/actual-alarm-entry.xml
  grep -q "$scheduled_time" /tmp/actual-alarm-entry.xml
  adb logcat -c
  click_label "$scheduled_time"
  dump_ui /tmp/clock-wheel.xml
  grep -q '시간 선택' /tmp/clock-wheel.xml
  grep -q '오전/오후' /tmp/clock-wheel.xml
  grep -q '시간 직접 입력' /tmp/clock-wheel.xml
  adb exec-out screencap -p > clock-wheel.png
  adb logcat -d -s DumpSheet:I | grep -E 'Wheel opened: hidden=[1-9][0-9]* visible=0'
  click_label '취소'
  adb logcat -d -s DumpSheet:I | grep -E 'Wheel closed: restored=[1-9][0-9]*'
  dump_ui /tmp/clock-return.xml
  grep -q '예약 알림 검증' /tmp/clock-return.xml
  grep -q "$scheduled_time" /tmp/clock-return.xml
  adb exec-out screencap -p > clock-parent-restored.png
  adb logcat -c
  click_label "$scheduled_time"
  adb logcat -d -s DumpSheet:I | grep -E 'Wheel opened: hidden=[1-9][0-9]* visible=0'
  click_label '적용'
  adb logcat -d -s DumpSheet:I | grep -E 'Wheel closed: restored=[1-9][0-9]*'
  echo 'Smoke: clock wheel hides underlying quick record and restores it on cancel and apply'
  click_label '저장'
  sleep 2
  adb shell input keyevent HOME
  adb shell dumpsys alarm | grep -F 'app.isol.dump.FIRE' | head -10 || true
  # The real AlarmManager receiver must post the real record, not a demo.
  while [[ "$(adb shell date +%s | tr -d '\r')" -le "$((due+30))" ]]; do
    if adb logcat -d -s DumpAlerts:I | grep -q 'Scheduled notification posted id=[1-9][0-9]* channel=reminder.2.'; then break; fi
    sleep 1
  done
  adb logcat -d -s DumpAlerts:I | grep 'Scheduled notification posted id=[1-9][0-9]* channel=reminder.2.'
  adb exec-out screencap -p > scheduled-popup.png
  adb shell dumpsys notification --noredact | grep -E 'NotificationRecord.*pkg=app.isol.dump.*tag=dump.[1-9][0-9]*' > /tmp/scheduled-notification.txt
  cat /tmp/scheduled-notification.txt
  adb shell cmd statusbar expand-notifications
  sleep 1
  timeout 15 adb shell uiautomator dump /sdcard/scheduled.xml >/dev/null
  adb exec-out cat /sdcard/scheduled.xml > /tmp/scheduled.xml
  grep -q '예약 알림 검증' /tmp/scheduled.xml
  adb exec-out screencap -p > scheduled-notification-shade.png
  echo 'Smoke: real scheduled popup-channel notification reached the Android notification shade'
fi
if [[ -z "${SIGNED_APK:-}" ]]; then
  adb shell pm grant app.isol.dump android.permission.POST_NOTIFICATIONS
  # Two neighbouring inbox rows in dark mode. Exercise motion and shared dividers.
  click_label '인박스'
  dump_ui /tmp/inbox.xml
  adb exec-out screencap -p > inbox-before.png
  adb shell settings put global animator_duration_scale 1
  python3 - <<'PYHOLD'
from xml.etree import ElementTree as ET
import re,subprocess
node=ET.parse('/tmp/inbox.xml').find(".//node[@text='커피']")
a,b,c,d=map(int,re.findall('[0-9]+',node.get('bounds')))
x,y=str((a+c)//2),str((b+d)//2)
subprocess.check_call(['adb','shell','input','swipe',x,y,x,y,'1300'])
PYHOLD
  sleep 1
  dump_ui /tmp/one.xml
  grep -q '1개 선택' /tmp/one.xml
  adb exec-out screencap -p > inbox-one.png
  click_label '전체 선택'
  dump_ui /tmp/both.xml
  grep -q '2개 선택' /tmp/both.xml
  grep -q 'text="커피"' /tmp/both.xml
  grep -q 'text="강아지 보러 가기"' /tmp/both.xml
  adb exec-out screencap -p > inbox-both.png
  click_label '카테고리별'
  dump_ui /tmp/group-selection.xml
  grep -q '2개 선택' /tmp/group-selection.xml
  grep -q '선택 편집' /tmp/group-selection.xml
  click_label '날짜별'
  click_label '선택 편집'
  dump_ui /tmp/bulk.xml
  grep -q '일괄 편집' /tmp/bulk.xml
  grep -q '할 일 1개만' /tmp/bulk.xml
  adb exec-out screencap -p > bulk-editor.png
  click_label '닫기'
  click_label '커피'
  dump_ui /tmp/other.xml
  grep -q '1개 선택' /tmp/other.xml
  adb exec-out screencap -p > inbox-other.png
  click_label '강아지 보러 가기'
  dump_ui /tmp/clear.xml
  adb exec-out screencap -p > inbox-clear.png
  python3 - <<'PYBOUNDS'
from xml.etree import ElementTree as ET
def bounds(name):
    ui=ET.parse('/tmp/'+name+'.xml')
    return [ui.find(".//node[@text='%s']"%title).get('bounds') for title in ('강아지 보러 가기','커피')]
assert bounds('one')==bounds('both')==bounds('other')
assert bounds('inbox')==bounds('clear')
assert ET.parse('/tmp/clear.xml').find(".//node[@content-desc='선택 삭제']") is None
print('Smoke: selection, adjacent rows, deselection and stable inbox positions passed')
PYBOUNDS
  adb shell settings put global animator_duration_scale 0
  # Change only the task in a mixed selection, then undo without touching the expense.
  python3 - <<'PYEDIT'
from xml.etree import ElementTree as ET
import re,subprocess
node=ET.parse('/tmp/clear.xml').find(".//node[@text='커피']")
a,b,c,d=map(int,re.findall('[0-9]+',node.get('bounds')))
x,y=str((a+c)//2),str((b+d)//2)
subprocess.check_call(['adb','shell','input','swipe',x,y,x,y,'1300'])
PYEDIT
  sleep 1
  click_label '전체 선택'
  click_label '선택 편집'
  click_label '완료 상태'
  click_label '완료로 표시'
  click_label '1개 기록에 적용'
  click_label '실행 취소'
  grep -q '완료 취소' /tmp/current.xml
  grep -q '4,500원' /tmp/current.xml
  dump_ui /tmp/undone.xml
  grep -q '할 일 완료' /tmp/undone.xml
  grep -q '테이크아웃 컵 아이콘' /tmp/undone.xml
  echo 'Smoke: unified selection, view switch, cancel, mixed edit and undo passed'
  click_label '홈'
  click_label '화면 설정'
  adb exec-out screencap -p > appearance.png
  click_label '적용'
  click_label '커피'
  click_label '지출 아이콘 변경 · 테이크아웃 컵'
  click_label '자동 추천'
  click_label '적용'
  click_label '저장'
  dump_ui /tmp/auto-restored.xml
  grep -q '커피잔 아이콘' /tmp/auto-restored.xml
  echo 'Smoke: switching back to automatic icons passed'
  adb shell am force-stop app.isol.dump
  adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '1시 5시에 돌보러 가야하고 다시 와야해'"
  sleep 3
  adb exec-out screencap -p > pair-input.png
  click_label '일정 2개 확인'
  adb exec-out screencap -p > pair.png
  click_label '오후' 0
  click_label '오후' 1
  click_label '일정 2개 저장'
  sleep 2
  adb exec-out screencap -p > result.png
  dump_ui /tmp/result.xml
  for label in '돌보러 가기' '돌아오기' '13:00' '17:00'; do grep -q "$label" /tmp/result.xml; done
  adb shell settings put global animator_duration_scale 5
  sleep 1
  # Resolve the row first so UIAutomator waits do not affect the recording.
  read -r x y < <(python3 - <<'PYROW'
from xml.etree import ElementTree as ET
import re
node=ET.parse('/tmp/result.xml').find(".//node[@text='돌보러 가기']")
a,b,c,d=map(int,re.findall('[0-9]+',node.get('bounds')))
print((a+c)//2,(b+d)//2)
PYROW
)
  timeout 12 adb shell screenrecord --time-limit 8 --bit-rate 3500000 --size 540x1170 /sdcard/motion.mp4 >/tmp/video.log 2>&1 &
  movie=$!
  sleep 1
  adb shell input tap "$x" "$y"
  sleep 3.5
  adb exec-out screencap -p > edit.png
  adb shell input keyevent BACK
  wait "$movie" && adb pull /sdcard/motion.mp4 motion.mp4 || cat /tmp/video.log
  adb shell settings put global animator_duration_scale 1
  sleep 1
  click_label '돌보러 가기'
  dump_ui /tmp/open.xml
  grep -q '기록 편집' /tmp/open.xml
  # The selector must stay at the same height when the optional field changes.
  click_label '할 일'
  dump_ui /tmp/task.xml
  click_label '지출'
  dump_ui /tmp/cost.xml
  adb exec-out screencap -p > amount.png
  click_label '일정'
  dump_ui /tmp/event.xml
  python3 - <<'PYFIELDS'
from xml.etree import ElementTree as ET
positions=[]
for mode in ('open','task','cost','event'):
    ui=ET.parse('/tmp/'+mode+'.xml')
    positions.append(ui.find(".//node[@text='지출']").get('bounds'))
    alarm=ui.find(".//node[@text='알림']")
    edits=ui.findall(".//node[@class='android.widget.EditText']")
    assert (alarm is None)==(mode=='cost'), mode
    assert len(edits)==(2 if mode=='cost' else 1), mode
assert len(set(positions))==1, positions
print('Smoke: unchanged selector bounds through event, task, price and event',positions)
PYFIELDS
  read -r handle end < <(python3 - <<'PYROW'
from xml.etree import ElementTree as ET
import re
node=ET.parse('/tmp/open.xml').find(".//node[@text='기록 편집']")
a,b,c,d=map(int,re.findall('[0-9]+',node.get('bounds')))
# The handle is 26dp high, immediately above the 44dp title row.
y=(b+d)//2-91
print(y, min(y+431,2220))
PYROW
)
  echo "Testing editor handle at $handle, long pull to $end"
  adb shell input swipe 540 "$handle" 540 "$((handle+110))" 420
  sleep 1
  dump_ui /tmp/pull.xml
  grep -q '기록 편집' /tmp/pull.xml
  adb exec-out screencap -p > short-pull.png
  adb shell input swipe 540 "$handle" 540 "$end" 380
  sleep 2
  adb exec-out screencap -p > long-pull.png
  dump_ui /tmp/closed.xml
  grep -q '오늘' /tmp/closed.xml || { cat /tmp/closed.xml; exit 1; }
  click_label '돌보러 가기'
  click_label '삭제'
  dump_ui /tmp/delete.xml
  grep -q '기록을 삭제할까요' /tmp/delete.xml
  adb exec-out screencap -p > delete.png
  click_label '취소'
  click_label '알림'
  adb exec-out screencap -p > reminders.png
  dump_ui /tmp/reminders.xml
  for label in '조용히' '일반' '팝업' '전체 화면' '시간과 반복' '소리와 진동' '잠금 화면' '적용'; do
    grep -Fq "text=\"$label\"" /tmp/reminders.xml
  done
  click_label '알림 사용'
  dump_ui /tmp/alerts-off.xml
  adb exec-out screencap -p > alerts-off.png
  click_label '알림 사용'
  dump_ui /tmp/alerts-on.xml
  python3 - <<'PYTOGGLE'
from xml.etree import ElementTree as ET
def labels(path):
    return {(n.get('text') or n.get('content-desc')):n for n in ET.parse('/tmp/'+path+'.xml').iter('node')}
before,off,on=map(labels,['reminders','alerts-off','alerts-on'])
for key in ['알림 사용','조용히','일반','팝업','전체 화면','시간과 반복','알림 시점','다시 알림','소리와 진동','잠금 화면','테스트 알림 보내기','적용']:
    assert before[key].get('bounds')==off[key].get('bounds')==on[key].get('bounds'),key
    assert off[key].get('enabled')==('true' if key in ('알림 사용','적용') else 'false'),key
    assert on[key].get('enabled')=='true',key
assert off['알림 사용'].get('checked')=='false' and on['알림 사용'].get('checked')=='true'
print('Smoke: reminder switch kept the open section, mode row, footer and button bounds in place')
PYTOGGLE
  click_label '알림 시점'
  dump_ui /tmp/minutes.xml
  grep -q '미리 알림' /tmp/minutes.xml
  adb exec-out screencap -p > minutes.png
  enter_minutes 15
  dump_ui /tmp/lead.xml
  grep -q '15분 전' /tmp/lead.xml
  click_label '다시 알림'
  enter_minutes 25
  dump_ui /tmp/later.xml
  grep -q '25분 후' /tmp/later.xml
  grep -q '정시에도 알림' /tmp/later.xml
  click_label '반복'
  click_label '매주'
  adb exec-out screencap -p > scheduled-options.png
  adb shell settings put global animator_duration_scale 1
  click_label '소리와 진동'
  click_label '길게'
  click_label '잠금 화면'
  click_label '내용 표시'
  click_label '시간과 반복'
  dump_ui /tmp/reopened.xml
  for label in '소리 켬 · 길게' '내용 표시' '25분 후' '15분 전' '매주'; do
    grep -Fq "text=\"$label\"" /tmp/reopened.xml
  done
  adb exec-out screencap -p > alerts-reopened.png
  adb shell settings put global animator_duration_scale 0
  echo 'Smoke: reminder tiles, master switch, repeat, animated cards and summaries passed'
  adb shell input keyevent BACK
  sleep 1
  click_label '13:00'
  adb exec-out screencap -p > clock.png
  click_label '취소'
  click_label '보관함으로'
  # UIAutomator waits for an idle window and can miss the six-second undo.
  adb exec-out screencap -p > undo.png
  adb shell input tap 874 1804
  sleep 1
  dump_ui /tmp/restored.xml
  grep -q '돌보러 가기' /tmp/restored.xml
  click_label '돌보러 가기'
  click_label '삭제'
  click_label '삭제'
  sleep 1
  adb exec-out screencap -p > deleted.png
  adb shell input tap 874 1804
  sleep 1
  dump_ui /tmp/undeleted.xml
  grep -q '돌보러 가기' /tmp/undeleted.xml
  grep -q '13:00' /tmp/undeleted.xml
  echo 'Smoke: delete and restore retained the record and time'
  # The title and source must survive an actual restart and a round trip through the inbox.
  adb shell am force-stop app.isol.dump
  adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '메모: 내일 아침에 일어나면 책상 조립하고 현재 책상에서 짐 옮겨야해'"
  sleep 3
  if adb shell dumpsys input_method | grep -q 'mInputShown=true'; then adb shell input keyevent BACK; sleep 1; fi
  click_label '자동 정리'
  dump_ui /tmp/organized-note.xml
  grep -Fq '아침에 일어나서 책상 조립 후 책상 짐 옮기기' /tmp/organized-note.xml
  adb exec-out screencap -p > organized-note.png
  click_label '저장'
  sleep 1
  adb shell am force-stop app.isol.dump
  adb shell am start -W -n app.isol.dump/.MainActivity
  sleep 2
  click_label '인박스'
  dump_ui /tmp/organized-inbox.xml
  python3 - <<'PYNOTE'
import re,subprocess
from xml.etree import ElementTree as ET
nodes=[n for n in ET.parse('/tmp/organized-inbox.xml').iter() if '책상 조립 후 책상 짐 옮기기' in n.get('text','')]
assert len(nodes)==1
a,b,c,d=map(int,re.findall('[0-9]+',nodes[0].get('bounds')))
subprocess.check_call(['adb','shell','input','tap',str((a+c)//2),str((b+d)//2)])
PYNOTE
  sleep 1
  click_label '자동 정리'
  dump_ui /tmp/original-note.xml
  grep -Fq '내일 아침에 일어나면 책상 조립하고 현재 책상에서 짐 옮겨야해' /tmp/original-note.xml
  adb exec-out screencap -p > original-note.png
  click_label '저장'
  echo 'Smoke: note summary, persistence, restart and original restoration passed'
  adb shell am force-stop app.isol.dump
  adb shell "am start -W -n app.isol.dump/.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT '오늘 오후 3시까지 과제 제출해야 해'"
  sleep 3
  dump_ui /tmp/keyword-editor.xml
  grep -Fq '저장 제목  ·  과제 제출하기' /tmp/keyword-editor.xml
  grep -q '15:00' /tmp/keyword-editor.xml
  click_label '저장 제목 수정'
  dump_ui /tmp/keyword-editable.xml
  grep -q 'text="과제 제출하기"' /tmp/keyword-editable.xml
  grep -q '15:00' /tmp/keyword-editable.xml
  adb shell input text _final
  sleep 1
  dump_ui /tmp/keyword-custom.xml
  grep -q 'text="과제 제출하기_final"' /tmp/keyword-custom.xml
  grep -q '15:00' /tmp/keyword-custom.xml
  adb exec-out screencap -p > keyword-title-editable.png
  click_label '저장'
  sleep 2
  click_label '인박스'
  dump_ui /tmp/keyword-saved.xml
  grep -q 'text="과제 제출하기_final"' /tmp/keyword-saved.xml
  grep -q '15:00' /tmp/keyword-saved.xml
  echo 'Smoke: action title editable, time preserved and custom title saved'
  click_label '캘린더'
  click_label '14'
  click_label '15'
  adb exec-out screencap -p > calendar.png
  dump_ui /tmp/calendar.xml
  grep -q '월 15일' /tmp/calendar.xml
  click_label '빠른 기록'
  click_label 'android.widget.EditText'
  adb shell input text 4256
  sleep 1
  if adb shell dumpsys input_method | grep -q 'mInputShown=true'; then adb shell input keyevent BACK; sleep 1; fi
  dump_ui /tmp/draft-entry.xml
  grep -q 'text="4256"' /tmp/draft-entry.xml
  adb shell input keyevent BACK
  sleep 2
  adb shell am force-stop app.isol.dump
  adb shell am start -W -n app.isol.dump/.MainActivity
  sleep 2
  dump_ui /tmp/draft.xml
  grep -q '이어서 쓰기  ·  4256' /tmp/draft.xml
  echo 'Smoke: edit, short pull, dismiss, archive undo and draft recovery passed'
fi
adb emu kill
