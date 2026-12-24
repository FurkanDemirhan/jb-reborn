#!/bin/sh
# Boots the ramdisk of jbr-recovery-v3.img on the arm64 QEMU kernel (artifacts/qemu64/Image) with virtio disks standing
# in for the phone partitions: init, ueventd, menu drawing, helpers, and a real install of the self-test zip by the
# recovery. No phone, no adb. Not covered: this phone's kernel, panel, keys, USB.
# usage: scripts/recovery/qemu-test-v3.sh    (run publish/installer/selftest.sh first: it makes the fixtures)
set -e
R=$(cd "$(dirname "$0")/../.." && pwd)
W=$R/artifacts/stage-sREC/qemu; FX=$R/artifacts/stage-sREC/selftest/fx; IMG=$R/artifacts/recovery/jbr-recovery-v3.img
[ -f "$FX/free.img" ] && [ -f "$IMG" ] && [ -f "$R/artifacts/qemu64/Image" ] || { echo "missing fixtures, image or kernel"; exit 1; }
mkdir -p "$W"
# the installer zip with the real ARM tools
"$R/publish/installer/make-installer.sh" "$FX/free.img" "$FX/samsung-files.txt" "$FX/boot.img" "$W/unsigned.zip"

box() { docker run --rm --privileged --platform linux/amd64 --cpus 2 -v "$R/aosp-4.2.2:/src:ro" -v "${JBR_OUT:-jbr-out}:/o:ro" \
    -v "$W:/w" -v "$FX:/fx:ro" -v "$IMG:/rec.img:ro" jbr-builder bash -c "$1"; }

cat > "$W/test.sh" <<'T'
#!/sbin/sh
echo T-START
n=0; while ! ps | grep -v grep | grep -q "/sbin/recovery" && [ $n -lt 30 ]; do sleep 1; n=$((n+1)); done
sleep 20
echo "T device=$(getprop ro.product.device) model=$(getprop ro.product.model)"
jbr-info
ps | grep -E "recovery|adbd|ueventd" | grep -v grep
grep framebuffer /tmp/recovery.log; grep -H . /sys/class/graphics/fb0/virtual_size /sys/class/graphics/fb0/stride /sys/class/graphics/fb0/bits_per_pixel
dd if=/dev/graphics/fb0 of=/dev/block/vdf bs=65536 count=62 2>/dev/null; sync; echo T-FB
echo "--- backup"; jbr-backup /tmp/b >/dev/null && ls -l /tmp/b && echo T-BACKUP-OK
jbr-backup | tail -n 2
echo "--- wipe"; mount /data && mkdir -p /data/media/0 /data/app /data/.hidden && echo x > /data/media/0/photo && echo 3 > /data/.layout_version
jbr-wipe-data; ls -a /data
[ -f /data/media/0/photo ] && [ -f /data/.layout_version ] && [ ! -e /data/app ] && [ ! -e /data/.hidden ] && echo T-WIPE-OK
umount /data
echo "--- flash"; cp /sdcard/system.img /tmp/system.img || { mount /sdcard; cp /sdcard/system.img /tmp/system.img; }
jbr-flash-system /tmp/system.img 2>&1 | tail -n 3
mount /system && ls /system/lib && echo T-FLASH-OK; umount /system
echo T-END
reboot -f
T

