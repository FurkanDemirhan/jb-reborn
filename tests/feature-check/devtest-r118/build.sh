#!/bin/sh
R=/Volumes/Android-Source; A=/Volumes/Android-Source/artifacts/devtest-r118
docker run --rm --platform linux/amd64 -v jbr-out-art:/o:ro -v $R/tools/j1:/opt/j1:ro -v $R/artifacts/fwclasses-art:/cp:ro -v $R/aosp-4.2.2/build/target/product/security:/k:ro -v $A:/a jbr-builder sh -c '
set -e; J=/opt/j1/jdk17-x64/bin; rm -rf /a/out; mkdir -p /a/out/classes /a/out/gen
AAPT=/o/host/linux-x86/bin/aapt; export LD_LIBRARY_PATH=/o/host/linux-x86/lib
$AAPT package -f -M /a/AndroidManifest.xml -S /a/res -A /a/assets -I /o/target/common/obj/APPS/framework-res_intermediates/package-export.apk -J /a/out/gen -F /a/out/u.apk
$J/javac --release 8 -nowarn -Xlint:none -cp /cp/framework.jar:/cp/core.jar -d /a/out/classes $(find /a/src /a/out/gen -name "*.java")
$J/jar cf /a/out/c.jar -C /a/out/classes .
$J/java -cp /opt/j1/r8.jar com.android.tools.r8.D8 --min-api 17 --lib /opt/j1/jdk17-x64 --lib /cp/framework.jar --lib /cp/core.jar --output /a/out/ /a/out/c.jar 2>&1 | head -5
cd /a/out; cp u.apk z.apk; python3 /a/patch.py u.apk /tmp/a11y.xml; mkdir -p /tmp/p/res/xml; cp /tmp/a11y.xml /tmp/p/res/xml/; $AAPT remove z.apk res/xml/a11y.xml >/dev/null; (cd /tmp/p && $AAPT add /a/out/z.apk res/xml/a11y.xml >/dev/null); $AAPT add z.apk classes.dex >/dev/null
$J/java -jar /o/host/linux-x86/framework/signapk.jar /k/testkey.x509.pem /k/testkey.pk8 z.apk app.apk
'
