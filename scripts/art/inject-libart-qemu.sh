#!/bin/bash
# Put the freshly built libart.so / libart-compiler.so / dex2oat (artifacts/art/arm, from scripts/art/run-target-build.sh) into the QEMU image artifacts/qemu_art/system.raw.img.
# WHY: the qemu_arm product packages PREBUILT libart (stale), qemu-art-cycle.sh does not refresh it: a corpus run on such an image measures an OLD runtime with a NEW boot image (art58: 105 fake fatals, native crashes).
# usage: scripts/art/inject-libart-qemu.sh   (run after qemu-art-cycle.sh, before corpus-parallel.sh)
R=$(cd "$(dirname "$0")/../.." && pwd)
docker run --rm --platform linux/amd64 -v jbr-out-art:/o -v $R/artifacts:/a jbr-builder sh -c "B=/o/host/linux-x86/bin; cd /tmp; cp /a/qemu_art/system.raw.img r.img && printf 'cd /lib\nrm libart.so\nwrite /a/art/arm/libart.so libart.so\nrm libart-compiler.so\nwrite /a/art/arm/libart-compiler.so libart-compiler.so\ncd /bin\nrm dex2oat\nwrite /a/art/arm/dex2oat dex2oat\nsif dex2oat mode 0100755\n' > c && debugfs -w -f c r.img >/dev/null && \$B/e2fsck -fn r.img | tail -1 && cp r.img /a/qemu_art/system.raw.img && md5sum /a/art/arm/libart.so && debugfs -R 'dump /lib/libart.so x' r.img >/dev/null 2>&1 && md5sum x"
