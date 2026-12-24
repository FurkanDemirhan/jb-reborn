#!/bin/sh
# usage: shot.sh OUT.png   (screenshot of the phone)
adb shell screencap -p /sdcard/jbr-shot.png && adb pull /sdcard/jbr-shot.png "$1" >/dev/null 2>&1; adb shell rm /sdcard/jbr-shot.png
