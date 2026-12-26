#!/bin/sh
# Renew publish/art/aosp-art.diff.xz (aosp-art against aosp-4.2.2): the only copy of the aosp-art-only sources outside the working tree.
# Run after every build that goes on the phone. usage: publish/art-diff.sh
cd "$(dirname "$0")/.." || exit 1
T=artifacts/scratch/aosp-art.diff; X=""
for x in .git out '*.so' '*.a' '*.o' '*.jar' '*.dat' system.raw.img '*.apk' '*.oat' '*.odex' '*.dex' '*.zip' '*.png' '*.class' .repo busybox \
  'hs_err*' logs '*.pyc' '*.orig' '*.rej' .DS_Store; do X="$X -x $x"; done
set -f; diff -urN $X aosp-4.2.2 aosp-art > $T; [ $? -le 1 ] || { echo "diff failed"; exit 1; }
grep -a -q 'jbr-memtune/jbr_memtune.c' $T || { echo "diff looks incomplete"; exit 1; }   # self-check: an aosp-art-only file
# the phone kernel has its own repository
LC_ALL=C awk '/^diff /{skip = $NF ~ /^aosp-art\/kernel\//} !skip' $T | xz -9 -T4 -c > publish/art/aosp-art.diff.xz && rm $T && ls -la publish/art/aosp-art.diff.xz
