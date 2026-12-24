#!/bin/sh
# OUTDATED since kernel 3.4.113-jbr1 (2026-12-23): this builds against 3.4.5. Do not just change the version string: build f2fs inside the jbr-dev kernel tree.
# Build f2fs.ko (Linux 3.4.5 donor tree = Koloses/kernel_i8200 fs/f2fs) for the STOCK prebuilt GT-I8200 kernel
# (vermagic "3.4.5-2848715 SMP preempt mod_unload ARMv7", no MODVERSIONS => no CRC check).
# Run inside the builder:  docker run --rm -u 0 -v $PWD:/w -v $PWD/artifacts/device-ref/koloses:/src:ro -w /w jbr-builder /w/scripts/kernel/build-f2fs-module.sh
# (builds in container-local /tmp: virtiofs breaks sed -i / kernel temp files; output -> artifacts/kernel/)
set -e
K=/tmp/ksrc; O=/tmp/f2fs-out; mkdir -p $O /w/artifacts/kernel
CC=/w/aosp-4.2.2/prebuilts/gcc/linux-x86/arm/arm-eabi-4.6/bin/arm-eabi-
cp -a /src $K; make -C $K ARCH=arm mrproper >/dev/null 2>&1 || true
: > $K/.scmversion      # no "+" suffix in vermagic
# KCFLAGS: gcc 4.6 + this Makefile otherwise ends up with -march=armv5t (dmb/ldrex fail to assemble)
M="make -C $K O=$O ARCH=arm CROSS_COMPILE=$CC KCFLAGS=-march=armv7-a"
$M pxa986_golden_rev02_defconfig >/dev/null
cd $O
sed -i 's/^CONFIG_LOCALVERSION=.*/CONFIG_LOCALVERSION="-2848715"/' .config
sed -i 's/^# CONFIG_F2FS_FS is not set/CONFIG_F2FS_FS=m/;s/^CONFIG_F2FS_FS=y/CONFIG_F2FS_FS=m/' .config
grep -q "^CONFIG_F2FS_FS=" .config || echo "CONFIG_F2FS_FS=m" >> .config
for o in CONFIG_F2FS_STAT_FS CONFIG_F2FS_FS_XATTR CONFIG_F2FS_FS_POSIX_ACL CONFIG_F2FS_FS_SECURITY; do grep -q "^$o=" .config || echo "$o=y" >> .config; done
yes "" | $M oldconfig >/dev/null 2>&1 || true
$M modules_prepare >/dev/null 2>&1
$M M=fs/f2fs modules 2>&1 | grep -E "error|Error|LD \[M\]" || true
${CC}strip --strip-debug $O/fs/f2fs/f2fs.ko
cp $O/fs/f2fs/f2fs.ko /w/artifacts/kernel/f2fs.ko
${CC}nm -u /w/artifacts/kernel/f2fs.ko > /w/artifacts/kernel/f2fs.undefined.txt
strings /w/artifacts/kernel/f2fs.ko | grep '^vermagic'
ls -la /w/artifacts/kernel/f2fs.ko
