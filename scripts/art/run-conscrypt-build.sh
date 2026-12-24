#!/bin/bash
# jbr [sTLS]: libjavacrypto_jbr.so = Android 10 Conscrypt JNI + BoringSSL linked in, every symbol but JNI_OnLoad hidden (the system
# libssl/libcrypto stay untouched and cannot collide). Sources are compiled straight from ref/android-10 (read only).
#   docker run --rm -v $PWD:/w:ro -v $PWD/artifacts/art/arm:/outlib -w /w jbr-builder /w/scripts/art/run-conscrypt-build.sh
set -e
ulimit -c 0
W=${W:-/w}; SHIM=${SHIM:-$W/scripts/art/shim}; MYSHIM=${MYSHIM:-$SHIM}; OUTLIB=${OUTLIB:-/outlib}; O=${O:-/tmp/jcobj}
BS=$W/ref/android-10/external/boringssl; CC_J=$W/ref/android-10/external/conscrypt/common/src/jni
A51=$W/ref/android-5.1; B=$W/aosp-4.2.2/bionic; TC=$A51/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9
G=$TC/bin/arm-linux-androideabi
SYS="-nostdinc -isystem $SHIM/xlocale -isystem $SHIM/bionic -isystem $TC/lib/gcc/arm-linux-androideabi/4.9.x-google/include -isystem $A51/external/libcxx/include -isystem $A51/external/libcxxabi/include -isystem $B/libc/include -isystem $B/libc/arch-arm/include -isystem $B/libc/kernel/common -isystem $B/libc/kernel/arch-arm -isystem $B/libm/include"
F="-O2 -g0 -fPIC -w -fvisibility=hidden -ffunction-sections -fdata-sections -fstack-protector -march=armv7-a -mfloat-abi=softfp -mfpu=vfpv3-d16 -mthumb -DNDEBUG -DANDROID -DHAVE_SYS_UIO_H -D__STDC_FORMAT_MACROS -D__STDC_CONSTANT_MACROS -D__STDC_LIMIT_MACROS -DOPENSSL_SMALL -DBORINGSSL_IMPLEMENTATION -I$BS/src/include -I$BS/src/crypto"
# this libc++ only marks unique_ptr::operator bool explicit for clang: tell it GCC has the feature too
CXXF="-std=gnu++11 -fno-exceptions -fno-rtti -D_USING_LIBCXX -D'__has_feature(x)=__has_feature_##x' -D__has_feature_cxx_explicit_conversions=1 -include $SHIM/jbr_c99_compat.h"
JNIF="-DCONSCRYPT_UNBUNDLED -DJNI_JARJAR_PREFIX=com/android/ -I$CC_J/main/include -I$CC_J/unbundled/include -I$A51/libnativehelper/include -I$A51/libnativehelper/include/nativehelper -I$W/aosp-4.2.2/system/core/include"

# the source lists of Android.bp's libcrypto/libssl (C/C++) plus its linux_arm assembler block
SRCS=$( { sed -n 's/^ *"\(src\/[^"]*\.cc\{0,1\}\)",.*/\1/p; s/^ *"\(err_data\.c\)",.*/\1/p' $BS/sources.bp | grep -v '_test\|^src/tool\|^src/decrepit\|fuzz\|test/\|test_'
         sed -n '/linux_arm: {/,/}/s/^ *"\([^"]*\.S\)",.*/\1/p' $BS/sources.bp | grep -v trampoline; } | awk '!seen[$0]++')
rm -rf $O; mkdir -p $O
: > $O/cmds
for s in $SRCS; do
  o=$O/$(echo $s | tr / _).o
  case $s in
    *.c)  echo "$G-gcc -std=gnu99 $F $SYS -c $BS/$s -o $o" ;;
    *.cc) echo "$G-g++ $CXXF $F $SYS -c $BS/$s -o $o" ;;
    *.S)  echo "$G-gcc $F $SYS -c $BS/$s -o $o" ;;
  esac >> $O/cmds
done
for f in compatibility_close_monitor jniload jniutil native_crypto netutil trace; do
  echo "$G-g++ $CXXF $F $JNIF $SYS -c $CC_J/main/cpp/conscrypt/$f.cc -o $O/jni_$f.o" >> $O/cmds
done
wc -l < $O/cmds
echo "$G-g++ $CXXF $F $SYS -c $MYSHIM/javacrypto_jbr_cxx.cc -o $O/jni_cxx.o" >> $O/cmds
tr '\n' '\0' < $O/cmds | xargs -0 -n1 -P${JOBS:-3} sh -c 'eval "$0" || exit 255'
L=$W/artifacts/art/in
$G-g++ -shared -fuse-ld=bfd -nostdlib -Wl,-soname,libjavacrypto_jbr.so -Wl,--version-script=$MYSHIM/javacrypto_jbr.map -Wl,-Bsymbolic -Wl,--gc-sections -Wl,--no-undefined -Wl,-z,noexecstack -Wl,-z,relro -Wl,-z,now \
  -o $O/libjavacrypto_jbr.so $O/*.o -L$L -l:libc-phone.so -l:libm-phone.so -l:libdl-phone.so -l:liblog-phone.so -l:libstdc++-phone.so -lgcc
$G-strip --strip-unneeded $O/libjavacrypto_jbr.so
cp $O/libjavacrypto_jbr.so $OUTLIB/
ls -l $OUTLIB/libjavacrypto_jbr.so
echo "exported:"; $G-nm -D --defined-only $OUTLIB/libjavacrypto_jbr.so
echo "needed:"; $G-readelf -d $OUTLIB/libjavacrypto_jbr.so | grep NEEDED
echo "undefined:"; $G-nm -D -u $OUTLIB/libjavacrypto_jbr.so | awk '{print $NF}' | tr '\n' ' '; echo
