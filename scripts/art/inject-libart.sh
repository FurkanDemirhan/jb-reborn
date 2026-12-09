#!/bin/bash
# Swap /system/lib/libart.so (and libart-compiler.so) inside an already built device system.img without a full rebuild.
# usage: scripts/art/inject-libart.sh IN_DIR OUT_DIR   (IN_DIR has system.img + boot.img; libs come from artifacts/art/arm/)
R=$(cd "$(dirname "$0")/../.." && pwd); IN=$1; OUT=$2
mkdir -p $R/artifacts/$OUT; cp $R/artifacts/$IN/boot.img $R/artifacts/$OUT/boot.img
docker run --rm --platform linux/amd64 -v jbr-out-art:/o -v $R/artifacts:/a jbr-builder sh -c "B=/o/host/linux-x86/bin; cd /tmp; \$B/simg2img /a/$IN/system.img r.img && printf 'cd /lib\nrm libart.so\nwrite /a/art/arm/libart.so libart.so\nrm libart-compiler.so\nwrite /a/art/arm/libart-compiler.so libart-compiler.so\n' > c && debugfs -w -f c r.img >/dev/null && \$B/e2fsck -fn r.img | tail -1 && \$B/img2simg r.img /a/$OUT/system.img && md5sum /a/art/arm/libart.so && debugfs -R 'dump /lib/libart.so x' r.img >/dev/null 2>&1 && md5sum x && ls -la /a/$OUT"
