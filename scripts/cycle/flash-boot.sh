#!/bin/sh
# usage: flash-boot.sh boot.img [modules-dir]   writes the KERNEL partition (mmcblk0p10) from the running ROM, reads it back, reboots, waits for boot.
# modules-dir: replaces /system/lib/modules in the same step (a kernel with another vermagic needs its own modules).
# Way back: flash the saved image again; if the phone does not start: recovery (own kernel) or `heimdall flash --KERNEL boot.img`.
IMG=$1; MOD=$2; P=/dev/block/mmcblk0p10; T=/data/local/tmp
. /Volumes/Android-Source/scripts/cycle/require-s3.sh || exit 3
[ "$(dd if="$IMG" bs=8 count=1 2>/dev/null)" = "ANDROID!" ] || { echo "BOOT FAILED: $IMG is not a boot image"; exit 2; }
n=$(wc -c < "$IMG" | tr -d ' '); [ "$n" -le 16777216 ] && [ $((n % 2048)) = 0 ] || { echo "BOOT FAILED: bad size $n"; exit 2; }
sum=$(md5 -q "$IMG")
same() { [ "$(adb shell "$1" | tr -d '\r' | cut -c1-32)" = "$sum" ]; }
adb push "$IMG" $T/boot.img >/dev/null 2>&1; same "busybox md5sum $T/boot.img" || { echo "BOOT FAILED: push damaged the image, nothing written"; exit 1; }
if [ -n "$MOD" ]; then
    adb shell "mount -o remount,rw /system; rm -r $T/mod 2>/dev/null; mkdir $T/mod" >/dev/null
    adb push "$MOD/." $T/mod >/dev/null 2>&1
    [ "$(adb shell "ls $T/mod" | grep -c '\.ko')" = "$(ls "$MOD" | grep -c '\.ko')" ] || { echo "BOOT FAILED: modules not pushed, nothing written"; exit 1; }
    adb shell "rm /system/lib/modules/*.ko; busybox cp $T/mod/*.ko /system/lib/modules/; chown root.root /system/lib/modules/*.ko; chmod 644 /system/lib/modules/*.ko; rm -r $T/mod; sync"
    a=$(cd "$MOD" && md5 -q *.ko | sort); b=$(adb shell 'busybox md5sum /system/lib/modules/*.ko' | tr -d '\r' | cut -c1-32 | sort)
    [ "$a" = "$b" ] || { echo "BOOT FAILED: modules on the phone differ; do NOT reboot before they are repaired"; exit 1; }
fi
adb shell "dd if=$T/boot.img of=$P bs=2048 2>/dev/null; sync; echo 3 > /proc/sys/vm/drop_caches"
same "dd if=$P bs=2048 count=$((n / 2048)) 2>/dev/null | busybox md5sum" || { echo "BOOT FAILED: read-back differs; do NOT reboot before it is repaired"; exit 1; }
adb shell "rm $T/boot.img"; adb reboot; sleep 15
for i in $(seq 1 60); do sleep 5; [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && { echo "booted: $(adb shell cat /proc/version | cut -d' ' -f3)"; exit 0; }; done
echo "BOOT FAILED: written and verified, but the phone did not finish booting"; exit 1
