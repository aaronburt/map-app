#!/usr/bin/env bash
set -euo pipefail

package=uk.co.aaronburt.mapapp
out=docs/screenshots
mkdir -p "$out"

python3 .github/scripts/fake_home_assistant.py &
server=$!
trap 'kill "$server"' EXIT

adb install -r app/build/outputs/apk/debug/app-debug.apk

adb shell settings put global sysui_demo_allowed 1
demo() {
  adb shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null
}
demo enter
demo clock -e hhmm 1000
demo battery -e level 100 -e plugged false
demo network -e wifi show -e level 4
demo network -e mobile hide
demo notifications -e visible false

capture() {
  adb exec-out screencap -p > "$out/$1.png"
}

map() {
  adb shell am force-stop "$package"
  adb shell am start -W -n "$package/.ScreenshotSetupActivity" --es theme "$1"
  sleep 25
  capture "$2"
}

map daylight map-daylight
map midnight map-midnight
map terrain map-terrain

map daylight map-daylight
read -r width height < <(adb shell wm size | awk '{print $NF}' | tr x ' ')
adb shell input swipe $((width / 2)) $((height - 180)) $((width / 2)) $((height / 3)) 300
sleep 4
capture people

adb shell am force-stop "$package"
adb shell am start -W -n "$package/.AppearancePreviewActivity"
sleep 6
capture appearance

adb logcat -d | grep -E "FATAL EXCEPTION|Mbgl.*(Failed to load|error loading)" && exit 1
python3 - "$out" <<'PY'
import pathlib
import subprocess
import sys

for image in pathlib.Path(sys.argv[1]).glob("*.png"):
    subprocess.run(["convert", str(image), "-resize", "540x", "-strip", str(image)], check=True)
PY
