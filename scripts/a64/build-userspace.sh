#!/bin/sh
# Host script: bionic 5.1 (linker64, libc, libm, libdl, libc++, liblog) + hello worlds for arm64 into docker volume jbr-a64 (/work/out).
# Needs the toolchain tarball, see docs/spikes/A64-runtime.md. usage: scripts/a64/build-userspace.sh [make targets]
R=$(cd "$(dirname "$0")/../.." && pwd)
exec docker run --rm -i --name jbr-a64-user --cpus 6 -v jbr-a64:/work -v "$R:/w:ro" jbr-builder sh -es -- "$@" <<'IN'
ulimit -c 0
[ -x /work/gcc/bin/aarch64-linux-android-gcc ] || { mkdir -p /work/gcc; tar -C /work/gcc -xzf /w/artifacts/scratch/a64/dl/gcc/gcc.tar.gz; }
/w/scripts/art/fix-libcxx-headers.sh >/dev/null
cd /w/ref/android-5.1
M="bionic/libc/Android.mk bionic/libm/Android.mk bionic/libdl/Android.mk external/libcxx/Android.mk external/libcxxabi/Android.mk system/core/liblog/Android.mk ../../scripts/a64/hello/Android.mk"
T=${*:-"/work/out/bin/linker64 /work/out/lib/libc.so /work/out/lib/libm.so /work/out/lib/libdl.so /work/out/lib/libc++.so /work/out/lib/liblog.so /work/out/lib/libstdc++.so /work/out/bin/hello /work/out/bin/hello_static /work/out/bin/trace"}
make -s -k -j6 -f /w/scripts/a64/mk/build.mk MK=/w/scripts/a64/mk MKFILES="$M" $T > /work/userspace.log 2>&1 || { grep -E "error:|Error |undefined reference|\*\*\*" /work/userspace.log | cut -c1-200 | head -30; exit 1; }
ls -l /work/out/bin /work/out/lib/*.so
IN
