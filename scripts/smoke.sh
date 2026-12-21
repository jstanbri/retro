#!/usr/bin/env bash
# Install retro.apk on a running emulator, press some keys and check it survives.
set -euo pipefail

# A small screen, as a stand-in: the real Callback 8020 resolution is unconfirmed.
adb shell wm size 480x640
adb shell wm density 240
adb logcat -c
adb install retro.apk
adb shell am start -W -n uk.purposebridge.retro/.MainActivity
sleep 5
for key in KEYCODE_DPAD_DOWN KEYCODE_DPAD_DOWN KEYCODE_DPAD_UP KEYCODE_5; do
  adb shell input keyevent "$key"
done
sleep 2
adb exec-out screencap -p > screen.png
adb shell pidof uk.purposebridge.retro
if adb logcat -d | grep -A20 'FATAL EXCEPTION'; then
  echo "The app crashed" >&2
  exit 1
fi
