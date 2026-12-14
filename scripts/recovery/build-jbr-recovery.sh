#!/bin/bash
# Build the JB-Reborn recovery image. STAGE 2 (v2): base = the STOCK Samsung recovery (artifacts/device/backup/mmcblk0p9.img, ramdisk untouched except additions) because the AOSP-built ramdisk of stage 1 bootlooped.
# (old stage-1 text:) the AOSP 4.2.2 recovery built from our tree (artifacts/recovery/aosp-recovery-r1.img, same kernel as the stock one)
# + a full busybox in /sbin (applet symlinks), simg2img, helper scripts (jbr-flash-system, jbr-backup, jbr-info), root adbd (ro.secure=0) and a JB-Reborn banner.
# usage: scripts/recovery/build-jbr-recovery.sh   -> artifacts/recovery/jbr-recovery-v2.img   (NOT flashed by this script; keep artifacts/device/backup/mmcblk0p9.img = stock recovery)
set -e
R=$(cd "$(dirname "$0")/../.." && pwd)
docker run --rm --platform linux/amd64 -v jbr-out-art:/o -v $R:/w -w /w jbr-builder bash -c '
set -e
B=/o/host/linux-x86/bin; W=/tmp/jrec; rm -rf $W; mkdir -p $W/rd; cd $W
# split the AOSP recovery image: kernel + ramdisk
python3 - <<PY
import struct
b=open("/w/artifacts/device/backup/mmcblk0p9.img","rb").read()
ks,ka,rs,ra,ss,sa,tags,pg=struct.unpack("<8xIIIIIIII",b[:40]); ko=pg; ro=ko+((ks+pg-1)//pg)*pg
open("kernel","wb").write(b[ko:ko+ks]); open("rd.gz","wb").write(b[ro:ro+rs])
PY
cd rd; gzip -dc ../rd.gz | cpio -id 2>/dev/null; cd ..
# busybox + applets + simg2img
[ -e rd/sbin/busybox ] || { cp /w/aosp-4.2.2/device/samsung/goldenve3g/prebuilt/busybox rd/sbin/busybox; chmod 755 rd/sbin/busybox; }
cp /w/artifacts/scratch/simg2img_arm rd/sbin/simg2img; chmod 755 rd/sbin/simg2img
for a in ash awk basename blkid cat chmod chown cmp cp cut date dd df diff dirname dmesg du echo env expr false find free grep gunzip gzip head hexdump id insmod kill killall ln losetup ls lsmod lsof md5sum mkdir mkfifo mknod mount mv nc od patch pidof ping ps pwd readlink reboot rm rmdir sed seq sh sha1sum sha256sum sleep sort stat strings sync tail tar tee test top touch tr true umount uname uniq unzip uptime vi wc which xxd zcat; do [ -e rd/sbin/$a ] || ln -s busybox rd/sbin/$a; done
# the adbd shell of the recovery runs as uid 2000 (shell): make /sbin world-executable and busybox setuid root, so adb shell /sbin/sh is a root shell with all applets
# NOTE: the recovery adbd starts the shell as uid 2000 and the Samsung kernel ignores setuid (a setuid launcher, scripts/recovery/jbr-su.c, did not help); this is fine because the SYSTEM partition node is 0666 in recovery (ueventd), so flashing with simg2img works as uid 2000
# helper scripts
cat > rd/sbin/jbr-info <<"SH"
#!/sbin/sh
echo "JB-Reborn recovery v1 - AOSP 4.2.2 recovery + busybox"; echo "partitions: SYSTEM=mmcblk0p15 KERNEL=mmcblk0p10 RECOVERY=mmcblk0p9 USERDATA=mmcblk0p16 CACHE=mmcblk0p14 (EFS=p4 never touched here)"; busybox df 2>/dev/null | busybox head -20
SH
cat > rd/sbin/jbr-flash-system <<"SH"
#!/sbin/sh
# usage: jbr-flash-system /path/system.img   (sparse or raw; typically /tmp/system.img pushed with adb push)
IMG=${1:-/tmp/system.img}; [ -f "$IMG" ] || { echo "no image $IMG"; exit 1; }
echo "writing $IMG to /dev/block/mmcblk0p15 (SYSTEM) ..."; /sbin/simg2img "$IMG" /dev/block/mmcblk0p15 && sync && echo "flash OK" || echo "flash FAILED"
SH
cat > rd/sbin/jbr-backup <<"SH"
#!/sbin/sh
# usage: jbr-backup DIR   -> raw copies of recovery, kernel and the (small) EFS partition into DIR (use adb pull afterwards)
D=${1:-/tmp/backup}; mkdir -p "$D"
for p in 4:efs 9:recovery 10:kernel; do n=${p%%:*}; l=${p##*:}; busybox dd if=/dev/block/mmcblk0p$n of="$D/$l.img" bs=4096 2>&1 | busybox tail -1; done
ls -l "$D"
SH
chmod 755 rd/sbin/jbr-*; chmod 755 rd/sbin/* 2>/dev/null; chmod 4755 rd/sbin/busybox; chmod 755 rd rd/sbin rd/system rd/etc 2>/dev/null
# root adbd + banner
# stock default.prop kept (already ro.secure=0, ro.debuggable=1)
python3 - <<PY
p="rd/sbin/recovery"; s=open(p,"rb").read(); old=b"Android system recovery"; new=b"JB-Reborn recovery v2"[:len(old)].ljust(len(old),b" ")
print("banner occurrences", s.count(old)); open(p,"wb").write(s.replace(old,new))
PY
# repack
# cpio keeps the modes of the extracted files (mkbootfs applies fs_config defaults and made /sbin/busybox and the scripts non-executable -> every command was Permission denied)
(cd rd && find . | cpio -o -H newc -R 0:0 2>/dev/null) | gzip -9 > ramdisk.new.gz
$B/mkbootimg --kernel kernel --ramdisk ramdisk.new.gz --base 0x10000000 --ramdisk_offset 0x01000000 --pagesize 2048 -o /w/artifacts/recovery/jbr-recovery-v2.img
ls -l /w/artifacts/recovery/jbr-recovery-v2.img; gzip -dc ramdisk.new.gz | cpio -tv 2>/dev/null | grep -E " sbin$| sbin/(busybox|jbr-info|sh)$"
'
