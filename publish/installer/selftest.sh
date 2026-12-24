#!/bin/sh
# Self-test of the installer: its real logic against fake partitions (loop devices over files) in containers.
# usage: publish/installer/selftest.sh     (needs docker image jbr-builder, node, python3; a privileged container for loop mounts)
# The two tools in the test zip are host builds of the same sources (busybox with the phone build's configuration).
set -e
H=$(cd "$(dirname "$0")" && pwd)
R=$(cd "$H/../.." && pwd)
W=$R/artifacts/stage-sREC/selftest
mkdir -p "$W/tools" "$W/fx"
[ -f "$R/artifacts/stage-sREC/bb/busybox.config" ] || { echo "run scripts/recovery/build-jbr-recovery-v3.sh first"; exit 1; }
box() { docker run --rm --platform linux/amd64 --cpus 3 -v "$R/aosp-4.2.2:/src:ro" -v "$R/overlay/recovery:/ov:ro" \
    -v "$H:/inst:ro" -v "$W:/w" -v "$R/artifacts/stage-sREC/bb/busybox.config:/bb.config:ro" "$@"; }

if [ ! -x "$W/tools/busybox" ] || [ ! -x "$W/tools/simg2img" ] || [ "$R/overlay/recovery/simg2img.c" -nt "$W/tools/simg2img" ]; then
    box jbr-builder bash -c '
        set -e; mkdir -p /tmp/b; tar -C /src/external --exclude="sed??????" --exclude="*.o" --exclude="busybox_unstripped*" -cf - busybox | tar -C /tmp/b -xf -
        cd /tmp/b/busybox; make mrproper >/dev/null 2>&1 || true
        sed -i "s/st_\([amc]\)time_nsec/st_\1tim.tv_nsec/g" coreutils/stat.c    # glibc names (the tree has the bionic ones)
        cp /bb.config .config; sed -i "/CONFIG_MKFS_VFAT/d" .config; echo CONFIG_MKFS_VFAT=y >> .config    # only the test needs mkfs.vfat
        yes "" | make oldconfig >/dev/null
        make -j3 >/w/host-busybox.log 2>&1 || { tail -30 /w/host-busybox.log; exit 1; }
        cp busybox /w/tools/busybox
        gcc -O2 -static -std=gnu99 -Wall -o /w/tools/simg2img /ov/simg2img.c'
fi

box --privileged jbr-builder bash /inst/selftest-run.sh fixtures
# the zip is built by the real make-installer.sh, on the host
TOOLS="$W/tools" "$H/make-installer.sh" "$W/fx/free.img" "$W/fx/samsung-files.txt" "$W/fx/boot.img" "$W/fx/installer.zip"
# it must refuse an image that still holds the files
if TOOLS="$W/tools" "$H/make-installer.sh" "$W/fx/stock.img" "$W/fx/samsung-files.txt" "$W/fx/boot.img" "$W/fx/bad.zip" 2>/dev/null; then
    echo "FAIL: make-installer accepted an unblanked image"; exit 1
fi
echo "PASS: make-installer refuses an unblanked image"
box --privileged jbr-builder bash /inst/selftest-run.sh cases
