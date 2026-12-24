#!/bin/sh
# Emulator image with TARGET_USES_64_BIT_BINDER=true -> artifacts/qemu_art_b8 (boot it with scripts/qemu64-run). See docs/QEMU-ARM64.md.
# Builds in its own volume jbr-out-b8 (jbr-out-art is only read). First run copies the volume; later runs reuse it (delete it to start over).
cd "$(dirname "$0")/.." || exit 1
X=./target/product; D=artifacts/qemu_art_b8
if ! docker volume inspect jbr-out-b8 >/dev/null 2>&1; then
  docker volume create jbr-out-b8 >/dev/null
  docker run --rm --platform linux/amd64 -v jbr-out-art:/s:ro -v jbr-out-b8:/d jbr-builder sh -c "tar -C /s --exclude=$X/goldenve3g --exclude=$X/generic --exclude=$X/qemu_arm/obj/SHARED_LIBRARIES --exclude=$X/qemu_arm/obj/STATIC_LIBRARIES --exclude=$X/qemu_arm/obj/EXECUTABLES --exclude=$X/qemu_arm/obj/lib --exclude=$X/qemu_arm/symbols --exclude='$X/qemu_arm/*.img*' -cf - . | tar -C /d -xpf -" || exit 1
fi
mk() { JBR_SRC=$PWD/aosp-art JBR_OUT=jbr-out-b8 scripts/dsh env JBR_LUNCH=jbr_qemu_arm-eng /work/scripts/jbr-make systemimage ramdisk TARGET_USES_64_BIT_BINDER=true > /tmp/b8-make.log 2>&1 && ! grep -qE '^make: \*\*\*|error:' /tmp/b8-make.log; }
mk || { echo "make 1 failed (/tmp/b8-make.log)"; exit 1; }
docker run --rm --privileged --platform linux/amd64 -v "$PWD":/w -v jbr-out-b8:/out -w /w jbr-builder /w/scripts/art/make-boot-image.sh > /tmp/b8-bootimg.log 2>&1 || { echo "boot image failed (/tmp/b8-bootimg.log)"; exit 1; }
docker run --rm --platform linux/amd64 -v jbr-out-b8:/o jbr-builder rm /o/target/product/qemu_arm/system.img
mk || { echo "make 2 failed (/tmp/b8-make.log)"; exit 1; }
mkdir -p $D
docker run --rm --platform linux/amd64 -v jbr-out-b8:/o -v "$PWD/$D":/a jbr-builder sh -c 'P=/o/target/product/qemu_arm; /o/host/linux-x86/bin/simg2img $P/system.img /a/system.raw.img && cp $P/ramdisk.img /a/ && D=$P/system/framework/arm && printf "cd /framework/arm\nrm boot.art\nrm boot.oat\nwrite $D/boot.art boot.art\nwrite $D/boot.oat boot.oat\n" > /tmp/c && debugfs -w -f /tmp/c /a/system.raw.img >/dev/null' || exit 1
# the product packages a stale prebuilt libart: without this step the image runs a broken runtime
sh scripts/art/inject-libart-qemu.sh qemu_art_b8 || exit 1
cp artifacts/qemu_art/userdata.pristine.img $D/userdata.pristine.img && cp $D/userdata.pristine.img $D/userdata.raw.img
# first boot on this image: a /data from another image makes every app recompile, so keep the one this boot produced
QEMU_RUN=scripts/qemu64-run QEMU_IMAGES=$D python3 -c '
import sys, time; sys.path.insert(0, "scripts"); import qemu_lib
q = qemu_lib.Qemu()
try:
    assert q.wait_for(r"(?m)^1\s*$", timeout=900, poll="getprop sys.boot_completed"), "boot failed"
    time.sleep(60); q.send("sync", 15)
finally:
    q.stop()
' || exit 1
cp $D/userdata.raw.img $D/userdata.pristine.img
echo "b8 image in $D"
