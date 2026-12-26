#!/bin/bash
# Inside the container, after setup.sh: build the native modules of the arm64 system with the 4.2.2 build system.
# usage: inner-build.sh [make args]   (default: the module names in goals.txt)   J=jobs
ulimit -c 0
export BUILD_HOST_64bit=1 WITH_HOST_DALVIK=false WITH_DEXPREOPT=false DISABLE_DEXPREOPT=true LC_ALL=C.UTF-8 OUT_DIR=${OUT_DIR:-/work/rom-out}
# host acp is not built here: copied from the 32-bit build (see docs/spikes/A64-boot.md)
mkdir -p $OUT_DIR/host/linux-x86/bin; [ -x $OUT_DIR/host/linux-x86/bin/acp ] || cp /work/rom-out/host/linux-x86/bin/acp $OUT_DIR/host/linux-x86/bin/
MODS=$(sed 's/#.*//' /w/scripts/a64/rom/modules.txt)
cd /aosp && . build/envsetup.sh >/dev/null 2>&1 && lunch jbr_qemu_arm64-eng >/dev/null || exit 1
export ONE_SHOT_MAKEFILE="$(for d in $MODS; do printf '%s ' $d/Android.mk; done)"
GOALS=$(sed 's/#.*//' /w/scripts/a64/rom/goals.txt)
[ $# -gt 0 ] || set -- $(for g in $GOALS; do echo $OUT_DIR/target/product/qemu_arm64/$g; done)
make -k -j${J:-4} "$@" > $OUT_DIR/build.log 2>&1
rc=$?
grep -E " error:|Error [0-9]|: undefined reference|No rule to make|\*\*\*" $OUT_DIR/build.log | cut -c1-250 | head -${H:-30}
python3 /w/scripts/a64/rom/truncation.py $OUT_DIR/build.log /aosp || rc=1
echo "make rc=$rc"; exit $rc