box '
set -e; cd /w
python3 - <<PY
import struct
b=open("/rec.img","rb").read(); ks,_,rs=struct.unpack("<III",b[8:20]); pg=2048; ro=pg+((ks+pg-1)//pg)*pg
open("/w/ramdisk.gz","wb").write(b[ro:ro+rs])
PY
mk() {  # out installed-zip-mode cmdfile
    d=/tmp/rd; rm -rf /tmp/rd; mkdir $d; cd $d; gzip -dc /w/ramdisk.gz | cpio -id 2>/dev/null
    sed -i "s|^    export EXTERNAL_STORAGE /sdcard|    export EXTERNAL_STORAGE /sdcard\n    export JBR_SYS_BYTES 67108864|" init.rc
    links=""; for p in 15:vda 10:vdb 16:vdc 14:vdd 4:vdb 9:vdb; do links="$links\n    symlink /dev/block/${p#*:} /dev/block/mmcblk0p${p%:*}"; done
    sed -i "s|^    class_start default|    symlink /dev/block/vde /dev/block/mmcblk1p1$links\n    class_start default|" init.rc
    if [ "$2" = test ]; then
        cp /w/test.sh jbrtest.sh; chmod 755 jbrtest.sh
        printf "\nservice jbrtest /sbin/sh /jbrtest.sh\n    console\n    oneshot\n" >> init.rc
    fi
    find . | cpio -o -H newc -R 0:0 2>/dev/null | gzip > /w/$1; cd /w
}
mk rd-test.gz test
mk rd-plain.gz plain

java -jar /o/host/linux-x86/framework/signapk.jar -w /src/build/target/product/security/testkey.x509.pem \
    /src/build/target/product/security/testkey.pk8 unsigned.zip signed.zip
dd if=/dev/zero of=sd.raw bs=1M count=0 seek=128 2>/dev/null
dd if=/dev/zero of=dump.raw bs=1M count=4 2>/dev/null
dd if=/dev/zero of=kernel.raw bs=1M count=16 2>/dev/null
for f in cache:32 data:256 system:64; do dd if=/dev/zero of=${f%:*}.raw bs=1M count=0 seek=${f#*:} 2>/dev/null; mke2fs -q -F -t ext4 ${f%:*}.raw; done
dd if=/fx/stock.raw of=system.raw conv=notrunc 2>/dev/null   # installed system: the stock one, with the files
'
# SD card: vfat with the zips and a sparse image for jbr-flash-system (mkfs.vfat from the self-test busybox)
docker run --rm --privileged --platform linux/amd64 -v "$W:/w" -v "$FX:/fx:ro" -v "$R/artifacts/stage-sREC/selftest/tools:/t:ro" jbr-builder bash -c '
set -e; /t/busybox mkfs.vfat /w/sd.raw >/dev/null; mkdir -p /tmp/m; mount -o loop /w/sd.raw /tmp/m
cp /w/unsigned.zip /w/signed.zip /tmp/m/; cp /fx/free.img /tmp/m/system.img; umount /tmp/m'

drive() { printf -- '-drive file=%s,if=none,id=%s,format=raw -device virtio-blk-device,drive=%s ' "$W/$1.raw" "$1" "$1"; }
boot() {  # ramdisk log seconds; disks in reverse order: the kernel names the last one vda
    qemu-system-aarch64 -M virt -cpu cortex-a53 -accel tcg -m 851 -smp 2 -no-reboot -nographic -kernel "$R/artifacts/qemu64/Image" \
        -initrd "$W/$1" $(drive dump) $(drive sd) $(drive cache) $(drive data) $(drive kernel) $(drive system) \
        -append "console=ttyAMA0 androidboot.console=ttyAMA0 androidboot.hardware=pxa988 panic=-1 video=vfb:enable vfb.videomemorysize=4194304" \
        </dev/null > "$W/$2" 2>&1 & Q=$!
    n=0; while kill -0 $Q 2>/dev/null && [ $n -lt $3 ]; do sleep 2; n=$((n+2)); done
    kill $Q 2>/dev/null || true; wait $Q 2>/dev/null || true
}
png() {  # framebuffer dump (RGB565) -> png; the size is the one minui reported (vfb picks its own, not 480x800)
    set -- "$1" $(grep -a -m1 -o "framebuffer: fd [0-9]* ([0-9]* x [0-9]*)" "$W/boot1.log" | sed 's/.*(\([0-9]*\) x \([0-9]*\))/\1 \2/')
    python3 -I - "$W/dump.raw" "$W/$1" "$2" "$3" <<'PY'
import struct, sys, zlib
w, h = int(sys.argv[3]), int(sys.argv[4]); n = w * h * 2
data = open(sys.argv[1], 'rb').read(2 * n)
# minui draws into two buffers and flips: take the one with more lit pixels
raw = max((data[:n], data[n:]), key=lambda b: len(b) - b.count(0))
rows = b''
for y in range(h):
    rows += b'\0'
    for v in struct.unpack_from('<%dH' % w, raw, y * w * 2):
        rows += bytes(((v >> 11) * 255 // 31, ((v >> 5) & 63) * 255 // 63, (v & 31) * 255 // 31))
chunk = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
open(sys.argv[2], 'wb').write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 2, 0, 0, 0))
    + chunk(b'IDAT', zlib.compress(rows)) + chunk(b'IEND', b''))
PY
}

echo "== boot 1: menu and helpers"
boot rd-test.gz boot1.log 240
tr -d '\r' < "$W/boot1.log" | sed -n '/T-START/,$p'
png menu.png

echo "== boot 2: recovery installs the testkey-signed zip (command file), then reboots"
box 'set -e; mke2fs -q -F -t ext4 /w/cache.raw; mkdir -p /tmp/m; mount -o loop /w/cache.raw /tmp/m; mkdir /tmp/m/recovery
     echo --update_package=/sdcard/signed.zip > /tmp/m/recovery/command; umount /tmp/m
     mke2fs -q -F -t ext4 /w/system.raw; dd if=/fx/stock.raw of=/w/system.raw conv=notrunc 2>/dev/null'
boot rd-plain.gz boot2.log 300
box 'set -e; mkdir -p /tmp/m; mount -o ro,loop /w/system.raw /tmp/m; bad=0
     while read -r sha size path; do [ "$(sha1sum < "/tmp/m/${path#system/}" | cut -d" " -f1)" = "$sha" ] || bad=1; done < /fx/samsung-files.txt
     grep -q ro.jbr /tmp/m/build.prop || bad=1; umount /tmp/m
     cmp -n $(stat -c %s /fx/boot.img) /fx/boot.img /w/kernel.raw || bad=1
     mount -o loop /w/cache.raw /tmp/m; cat /tmp/m/recovery/last_log | grep -E "ui_print|E:|verify_file|Rebooting|JB-Reborn|Done|ERROR" | head -40; ls /tmp/m/recovery; umount /tmp/m
     [ $bad = 0 ] && echo "PASS: system, Samsung files and kernel written by the recovery" || echo "FAIL: install through recovery"'

echo "== boot 3: unsigned zip must ask"
box 'set -e; mke2fs -q -F -t ext4 /w/cache.raw; mkdir -p /tmp/m; mount -o loop /w/cache.raw /tmp/m; mkdir /tmp/m/recovery
     echo --update_package=/sdcard/unsigned.zip > /tmp/m/recovery/command; umount /tmp/m'
# the test script here only dumps the screen
printf '#!/sbin/sh\nsleep 45\ndd if=/dev/graphics/fb0 of=/dev/block/vdf bs=65536 count=62 2>/dev/null; sync; reboot -f\n' > "$W/test.sh"
box 'set -e; d=/tmp/rd; mkdir $d; cd $d; gzip -dc /w/rd-plain.gz | cpio -id 2>/dev/null; cp /w/test.sh jbrtest.sh; chmod 755 jbrtest.sh
     printf "\nservice jbrtest /sbin/sh /jbrtest.sh\n    console\n    oneshot\n" >> init.rc; find . | cpio -o -H newc -R 0:0 2>/dev/null | gzip > /w/rd-ask.gz'
boot rd-ask.gz boot3.log 200
png ask.png
echo "screens: $W/menu.png $W/ask.png"
