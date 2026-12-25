#!/bin/sh
# Inside the container: initramfs from the built system -> $O/initrd-rom.gz
set -e
ulimit -c 0
O=${OUT_DIR:-/work/rom-out}; P=$O/target/product/qemu_arm64; W=/w/scripts/a64/rom/image
T=$(mktemp -d /tmp/rom.XXXXXX); chmod 755 $T; mkdir -p $T/sbin $T/proc $T/sys $T/dev $T/data $T/etc $T/system
cp -a $P/system/bin $P/system/lib $T/system/
ln -s lib $T/system/lib64
mkdir -p $T/system/etc $T/system/lib/egl; cp /aosp/device/jbr/qemu_arm/egl.cfg $T/system/lib/egl/
cp $P/root/init $T/init; ln -s ../init $T/sbin/ueventd
cp /w/artifacts/scratch/a64/dl/busybox/busybox $T/sbin/busybox; ln -s busybox $T/sbin/sh
cp $W/init.rc $W/test.sh $T/
cp /aosp/system/core/rootdir/ueventd.rc $T/
printf 'ro.sf.lcd_density=160\ndebug.sf.nobootanimation=1\nro.secure=0\n' > $T/default.prop
printf 'graphics:x:1003:1003::/:/sbin/busybox\n' > $T/etc/passwd; echo 'graphics:x:1003:' > $T/etc/group
chmod 755 $T/init $T/sbin/busybox $T/system/bin/*
(cd $T && find . | cpio -o -H newc -R 0:0 2>/dev/null | gzip -1) > $O/initrd-rom.gz
ls -l $O/initrd-rom.gz
