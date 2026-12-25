#!/bin/sh
# Builds frameworks/base/jbr-java8/fw-ifaces.dex: framework interfaces that gained Java 8 default methods in Android 8-10 (javac --release 8 + D8 min-api 24).
# The dex is merged over framework-compat's dex (Android.mk) and the class is excluded from framework.jar.  Prebuilt dex is committed; rerun only when fw-src changes.
set -e
R=$(cd "$(dirname "$0")/../.." && pwd)
docker run --rm -v "$R/tools/j1:/t:ro" -v "$R/artifacts/fwj8:/o" eclipse-temurin:17-jdk sh -c '
set -e; cd /o && rm -rf cls dexout && mkdir cls dexout
javac --release 8 -nowarn -d cls $(find /t/fw-src -name "*.java")
rm -f cls/android/animation/Animator.class cls/android/content/ComponentName.class cls/android/os/IBinder.class   # compile stubs
java -cp /t/r8.jar com.android.tools.r8.D8 --min-api 24 --lib $JAVA_HOME --output /o/dexout $(find cls -name "*.class")
mv dexout/classes.dex fw-ifaces.dex && ls -l fw-ifaces.dex'
mkdir -p "$R/aosp-art/frameworks/base/jbr-java8" && cp "$R/artifacts/fwj8/fw-ifaces.dex" "$R/aosp-art/frameworks/base/jbr-java8/fw-ifaces.dex"
