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
adb shell am start -W -n "$package/.MainActivity"
started=$SECONDS

drawn=true
exec 3< <(exec adb logcat -s ActivityTaskManager:I 2>/dev/null)
reader=$!
timeout 90 grep -m1 "Fully drawn $package" <&3 || drawn=false
kill "$reader" 2>/dev/null || true
echo "::notice::Emulator up for ${uptime}s, waited ${waited}s for the APK, started in $((started - waited))s, map drawn: $drawn after $((SECONDS - started))s"

sleep 1
adb exec-out screencap -p > screens/map.png
adb logcat -d > screens/logcat.txt

if grep -E "FATAL EXCEPTION|Fatal signal|ANR in $package|Mbgl.*(Failed to load|error loading)" screens/logcat.txt; then
  exit 1
fi
adb shell pidof "$package"
if [ "$drawn" != true ]; then
  echo "::error::The map did not finish drawing"
  exit 1
fi
