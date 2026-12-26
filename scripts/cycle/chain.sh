#!/bin/sh
# usage: chain.sh NN   (image rNN)
N=$1; [ -n "$N" ] || { echo "usage: chain.sh NN"; exit 2; }
cd /Volumes/Android-Source || exit 1
rm -f /tmp/r$N.done /tmp/r$N.bad
docker run --rm --platform linux/amd64 -v $PWD:/w -w /w jbr-builder /w/scripts/art/run-host-build.sh > /tmp/art-host-build.log 2>&1
grep -q "^exit 0" /tmp/art-host-build.log || { echo "host art build failed" > /tmp/r$N.bad; exit 1; }
docker run --rm --platform linux/amd64 -v jbr-out-art:/out -v $PWD:/w -w /w jbr-builder /w/scripts/art/run-target-build.sh > /tmp/art-target-build.log 2>&1
grep -q "^exit 0" /tmp/art-target-build.log || { echo "target art build failed" > /tmp/r$N.bad; exit 1; }
docker run --rm --platform linux/amd64 -v jbr-out-art:/out:ro -v $PWD:/w -w /w jbr-builder /w/scripts/art/run-libcore-build.sh > /tmp/art-libcore-build.log 2>&1
grep -q "^exit 0" /tmp/art-libcore-build.log || { echo "libcore native build failed" > /tmp/r$N.bad; exit 1; }
# all of them: until r155 the phone kept the dex2oat of 2026-12-07 next to new libraries
for f in libjavacore.so libart.so libart-compiler.so dex2oat; do
  cmp -s artifacts/art/arm/$f aosp-art/libcore/art-prebuilt/$f || cp artifacts/art/arm/$f aosp-art/libcore/art-prebuilt/
done
JBR_JOBS=4 JBR_RELEASE=r$N ART_OUT=device-art-r$N scripts/art/build-device-image.sh > /tmp/dev-r$N.log 2>&1
if [ ! -s artifacts/device-art-r$N/system.img ]; then echo "device build failed" > /tmp/r$N.bad; exit 1; fi
if grep -q "error:" /Volumes/Android-Source/artifacts/logs/art-device-build.log; then echo "java compile errors in art-device-build.log" > /tmp/r$N.bad; exit 1; fi
scripts/art/inject-libart.sh device-art-r$N device-art-r${N}1 > /tmp/dev-r${N}1-inject.log 2>&1
scripts/art/inject-busybox-links.sh device-art-r${N}1 device-art-r${N}2 > /tmp/dev-r${N}2.log 2>&1
docker run --rm --platform linux/amd64 -v jbr-out-art:/o -v $PWD/artifacts:/a jbr-builder sh -c 'B=/o/host/linux-x86/bin; cd /tmp; $B/simg2img /a/device-art-r'$N'2/system.img r.img && debugfs -R "stat /framework/arm/boot.oat" r.img 2>/dev/null | grep -E "Size:"' > /tmp/r$N.check 2>&1
echo done > /tmp/r$N.done
