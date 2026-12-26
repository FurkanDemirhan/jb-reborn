#!/bin/sh
# Host script: bionic 5.1 (linker64, libc, libm, libdl, libc++, liblog) + hello worlds for arm64 into docker volume jbr-a64 (/work/out).
# Needs the toolchain tarball, see docs/spikes/A64-runtime.md. usage: scripts/a64/build-userspace.sh [make targets]
R=$(cd "$(dirname "$0")/../.." && pwd)
# A64_SUB=DIR: use that directory of volume jbr-a64 as /work (own trees); A64_PAGE16=1: apply patches/page-size.patch (docs/spikes/A64-page16k.md).
V="-v jbr-a64:/work"; [ -z "$A64_SUB" ] || V="--mount type=volume,src=jbr-a64,dst=/work,volume-subpath=$A64_SUB"
exec docker run --rm -i --name jbr-a64-user --cpus ${J:-6} -e J="${J:-6}" -e A64_PAGE16="$A64_PAGE16" $V -v "$R:/w:ro" jbr-builder sh -es -- "$@" <<'IN'
ulimit -c 0
[ -x /work/gcc/bin/aarch64-linux-android-gcc ] || { mkdir -p /work/gcc; tar -C /work/gcc -xzf /w/artifacts/scratch/a64/dl/gcc/gcc.tar.gz; }
/w/scripts/art/fix-libcxx-headers.sh >/dev/null
# the tree as ref has it, except a patched copy of bionic (cp -a keeps the times: make rebuilds only what the patch touches)
rm -rf /work/tree; mkdir -p /work/tree; for d in /w/ref/android-5.1/*; do ln -s $d /work/tree/; done
rm /work/tree/bionic; cp -a /w/ref/android-5.1/bionic /work/tree/bionic
python3 -I /w/scripts/a64/patch-bionic-a64.py /work/tree/bionic
[ -z "$A64_PAGE16" ] || awk '/^diff /{p=index($0," a/bionic/")>0} p' /w/scripts/a64/patches/page-size.patch | patch -d /work/tree -p1 -s --no-backup-if-mismatch
rm -rf /work/out/obj/linker /work/out/bin/linker64   # the shim does not track linker.h
cd /work/tree
M="bionic/libc/Android.mk bionic/libm/Android.mk bionic/libdl/Android.mk external/libcxx/Android.mk external/libcxxabi/Android.mk system/core/liblog/Android.mk /w/scripts/a64/hello/Android.mk"
T=${*:-"/work/out/bin/linker64 /work/out/lib/libc.so /work/out/lib/libm.so /work/out/lib/libdl.so /work/out/lib/libc++.so /work/out/lib/liblog.so /work/out/lib/libstdc++.so /work/out/bin/hello /work/out/bin/hello_static /work/out/bin/trace"}
make -s -k -j$J -f /w/scripts/a64/mk/build.mk MK=/w/scripts/a64/mk MKFILES="$M" $T > /work/userspace.log 2>&1 || { grep -E "error:|Error |undefined reference|\*\*\*" /work/userspace.log | cut -c1-200 | head -30; exit 1; }
ls -l /work/out/bin /work/out/lib/*.so
IN
