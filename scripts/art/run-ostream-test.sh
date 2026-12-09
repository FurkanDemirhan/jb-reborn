#!/bin/sh
ulimit -c 0
rm -rf /tmp/artbuild && mkdir -p /tmp/artbuild/tobj
/w/scripts/art/fix-libcxx-headers.sh
M=/w/scripts/art/Makefile.target
T=$(grep -oE '^\$\(OUT\)/(cx|ca|sb|sc)/[^:]+' $M | sed 's#\$(OUT)#/tmp/artbuild/tobj#' | tr '\n' ' ')
make -k -j9 -f $M $T > /w/artifacts/logs/ostream-test-build.log 2>&1; echo "libc++ make exit $?"
CXXF=$(grep '^CXXFLAGS=' $M | sed 's/^CXXFLAGS=//')
SYS=$(grep -oE "^SYS ?=.*" $M | head -1)
eval "/w/ref/android-5.1/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9/bin/arm-linux-androideabi-g++ $CXXF -fno-access-control -frtti -c /w/scripts/art/shim/ostream-test.cc -o /tmp/artbuild/t.o" 2>&1 | head -20
/w/ref/android-5.1/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9/bin/arm-linux-androideabi-g++ -fuse-ld=bfd -nostdlib -Bdynamic -Wl,-dynamic-linker,/system/bin/linker -Wl,--allow-multiple-definition -o /w/artifacts/art/phone/ostream-test /out/target/product/goldenve3g/obj/lib/crtbegin_dynamic.o /tmp/artbuild/t.o $(ls /tmp/artbuild/tobj/cx/*.o /tmp/artbuild/tobj/ca/*.o) /tmp/artbuild/tobj/sb/abi_stub.cc.o /tmp/artbuild/tobj/sc/compat64.c.o -L/w/artifacts/art/in -l:libc-phone.so -l:libm-phone.so -l:libdl-phone.so -Wl,--unresolved-symbols=ignore-all -lgcc /out/target/product/goldenve3g/obj/lib/crtend_android.o 2>&1 | head
ls -la /w/artifacts/art/phone/ostream-test
