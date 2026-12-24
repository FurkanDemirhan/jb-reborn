#!/bin/sh
# usage: media-check.sh   Plays tests/media/* on the phone; every file must start, and mediaserver must stay alive.
. /Volumes/Android-Source/scripts/cycle/require-s3.sh || exit 3
D=/data/local/tmp/media; adb shell "mkdir $D 2>/dev/null; chmod 755 $D"; adb push /Volumes/Android-Source/tests/media/. $D >/dev/null 2>&1; adb shell "chmod 644 $D/*"
adb shell 'input keyevent 82; for p in /data/local/tmp/media/*; do f=${p##*/}
 case $f in *.mp4) t=video/mp4;; *.webm) t=audio/webm;; *) t=audio/ogg;; esac
 a=$(busybox pidof mediaserver); logcat -c; am start -a android.intent.action.VIEW -d file://$p -t $t >/dev/null 2>&1; sleep 4; input keyevent 4; sleep 1; input keyevent 3; sleep 1
 e=$(logcat -d | grep -ciE "MediaPlayer.*error|Failed to open file"); [ "$e" = 0 ] && [ "$a" = "$(busybox pidof mediaserver)" ] && echo "ok $f" || echo "BAD $f errors=$e mediaserver $a -> $(busybox pidof mediaserver)"; done'
