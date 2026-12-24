#!/bin/sh
# usage: full.sh NN   (needs the Colima VM, the phone on adb, artifacts/apidiff/ref.tsv). Prints one result block.
N=$1; cd /Volumes/Android-Source || exit 1
[ -n "$SKIP_BUILD" ] || sh scripts/cycle/chain.sh $N
. scripts/cycle/require-s3.sh || exit 3
[ -e /tmp/r$N.done ] && ! grep -q 'error:' artifacts/logs/art-device-build.log || { echo "BUILD FAILED"; cat /tmp/r$N.bad 2>/dev/null; grep -m5 'error:' artifacts/logs/art-device-build.log; exit 1; }
rm -f /tmp/flash.out
sh scripts/cycle/flash.sh artifacts/device-art-r${N}2/system.img > /tmp/flash.out 2>&1; tail -1 /tmp/flash.out
grep -q flashed-and-booted /tmp/flash.out || { tail -3 /tmp/flash.out; exit 1; }
sh scripts/cycle/selftest.sh $N
S=$(adb devices | awk '$2=="device" && $1!~/^emulator/ {print $1; exit}')
python3 scripts/api-diff.py build | tail -1
python3 scripts/api-diff.py run ours --serial "$S" | tail -1; python3 scripts/api-diff.py report | tail -1
python3 scripts/api-diff.py sigs ours --serial "$S"; python3 scripts/api-sigcheck.py
adb -s "$S" shell rm -rf /data/local/tmp/apidiff
sh scripts/cycle/qemu-corpus.sh $N; ls /tmp/c$N.done /tmp/q$N.bad 2>/dev/null
python3 scripts/cycle/corpus-compare.py $N
