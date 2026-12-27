#!/usr/bin/env bash
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/build-tools/35.0.0:$PATH"
system='system-images;android-35;google_apis;x86_64'
sudo chmod 666 /dev/kvm
sdkmanager "$system" emulator "build-tools;35.0.0" > /tmp/sdk.log
echo no | avdmanager create avd --name dump --package "$system" --device pixel_6
emulator -avd dump -no-window -no-boot-anim -no-snapshot -noaudio -gpu swiftshader_indirect >/tmp/emulator.log 2>&1 &
trap 'tail -20 /tmp/emulator.log; adb logcat -d -b crash | tail -50' ERR
timeout 120 adb wait-for-device
until [[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]; do sleep 2; done
adb shell input keyevent 82
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
keytool -genkeypair -keystore /tmp/check.p12 -alias check -storepass ephemeral -keyalg RSA -dname "CN=Ephemeral" -validity 2
apksigner sign --ks /tmp/check.p12 --ks-pass pass:ephemeral --out /tmp/test.apk out/Dump-unsigned.apk
adb install /tmp/test.apk
adb shell am start -W -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT 'DumpSmoke' -n app.isol.dump/.MainActivity
sleep 3
adb shell uiautomator dump /sdcard/ui.xml
adb exec-out cat /sdcard/ui.xml > /tmp/ui.xml
read -r x y < <(python3 - <<'PY'
from xml.etree import ElementTree as ET
import re
data=ET.parse('/tmp/ui.xml')
node=data.find(".//node[@text='저장']")
assert node is not None, [n.get('text') for n in data.iter()]
a,b,c,d=map(int,re.findall('[0-9]+',node.get('bounds')))
print((a+c)//2,(b+d)//2)
PY
)
adb shell input tap "$x" "$y"
sleep 2
adb install -r /tmp/test.apk
adb shell am start -W -n app.isol.dump/.MainActivity
sleep 2
adb shell uiautomator dump /sdcard/ui.xml
adb exec-out cat /sdcard/ui.xml > /tmp/after.xml
python3 - <<'PY'
from xml.etree import ElementTree as ET
texts=[n.get("text") for n in ET.parse('/tmp/after.xml').iter()]
print(texts)
assert 'DumpSmoke' in texts and '오늘' in texts
PY
adb emu kill
