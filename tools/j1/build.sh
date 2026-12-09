#!/bin/sh
# J1: Java 8 library for Dalvik 4.2.2 = Android 10 libcore (ojluni) sources, patched (tools/j1/prepare.py + overlay/j1), compiled with JDK 17
# (--release 8) and converted by D8 (min-api 24 => dex 037, native default methods) into artifacts/java8/java8.jar, then published into
# frameworks/base/jbr-java8/ (prebuilt boot jar `java8`, FIRST in BOOTCLASSPATH).  Needs docker + tools/j1/r8.jar (docs/spikes/J1-java8-library.md).
set -e
R=$(cd "$(dirname "$0")/../.." && pwd)
python3 "$R/tools/j1/prepare.py"
docker run --rm -v "$R/tools/j1:/t:ro" -v "$R/artifacts/java8:/o" eclipse-temurin:17-jdk sh -c '
set -e
cd /o && rm -rf cls java8.jar && mkdir cls
# compile against the JDK 8 API (platform classes are NOT recompiled)
rm -rf stubcls && mkdir stubcls && javac --release 8 -nowarn -d stubcls $(find /t/stubs -name "*.java") 2>&1 | grep error || true
javac --release 8 -nowarn -proc:none -Xmaxerrs 300 -cp stubcls -d cls $(find src -name "*.java") 2>&1 | grep -E "error" | head -80 || true
test -n "$(find cls -name "*.class" | head -1)"
# D8: min-api 24 keeps default/static interface methods native (dex 037), lambdas become classes
java -cp /t/r8.jar com.android.tools.r8.D8 --min-api 24 --lib $JAVA_HOME --output /o/java8.jar $(find cls -name "*.class")
ls -l /o/java8.jar
'
[ -n "$J1_NOPUBLISH" ] && { echo "J1_NOPUBLISH: not copied into libcore"; exit 0; }
mkdir -p "$R/aosp-4.2.2/libcore/jbr-java8" && cp "$R/artifacts/java8/java8.jar" "$R/aosp-4.2.2/libcore/jbr-java8/java8.jar"
echo "published libcore/jbr-java8/java8.jar (commit it on jbr-dev, then scripts/export-patches)."
echo "overlap.list (classes of java8.jar that core.jar also defines and that the merge removes from core) must be regenerated when the class set changes:"
echo "  see the 'overlap' step in docs/spikes/J1-java8-library.md (compare class names of java8.jar's classes.dex with core's noproguard.classes.jar)"
