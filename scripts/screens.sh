#!/usr/bin/env bash
# Runs the screen tests on emulator-5580 and saves the README screenshots in docs/screenshots.
set -euo pipefail
cd "$(dirname "$0")/.."
export MSYS_NO_PATHCONV=1
APP=com.example.golfpose
ADB=("${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}/platform-tools/adb" -s emulator-5580)

./gradlew assembleDebug assembleDebugAndroidTest --console=plain -q
"${ADB[@]}" wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 1; done'
"${ADB[@]}" install -r -g app/build/outputs/apk/debug/app-debug.apk
"${ADB[@]}" install -r -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

# The README shows light mode.
"${ADB[@]}" shell cmd uimode night no

# "am instrument" exits with 0 even when tests fail.
RESULT="$("${ADB[@]}" shell am instrument -w "$APP.test/androidx.test.runner.AndroidJUnitRunner")"
echo "$RESULT"
grep -q '^OK (' <<<"$RESULT"

mkdir -p docs/screenshots
for name in start steady warning history details video; do
  "${ADB[@]}" exec-out run-as "$APP" cat "files/$name.png" > "docs/screenshots/$name.png"
done
