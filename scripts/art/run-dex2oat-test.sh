#!/bin/sh
ulimit -c 0   # NEVER write core files into /w (virtiofs): a crashing ART/dex2oat dumped 150-230 GB cores and filled the disk (2026-12-06)
echo 1 > /proc/sys/vm/overcommit_memory
mkdir -p /tmp/aroot/framework /tmp/adata/dalvik-cache/arm
export ANDROID_ROOT=/tmp/aroot ANDROID_DATA=/tmp/adata
timeout -s KILL 600 /w/artifacts/art/bin/dex2oat --dex-file=/w/artifacts/art/in/core-libart.jar --oat-file=/w/artifacts/art/out/core.oat --instruction-set=arm --image=/w/artifacts/art/out/core.art --base=0x60000000 --runtime-arg -Xbootclasspath:/w/artifacts/art/in/core-libart.jar --runtime-arg -verbose:startup --runtime-arg -Xmx256m --runtime-arg -Xms32m -j1 > /w/artifacts/logs/dex2oat-run.log 2>&1
echo "exit $?" >> /w/artifacts/logs/dex2oat-run.log
