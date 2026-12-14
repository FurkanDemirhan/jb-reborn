#!/bin/bash
# AOT-compile an APK on the host against the device boot image and write the oat that belongs into /data/dalvik-cache/arm on the phone.
# usage: scripts/art/aot-app.sh APK DEVICE_APK_PATH [FILTER=speed] [OUT=artifacts/aot]   e.g. ... artifacts/scratch/chatgpt-dl/com.openai.chatgpt-1.apk /data/app/com.openai.chatgpt-1.apk balanced
set -e
R=$(cd "$(dirname "$0")/../.." && pwd); cd $R
APK=$1; DEV=$2; F=${3:-speed}; OUT=${4:-artifacts/aot}; mkdir -p $OUT
NAME=$(echo "$DEV" | sed 's#^/##; s#/#@#g')@classes.dex
docker run --rm --platform linux/amd64 -e JBR_COMPILE_INCLUDE -e JBR_COMPILE_EXCLUDE -v jbr-out-art:/out -v $R:/w -w /w jbr-builder bash -c '
ulimit -c 0; true
SYS=/out/target/product/goldenve3g/system; ln -sfn $SYS /system; mkdir -p /tmp/aroot /tmp/adata/dalvik-cache/arm
export ANDROID_ROOT=/system ANDROID_DATA=/tmp/adata
BCP=$(sed -n "s/^ *export BOOTCLASSPATH //p" /w/aosp-art/system/core/rootdir/init.rc | head -1)
time /w/artifacts/art/bin/dex2oat --dex-file=/w/'"$APK"' --dex-location='"$DEV"' --oat-file=/w/'"$OUT/$NAME"' --oat-location=/data/dalvik-cache/arm/'"$NAME"' \
  --instruction-set=arm --instruction-set-features=default --compiler-filter='"$F"' --boot-image=/system/framework/boot.art --runtime-arg -Xbootclasspath:$BCP --runtime-arg -Xnorelocate --runtime-arg -Xms64m --runtime-arg -Xmx1g -j8 --no-include-debug-symbols 2>&1 | tail -15
ls -la /w/'"$OUT/$NAME"'' 
