#!/bin/bash
# Build the ART system + boot image for the GT-I8200Q (jbr_goldenve3g-eng) from the aosp-art tree. Output: artifacts/device-art/{system.img,boot.img} (sparse system.img as fastboot/odin pipeline of docs/DEVICE-BRINGUP-S3MINIVE.md expects).
# order matters (see docs/spikes/ART3): make (jars) -> boot image from those jars -> make again (system.img does not notice boot.art/oat) .
R=$(cd "$(dirname "$0")/../.." && pwd); cd $R
mk() { JBR_SRC=$R/aosp-art JBR_OUT=jbr-out-art scripts/dsh env JBR_LUNCH=jbr_goldenve3g-eng JBR_JOBS=${JBR_JOBS:-9} /work/scripts/jbr-make "$@"; }
LOG=$R/artifacts/logs/art-device-build.log; mkdir -p $R/artifacts/logs $R/artifacts/${ART_OUT:-device-art}
{ mk systemimage bootimage || mk systemimage bootimage || mk systemimage bootimage || exit 1  # SRec g2g (ESR_IDENTIFIER_COLLISION) is flaky
docker run --rm --privileged --platform linux/amd64 -v $R:/w -v jbr-out-art:/out -w /w jbr-builder /w/scripts/art/make-boot-image.sh goldenve3g $([ "$JBR_IMAGE_CLASSES" = 0 ] || echo classes) || exit 2
docker run --rm --platform linux/amd64 -v jbr-out-art:/o jbr-builder mv -f /o/target/product/goldenve3g/system.img /o/target/product/goldenve3g/system.img.old
mk systemimage bootimage || mk systemimage bootimage || mk systemimage bootimage || exit 3
# system.img does not contain boot.art/oat (not a make-tracked output): inject them into the raw image, fsck, re-sparse
docker run --rm --platform linux/amd64 -v jbr-out-art:/o -v $R/artifacts:/a jbr-builder sh -c 'P=/o/target/product/goldenve3g; B=/o/host/linux-x86/bin; $B/simg2img $P/system.img /tmp/r.img && printf "mkdir /framework/arm\ncd /framework/arm\nrm boot.art\nrm boot.oat\nwrite $P/system/framework/arm/boot.art boot.art\nwrite $P/system/framework/arm/boot.oat boot.oat\n" > /tmp/c && debugfs -w -f /tmp/c /tmp/r.img && $B/e2fsck -fn /tmp/r.img | tail -1 && $B/img2simg /tmp/r.img $P/system.img' || exit 4
docker run --rm --platform linux/amd64 -e ART_OUT=${ART_OUT:-device-art} -v jbr-out-art:/o -v $R/artifacts:/a jbr-builder sh -c 'cp /o/target/product/goldenve3g/system.img /a/${ART_OUT:-device-art}/system.img; cp /o/target/product/goldenve3g/boot.img /a/${ART_OUT:-device-art}/boot.img; ls -la /a/${ART_OUT:-device-art}' ; } > $LOG 2>&1
echo "exit $?" >> $LOG
