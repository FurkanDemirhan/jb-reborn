# runs INSIDE jbr-builder. /src = aosp-4.2.2 (ro), /o = its out volume (ro), /ov = overlay/recovery (ro), /bb = busybox, /out.
set -e
P=/o/target/product/goldenve3g
S=$P/obj/STATIC_LIBRARIES
TC=/src/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.6/bin/arm-linux-androideabi-
W=/tmp/rec; mkdir -p $W/obj $W/rd; cd $W

mkdir -p tree/bootable
cp -r /src/bootable/recovery tree/bootable/
(cd tree && patch -p1 -s < /ov/bootable-recovery.patch)
REC=$W/tree/bootable/recovery

B=/src/bionic
CF="-march=armv7-a -mfloat-abi=softfp -mfpu=neon -mthumb -Os -fomit-frame-pointer -fno-strict-aliasing -ffunction-sections
 -fdata-sections -funwind-tables -fstack-protector -fmessage-length=0 -fno-exceptions -DANDROID -DNDEBUG -D_FORTIFY_SOURCE=1
 -Wall -Wno-unused -Wno-multichar -include /src/build/core/combo/include/arch/linux-arm/AndroidConfig.h
 -nostdinc -isystem $(${TC}gcc -print-file-name=include)
 -isystem $B/libc/arch-arm/include -isystem $B/libc/include -isystem $B/libstdc++/include -isystem $B/libc/kernel/common
 -isystem $B/libc/kernel/arch-arm -isystem $B/libm/include -isystem $B/libm/include/arm
 -I/src/system/core/include -I/src/hardware/libhardware/include -I/src/frameworks/native/include -I/src/external/zlib
 -I/src/system/extras/ext4_utils -I/src/system/core/libsparse/include -I$REC"
CXXF="-fno-rtti -fvisibility-inlines-hidden"
ADBF="-DADB_HOST=0 -D_XOPEN_SOURCE -D_GNU_SOURCE"

cc_() { src=$1; obj=obj/$2.o; shift 2; ${TC}gcc $CF "$@" -c $src -o $obj; }
for f in recovery bootloader install roots ui screen_ui verifier adb_install default_device; do
    ${TC}g++ $CF $CXXF -DRECOVERY_API_VERSION=3 -DUSE_EXT4 -c $REC/$f.cpp -o obj/r_$f.o
done
for f in adb fdevent transport transport_usb sockets services usb_linux_client utils; do
    cc_ $REC/minadbd/$f.c a_$f $ADBF -O2 -I$REC/minadbd
done

link() { out=$1; shift
    ${TC}g++ -nostdlib -Bstatic -Wl,--gc-sections -Wl,-z,noexecstack -o $out $P/obj/lib/crtbegin_static.o "$@" \
        -Wl,--end-group $(${TC}gcc -march=armv7-a -mthumb -print-libgcc-file-name) $P/obj/lib/crtend_android.o
    ${TC}strip $out; }
lib() { for l in "$@"; do echo $S/${l}_intermediates/$l.a; done; }

cc_ /ov/wipe.c r_wipe -std=gnu99   # linked first, so the library's secure erase is never pulled in
link recovery obj/r_*.o obj/a_*.o -Wl,--start-group $(lib libext4_utils_static libsparse_static libminzip libz libmtdutils \
    libmincrypt libminui libpixelflinger_static libpng libcutils liblog libstdc++ libm libc libcompiler-rt-extras) \
    $(${TC}gcc -march=armv7-a -mthumb -print-libgcc-file-name)

if grep -q "Wipe via secure discard" recovery; then echo "recovery still has the secure erase"; exit 1; fi

# our streaming simg2img (recovery and installer)
cc_ /ov/simg2img.c simg2img -std=gnu99
link simg2img obj/simg2img.o -Wl,--start-group $(lib libc) $(${TC}gcc -march=armv7-a -mthumb -print-libgcc-file-name)

# ramdisk
cd rd
mkdir -p dev proc sys tmp system/bin data cache sdcard sbin etc
cp $P/recovery/root/init init
cp $P/recovery/root/sbin/adbd sbin/adbd
cp /src/system/core/rootdir/ueventd.rc ueventd.rc
cp -r $P/recovery/root/res res
cp /ov/ramdisk/init.rc /ov/ramdisk/default.prop .
cp /ov/ramdisk/etc/* etc/
cp /ov/ramdisk/sbin/* sbin/
cp ../recovery ../simg2img sbin/
cp /bb sbin/busybox
cp /ov/LICENSES.txt LICENSES.txt
ln -s ../init sbin/ueventd
# the applet table of this busybox, from its build config
[ -s /applets ] && grep -qx sh /applets || { echo "busybox has no sh applet"; exit 1; }
for a in $(cat /applets); do [ -e sbin/$a ] || ln -s busybox sbin/$a; done
ln -s /sbin/busybox system/bin/sh
chmod 750 init; chmod 755 sbin/* . sbin system system/bin; chmod 644 init.rc ueventd.rc default.prop etc/* LICENSES.txt
# cpio keeps these modes (mkbootfs would replace them with fs_config defaults)
find . | LC_ALL=C sort | cpio -o -H newc -R 0:0 2>/dev/null | gzip -9n > ../ramdisk.gz
cd ..
/o/host/linux-x86/bin/mkbootimg --kernel /zImage --ramdisk ramdisk.gz --base 0x10000000 --ramdisk_offset 0x01000000 \
    --pagesize 2048 -o jbr-recovery-v3.img
n=$(stat -c %s jbr-recovery-v3.img)
[ $n -le 16777216 ] || { echo "image $n bytes does not fit RECOVERY (16777216)"; exit 1; }
cp jbr-recovery-v3.img /out/
mkdir -p /out/v3-tools; cp simg2img /bb /out/v3-tools/; mv /out/v3-tools/bb /out/v3-tools/busybox
echo "image $n bytes of 16777216; ramdisk $(stat -c %s ramdisk.gz)"
