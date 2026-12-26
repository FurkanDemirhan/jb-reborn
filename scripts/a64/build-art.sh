#!/bin/sh
# Host script: ART 5.1 (with scripts/art/patch-art.sh) + libjavacore, ICU, OpenSSL crypto, zlib, expat for arm64 into jbr-a64 (/work/out),
# after scripts/a64/build-userspace.sh. usage: scripts/a64/build-art.sh [make targets]
R=$(cd "$(dirname "$0")/../.." && pwd)
# A64_SUB=DIR: use that directory of volume jbr-a64 as /work (own trees); A64_PAGE16=1: apply patches/page-size.patch (docs/spikes/A64-page16k.md).
V="-v jbr-a64:/work"; [ -z "$A64_SUB" ] || V="--mount type=volume,src=jbr-a64,dst=/work,volume-subpath=$A64_SUB"
exec docker run --rm -i --name jbr-a64-art --cpus ${J:-6} -e J="${J:-6}" -e A64_PAGE16="$A64_PAGE16" $V -v "$R:/w:ro" jbr-builder sh -es -- "$@" <<'IN'
ulimit -c 0
# fresh patched copy only when the patch script or ref changed, so that make can stay incremental
# (art.mk link changes are not tracked by make: remove /work/out/lib/lib{art,icu*,javacore}.so)
S=$(sha256sum /w/scripts/art/patch-art.sh /w/scripts/a64/gen-art-lists.py /w/scripts/a64/patch-art-a64.sh ${A64_PAGE16:+/w/scripts/a64/patches/page-size.patch} 2>/dev/null | sha256sum | cut -c1-16)
[ "$(cat /work/artsrc/stamp 2>/dev/null)" = "$S" ] || {
  rm -rf /work/artsrc /work/out/obj/static/libart_* /work/out/obj/shared/libart* /work/out/obj/exe/dex2oat; mkdir -p /work/artsrc; cp -a /w/ref/android-5.1/art /work/artsrc/art
  sh /w/scripts/art/patch-art.sh /work/artsrc/art
  [ ! -f /w/scripts/a64/patch-art-a64.sh ] || sh /w/scripts/a64/patch-art-a64.sh /work/artsrc/art
  [ -z "$A64_PAGE16" ] || awk '/^diff /{p=index($0," a/art/")>0} p' /w/scripts/a64/patches/page-size.patch | patch -d /work/artsrc -p1 -s --no-backup-if-mismatch || exit 1
  python3 -I /w/scripts/a64/gen-art-lists.py /work/artsrc/art
  echo $S > /work/artsrc/stamp
}
[ -f /work/openssl/Crypto.mk ] || { mkdir -p /work/openssl; tar -C /work/openssl -xzf /w/artifacts/scratch/a64/dl/openssl/openssl.tar.gz; }
/w/scripts/art/fix-libcxx-headers.sh >/dev/null
cd /w/ref/android-5.1
M="bionic/libc/Android.mk bionic/libm/Android.mk bionic/libdl/Android.mk external/libcxx/Android.mk external/libcxxabi/Android.mk system/core/liblog/Android.mk /w/scripts/a64/art.mk"
O=/work/out
T=${*:-"$O/lib/libart.so $O/lib/libart-compiler.so $O/bin/dex2oat $O/bin/oatdump $O/bin/dalvikvm64 $O/lib/libnativehelper.so $O/lib/libjavacore.so $O/lib/libicuuc.so $O/lib/libicui18n.so $O/lib/libcrypto.so $O/lib/libssl.so $O/lib/libz.so $O/lib/libexpat.so"}
make -s -k -j$J -f /w/scripts/a64/mk/build.mk MK=/w/scripts/a64/mk MKFILES="$M" $T > /work/art.log 2>&1 || {
  grep -E "error:|Error |Error:|undefined reference|No rule|\*\*\*" /work/art.log | cut -c1-300 | sort | uniq | head -40; exit 1; }
for l in uc i18n; do cp -p $O/lib/libicu$l.so $O/lib/libicu$l-jbr.so; done
ls -l $O/bin $O/lib/*.so
IN
