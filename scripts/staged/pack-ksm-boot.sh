#!/bin/sh
# Pack a boot.img with the KSM kernel (artifacts/ksm/zImage-ksm) and the ramdisk of
# the last built device image, using the stock GT-I8200Q boot header.
#   sh scripts/staged/pack-ksm-boot.sh [OUT]   (default OUT=artifacts/ksm/boot-ksm.img)
# Needs: docker (jbr-builder), jbr-out-art volume with a built goldenve3g product.
set -e
R=$(cd "$(dirname "$0")/../.." && pwd)
OUT=${1:-$R/artifacts/ksm/boot-ksm.img}
Z=$R/artifacts/ksm/zImage-ksm
[ -f "$Z" ] || { echo "missing $Z (build it first)"; exit 1; }
mkdir -p "$(dirname "$OUT")"
docker run --rm --platform linux/amd64 \
  -v "$R/artifacts:/a" -v jbr-out-art:/o \
  jbr-builder sh -c "
    set -e
    K=/a/ksm/zImage-ksm
    RD=/o/target/product/goldenve3g/ramdisk.img
    MK=/o/host/linux-x86/bin/mkbootimg
    ls -la \$K \$RD \$MK
    \$MK --kernel \$K --ramdisk \$RD --base 0x10000000 --pagesize 2048 \
         --ramdisk_offset 0x01000000 --second_offset 0x00f00000 \
         --tags_offset 0x00000100 --output /a/ksm/boot-ksm.img
    ls -la /a/ksm/boot-ksm.img
  "
echo "packed: $OUT"
echo "flash (needs the user's approval): heimdall flash --KERNEL <boot.img> --no-reboot   # or the recovery-adb dd method"
