#!/bin/sh
# usage: qemu-corpus.sh NN   (QEMU ART build + 375-app corpus, ~70 min)
N=$1; cd /Volumes/Android-Source || exit 1
rm -f /tmp/c$N.done /tmp/q$N.bad
sh scripts/art/qemu-art-cycle.sh > /tmp/art-cycle-$N.log 2>&1
grep -q "^exit 0" /tmp/art-b16.log || { echo "qemu make failed" > /tmp/q$N.bad; exit 1; }
sh scripts/art/inject-libart-qemu.sh > /tmp/q$N-inject.log 2>&1
scripts/corpus-parallel.sh 4 art$N artifacts/qemu_art > /tmp/corpus-art$N.out 2>&1
echo ok > /tmp/c$N.done
