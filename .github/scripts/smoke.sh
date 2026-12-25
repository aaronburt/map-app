#!/usr/bin/env bash
set -euo pipefail

package=uk.co.aaronburt.mapapp
mkdir -p screens

for _ in $(seq 100); do
  gh run download "$GITHUB_RUN_ID" --repo "$GITHUB_REPOSITORY" --name debug-apk --dir apk 2>/dev/null && break
  sleep 3
done

adb install -r apk/app-debug.apk
adb logcat -c
adb shell am start -W -n "$package/.MainActivity"

drawn=false
for _ in $(seq 90); do
  if grep -q "Fully drawn $package" <<< "$(adb logcat -d)"; then
    drawn=true
    break
  fi
  sleep 1
done

sleep 1
adb exec-out screencap -p > screens/map.png
adb logcat -d > screens/logcat.txt

if grep -E "FATAL EXCEPTION|Fatal signal|ANR in $package|Mbgl.*(Failed to load|error loading)" screens/logcat.txt; then
  exit 1
fi
adb shell pidof "$package"
if [ "$drawn" != true ]; then
  echo "The map did not finish drawing"
  exit 1
fi
