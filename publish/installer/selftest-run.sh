# runs INSIDE a privileged jbr-builder container, started by selftest.sh. $1 = fixtures | cases
set -e
BB=/w/tools/busybox
F=/w/fx

sparse() {  # raw -> android sparse (raw, fill and don't-care chunks), like make_ext4fs output
python3 - "$1" "$2" <<'PY'
import struct, sys
data = open(sys.argv[1], 'rb').read(); B = 4096; chunks = []
for i in range(0, len(data), B):
    b = data[i:i+B]
    kind = 0xcac3 if b == b'\0' * B else (0xcac2 if b == b[:4] * (B // 4) else 0xcac1)
    body = b'' if kind == 0xcac3 else (b[:4] if kind == 0xcac2 else b)
    last = chunks[-1] if chunks else None
    if last and last[0] == kind and (kind != 0xcac2 or bytes(last[2]) == body):
        last[1] += 1
        if kind == 0xcac1:
            last[2] += body
    else:
        chunks.append([kind, 1, bytearray(body)])
with open(sys.argv[2], 'wb') as f:
    f.write(struct.pack('<IHHHHIIII', 0xed26ff3a, 1, 0, 28, 12, B, len(data) // B, len(chunks), 0))
    for kind, n, body in chunks:
        f.write(struct.pack('<HHII', kind, 0, n, 12 + len(body))); f.write(body)
PY
}
mkfsimg() {  # file sizeMB
    dd if=/dev/zero of="$1" bs=1M count=0 seek="$2" 2>/dev/null
    mke2fs -q -F -t ext4 -b 4096 "$1"
}

PATHS="system/lib/libGAL.so system/bin/rild system/etc/Volume.db system/lib/egl/libEGL_x.so system/lib/copy_of_GAL.so"
ODD="system/etc/audio/My Tuning.txt"

if [ "$1" = fixtures ]; then
    mkdir -p /tmp/o /tmp/m /tmp/fw
    # originals
    cd /tmp/o
    mkdir -p system/lib/egl system/bin system/etc/audio
    head -c 700000 /dev/urandom > system/lib/libGAL.so
    head -c 120000 /dev/urandom > system/bin/rild
    head -c 9000 /dev/urandom > system/etc/Volume.db
    head -c 52000 /dev/urandom > system/lib/egl/libEGL_x.so
    head -c 3000 /dev/urandom > "$ODD"
    cp system/lib/libGAL.so system/lib/copy_of_GAL.so
    : > $F/samsung-files.txt
    for p in $PATHS "$ODD"; do echo "$(sha1sum < "$p" | cut -d' ' -f1) $(stat -c %s "$p") $p" >> $F/samsung-files.txt; done

    image() {  # name prop blank
        mkfsimg /tmp/$1.raw 48; mount -o loop /tmp/$1.raw /tmp/m
        cp -a /tmp/o/system/. /tmp/m/
        echo "$2" > /tmp/m/build.prop
        chown 0:2000 /tmp/m/bin/rild; chmod 755 /tmp/m/bin/rild; chmod 4750 /tmp/m/lib/copy_of_GAL.so
        if [ "$3" = blank ]; then
            for p in $PATHS "$ODD"; do t="/tmp/m/${p#system/}"; head -c "$(stat -c %s "$t")" /dev/zero | dd of="$t" conv=notrunc 2>/dev/null; done
        fi
        head -c 200000 /dev/urandom > /tmp/m/lib/ours.so
        umount /tmp/m; sparse /tmp/$1.raw $F/$1.img
    }
    image stock "ro.build.display.id=STOCK" no
    image free "ro.jbr.compat.maxminsdk=29" blank
    { printf 'ANDROID!'; head -c $((2048 * 500 - 8)) /dev/urandom; } > $F/boot.img
    cp $F/stock.img /tmp/fw/system.img; cp $F/boot.img /tmp/fw/boot.img
    tar -C /tmp/fw -cf $F/CODE_TEST.tar.md5 boot.img system.img; echo "0123 CODE_TEST.tar" >> $F/CODE_TEST.tar.md5
    cp /tmp/stock.raw $F/stock.raw
    exit 0
fi

# ---------------------------------------------------------------- cases
mkdir -p /sbin /dev/block /usr/local/bin /tmp/m /tmp/bad/tools
for a in sh unzip mkdir chmod; do ln -sf $BB /sbin/$a; done   # what any custom recovery offers
printf '#!/bin/sh\ncase $1 in ro.product.model) echo "$FAKE_MODEL";; ro.product.device) echo "$FAKE_DEVICE";; esac\n' > /usr/local/bin/getprop
chmod 755 /usr/local/bin/getprop

LOOPS=
loopdev() {  # file link
    d=$(losetup -f); [ -b $d ] || mknod $d b 7 ${d#/dev/loop}; losetup $d "$1"; ln -sf $d /dev/block/$2; LOOPS="$LOOPS $d"
}
trap 'set +e; umount /tmp/cache /tmp/data /tmp/m /tmp/work/oldsys /tmp/work/newsys /tmp/work/fw /tmp/work/sd 2>/dev/null; for d in $LOOPS; do losetup -d $d 2>/dev/null; done' EXIT
dd if=/dev/zero of=/tmp/system bs=1M count=64 2>/dev/null; dd if=/dev/zero of=/tmp/kernel bs=1M count=16 2>/dev/null
dd if=/dev/zero of=/tmp/sd bs=1M count=128 2>/dev/null; mkfsimg /tmp/cachefs 32; mkfsimg /tmp/datafs 256
loopdev /tmp/system mmcblk0p15; loopdev /tmp/kernel mmcblk0p10; loopdev /tmp/cachefs mmcblk0p14
loopdev /tmp/datafs mmcblk0p16; loopdev /tmp/sd mmcblk1p1
S=/dev/block/mmcblk0p15; K=/dev/block/mmcblk0p10; SDV=/dev/block/mmcblk1p1
mkdir -p /tmp/cache /tmp/data /tmp/battery

export FAKE_MODEL=GT-I8200 FAKE_DEVICE=goldenve3g
export JBR_SYS_BYTES=$((64 * 1048576)) JBR_CACHE=/tmp/cache JBR_DATA=/tmp/data JBR_SD_DEVS=$SDV JBR_BATTERY=/tmp/battery
export JBR_WORK=/tmp/work

# fresh phone: $1 = installed system (stock|free|none), then files for the SD card as "src:name"
reset() {
    mkfsimg /tmp/cachefs.new 32; dd if=/tmp/cachefs.new of=/dev/block/mmcblk0p14 bs=1M 2>/dev/null
    mkfsimg /tmp/datafs.new 256; dd if=/tmp/datafs.new of=/dev/block/mmcblk0p16 bs=1M 2>/dev/null
    mount /dev/block/mmcblk0p16 /tmp/data; mkdir -p /tmp/data/system; umount /tmp/data
    $BB mkfs.vfat $SDV >/dev/null
    dd if=/dev/zero of=$S bs=1M count=64 2>/dev/null; dd if=/dev/zero of=$K bs=1M count=16 2>/dev/null
    [ "$1" = none ] || /w/tools/simg2img $F/$1.img $S
    shift
    mount -t vfat $SDV /tmp/m
    for s in "$@"; do cp -r "${s%%:*}" "/tmp/m/${s#*:}"; done
    umount /tmp/m
    echo 80 > /tmp/battery/capacity; echo Discharging > /tmp/battery/status
    rm -rf /tmp/work
}
run() {  # zip -> sets RC, output in /tmp/out; called the way recovery calls an update-binary
    unzip -p "$1" META-INF/com/google/android/update-binary > /tmp/update_binary; chmod 755 /tmp/update_binary
    set +e; : > /tmp/out; /tmp/update_binary 3 3 "$1" 3>/tmp/out >/tmp/err 2>&1; RC=$?; set -e
    umount /tmp/cache 2>/dev/null || true; umount /tmp/data 2>/dev/null || true
}
FAILS=0
check() {  # name condition...
    n=$1; shift
    if "$@" >/tmp/why 2>&1; then echo "PASS: $n"; else echo "FAIL: $n"; FAILS=$((FAILS + 1)); head -5 /tmp/why; grep -v '^ui_print$' /tmp/out | tail -15; tail -5 /tmp/err; fi
}
sum() { sha1sum < "$1" | cut -d' ' -f1; }
said() { grep -q -- "$1" /tmp/out; }
installed_ok() {  # every listed file on SYSTEM has the listed content (or $2 for path $1), rights kept, kernel written
    mount -o ro $S /tmp/m || { echo "cannot mount SYSTEM"; return 1; }
    ok=0
    while read -r sha size path; do
        [ "$path" = "$1" ] && sha=$2
        [ "$(sum "/tmp/m/${path#system/}")" = "$sha" ] || { echo "wrong content: $path"; ok=1; }
    done < $F/samsung-files.txt
    [ "$(stat -c '%a %u:%g' /tmp/m/bin/rild)" = "755 0:2000" ] || { echo "rild rights: $(stat -c '%a %u:%g' /tmp/m/bin/rild)"; ok=1; }
    [ "$(stat -c %a /tmp/m/lib/copy_of_GAL.so)" = 4750 ] || { echo "setuid rights: $(stat -c %a /tmp/m/lib/copy_of_GAL.so)"; ok=1; }
    grep -q ro.jbr /tmp/m/build.prop || { echo "build.prop is not ours"; ok=1; }
    umount /tmp/m
    cmp -n "$(stat -c %s $F/boot.img)" $F/boot.img $K || { echo "kernel differs"; ok=1; }
    return $ok
}
staging_left() { mount -t vfat $SDV /tmp/m; r=1; [ -d /tmp/m/jbr-staging ] && r=0; umount /tmp/m; return $r; }
untouched() { [ "$(sum $S) $(sum $K)" = "$s0 $k0" ]; }
Z=$F/installer.zip

echo "== normal: other ROM without the files, official firmware on the card"
reset free $F/CODE_TEST.tar.md5:CODE_TEST.tar.md5
mount $S /tmp/m; echo ro.build.display.id=CM > /tmp/m/build.prop; umount /tmp/m   # blank files, not ours
run $Z
check "exit 0" [ $RC = 0 ]
check "system, files and kernel correct" installed_ok
check "asks for a data wipe" said "wipe data"
check "staging removed" eval '! staging_left'
mount /dev/block/mmcblk0p16 /tmp/data
check "data not wiped, unpacked firmware removed" eval '[ -d /tmp/data/system ] && [ ! -e /tmp/data/jbr-fw.raw ]'
umount /tmp/data

echo "== installed stock system, nothing on the card"
reset stock
run $Z
check "exit 0" [ $RC = 0 ]
check "system, files and kernel correct" installed_ok

echo "== second run over the finished install"
run $Z
check "exit 0" [ $RC = 0 ]
check "still correct" installed_ok
check "no wipe message" eval '! said IMPORTANT'

echo "== samsung-files folder and zip"
mkdir -p /tmp/sf /tmp/sfz
mount -o ro,loop $F/stock.raw /tmp/m
cp /tmp/m/lib/libGAL.so /tmp/sf/anyname; cp /tmp/m/bin/rild /tmp/sf/x
(cd /tmp/m && zip -qr /tmp/sfz/samsung-files.zip etc lib/egl)
umount /tmp/m
reset none /tmp/sf:samsung-files /tmp/sfz/samsung-files.zip:samsung-files.zip
run $Z
check "exit 0" [ $RC = 0 ]
check "system, files and kernel correct" installed_ok

echo "== a file is missing"
reset stock
mount $S /tmp/m; rm /tmp/m/etc/Volume.db; umount /tmp/m
s0=$(sum $S); k0=$(sum $K); run $Z
check "exit 1" [ $RC = 1 ]
check "names the file" said "system/etc/Volume.db"
check "SYSTEM and KERNEL untouched" untouched

echo "== other firmware version"
reset stock
mount $S /tmp/m; head -c 8000 /dev/urandom > /tmp/other.db; cp /tmp/other.db /tmp/m/etc/Volume.db; umount /tmp/m
s0=$(sum $S); k0=$(sum $K); run $Z
check "exit 1" [ $RC = 1 ]
check "names the version problem" said "Other firmware version"
check "SYSTEM and KERNEL untouched" untouched
mount -t vfat $SDV /tmp/m; : > /tmp/m/jbr-accept-other-versions; umount /tmp/m
run $Z
check "with the override file: exit 0" [ $RC = 0 ]
check "with the override file: the user's version is in" installed_ok system/etc/Volume.db "$(sum /tmp/other.db)"

echo "== interrupted while writing the system (installer killed)"
reset stock
printf '#!/w/tools/busybox sh\n/w/tools/busybox head -c 3000000 | /w/tools/busybox dd of="$2" 2>/dev/null\nkill -9 $PPID\n' > /tmp/bad/tools/simg2img
cp $Z /tmp/bad/bad.zip; (cd /tmp/bad && zip -q bad.zip tools/simg2img)
run /tmp/bad/bad.zip
check "killed" [ $RC != 0 ]
check "system really is half written" eval '! installed_ok'
check "staging kept" staging_left
run $Z
check "second run: exit 0" [ $RC = 0 ]
check "second run: all correct" installed_ok
check "second run: staging removed" eval '! staging_left'

echo "== kernel write fails"
reset stock
blockdev --setro $K; run $Z; blockdev --setrw $K
check "exit 1" [ $RC = 1 ]
check "says do not reboot" said "DO NOT REBOOT"
check "staging kept" staging_left
run $Z
check "second run: all correct" installed_ok

echo "== half-written system and no staging: blank files are not taken as another version"
reset free
mount -t vfat $SDV /tmp/m; : > /tmp/m/jbr-accept-other-versions; umount /tmp/m
s0=$(sum $S); run $Z
check "exit 1" [ $RC = 1 ]
check "reported as not found" said "Not found anywhere"
check "SYSTEM untouched" [ "$(sum $S)" = "$s0" ]

echo "== refusals"
reset stock; s0=$(sum $S); k0=$(sum $K)
FAKE_MODEL=GT-I8190; FAKE_DEVICE=golden; run $Z; FAKE_MODEL=GT-I8200; FAKE_DEVICE=goldenve3g
check "other phone refused" eval '[ $RC = 1 ] && said "not a GT-I8200" && untouched'
echo 10 > /tmp/battery/capacity; run $Z; echo 80 > /tmp/battery/capacity
check "low battery refused" eval '[ $RC = 1 ] && said battery && untouched'
printf x > /tmp/bad/boot.img; cp $Z /tmp/bad/corrupt.zip; (cd /tmp/bad && zip -q corrupt.zip boot.img)
run /tmp/bad/corrupt.zip
check "damaged zip refused before writing" eval '[ $RC = 1 ] && said damaged && untouched'

echo "failures: $FAILS"
[ $FAILS = 0 ]
