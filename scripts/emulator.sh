#!/usr/bin/env bash
# Starts a throwaway phone emulator without a window, as emulator-5580. Stop it with: scripts/emulator.sh stop
set -euo pipefail
cd "$(dirname "$0")/.."
SDK="${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}"
ADB="$SDK/platform-tools/adb"
if [ "${1:-}" = stop ]; then exec "$ADB" -s emulator-5580 emu kill; fi

export ANDROID_AVD_HOME="$PWD/build/avd"
if command -v cygpath >/dev/null; then ANDROID_AVD_HOME="$(cygpath -m "$ANDROID_AVD_HOME")"; fi
mkdir -p "$ANDROID_AVD_HOME/golf.avd"
printf 'path=%s/golf.avd\ntarget=android-33\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/golf.ini"
cat > "$ANDROID_AVD_HOME/golf.avd/config.ini" <<'CONFIG'
AvdId=golf
abi.type=x86_64
hw.cpu.arch=x86_64
hw.cpu.ncore=4
hw.ramSize=3072
hw.lcd.width=1080
hw.lcd.height=2400
hw.lcd.density=420
hw.camera.front=emulated
hw.camera.back=virtualscene
hw.gpu.enabled=yes
hw.gpu.mode=auto
disk.dataPartition.size=3G
image.sysdir.1=system-images/android-33/google_apis/x86_64/
tag.id=google_apis
CONFIG
exec "$SDK/emulator/emulator" -avd golf -port 5580 -no-window -no-audio -no-boot-anim -no-snapshot
