#!/usr/bin/env bash
set -euo pipefail

package=uk.co.aaronburt.mapapp
mkdir -p screens

adb install -r "$1"
adb logcat -c
adb shell am start -W -n "$package/.MainActivity"
sleep 45
adb exec-out screencap -p > screens/map.png
adb logcat -d > screens/logcat.txt

adb shell pidof "$package"
! grep -E "FATAL EXCEPTION|Fatal signal|ANR in $package" screens/logcat.txt
! grep -E "Mbgl.*(Failed to load|error loading)" screens/logcat.txt
