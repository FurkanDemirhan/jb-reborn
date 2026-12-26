#!/bin/sh
# Inside the builder (/src = the platform tree, /o = its out volume, /w = output directory with these sources in /w/native):
# libmiditest.so (Ac237Tests) and vulkantest for the device, with the tree's own gcc.
set -e; P=/o/target/product/qemu_arm; L=$P/obj/lib
G=/src/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.6/bin/arm-linux-androideabi-gcc
CF="-march=armv7-a -DANDROID -O2 -Wall -Werror -std=gnu99 -isystem /src/bionic/libc/include -isystem /src/bionic/libc/arch-arm/include -isystem /src/bionic/libc/kernel/common -isystem /src/bionic/libc/kernel/arch-arm -isystem /src/libnativehelper/include/nativehelper"
$G $CF -fPIC -shared -nostdlib $L/crtbegin_so.o /w/native/miditest.c -L$L -lamidi -lc $($G -print-libgcc-file-name) $L/crtend_so.o -Wl,-rpath-link=$L -Wl,--no-undefined -o /w/libmiditest.so
$G $CF -nostdlib $L/crtbegin_dynamic.o /w/native/vulkantest.c -L$L -ldl -lc $($G -print-libgcc-file-name) $L/crtend_android.o -Wl,-dynamic-linker,/system/bin/linker -Wl,-rpath-link=$L -o /w/vulkantest
ls -l /w/libmiditest.so /w/vulkantest
