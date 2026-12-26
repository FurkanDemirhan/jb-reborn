#!/bin/sh
# Inside the builder (/w = a directory with this folder as "midiecho", /o = an out volume, /cp = framework classes):
# builds midiecho.apk into /w
set -e; S=/w/midiecho; T=/tmp/b; J=/opt/j1/jdk17-x64/bin; H=/o/host/linux-x86; export LD_LIBRARY_PATH=$H/lib
CP=$(ls /o/target/common/obj/JAVA_LIBRARIES/framework_intermediates/classes.jar):/o/target/common/obj/JAVA_LIBRARIES/core_intermediates/classes.jar
mkdir -p $T/cls; $J/javac --release 8 -nowarn -Xlint:none -cp $CP -d $T/cls $(find $S/src -name '*.java')
(cd $T/cls && $J/jar cf $T/classes.jar .)
$J/java -cp /opt/j1/r8.jar com.android.tools.r8.D8 --min-api 17 --lib /opt/j1/jdk17-x64 --classpath /o/target/common/obj/JAVA_LIBRARIES/framework_intermediates/classes.jar --lib /o/target/common/obj/JAVA_LIBRARIES/core_intermediates/classes.jar --output $T $T/classes.jar
$H/bin/aapt package -f -M $S/AndroidManifest.xml -S $S/res -I /o/target/common/obj/APPS/framework-res_intermediates/package-export.apk -F $T/a.apk
(cd $T && $H/bin/aapt add a.apk classes.dex >/dev/null)
$J/java -jar $H/framework/signapk.jar /keys/testkey.x509.pem /keys/testkey.pk8 $T/a.apk /w/midiecho.apk
