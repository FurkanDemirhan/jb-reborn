#!/bin/sh
# builds empty.apk (test-key signed) next to this script
R=$(cd "$(dirname "$0")/../../.." && pwd)
exec docker run --rm --platform linux/amd64 -v jbr-out-art:/o:ro -v $R/tools/j1:/opt/j1:ro -v $R/aosp-art/build/target/product/security:/k:ro -v $R/artifacts/stage-sPERF1-tests/empty:/w jbr-builder sh -c '
set -e; J=/opt/j1/jdk17-x64/bin; H=/o/host/linux-x86; export LD_LIBRARY_PATH=$H/lib; C=/o/target/common/obj; mkdir /tmp/c; cd /tmp
$J/javac -J-XX:ActiveProcessorCount=3 -nowarn -source 7 -target 7 -bootclasspath $C/JAVA_LIBRARIES/core_intermediates/classes-full-debug.jar:$C/JAVA_LIBRARIES/framework_intermediates/classes-full-debug.jar -d /tmp/c /w/Main.java
PATH=$J:$PATH $H/bin/dx --dex --output=/tmp/classes.dex /tmp/c
$H/bin/aapt package -f -M /w/AndroidManifest.xml -I $C/APPS/framework-res_intermediates/package-export.apk -F /tmp/u.apk
$H/bin/aapt add -k /tmp/u.apk classes.dex >/dev/null
$J/java -XX:ActiveProcessorCount=3 -jar $H/framework/signapk.jar /k/testkey.x509.pem /k/testkey.pk8 /tmp/u.apk /tmp/s.apk
$H/bin/zipalign -f 4 /tmp/s.apk /w/empty.apk
$H/bin/aapt dump badging /w/empty.apk | head -3'
