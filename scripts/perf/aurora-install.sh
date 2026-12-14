#!/bin/bash
# install an app through Aurora Store (anonymous session must exist) using the market:// deep link: aurora-install.sh PACKAGE   (waits for the package, up to 25 min)
P=$1
tapnode() { # tap the center of the first UI node whose text matches $1 ; prints "x y" or nothing
  adb shell "rm -f /sdcard/ui.xml; uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; cat /sdcard/ui.xml" 2>/dev/null | tr -d '\r' | python3 -c "
import sys,re
x=sys.stdin.read()
for m in re.finditer(r'text=\"([^\"]*)\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"', x):
    if re.fullmatch(r'$1', m.group(1)):
        print((int(m.group(2))+int(m.group(4)))//2, (int(m.group(3))+int(m.group(5)))//2); break
"
}
adb shell "input keyevent KEYCODE_WAKEUP; input keyevent 82; input keyevent KEYCODE_HOME; am force-stop com.aurora.store; am start -a android.intent.action.VIEW -d 'market://details?id=$P'" >/dev/null 2>&1; sleep 6
XY=$(tapnode "Aurora Store"); [ -n "$XY" ] && { adb shell "input tap $XY"; sleep 2; XY=$(tapnode "Just once"); [ -n "$XY" ] && adb shell "input tap $XY"; }
sleep 6
XY=$(tapnode "Open"); [ -n "$XY" ] && adb shell "input tap $XY"
sleep 12
XY=$(tapnode "Install"); [ -z "$XY" ] && { echo "no Install button for $P"; exit 1; }
adb shell "input tap $XY"
for i in $(seq 1 150); do sleep 10; adb shell "pm path $P" 2>/dev/null | tr -d '\r' | grep -q package && { echo "$P installed"; exit 0; }; done; echo "$P NOT installed"; exit 1
