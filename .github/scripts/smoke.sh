#!/usr/bin/env bash
set -euo pipefail

package=uk.co.aaronburt.mapapp
mkdir -p screens
SECONDS=0
uptime=$(adb shell cat /proc/uptime | cut -d. -f1)

for _ in $(seq 150); do
  gh run download "$GITHUB_RUN_ID" --repo "$GITHUB_REPOSITORY" --name debug-apk --dir apk 2>/dev/null && break
  sleep 2
done
waited=$SECONDS

adb install -r apk/app-debug.apk
adb logcat -c
drawn=true

show() {
  adb shell am start -W -n "$package/.$1"
  exec 3< <(exec adb logcat -s ActivityTaskManager:I 2>/dev/null)
  local reader=$! from=$SECONDS
  timeout 90 grep -m1 "Fully drawn $package/.$1" <&3 || drawn=false
  kill "$reader" 2>/dev/null || true
  echo "::notice::$1 drawn: $drawn after $((SECONDS - from))s"
  sleep 1
  adb exec-out screencap -p > "screens/$2.png"
}

show MainActivity sign-in
show MapPreviewActivity map
show SettingsPreviewActivity settings
show MapServerPreviewActivity map-server
show UpdatesPreviewActivity updates
show AppearancePreviewActivity appearance
echo "::notice::Emulator up for ${uptime}s, waited ${waited}s for the APK, finished after ${SECONDS}s"
adb logcat -d > screens/logcat.txt

if grep -E "FATAL EXCEPTION|Fatal signal|ANR in $package|Mbgl.*(Failed to load|error loading)" screens/logcat.txt; then
  exit 1
fi
adb shell pidof "$package"
if [ "$drawn" != true ]; then
  echo "::error::A screen did not finish drawing"
  exit 1
fi
