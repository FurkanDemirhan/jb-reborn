#!/bin/sh
# compile-check every .c in scripts/art/libc-compat/src with the 4.2.2 bionic headers and the 4.6 ARM toolchain (what the real build uses); prints errors only
R=$(cd "$(dirname "$0")/../../.." && pwd)
docker run --rm --platform linux/amd64 -v $R:/w -v $R/aosp-art/prebuilts:/p -v $R/aosp-art/bionic:/b jbr-builder sh -c '
CC=/p/gcc/linux-x86/arm/arm-linux-androideabi-4.6/bin/arm-linux-androideabi-gcc; cd /w/scripts/art/libc-compat/src
for f in ${@:-*.c}; do $CC -c -std=gnu99 -O1 -marm -march=armv7-a -Wall -Wno-unused-function -fno-builtin -I/b/libc/include -I/b/libc/arch-arm/include -I/b/libc/kernel/common -I/b/libc/kernel/arch-arm -I/b/libm/include -I/b/libm/include/arm $f -o /tmp/x.o 2>&1 | grep -E "error|warning: (implicit|incompatible)" | sed "s#^#$f: #" | head -${LIMIT:-12}; done' sh "$@"
