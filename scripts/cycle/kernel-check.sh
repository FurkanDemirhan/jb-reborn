#!/bin/sh
# usage: kernel-check.sh OUTDIR LABEL   read-only health check after a kernel change: dmesg errors, modules, Wi-Fi, Bluetooth, modem, GPU, sound, camera nodes. No identifiers are printed.
O=$1; L=$2; . /Volumes/Android-Source/scripts/cycle/require-s3.sh || exit 3
adb shell dmesg > "$O/dmesg-$L.txt"; adb shell lsmod > "$O/lsmod-$L.txt"
adb shell cat /proc/version | sed -E 's/\([^)]*@[^)]*\)//'
echo "modules: $(awk '{print $1}' "$O/lsmod-$L.txt" | sort | tr '\n' ' ')"
echo "kernel errors:"; grep -aiE "oops|BUG:|unable to handle|WARNING: at|version magic|Unknown symbol|disagrees about|panic|soft lockup|scheduling while atomic|mmc.*error|I/O error|EXT4-fs error" "$O/dmesg-$L.txt" | cut -c1-130 | sort | uniq -c | sort -rn | head -15
adb shell 'echo "wifi: $(cat /sys/class/net/wlan0/operstate) $(getprop wlan.driver.status)"; ping -c 2 -W 3 1.1.1.1 | grep -c "bytes from"; echo "bt: $(service call bluetooth_manager 5)"; echo "baseband set: $(getprop gsm.version.baseband | busybox wc -c)"; echo "sim: $(getprop gsm.sim.state)"; dumpsys SurfaceFlinger | grep -m1 GLES; cat /proc/asound/cards | busybox head -n 2; ls -l /dev/mbtchar0 /dev/mfmchar0 /dev/galcore /dev/video* ; cat /proc/swaps | busybox tail -n 1; cat /sys/kernel/mm/ksm/run; cat /proc/meminfo | busybox head -n 2; uptime; ls /data/tombstones 2>/dev/null | busybox wc -l'
# photo and recording: the video engine (uio0) and the camera driver; a 3.4.113 mmap check broke every photo (2026-12-23)
# deletes only the one file that was not there before
adb shell 'D=/sdcard/DCIM/Camera; T=/data/local/tmp; input keyevent 82; ls $D 2>/dev/null > $T/kc1; logcat -c; am start -a android.media.action.STILL_IMAGE_CAMERA >/dev/null; sleep 7; input keyevent 27; sleep 6; input keyevent 3; ls $D > $T/kc2
f=$(busybox grep -vxFf $T/kc1 $T/kc2); [ -s $T/kc1 ] || f=$(cat $T/kc2); n=$(echo "$f" | busybox grep -c .); rm $T/kc1 $T/kc2; echo "photo: new files $n"; case "$n:$f" in 1:IMG_*.jpg) echo "size $(busybox wc -c < "$D/$f")"; rm "$D/$f";; esac
screenrecord --time-limit 4 $T/k.mp4; echo "recording: $(busybox wc -c < $T/k.mp4)"; rm $T/k.mp4; echo "mediaserver crashes: $(logcat -d | grep -c ">>> /system/bin/mediaserver")"; am force-stop com.android.gallery3d'
