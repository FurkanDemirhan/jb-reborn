#!/bin/sh
# ART R4 (first half): build Android 5.1's libcore (core-libart) as a dex jar with the builder's javac 1.7 + dx, so the host dex2oat has a boot
# class path that matches ART 5.1 (our 4.2.2 core.jar lacks java.lang.DexCache etc.).  Run: docker run --rm -v $PWD:/w -v jbr-out-device:/out:ro -w /w jbr-builder /w/scripts/art/build-core-libart.sh
L=/w/ref/android-5.1/libcore
O=/tmp/corelibart; rm -rf $O; mkdir -p $O/classes
EXTRA="$L/dex/src/main/java $L/xml/src/main/java $L/json/src/main/java"
SP=$L/luni/src/main/java:$L/dalvik/src/main/java:$L/libart/src/main/java
for e in $EXTRA; do [ -d $e ] && SP=$SP:$e; done
find $L/luni/src/main/java $L/dalvik/src/main/java $L/libart/src/main/java $EXTRA -name '*.java' > $O/list.txt
# jbr [A05]: patched copies of two 5.1 files: URL.java uses the legacy libcore.net.http handlers (jbr-legacy-net.jar) instead of okhttp, security.properties lists the
# legacy JSSE/cert providers instead of conscrypt; plus every non-java resource of the libcore trees (security.properties, logging.properties, ...), packed into the jars.
mkdir -p $O/p/java/net $O/res
sed 's/com\.android\.okhttp\.Http/libcore.net.http.Http/' $L/luni/src/main/java/java/net/URL.java > $O/p/java/net/URL.java
grep -v "/java/net/URL.java$" $O/list.txt > $O/list2.txt && echo $O/p/java/net/URL.java >> $O/list2.txt && mv $O/list2.txt $O/list.txt
for d in luni libart dalvik; do (cd $L/$d/src/main/java && find . -type f ! -name '*.java' ! -name '*.html' ! -name 'README*' | cpio -pdm $O/res 2>/dev/null); done
cp /w/aosp-art/libcore/luni/src/main/java/java/security/security.properties $O/res/java/security/security.properties   # 4.2.2 provider list = the legacy jsse/cert providers
# generated sources used by luni (CharsetNames etc.) are plain java files in 5.1; text of the list size:
wc -l $O/list.txt
mkdir -p $O/empty && cd $O/empty && jar cf ../empty.jar -C /tmp . 2>/dev/null; rm -f /tmp/dummy
cd $O
javac -J-Xmx2g -nowarn -source 1.7 -target 1.7 -encoding UTF-8 -bootclasspath $O/empty.jar -Xmaxerrs 3000 -sourcepath $SP -d $O/classes @$O/list.txt > /w/artifacts/logs/core-libart-javac.log 2>&1
echo "javac exit $?"; grep -c "error:" /w/artifacts/logs/core-libart-javac.log
DX=/out/host/linux-x86/bin/dx
$DX -JXmx3g --dex --core-library --output=$O/core-libart.jar $O/classes > /w/artifacts/logs/core-libart-dx.log 2>&1
echo "dx exit $?"; ls -la $O/core-libart.jar
(cd $O/res && jar uf $O/core-libart.jar .)   # resources next to classes.dex
cp $O/core-libart.jar /w/artifacts/art/in/core-libart.jar
(cd $O/classes && jar cf /w/artifacts/art/in/core-libart-classes.jar . && cd $O/res && jar uf /w/artifacts/art/in/core-libart-classes.jar .)   # class form, for binary-compat scans
