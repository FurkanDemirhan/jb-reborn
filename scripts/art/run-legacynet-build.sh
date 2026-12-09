#!/bin/sh
ulimit -c 0
# docker run --rm -v $PWD:/w -w /w jbr-builder /w/scripts/art/run-legacynet-build.sh
mkdir -p /tmp/artbuild/lobj
make -k -j${JOBS:-9} -f /w/scripts/art/Makefile.legacynet all > /w/artifacts/logs/art-legacynet-build.log 2>&1
echo "exit $?"; ls /tmp/artbuild/lobj/*.o 2>/dev/null | wc -l
cp /tmp/artbuild/libjbrnet.so /w/artifacts/art/arm/ 2>/dev/null; ls -la /w/artifacts/art/arm/libjbrnet.so
