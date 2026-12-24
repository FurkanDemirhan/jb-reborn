#!/bin/sh
# build base + 4 split APKs in the container -> out/*.apk (test keys). Needs the jbr-out-art volume (read only).
R=$(cd "$(dirname "$0")/../.." && pwd); A=$R/tests/ctxdiff
docker run --rm --platform linux/amd64 -v jbr-out-art:/o:ro -v $R/tools/j1:/opt/j1:ro -v $R/artifacts/fwclasses-art:/cp:ro -v $R/aosp-4.2.2/build/target/product/security:/k:ro -v $A:/a jbr-builder sh -c '
set -e; J=/opt/j1/jdk17-x64/bin; export LD_LIBRARY_PATH=/o/host/linux-x86/lib
AAPT=/o/host/linux-x86/bin/aapt; I=/a/ref-res/framework-res.apk   # Android 10 attribute names (pulled from the reference emulator by run.sh)
[ -f $I ] || { echo "missing ref-res/framework-res.apk: adb -s emulator-5584 pull /system/framework/framework-res.apk"; exit 1; }
rm -rf /a/out /tmp/w; mkdir -p /a/out /tmp/w/gen /tmp/w/classes /tmp/w/dex /tmp/w/fc /tmp/w/fdex
$AAPT package -f -M /a/AndroidManifest.xml -S /a/res -A /a/assets -c en -I $I -J /tmp/w/gen -F /tmp/w/base.apk
$J/javac --release 8 -nowarn -Xlint:none -cp /cp/framework.jar:/cp/core.jar -d /tmp/w/classes $(find /a/src /tmp/w/gen -name "*.java")
D8="$J/java -cp /opt/j1/r8.jar com.android.tools.r8.D8 --min-api 21 --lib /opt/j1/jdk17-x64 --lib /cp/framework.jar --lib /cp/core.jar"
$D8 --output /tmp/w/dex $(find /tmp/w/classes -name "*.class") >/tmp/w/d8.log 2>&1 || { cat /tmp/w/d8.log; exit 1; }
$J/javac --release 8 -nowarn -cp /cp/framework.jar:/cp/core.jar -d /tmp/w/fc $(find /a/feature -name "*.java")
$D8 --output /tmp/w/fdex $(find /tmp/w/fc -name "*.class") >/tmp/w/d8f.log 2>&1 || { cat /tmp/w/d8f.log; exit 1; }
cd /tmp/w/dex; zip -q /tmp/w/base.apk classes.dex; cd /a/java-res; zip -qr /tmp/w/base.apk .
for s in aaa_native bbb_assets ccc_feature; do $AAPT package -f -M /a/split/$s/AndroidManifest.xml -I $I -F /tmp/w/$s.apk; zip -qd /tmp/w/$s.apk resources.arsc >/dev/null 2>&1 || true; done
mkdir -p /tmp/w/n/lib/armeabi-v7a /tmp/w/n/lib/arm64-v8a; echo x >/tmp/w/n/lib/armeabi-v7a/libctx.so; echo x >/tmp/w/n/lib/arm64-v8a/libctx.so; cd /tmp/w/n; zip -qr /tmp/w/aaa_native.apk lib
cd /a/split; zip -qr /tmp/w/bbb_assets.apk assets
cd /tmp/w/fdex; zip -q /tmp/w/ccc_feature.apk classes.dex
$AAPT package -f -M /a/split/config.fr/AndroidManifest.xml -S /a/res -c fr -I $I -F /tmp/w/config.fr.apk
for f in base aaa_native bbb_assets ccc_feature config.fr; do $J/java -jar /o/host/linux-x86/framework/signapk.jar /k/testkey.x509.pem /k/testkey.pk8 /tmp/w/$f.apk /a/out/$f.apk; done
ls -l /a/out
'
