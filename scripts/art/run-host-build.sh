#!/bin/sh
ulimit -c 0   # NEVER write core files into /w (virtiofs): a crashing ART/dex2oat dumped 150-230 GB cores and filled the disk (2026-12-06)
# run inside the builder: docker run --rm -v $PWD:/w -w /w jbr-builder /w/scripts/art/run-host-build.sh [-j N]
rm -rf /tmp/artsrc && mkdir -p /tmp/artsrc /tmp/artbuild/obj /tmp/artbuild/gen && cp -a /w/ref/android-5.1/art /tmp/artsrc/art && sh /w/scripts/art/patch-art.sh /tmp/artsrc/art
[ -d /w/artifacts/art/obj ] && cp -a /w/artifacts/art/obj/. /tmp/artbuild/obj/ 2>/dev/null
make -k -j${JOBS:-9} -f /w/scripts/art/Makefile.host all > /w/artifacts/logs/art-r1-build.log 2>&1
echo "exit $?"; grep -c "error" /w/artifacts/logs/art-r1-build.log
mkdir -p /w/artifacts/art; cp -r /tmp/artbuild/obj /w/artifacts/art/ 2>/dev/null

ls -la /tmp/artbuild/dex2oat /tmp/artbuild/oatdump 2>&1 | tail -2
mkdir -p /w/artifacts/art/bin; cp /tmp/artbuild/dex2oat /tmp/artbuild/oatdump /w/artifacts/art/bin/ 2>/dev/null
cp /tmp/artbuild/*.link.log /w/artifacts/logs/ 2>/dev/null; rm -rf /w/artifacts/art/obj; cp -a /tmp/artbuild/obj /w/artifacts/art/obj
