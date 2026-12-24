#!/bin/sh
# usage: video-check.sh [RUNS]   Records and plays RUNS (default 3) camera videos on the phone and deletes only those.
# Run it after every change of kernel, camera, codec or ion code: photos and screen recording can work while video hangs.
# Nobody else may use the phone meanwhile; another app coming to the front stops the recording.
. /Volumes/Android-Source/scripts/cycle/require-s3.sh || exit 3
f=$(mktemp); cat > "$f" <<'E'
mem() { p=$(busybox pidof mediaserver); echo "$1: pid $p fds $(ls /proc/$p/fd | busybox wc -l) $(grep VmRSS /proc/$p/status)"; }
D=/sdcard/DCIM/Camera; input keyevent 82; mem start
for k in ${RUNS:-1 2 3 4 5 6}; do ls $D > /data/local/tmp/b.txt 2>/dev/null; am start -a android.media.action.VIDEO_CAMERA >/dev/null 2>&1; sleep 6; input keyevent 27; sleep 7; input keyevent 27; sleep 4
 f=$(ls $D | busybox grep -vxFf /data/local/tmp/b.txt | grep '^VID_' | busybox head -n 1); input keyevent 3; sleep 1
 [ -n "$f" ] || { echo "run $k: no video"; continue; }; echo "run $k: video $(busybox du -k $D/$f | busybox cut -f1) KB"
 logcat -c; am start -a android.intent.action.VIEW -d file://$D/$f -t video/mp4 >/dev/null 2>&1; sleep 7; dumpsys activity activities | grep mFocusedActivity | busybox cut -c1-100; logcat -d | grep -iE "OMX.*(create|alloc).*comp|OMX\.[A-Za-z]*\.[a-z.]*dec|MediaPlayer.*error" | busybox head -n 2 | busybox cut -c1-130; input keyevent 3; sleep 2; am force-stop com.android.gallery3d; sleep 1; rm $D/$f; mem "after $k"; done
rm /data/local/tmp/b.txt; dmesg | grep -iE "oops|BUG:|ion.*fail" | busybox head -n 3
E
adb push "$f" /data/local/tmp/vid.sh >/dev/null 2>&1; rm "$f"
adb shell "logcat -c; RUNS='$(seq -s ' ' 1 ${1:-3})' sh /data/local/tmp/vid.sh; rm /data/local/tmp/vid.sh; echo frames missing: \$(logcat -d | grep -c 'Timed out waiting for incoming camera')"
