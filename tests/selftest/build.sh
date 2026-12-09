#!/bin/sh
# Build tests/selftest into artifacts/selftest/jbrselftest.jar (dex inside): JDK17 javac --release 8 against the ROM's framework classes, D8 (min-api 24, like the J1 library merge).
# usage: tests/selftest/build.sh            (runs the container; needs artifacts/fwclasses-art/{framework,core}.jar: scripts/refresh-fwclasses.sh)
R=$(cd "$(dirname "$0")/../.." && pwd); cd $R
[ -f artifacts/fwclasses-art/framework.jar ] || { echo "run scripts/refresh-fwclasses.sh first"; exit 1; }
mkdir -p artifacts/selftest
docker run --rm --platform linux/amd64 -v $R:/w -v $R/tools/j1:/opt/j1 -w /w jbr-builder sh -c '
  set -e; J=/opt/j1/jdk17-x64/bin; CP=/w/artifacts/fwclasses-art/framework.jar:/w/artifacts/fwclasses-art/core.jar
  rm -rf /tmp/st && mkdir -p /tmp/st/classes
  mkdir -p /tmp/st/gen/com/jbr/selftest
  (echo "package com.jbr.selftest; final class TestList { static final String[] NAMES = {"; (cd /w/tests/selftest/src/com/jbr/selftest/tests && ls *Tests.java | sed "s/\.java\$//; s/^/\"com.jbr.selftest.tests./; s/\$/\",/"); echo "}; }") > /tmp/st/gen/com/jbr/selftest/TestList.java
  find /w/tests/selftest/src /tmp/st/gen -name "*.java" > /tmp/st/srcs
  $J/javac --release 8 -nowarn -encoding UTF-8 -Xlint:none -cp $CP -d /tmp/st/classes @/tmp/st/srcs 2> /tmp/st/javac.log || { head -60 /tmp/st/javac.log; exit 2; }
  ls /w/tests/selftest/src/com/jbr/selftest/tests/*Tests.java > /tmp/st/classes/tests.txt
  (cd /tmp/st/classes && $J/jar cf /tmp/st/classes.jar .)
  $J/java -cp /opt/j1/r8.jar com.android.tools.r8.D8 --min-api 24 --lib /opt/j1/jdk17-x64 --lib /w/artifacts/fwclasses-art/framework.jar --lib /w/artifacts/fwclasses-art/core.jar --output /tmp/st/out.zip /tmp/st/classes.jar 2> /tmp/st/d8.log || { head -40 /tmp/st/d8.log; exit 3; }
  cp /tmp/st/out.zip /w/artifacts/selftest/jbrselftest.jar; cp /tmp/st/classes/tests.txt /w/artifacts/selftest/tests.txt
  echo "built: $(wc -l < /tmp/st/srcs) sources, $(wc -l < /tmp/st/classes/tests.txt) test classes"
' && ls -la artifacts/selftest/jbrselftest.jar | cut -c20-80
