#!/bin/bash
# Inside jbr-builder (privileged, as build.sh): compile what patches/mainline-kernel.patch touches for the 32-bit product (4.2.2 bionic,
# as on the phone), on top of the check32.sh tree (/work/a32). Prints one line per patched source: compiled or not.
#   docker run --rm --privileged --platform linux/amd64 --cpus 4 -v jbr-a64:/work -v jbr-out-art:/o:ro -v "$PWD:/w:ro" jbr-builder bash /w/scripts/a64/rom/check32-mainline.sh
ulimit -c 0
mkdir -p /work/a32/up /work/a32/wd /work/a32out /aosp32
mountpoint -q /aosp32 || mount -t overlay overlay -o lowerdir=/w/aosp-art,upperdir=/work/a32/up,workdir=/work/a32/wd /aosp32
PATCH="patch -d /aosp32 -p1 -s --no-backup-if-mismatch"; D=/w/scripts/a64/patches
[ -f /work/a32/done ] || { $PATCH < $D/64bit-clean.patch && touch /work/a32/done; } || exit 1
[ -f /work/a32/done-mainline ] || { $PATCH < $D/mainline-kernel.patch && touch /work/a32/done-mainline; } || exit 1
export BUILD_HOST_64bit=1 WITH_HOST_DALVIK=false WITH_DEXPREOPT=false DISABLE_DEXPREOPT=true LC_ALL=C.UTF-8 OUT_DIR=/work/a32out
cd /aosp32 && . build/envsetup.sh >/dev/null 2>&1 && lunch jbr_qemu_arm-eng >/dev/null || exit 1
export ONE_SHOT_MAKEFILE="$(for d in bionic external/compiler-rt external/stlport external/protobuf external/liblzf libnativehelper external/openssl $(sed 's/#.*//' /w/scripts/a64/rom/modules.txt | grep -v -E 'jbr-a64|external/stlport'); do printf '%s ' $d/Android.mk; done)"
P=/work/a32out/target/product/qemu_arm
mkdir -p $OUT_DIR/host/linux-x86/bin; [ -x $OUT_DIR/host/linux-x86/bin/acp ] || cp /work/rom-out/host/linux-x86/bin/acp $OUT_DIR/host/linux-x86/bin/
make -k -j${J:-4} COMPILER_RT_CONFIG_EXTRA_STATIC_LIBRARIES= $(for g in system/lib/libcutils.so system/lib/liblog.so system/bin/logcat system/bin/jbrlogd \
  system/lib/libutils.so system/lib/libandroid_runtime.so system/lib/libandroid_servers.so; do echo $P/$g; done) > /work/a32out/check-mainline.log 2>&1
echo "make rc=$?"
for f in ashmem-dev logd_write logcat jbrlogd SystemClock android_util_EventLog com_android_internal_os_Zygote com_android_server_AlarmManagerService; do
  n=$(find /work/a32out/target -name $f.o | wc -l); echo "$f: $n object(s)"
done
grep -E "(ashmem-dev|logd_write|logcat|jbrlogd|jbr_logsock|SystemClock|EventLog|Zygote|AlarmManagerService)[^:]*:[0-9]+:.*error" /work/a32out/check-mainline.log | head -20
grep -E " error:|No rule to make" /work/a32out/check-mainline.log | cut -c1-200 | head -8
