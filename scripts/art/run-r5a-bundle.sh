#!/bin/sh
# ART R5a: build the on-phone test bundle. Boot image is compiled with the DEVICE paths (/data/local/tmp/art/...) so ART on the phone finds
# core-libart.jar where the image says it is. Run: docker run --rm --privileged -v $PWD:/w -v jbr-out-device:/out:ro -w /w jbr-builder /w/scripts/art/run-r5a-bundle.sh
ulimit -c 0
echo 1 > /proc/sys/vm/overcommit_memory
D=/data/local/tmp/art; B=/w/artifacts/art; P=$B/phone
mkdir -p $D /tmp/aroot/framework /tmp/adata/dalvik-cache/arm $P
cp /w/artifacts/fwjars/bouncycastle.jar $D/bouncycastle.jar; cp $B/in/core-libart.jar $D/core-libart.jar; cp $B/in/jbr-legacy-net.jar $D/jbr-legacy-net.jar
# hello.jar (dex 035) with the 4.2.2 javac/dx
mkdir -p /tmp/hello/classes
javac -nowarn -source 1.7 -target 1.7 -bootclasspath /w/artifacts/scratch/cp/core.jar -d /tmp/hello/classes $B/hello/Hello.java 2>&1 | grep -v warning
/out/host/linux-x86/bin/dx --dex --output=$P/hello.jar /tmp/hello/classes 2>&1 | tail -3
export ANDROID_ROOT=/tmp/aroot ANDROID_DATA=/tmp/adata
timeout -s KILL 900 $B/bin/dex2oat --dex-file=$D/core-libart.jar --dex-location=$D/core-libart.jar --dex-file=$D/jbr-legacy-net.jar --dex-location=$D/jbr-legacy-net.jar --dex-file=$D/bouncycastle.jar --dex-location=$D/bouncycastle.jar --oat-file=$P/core.oat --oat-location=$D/core.oat --instruction-set=arm --image=$P/core.art --base=0x60000000 --runtime-arg -Xbootclasspath:$D/core-libart.jar:$D/jbr-legacy-net.jar:$D/bouncycastle.jar --runtime-arg -Xmx256m --runtime-arg -Xms32m -j1 > /w/artifacts/logs/r5a-dex2oat.log 2>&1
echo "dex2oat exit $?"
cp $B/arm/libart-compiler.so $B/arm/dex2oat $B/arm/libart.so $B/arm/libjavacore.so $B/arm/libicuuc-jbr.so $B/arm/libicui18n-jbr.so $B/arm/dalvikvm $B/arm/icudt53l.dat $P/
cp /w/artifacts/fwjars/bouncycastle.jar $B/in/core-libart.jar $B/in/jbr-legacy-net.jar $B/arm/libjbrnet.so $P/
ls -la $P
# R5b stress test (dex 035 jar)
mkdir -p /tmp/stress/classes
javac -nowarn -source 1.7 -target 1.7 -bootclasspath /w/artifacts/scratch/cp/core.jar -d /tmp/stress/classes $B/hello/Stress.java 2>&1 | grep -v warning
/out/host/linux-x86/bin/dx --dex --output=$P/stress.jar /tmp/stress/classes 2>&1 | tail -3
javac -nowarn -source 1.7 -target 1.7 -bootclasspath /w/artifacts/scratch/cp/core.jar -d /tmp/hello/classes $B/hello/Https.java 2>&1 | grep -v warning
/out/host/linux-x86/bin/dx --dex --output=$P/https.jar /tmp/hello/classes 2>&1 | tail -3
