#!/bin/sh
# usage: flash.sh path/to/system.img   (phone in normal mode, single adb device)
IMG=$1
# chain.sh writes rNN, rNN1, rNN2: only rNN2 carries the new libart. Flashing rNN breaks ART (r107, 2026-12-22)
d=$(dirname "$IMG"); [ ! -f "${d}2/system.img" ] || { echo "FLASH FAILED: $IMG is the image before libart injection; flash ${d}2/system.img"; exit 2; }
. /Volumes/Android-Source/scripts/cycle/require-s3.sh || exit 3
# kernel modules in the image must fit the running kernel, else no GPU, Wi-Fi or modem after the flash (r117+ need boot-jbr1.img: flash-boot.sh)
k=$(adb shell cat /proc/version | awk '{print $3}'); grep -a -q "vermagic=$k " "$IMG" || { echo "FLASH FAILED: $IMG has no modules for the running kernel $k; flash the matching boot image first"; exit 4; }
adb reboot recovery
for i in $(seq 1 60); do sleep 3; adb shell 'ls /sbin/jbr-flash-system' 2>/dev/null | grep -q jbr-flash && break; done
adb push $IMG /tmp/system.img || exit 1
out=$(adb shell 'jbr-flash-system /tmp/system.img' 2>&1 | tail -n 3); echo "$out"
case "$out" in *"flash OK"*) ;; *) echo "FLASH FAILED: the write did not report success; the phone is left in recovery"; exit 1;; esac
adb shell 'rm -f /tmp/system.img'
adb reboot recovery_done
for i in $(seq 1 90); do sleep 5; adb shell 'getprop sys.boot_completed' 2>/dev/null | grep -q 1 && break; done
adb shell 'settings put secure lockscreen.disabled 1; input keyevent 82; svc power stayon true' >/dev/null 2>&1
[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] || { echo "FLASH FAILED: written, but the phone did not finish booting"; exit 1; }
echo flashed-and-booted
