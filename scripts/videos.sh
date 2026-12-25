#!/usr/bin/env bash
# Turns a folder of real swing videos into body points for RealSwingsTest, on emulator-5580.
# Usage: scripts/videos.sh <folder> [bodyPoints|pictures|sound]
# Results go to private/swings, which Git ignores. Never commit them, the repo is public.
set -euo pipefail
FOLDER="$1"
WHAT="${2:-bodyPoints}"
cd "$(dirname "$0")/.."
export MSYS_NO_PATHCONV=1
APP=com.example.golfpose
ADB=("${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}/platform-tools/adb" -s emulator-5580)

./gradlew assembleDebug assembleDebugAndroidTest --console=plain -q
"${ADB[@]}" wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 1; done'
"${ADB[@]}" install -r -g app/build/outputs/apk/debug/app-debug.apk
"${ADB[@]}" install -r -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

"${ADB[@]}" shell run-as "$APP" sh -c "'rm -rf files/videos; mkdir -p files/videos'"
for video in "$FOLDER"/*.mp4; do
  # "WhatsApp Video 2026-12-22 at 22.35.34.mp4" becomes "22-35-34".
  name="$(basename "$video" .mp4)"; name="${name##* }"; name="${name//./-}"
  # Piping the video into "adb shell" damages it on Windows.
  source="$video"; if command -v cygpath >/dev/null; then source="$(cygpath -m "$video")"; fi
  "${ADB[@]}" push "$source" "/data/local/tmp/$name.mp4"
  "${ADB[@]}" shell "run-as $APP cp /data/local/tmp/$name.mp4 files/videos/; rm /data/local/tmp/$name.mp4"
done

# "am instrument" exits with 0 even when tests fail.
RESULT="$("${ADB[@]}" shell am instrument -w -e class "$APP.video.VideoExport#$WHAT" \
  "$APP.test/androidx.test.runner.AndroidJUnitRunner")"
echo "$RESULT"
grep -q '^OK (' <<<"$RESULT"

mkdir -p private/swings
"${ADB[@]}" shell run-as "$APP" sh -c "'rm files/videos/*.mp4'"
"${ADB[@]}" exec-out run-as "$APP" tar cf - -C files/videos . | tar xf - -C private/swings
