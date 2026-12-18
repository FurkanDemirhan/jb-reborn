#!/bin/sh
# usage: overnight.sh NN   hands-off, no phone: build image rNN, QEMU corpus, QEMU selftest, compare. Summary: artifacts/overnight/rNN-summary.txt
N=$1; cd /Volumes/Android-Source || exit 1
OUT=artifacts/overnight/r$N-summary.txt; mkdir -p artifacts/overnight; : > $OUT
echo "started $(date)" >> $OUT
sh scripts/cycle/chain.sh $N
if [ ! -e /tmp/r$N.done ] || grep -q 'error:' artifacts/logs/art-device-build.log; then echo "BUILD FAILED: $(cat /tmp/r$N.bad 2>/dev/null) $(grep -m3 'error:' artifacts/logs/art-device-build.log)" >> $OUT; exit 1; fi
echo "image built: artifacts/device-art-r${N}2/system.img ($(date))" >> $OUT
sh scripts/cycle/qemu-corpus.sh $N
python3 scripts/cycle/corpus-compare.py $N 93 >> $OUT 2>&1
sh scripts/cycle/qemu-checks.sh $N >> $OUT 2>&1
echo "finished $(date)" >> $OUT
