#!/bin/bash
# Host script: the 32-bit (phone-type, jbr_qemu_arm) libbinder, servicemanager, servicemanager8, binder_test and
# libandroid_runtime with patches/binder-both.patch and net-permission.patch -> artifacts/scratch/a64/bb/out32-files/.
# Needs a private copy of the 32-bit build output in volume jbr-a64 at /work/bb/out32 (aosp-art and jbr-out-art are only read):
#   docker run --rm --platform linux/amd64 -v jbr-out-art:/s:ro -v jbr-a64:/work jbr-builder sh -c 'mkdir -p /work/bb/out32 &&
#     cd /s && tar --exclude=./target/product/goldenve3g --exclude=./target/product/generic --exclude="./target/product/qemu_arm/*.img*" -cf - . | tar -C /work/bb/out32 -xpf -'
# Delete /work/bb when done (about 16 GB).
R=$(cd "$(dirname "$0")/../../.." && pwd); D=$R/artifacts/scratch/a64/bb/${FILES:-out32-files}; mkdir -p "$D"
exec docker run --rm -i --name jbr-bb-build32 --privileged --platform linux/amd64 --ulimit core=0 --cpus ${J:-4} ${PATCHES+-e PATCHES="$PATCHES"} \
  -v jbr-a64:/work -v "$R:/w:ro" -v "$D:/files" jbr-builder bash -s <<'IN'
ulimit -c 0
rm -rf /work/bb/up /work/bb/wd; mkdir -p /work/bb/up /work/bb/wd /aosp32
mount -t overlay overlay -o lowerdir=/w/aosp-art,upperdir=/work/bb/up,workdir=/work/bb/wd /aosp32 || exit 1
for p in ${PATCHES-binder-both net-permission}; do   # PATCHES="" = the tree as it is (the "before" of the benchmark)
  patch -d /aosp32 -p1 -s --no-backup-if-mismatch < /w/scripts/a64/patches/$p.patch || exit 1
done
# make compares times: every file any of the patches touches counts as new, patched this time or not
sed -n 's|^+++ b/\([^[:space:]]*\).*|\1|p' /w/scripts/a64/patches/{binder-both,net-permission,servicemanager-wait}.patch | (cd /aosp32 && xargs touch)
mkdir -p /aosp32/bbtest && cp /w/scripts/a64/tests/binder/* /aosp32/bbtest/
export BUILD_HOST_64bit=1 WITH_HOST_DALVIK=false LC_ALL=C.UTF-8 OUT_DIR=/work/bb/out32
cd /aosp32 && . /w/scripts/jbr-env && . build/envsetup.sh >/dev/null 2>&1 && lunch jbr_qemu_arm-eng >/dev/null || exit 1
export ONE_SHOT_MAKEFILE="frameworks/native/libs/binder/Android.mk frameworks/base/cmds/servicemanager/Android.mk frameworks/base/core/jni/Android.mk bbtest/Android.mk"
P=$OUT_DIR/target/product/qemu_arm
# core/jni/Android.mk is normally included by frameworks/base/Android.mk's tree walk
make -k -j${J:-4} $P/system/lib/libbinder.so $P/system/bin/servicemanager $P/system/bin/servicemanager8 $P/system/bin/binder_test \
  $P/system/lib/libandroid_runtime.so > /files/build.log 2>&1
rc=$?; echo "make rc=$rc"; grep -E "error:|No rule|\*\*\*" /files/build.log | cut -c1-250 | head -20
for f in lib/libbinder.so bin/servicemanager bin/servicemanager8 bin/binder_test lib/libandroid_runtime.so; do
  [ -f $P/system/$f ] && cp $P/system/$f /files/ && ls -l $P/system/$f
done
exit $rc
IN
