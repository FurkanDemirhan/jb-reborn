#!/bin/bash
# jbr [AC183] rebuilds libjbr_pdf.so next to this file. Run from anywhere on the host: build.sh [WORK_DIR]
# Needs docker, the jbr-spdf-ndk image (jbr-web/docker image "jbrweb-builder" = NDK r30, plus ninja-build) and the
# built ROM in volume jbr-out-art (read only, for libicuuc.so and libz.so).
set -e
H=$(cd "$(dirname "$0")" && pwd)
W=$(mkdir -p "${1:-/tmp/jbr_pdf}" && cd "${1:-/tmp/jbr_pdf}" && pwd)
ICU=${ICU_SRC:?set ICU_SRC to aosp-art/external/icu4c}
[ -d "$W/src/pdfium" ] || "$H/fetch.sh" "$W/dl" "$W/src"
docker run --rm --platform linux/amd64 -v "$H":/pdf -v "$W":/w -v "$ICU":/icu:ro -v jbr-out-art:/o:ro jbr-spdf-ndk bash -ec '
  mkdir -p /romlib && cp /o/target/product/goldenve3g/system/lib/{libicuuc.so,libz.so} /romlib/
  mkdir -p /w/arm && python3 /pdf/gen.py /w/src /w/arm arm && ninja -C /w/arm -j${JOBS:-3} || ninja -C /w/arm -j${JOBS:-3}   # emulated clang segfaults now and then
  /opt/ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip --strip-all -o /pdf/libjbr_pdf.so /w/arm/libjbr_pdf.so
  ls -l /pdf/libjbr_pdf.so'
