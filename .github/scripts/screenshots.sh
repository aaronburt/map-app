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

(
  set +e
  tap() {
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null
    adb exec-out cat /sdcard/ui.xml | python3 -c 'import re,sys
found = re.search(r"text=.June.[^>]*?bounds=.\[(\d+),(\d+)\]\[(\d+),(\d+)\]", sys.stdin.read())
if found:
    a, b, c, d = map(int, found.groups())
    print((a + c) // 2, (b + d) // 2)'
  }
  adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton
  sleep 5
  map daylight check-tray
  adb shell input swipe $((width / 2)) $((height - 180)) $((width / 2)) $((height / 3)) 300
  sleep 4
  capture check-list
  read -r x y < <(tap)
  adb shell input tap "$x" "$y"
  sleep 6
  capture check-card
  adb shell input swipe $((width * 3 / 4)) $((height - 330)) $((width / 4)) $((height - 330)) 250
  sleep 6
  capture check-swiped
)

adb logcat -d | grep -iE "mbgl|maplibre|glyph|symbol" | tail -80 || true
adb logcat -d | grep -E "FATAL EXCEPTION|Mbgl.*(Failed to load|error loading)" && exit 1
python3 - "$out" <<'PY'
import pathlib
import subprocess
import sys

for image in pathlib.Path(sys.argv[1]).glob("*.png"):
    subprocess.run(["convert", str(image), "-resize", "540x", "-strip", str(image)], check=True)
PY
