#!/bin/sh
# Host script: boot class path jars, ICU data, tzdata and bench.jar -> jbr-a64 /work/sysroot (copied into the initramfs by run-vm.sh).
# The boot jars come from the ROM build (jbr-out-art, read-only). Also leaves artifacts/scratch/a64/out/bench.jar for the 32-bit comparison. 
R=$(cd "$(dirname "$0")/../.." && pwd)
exec docker run --rm -i --name jbr-a64-sysroot -v jbr-a64:/work -v jbr-out-art:/out:ro -v "$R:/w:ro" -v "$R/artifacts/scratch/a64/out:/o" jbr-builder sh -es <<'IN'
S=/work/sysroot; rm -rf $S; mkdir -p $S/system/framework $S/system/usr/icu $S/system/usr/share/zoneinfo $S/data/local
# the ROM's own boot jars (core.jar with the Java 8 library, dex 037): patch-art.sh A36 hard-codes its String/Class vtable sizes
for j in core jbr-legacy-net bouncycastle; do cp /out/target/product/qemu_arm/system/framework/$j.jar $S/system/framework/; done
cp /w/ref/android-5.1/external/icu/icu4c/source/stubdata/icudt53l.dat $S/system/usr/icu/
cp /w/ref/android-5.1/bionic/libc/zoneinfo/tzdata $S/system/usr/share/zoneinfo/
mkdir -p /tmp/c; javac -nowarn -source 1.7 -target 1.7 -bootclasspath /w/artifacts/art/in/core-libart-classes.jar -d /tmp/c /w/scripts/a64/bench/Bench.java
/out/host/linux-x86/bin/dx --dex --output=$S/data/local/bench.jar /tmp/c
cp $S/data/local/bench.jar /o/bench.jar
ls -lR $S | grep -v "^d\|^total" 
IN
