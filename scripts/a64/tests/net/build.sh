#!/bin/bash
# Host script: net_test (arm, arm64; static) and nettest-{with,without}.apk (platform test key) -> artifacts/scratch/a64/bb/net/.
# Host tools from the 32-bit build (volume jbr-out-art, read-only), arm64 gcc from volume jbr-a64.
R=$(cd "$(dirname "$0")/../../../.." && pwd); D=$R/artifacts/scratch/a64/bb/net; mkdir -p "$D"
exec docker run --rm -i --name jbr-bb-netbuild --platform linux/amd64 --ulimit core=0 --cpus 2 -v jbr-out-art:/o:ro -v jbr-a64:/work:ro \
  -v "$R:/w:ro" -v "$D:/d" jbr-builder bash -es <<'IN'
S=/w/scripts/a64/tests/net; H=/o/host/linux-x86; export PATH=$H/bin:$PATH LD_LIBRARY_PATH=$H/lib
F="-Os -static -nostdlib -ffreestanding -fno-stack-protector -fno-builtin"
/w/aosp-4.2.2/prebuilts/gcc/linux-x86/arm/arm-eabi-4.6/bin/arm-eabi-gcc $F -march=armv7-a -marm -fomit-frame-pointer $S/net_test.c -o /d/net_test32
/work/gcc/bin/aarch64-linux-android-gcc $F $S/net_test.c -o /d/net_test64
J=/o/target/common/obj/JAVA_LIBRARIES
for v in with without; do
  T=$(mktemp -d); mkdir $T/classes
  javac -nowarn -source 1.6 -target 1.6 -bootclasspath $J/core_intermediates/classes.jar:$J/framework_intermediates/classes.jar -d $T/classes $S/app/src/jbr/nettest/Main.java
  $H/bin/dx --dex --output=$T/classes.dex $T/classes
  cp $S/app/AndroidManifest-$v.xml $T/AndroidManifest.xml
  $H/bin/aapt package -f -M $T/AndroidManifest.xml -I $J/../APPS/framework-res_intermediates/package-export.apk -F $T/u.apk
  (cd $T && $H/bin/aapt add u.apk classes.dex >/dev/null)
  java -jar $H/framework/signapk.jar /w/aosp-art/build/target/product/security/testkey.x509.pem /w/aosp-art/build/target/product/security/testkey.pk8 $T/u.apk /d/nettest-$v.apk
done
ls -l /d
IN
