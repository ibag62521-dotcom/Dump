#!/usr/bin/env bash
# Runs only on a disposable CI emulator, never on the release installation.
set -euo pipefail
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
api="$ANDROID_HOME/platforms/android-35/android.jar"
if [[ ! -f "$api" ]]; then sdkmanager 'platforms;android-35' >/dev/null; fi
mkdir -p "$work"/{gen,classes,dex}
cat > "$work/AndroidManifest.xml" <<'XML'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="app.isol.dump.probe">
  <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35"/>
  <application android:label="Dump CI probe"/>
  <instrumentation android:name="app.isol.dump.NotificationProbe" android:targetPackage="app.isol.dump"/>
</manifest>
XML
aapt2 compile --dir res -o "$work/res.zip"
aapt2 link -o "$work/resources.apk" -I "$api" --manifest AndroidManifest.xml --java "$work/gen" "$work/res.zip"
aapt2 link -o "$work/base.apk" -I "$api" --manifest "$work/AndroidManifest.xml"
javac -encoding UTF-8 --release 8 -classpath "$api" -d "$work/classes" src/*.java "$work/gen/app/isol/dump/R.java" tests/NotificationProbe.java
d8 --min-api 26 --lib "$api" --classpath "$work/classes" --output "$work/dex" "$work/classes/app/isol/dump/NotificationProbe.class"
(cd "$work/dex" && zip -q "$work/base.apk" classes.dex)
zipalign -f 4 "$work/base.apk" "$work/aligned.apk"
apksigner sign --ks /tmp/check.p12 --ks-pass pass:ephemeral --out "$work/test.apk" "$work/aligned.apk"
adb install "$work/test.apk"
probe(){
  adb shell am instrument -w -e scenario "$1" app.isol.dump.probe/app.isol.dump.NotificationProbe | tee "$work/result"
  grep -F "DUMP_PROBE_OK $1" "$work/result"
}
adb shell appops set app.isol.dump SCHEDULE_EXACT_ALARM allow
adb shell appops set app.isol.dump USE_FULL_SCREEN_INTENT allow
probe widgets
probe blocked
adb shell pm grant app.isol.dump android.permission.POST_NOTIFICATIONS
probe restore
probe modes
probe glass
adb shell input keyevent HOME
probe locked
adb shell input keyevent KEYCODE_SLEEP
for n in {1..35}; do
  adb shell dumpsys activity activities > "$work/top"
  if grep -E '(topResumedActivity|mResumedActivity).*FullScreenAlert' "$work/top"; then break; fi
  sleep 1
done
adb exec-out screencap -p > locked-early.png
adb shell dumpsys notification --noredact | grep -E 'NotificationRecord.*pkg=app.isol.dump.*tag=dump\.' | head -5 || true
grep -E '(topResumedActivity|mResumedActivity).*FullScreenAlert' "$work/top"
adb shell uiautomator dump /sdcard/early.xml
adb exec-out cat /sdcard/early.xml > "$work/early.xml"
grep -Fq '10분 전 미리 알림' "$work/early.xml"
echo 'DUMP_PROBE_OK locked early reminder displayed'
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb uninstall app.isol.dump.probe
adb uninstall app.isol.dump
adb install /tmp/test.apk
