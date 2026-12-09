#!/bin/sh
ulimit -c 0   # NEVER write core files into /w (virtiofs): a crashing ART/dex2oat dumped 150-230 GB cores and filled the disk (2026-12-06)
# ART R2: compile the ART runtime (libart sources) for ARM with the 5.1 gcc 4.9 + libc++ against the 4.2.2 bionic headers (+ shims).
# run: docker run --rm -v $PWD:/w -w /w jbr-builder /w/scripts/art/run-target-build.sh
rm -rf /tmp/artsrc && mkdir -p /tmp/artsrc /tmp/artbuild/tobj /tmp/artbuild/tgen && cp -a /w/ref/android-5.1/art /tmp/artsrc/art && sh /w/scripts/art/patch-art.sh /tmp/artsrc/art
/w/scripts/art/fix-libcxx-headers.sh
make -k -j${JOBS:-9} -f /w/scripts/art/Makefile.target all > /w/artifacts/logs/art-target-build.log 2>&1
echo "exit $?"; ls /tmp/artbuild/tobj/rt/*.o 2>/dev/null | wc -l
mkdir -p /w/artifacts/art/arm && cp /tmp/artbuild/libart.so /tmp/artbuild/libart-compiler.so /tmp/artbuild/dex2oat /w/artifacts/art/arm/ 2>/dev/null; ls -la /w/artifacts/art/arm/
