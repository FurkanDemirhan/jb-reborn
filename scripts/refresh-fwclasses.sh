#!/bin/sh
# copy the javac class jars of the ART build (framework, core) out of the docker volume: compile classpath of tests/selftest
R=$(cd "$(dirname "$0")/.." && pwd); mkdir -p $R/artifacts/fwclasses-art
docker run --rm --platform linux/amd64 -v ${1:-jbr-out-art}:/o -v $R/artifacts/fwclasses-art:/d alpine sh -c 'cd /o/target/common/obj/JAVA_LIBRARIES; for m in framework core; do cp ${m}_intermediates/classes.jar /d/$m.jar; done; ls -la /d'
