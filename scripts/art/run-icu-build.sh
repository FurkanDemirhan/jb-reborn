#!/bin/sh
ulimit -c 0   # NEVER write core files into /w (virtiofs)
# ART WP-A: compile ICU 53 common + i18n (libicuuc-jbr.so, libicui18n-jbr.so) + smoke test for ARM.
# run: docker run --rm --ulimit core=0 --platform linux/amd64 -v $PWD:/w -v jbr-out-device:/out:ro -w /w jbr-builder /w/scripts/art/run-icu-build.sh
set -e
mkdir -p /tmp/artbuild/icuobj /w/artifacts/art/arm /w/artifacts/logs
make -k -j${JOBS:-9} -f /w/scripts/art/Makefile.icu all > /w/artifacts/logs/art-icu-build.log 2>&1 || {
    echo "make failed (tail of /w/artifacts/logs/art-icu-build.log):"
    tail -n 60 /w/artifacts/logs/art-icu-build.log
    exit 1
}
cp /tmp/artbuild/libicuuc-jbr.so /tmp/artbuild/libicui18n-jbr.so /tmp/artbuild/icu-smoke-test /w/artifacts/art/arm/
cp /w/ref/android-5.1/external/icu/icu4c/source/stubdata/icudt53l.dat /w/artifacts/art/arm/icudt53l.dat
READELF=/w/ref/android-5.1/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9/bin/arm-linux-androideabi-readelf
echo "=== DT_NEEDED libicuuc-jbr.so ==="
$READELF -d /w/artifacts/art/arm/libicuuc-jbr.so | grep -E "NEEDED|SONAME"
echo "=== DT_NEEDED libicui18n-jbr.so ==="
$READELF -d /w/artifacts/art/arm/libicui18n-jbr.so | grep -E "NEEDED|SONAME"
ls -lh /w/artifacts/art/arm/libicu*-jbr.so /w/artifacts/art/arm/icu-smoke-test /w/artifacts/art/arm/icudt53l.dat
