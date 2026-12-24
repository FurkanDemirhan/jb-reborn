#!/bin/sh
# Drives JB-Reborn recovery v3 over adb.
# usage: recovery.sh flash IMG        write IMG to the RECOVERY partition from running Android (keeps a copy of the old one), verify
#        recovery.sh boot | leave     restart into recovery / back to Android, and wait
#        recovery.sh key down select  press menu keys (jbr-key in the recovery)
#        recovery.sh shot OUT.png     picture of the recovery screen; look at it before every "select"
S3_RECOVERY=1; . /Volumes/Android-Source/scripts/cycle/require-s3.sh || exit 3
c=$1; shift; P=/dev/block/mmcblk0p9
sum() { adb shell "$1" | tr -d '\r' | cut -c1-32; }
case $c in
flash)
    n=$(wc -c < "$1" | tr -d ' '); s=$(md5 -q "$1"); T=/data/local/tmp/rec.img
    [ "$(dd if="$1" bs=8 count=1 2>/dev/null)" = "ANDROID!" ] && [ $((n % 2048)) = 0 ] && [ "$n" -le 16777216 ] || { echo "not a recovery image"; exit 2; }
    [ "$(adb shell 'grep PARTNAME /sys/class/block/mmcblk0p9/uevent' | tr -d '\r')" = PARTNAME=RECOVERY ] || { echo "p9 is not RECOVERY, nothing written"; exit 1; }
    old=/Volumes/Android-Source/artifacts/device/backup/recovery-$(date +%Y%m%d-%H%M%S).img
    adb pull $P "$old" >/dev/null 2>&1; [ "$(md5 -q "$old")" = "$(sum "busybox md5sum $P")" ] || { echo "backup failed, nothing written"; exit 1; }
    adb push "$1" $T >/dev/null 2>&1; [ "$(sum "busybox md5sum $T")" = "$s" ] || { echo "push damaged the image, nothing written"; exit 1; }
    adb shell "dd if=$T of=$P bs=2048 2>/dev/null; sync; echo 3 > /proc/sys/vm/drop_caches; rm $T"
    [ "$(sum "dd if=$P bs=2048 count=$((n / 2048)) 2>/dev/null | busybox md5sum")" = "$s" ] || { echo "READ-BACK DIFFERS: write $old back"; exit 1; }
    echo "recovery written and verified; old one: $old";;
boot)
    adb reboot recovery; sleep 12
    for i in $(seq 1 30); do adb shell 'ls /sbin/jbr-info' 2>/dev/null | grep -q '^/sbin/jbr-info' && { sleep 4; echo "in recovery"; exit 0; }; sleep 2; done; echo "recovery did not answer"; exit 1;;
leave)
    adb reboot recovery_done; sleep 15
    for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && { echo "android is up"; exit 0; }; sleep 4; done; echo "android did not start"; exit 1;;
key) adb shell "/sbin/jbr-key $*";;
shot)
    t=$(mktemp); pan=$(adb shell cat /sys/class/graphics/fb0/pan | tr -d '\r' | cut -d, -f2); adb pull /dev/graphics/fb0 "$t" >/dev/null 2>&1
    python3 -I - "$t" "$1" "$pan" <<'PY'
import struct, sys, zlib
d = open(sys.argv[1], 'rb').read(); W, H = 480, 800; off = int(sys.argv[3]) * W * 2; raw = b''    # RGB565, two pages
for y in range(H):
    raw += b'\0' + bytes(v for p in struct.unpack_from('<%dH' % W, d, off + y * W * 2)
                         for v in ((p >> 11) * 255 // 31, (p >> 5 & 63) * 255 // 63, (p & 31) * 255 // 31))
def chunk(t, b): return struct.pack('>I', len(b)) + t + b + struct.pack('>I', zlib.crc32(t + b))
open(sys.argv[2], 'wb').write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>2I5B', W, H, 8, 2, 0, 0, 0))
                              + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b''))
PY
    rm "$t";;
*) sed -n 2,7p "$0"; exit 2;;
esac
