#!/bin/sh
ulimit -c 0   # never write core files into /w (virtiofs)
# needs the build volume for the bionic CRT objects: -v jbr-out-device:/out:ro
# ART R5a: compile libjavacore natives + dalvikvm for ARM. run: docker run --rm -v $PWD:/w -v jbr-out-device:/out:ro -w /w jbr-builder /w/scripts/art/run-libcore-build.sh
mkdir -p /tmp/artbuild/jobj
make -k -j${JOBS:-9} -f /w/scripts/art/Makefile.libcore all > /w/artifacts/logs/art-libcore-build.log 2>&1
echo "exit $?"; ls /tmp/artbuild/jobj/*.o 2>/dev/null | wc -l
mkdir -p /w/artifacts/art/arm && cp /tmp/artbuild/libjavacore.so /tmp/artbuild/dalvikvm /w/artifacts/art/arm/ 2>/dev/null; ls -la /w/artifacts/art/arm
