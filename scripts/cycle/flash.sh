#!/bin/sh
# usage: flash.sh path/to/system.img   (phone in normal mode, single adb device)
IMG=$1
. /Volumes/Android-Source/scripts/cycle/require-s3.sh || exit 3
adb reboot recovery
for i in $(seq 1 60); do sleep 3; adb shell 'ls /sbin/jbr-flash-system' 2>/dev/null | grep -q jbr-flash && break; done
adb push $IMG /tmp/system.img || exit 1
adb shell 'jbr-flash-system /tmp/system.img' 2>&1 | tail -n 3
adb shell 'rm -f /tmp/system.img'
adb reboot recovery_done
for i in $(seq 1 90); do sleep 5; adb shell 'getprop sys.boot_completed' 2>/dev/null | grep -q 1 && break; done
adb shell 'settings put secure lockscreen.disabled 1; input keyevent 82; svc power stayon true' >/dev/null 2>&1
echo flashed-and-booted
