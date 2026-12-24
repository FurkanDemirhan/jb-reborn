#!/bin/sh
# Builds the QEMU guest for the virtual Bluetooth test into artifacts/qemu_ble (same steps as scripts/art/qemu-art-cycle.sh).
# Never while chain.sh or another image build runs: they share the output volume. Log: /tmp/ble-image.log
cd "$(dirname "$0")/../.." || exit 1
P=/o/target/product/qemu_arm; L=/tmp/ble-image.log
mk() { JBR_SRC=$PWD/aosp-art JBR_OUT=jbr-out-art scripts/dsh env JBR_QEMU_BLE=true JBR_JOBS=${JBR_JOBS:-4} JBR_LUNCH=jbr_qemu_arm-eng /work/scripts/jbr-make systemimage userdataimage ramdisk > $L 2>&1; }
out() { docker run --rm --platform linux/amd64 -v jbr-out-art:/o -v "$PWD/artifacts:/a" jbr-builder sh -c "$1"; }
mk || { tail -20 $L; exit 1; }
docker run --rm --privileged --platform linux/amd64 -v "$PWD:/w" -v jbr-out-art:/out -w /w jbr-builder /w/scripts/art/make-boot-image.sh >> $L 2>&1
# make does not track boot.oat: without this the image keeps the previous one (old framework, SystemUI crash loop)
out "rm -f $P/system.img $P/obj/PACKAGING/systemimage_intermediates/system.img"
mk || { tail -20 $L; exit 1; }
mkdir -p artifacts/qemu_ble
out "S=/o/host/linux-x86/bin/simg2img; cp $P/ramdisk.img /a/qemu_ble/ && \$S $P/system.img /a/qemu_ble/system.raw.img && \$S $P/userdata.img /a/qemu_ble/userdata.raw.img"; R=$?
# the test files must not reach the next corpus or phone image
out "cd $P/system && rm -f lib/libbt-vendor.so app/JbrBleTest.apk etc/permissions/android.hardware.bluetooth.xml etc/permissions/android.hardware.bluetooth_le.xml; rm -f $P/system.img"
[ $R = 0 ] && ls -la artifacts/qemu_ble
exit $R
