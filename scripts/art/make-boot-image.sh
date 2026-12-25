#!/bin/sh
# ART A07: build boot.art/boot.oat for the ART tree's boot class path with the host dex2oat (R1) and put them into the product's system/framework/arm.
# run: docker run --rm --privileged -v $PWD:/w -v jbr-out-art:/out -w /w jbr-builder /w/scripts/art/make-boot-image.sh [product-dir-name, default qemu_arm] [classes]
# jbr [AC217]: with "classes" the preloaded classes go into boot.art (stock Android does this) instead of only the ~470 the runtime itself loads
ulimit -c 0
echo 1 > /proc/sys/vm/overcommit_memory
IMG=${2:+--image-classes=/w/aosp-art/frameworks/base/preloaded-classes}
PROD=${1:-qemu_arm}; SYS=/out/target/product/$PROD/system
ln -sfn $SYS /system; mkdir -p $SYS/framework/arm /tmp/aroot /tmp/adata/dalvik-cache/arm
export ANDROID_ROOT=/tmp/aroot ANDROID_DATA=/tmp/adata
BCP=$(sed -n 's/^ *export BOOTCLASSPATH //p' /w/aosp-art/system/core/rootdir/init.rc | head -1)
ARGS=""; for j in $(echo $BCP | tr ':' ' '); do [ -f $j ] || { echo "MISSING boot jar $j"; exit 1; }; ARGS="$ARGS --dex-file=$j --dex-location=$j"; done
echo "boot class path: $BCP"
timeout -s KILL 1800 /w/artifacts/art/bin/dex2oat $ARGS $IMG --oat-file=$SYS/framework/arm/boot.oat --oat-location=/system/framework/arm/boot.oat --image=$SYS/framework/arm/boot.art \
  --instruction-set=arm --instruction-set-features=default --base=0x60000000 --runtime-arg -Xbootclasspath:$BCP --runtime-arg -Xms64m --runtime-arg -Xmx512m -j2 > /w/artifacts/logs/art-bootimage.log 2>&1
RC=$?; echo "dex2oat exit $RC"; ls -la $SYS/framework/arm
# an aborted dex2oat leaves an EMPTY boot.oat: never let such an image be packaged (r181 was flashed that way, 2026-12-08)
[ $RC -eq 0 ] && [ -s $SYS/framework/arm/boot.oat ] && [ -s $SYS/framework/arm/boot.art ] || { echo "BOOT IMAGE FAILED (see artifacts/logs/art-bootimage.log)"; exit 1; }
