#!/usr/bin/env bash
set -euo pipefail
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?}}"
bt="$sdk/build-tools/35.0.0"
api="$sdk/platforms/android-35/android.jar"
if [[ ! -f "$api" || ! -x "$bt/d8" ]]; then
  "$sdk/cmdline-tools/latest/bin/sdkmanager" "build-tools;35.0.0" "platforms;android-35"
fi
rm -rf out
mkdir -p out/{classes,dex,gen,test,assets}
# Pretendard v1.3.9, unmodified. Embed the font and OFL so no network is needed at runtime.
fontrev=5c41199ea0024a9e0b2cb31735265056e5472d76
curl --fail --location --retry 3 --silent --show-error \
  "https://raw.githubusercontent.com/orioncactus/pretendard/$fontrev/packages/pretendard/dist/public/variable/PretendardVariable.ttf" \
  -o out/assets/PretendardVariable.ttf
test "$(head -c 4 out/assets/PretendardVariable.ttf | od -An -tx1 | tr -d ' ')" = 00010000
sha256sum out/assets/PretendardVariable.ttf
javac -encoding UTF-8 -d out/test src/ExpenseIcons.java tests/ExpenseIconsTest.java src/Parser.java src/NoteSummary.java tests/NoteSummaryTest.java src/Expense.java src/Batch.java tests/ParserTest.java tests/TitleRulesTest.java tests/BatchTest.java src/Impact.java tests/ImpactTest.java src/GlassOptics.java tests/GlassOpticsTest.java src/Reminder.java tests/ReminderTest.java src/SpendSummary.java tests/SpendSummaryTest.java src/MonthLayout.java tests/MonthLayoutTest.java src/FullSoundGate.java src/NotificationTestGate.java tests/NotificationTestGateTest.java src/WheelValues.java tests/WheelValuesTest.java src/SheetCover.java tests/SheetCoverTest.java src/UiStyle.java tests/UiStyleTest.java
java -ea -cp out/test app.isol.dump.ExpenseIconsTest
java -ea -cp out/test app.isol.dump.ParserTest
java -ea -cp out/test app.isol.dump.TitleRulesTest
java -ea -cp out/test app.isol.dump.NoteSummaryTest
java -ea -cp out/test app.isol.dump.BatchTest
java -ea -cp out/test app.isol.dump.ImpactTest
java -ea -cp out/test app.isol.dump.GlassOpticsTest
java -ea -cp out/test app.isol.dump.ReminderTest
java -ea -cp out/test app.isol.dump.SpendSummaryTest
java -ea -cp out/test app.isol.dump.MonthLayoutTest
java -ea -cp out/test app.isol.dump.NotificationTestGateTest
java -ea -cp out/test app.isol.dump.WheelValuesTest
java -ea -cp out/test app.isol.dump.SheetCoverTest
java -ea -cp out/test app.isol.dump.UiStyleTest
"$bt/aapt2" compile --dir res -o out/res.zip
"$bt/aapt2" link -A out/assets -o out/base.apk -I "$api" --manifest AndroidManifest.xml --java out/gen out/res.zip
javac -encoding UTF-8 --release 8 -classpath "$api" -d out/classes src/*.java out/gen/app/isol/dump/R.java
"$bt/d8" --min-api 26 --lib "$api" --output out/dex out/classes/app/isol/dump/*.class
(cd out/dex && zip -q ../base.apk classes.dex)
"$bt/zipalign" -p -f 4 out/base.apk out/Dump-unsigned.apk
"$bt/aapt2" dump badging out/Dump-unsigned.apk | grep -E '^(package:|launchable-activity:|sdkVersion:|targetSdkVersion:)'
sha256sum out/Dump-unsigned.apk
