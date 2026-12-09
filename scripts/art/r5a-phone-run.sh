#!/bin/sh
# ART R5a: push the side-by-side ART bundle to /data/local/tmp/art and run hello.jar with dalvikvm 5.1. No /system change, nothing persistent.
# Usage (host): scripts/art/r5a-phone-run.sh [adb args]     Needs: scripts/art/run-r5a-bundle.sh output in artifacts/art/phone/
ADB="adb $*"; B=$(dirname "$0")/../../artifacts/art/phone; D=/data/local/tmp/art
$ADB shell "rm -rf $D; mkdir -p $D/root/etc $D/root/usr/icu $D/dalvik-cache/arm $D/arm" || exit 1
for f in libjbrnet.so jbr-legacy-net.jar bouncycastle.jar https.jar libart-compiler.so libart.so libjavacore.so libicuuc-jbr.so libicui18n-jbr.so dalvikvm core-libart.jar hello.jar; do $ADB push $B/$f $D/ >/dev/null || exit 1; done
$ADB push $B/core.art $D/arm/ >/dev/null; $ADB push $B/core.oat $D/arm/ >/dev/null   # ART looks for <location dir>/<isa>/<name>
$ADB shell "mkdir -p $D/root/bin"; $ADB push $B/dex2oat $D/root/bin/ >/dev/null; $ADB shell "chmod 755 $D/root/bin/dex2oat"
$ADB shell "ln -s /system/etc/security $D/root/etc/security"
$ADB push $B/icudt53l.dat $D/root/usr/icu/ >/dev/null
$ADB shell "chmod 755 $D/dalvikvm; cd $D; export ANDROID_ROOT=$D/root ANDROID_DATA=$D LD_LIBRARY_PATH=$D; ./dalvikvm -Xbootclasspath:$D/core-libart.jar:$D/jbr-legacy-net.jar:$D/bouncycastle.jar -Ximage:$D/core.art -Xnorelocate -cp ${MAINJAR:-$D/hello.jar} ${MAIN:-Hello} 2>&1; echo exit=\$?" | tee ${LOG:-/tmp/r5a-run.txt}
