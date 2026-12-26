#!/bin/sh
# Inside the builder (privileged): overlay copy of aosp-art at /aosp with the arm64 target added. aosp-art is the read-only lower layer,
# changes land in jbr-a64 /work/rom/up. bionic/ is hidden by mounting a copy of the 5.1 headers over it. For a fresh tree use another $A.
set -e
W=/w/scripts/a64; A=${A:-/work/rom}
mkdir -p $A/up $A/wd $A/bionic /aosp
mountpoint -q /aosp || mount -t overlay overlay -o lowerdir=/w/aosp-art,upperdir=$A/up,workdir=$A/wd /aosp
if [ ! -f $A/done ]; then
  cp -a /w/ref/android-5.1/bionic/. $A/bionic/
  # protocol 8 aware binder.h of our tree (the 4.2.2 libbinder is written against it)
  mkdir -p $A/pf $A/pfinc && cp -a /w/ref/android-5.1/system/core/libpixelflinger/. $A/pf/ && cp $W/rom/pixelflinger/Android.mk $A/pf/
  cp -a /w/ref/android-5.1/system/core/include/private/pixelflinger/. $A/pfinc/
  cp /w/aosp-art/bionic/libc/kernel/common/linux/binder.h /w/aosp-art/bionic/libc/kernel/common/linux/binder_ipc64.h $A/bionic/libc/kernel/uapi/linux/
fi
mountpoint -q /aosp/bionic || mount --bind $A/bionic /aosp/bionic
# 5.1 pixelflinger and its private headers
mountpoint -q /aosp/system/core/libpixelflinger || mount --bind $A/pf /aosp/system/core/libpixelflinger
mountpoint -q /aosp/system/core/include/private/pixelflinger || mount --bind $A/pfinc /aosp/system/core/include/private/pixelflinger
# 5.1 OpenSSL headers: the 4.2.2 opensslconf.h is 32-bit
mountpoint -q /aosp/external/openssl/include || mount --bind /work/openssl/include /aosp/external/openssl/include
cp -a $W/rom/tree/. /aosp/
cp /w/scripts/art/shim/jbrnet_*.cpp /aosp/jbr-a64/jbrnet/
mkdir -p /aosp/build/core/combo/include/arch/linux-arm64
sed 's/#define ARCH_ARM\b.*/\/* arm64 *\//; s/android-arm"/android-arm64"/' /aosp/build/core/combo/include/arch/linux-arm/AndroidConfig.h > /aosp/build/core/combo/include/arch/linux-arm64/AndroidConfig.h
L=/aosp/jbr-a64/lib; mkdir -p $L
O=/work/out
for f in $O/lib/libc.so $O/lib/libm.so $O/lib/libdl.so $O/lib/libstdc++.so $O/lib/libc++.so $O/lib/libnativehelper.so $O/lib/libcrypto.so $O/lib/libssl.so $O/lib/libc.a $O/lib/crtbegin_so.o $O/lib/crtend_so.o \
  $O/lib/crtbegin_static.o $O/lib/crtbegin_dynamic.o $O/lib/crtend_android.o $O/bin/linker64; do cp -p $f $L/; done
[ -f $L/libm.a ] || /work/gcc/bin/aarch64-linux-android-ar crsP $L/libm.a $(find $O/obj/shared/libm $O/obj/static/libm -name '*.o' 2>/dev/null)
if [ ! -f $A/done ]; then
  for p in $W/patches/64bit-clean.patch $W/rom/arm64.patch; do [ ! -s $p ] || patch -d /aosp -p1 --no-backup-if-mismatch -s < $p; done
  touch $A/done
fi
# kernels without ashmem, logger and alarm (mainline): run-time fallbacks, own marker so that an existing tree gets them too
[ -f $A/done-mainline ] || { patch -d /aosp -p1 --no-backup-if-mismatch -s < $W/patches/mainline-kernel.patch; touch $A/done-mainline; }
# host libcutils compiles bionic's dlmalloc stubs against glibc: keep the 4.2.2 private header
cp /w/aosp-art/bionic/libc/bionic/dlmalloc.h /aosp/bionic/libc/bionic/dlmalloc.h
# kernel headers 5.1 no longer ships (android_pmem.h, ...): 4.2.2's, searched last
mkdir -p /aosp/jbr-a64/kheaders && cp -a /w/aosp-art/bionic/libc/kernel/common/. /aosp/jbr-a64/kheaders/
# the converted C++ (scripts/a64/rom/java.sh), as a diff so that the patches above survive
cp $W/jbr_jlong.h /aosp/jbr-a64/kheaders/
C=/w/artifacts/scratch/a64/m4/copy
if [ -s $C/converted-cxx.txt ]; then
  # every C++ source the converter or hand-all.py changed; $A/converted lists what this tree already has
  touch $A/converted
  for f in $(cd $C && find . -type f \( -name '*.cpp' -o -name '*.cc' -o -name '*.c' \) ! -path './out*' | sed 's|^\./||'); do
    cmp -s /w/aosp-art/$f $C/$f && continue
    grep -qx "$f" $A/converted && continue
    diff -u /w/aosp-art/$f $C/$f > /tmp/conv.diff || patch -s --no-backup-if-mismatch /aosp/$f < /tmp/conv.diff
    echo "$f" >> $A/converted
  done
fi
python3 $W/rom/hand-native.py /aosp
