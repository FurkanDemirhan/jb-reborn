#!/bin/bash
# Inside the container: compile the files of 64bit-clean.patch for the 32-bit product (own overlay with only that patch), module outputs only.
ulimit -c 0
mkdir -p /work/a32/up /work/a32/wd /work/a32out /aosp32
mountpoint -q /aosp32 || mount -t overlay overlay -o lowerdir=/w/aosp-art,upperdir=/work/a32/up,workdir=/work/a32/wd /aosp32
[ -f /work/a32/done ] || { patch -d /aosp32 -p1 -s < /w/scripts/a64/patches/64bit-clean.patch && touch /work/a32/done; }
# check tree only: without libhardware_legacy (needs wpa_supplicant) and without compiler-rt (needs a host clang build)
sed -i 's/^LOCAL_SHARED_LIBRARIES += libhardware_legacy$/#&/; s/^LOCAL_CFLAGS += -DWITH_LIB_HARDWARE$/#&/' /aosp32/system/core/libpixelflinger/Android.mk
export BUILD_HOST_64bit=1 WITH_HOST_DALVIK=false WITH_DEXPREOPT=false DISABLE_DEXPREOPT=true LC_ALL=C.UTF-8 OUT_DIR=/work/a32out
cd /aosp32 && . build/envsetup.sh >/dev/null 2>&1 && lunch jbr_qemu_arm-eng >/dev/null || exit 1
export ONE_SHOT_MAKEFILE="$(for d in bionic external/compiler-rt external/stlport external/protobuf external/liblzf libnativehelper external/openssl $(sed 's/#.*//' /w/scripts/a64/rom/modules.txt | grep -v -E 'jbr-a64|external/stlport'); do printf '%s ' $d/Android.mk; done)"
P=/work/a32out/target/product/qemu_arm
# module outputs (objects alone would get no compiler variables from the build system)
mkdir -p $OUT_DIR/host/linux-x86/bin; [ -x $OUT_DIR/host/linux-x86/bin/acp ] || cp /work/rom-out/host/linux-x86/bin/acp $OUT_DIR/host/linux-x86/bin/
G="$(for g in $(sed 's/#.*//' /w/scripts/a64/rom/goals.txt); do case $g in system/bin/linker64|system/bin/wintest|system/lib/libskia.so) ;; *) echo $P/$g;; esac; done)"
make -k -j${J:-4} COMPILER_RT_CONFIG_EXTRA_STATIC_LIBRARIES= $G > /work/a32out/check.log 2>&1
rc=$?
grep -E " error:|Error [0-9]|No rule to make|\*\*\*" /work/a32out/check.log | cut -c1-200 | head -15
ls $G 2>/dev/null | wc -l; echo $G | wc -w; echo "make rc=$rc"
