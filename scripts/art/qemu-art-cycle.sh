cd /Volumes/Android-Source
mk() { JBR_SRC=$PWD/aosp-art JBR_OUT=jbr-out-art scripts/dsh env JBR_LUNCH=jbr_qemu_arm-eng /work/scripts/jbr-make systemimage ramdisk > /tmp/art-b16.log 2>&1; echo "exit $?" >> /tmp/art-b16.log; }
mk
docker run --rm --privileged --platform linux/amd64 -v $PWD:/w -v jbr-out-art:/out -w /w jbr-builder /w/scripts/art/make-boot-image.sh qemu_arm classes >/dev/null 2>&1
docker run --rm --platform linux/amd64 -v jbr-out-art:/o jbr-builder rm -f /o/target/product/qemu_arm/system.img /o/target/product/qemu_arm/obj/PACKAGING/systemimage_intermediates/system.img >/dev/null 2>&1
mk
QEMU_SHOT=1 scripts/art/qemu-art-boot.sh /tmp/art-q16.log 150 'input keyevent 82' 'am start -n com.android.settings/.Settings' 'logcat -d -v time' >/dev/null 2>&1
echo cycle done
