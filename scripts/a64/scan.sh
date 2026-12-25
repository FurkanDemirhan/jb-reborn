#!/bin/sh
# 64-bit inventory of the built tree (jbr_qemu_arm) -> docs/spikes/A64-framework.csv. Reads only; output in WORK.
# Needs: docker images jbr-builder and jbr-spdf-ndk (NDK clang + JDK 17), volume jbr-out-art with a finished build.
# The two slow steps (make -n ~45 min, clang over ~5000 units ~45 min under Rosetta) are skipped if their output exists.
# usage: scripts/a64/scan.sh [WORK]     then scripts/a64/convert.sh [WORK]
set -e
R=$(cd "$(dirname "$0")/../.." && pwd); A=$R/scripts/a64
W=${1:-$R/artifacts/scratch/a64fw}; mkdir -p "$W/shim/utils"
run() { img=$1; shift; docker run --rm --ulimit core=0 --platform linux/amd64 --network none -w /work/src \
  -v "$R/aosp-art:/work/src:ro" -v "$R/scripts:/work/scripts:ro" -v "$R/ref:/work/ref:ro" -v "$R/tools/j1:/opt/j1:ro" -v "$W:/work/a64" \
  -e PYTHONDONTWRITEBYTECODE=1 -e JOBS="${JOBS:-6}" $OUT "$img" sh -ec "$*"; }

[ -s "$W/dryrun.log" ] || OUT= run jbr-builder "export OUT_DIR=/tmp/out; bash -c '. /work/scripts/jbr-env; export USE_CCACHE=; . build/envsetup.sh >/dev/null 2>&1
  lunch jbr_qemu_arm-eng; make -n -k -j8 systemimage showcommands > /work/a64/dryrun.log 2>&1' || true"
OUT="-v jbr-out-art:/work/src/out:ro"
python3 -I "$A/extract.py" "$W/dryrun.log" "$W/units.json"
run jbr-spdf-ndk:latest "python3 /work/scripts/a64/boot-set.py /work/a64"

# header shims so that 4.2.2 sources get through NDK libc++ (char16_t == jchar; external/sqlite/dist/version shadows <version>)
echo '#include "/opt/ndk/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include/c++/v1/version"' > "$W/shim/version"
{ printf '#ifdef __cplusplus\n#include <string>\n#endif\n#define char16_t uint16_t\n#define char32_t uint32_t\n'
  sed -E '/^typedef uint(16|32)_t char(16|32)_t;/d' "$R/aosp-art/frameworks/native/include/utils/Unicode.h"; } > "$W/shim/utils/Unicode.h"
[ -s "$W/diags.json" ] || run jbr-spdf-ndk:latest "python3 /work/scripts/a64/syntax.py /work/a64/units-boot.json /work/a64/diags.json"

python3 -I "$A/jni.py" scan "$W/units-boot.json" "$W/spec.json" "$W/diags.json" --root "$R/aosp-art"
python3 -I "$A/spec.py" "$W/spec.json" "$W/spec.tsv"
J=out/target/common/obj/JAVA_LIBRARIES
CP=$J/framework_intermediates/classes.jar:$J/ext_intermediates/classes.jar:$J/services_intermediates/classes.jar:$J/telephony-common_intermediates/classes.jar:$J/bouncycastle_intermediates/classes.jar:$J/core-junit_intermediates/classes.jar
run jbr-spdf-ndk:latest "mkdir /tmp/c; javac -d /tmp/c /work/scripts/a64/A64.java
  java -Xss16m -Xmx6g -cp /tmp/c A64 --files /work/a64/files-boot.txt --out /work/a64/java-boot.tsv --spec /work/a64/spec.tsv \
    --boot $J/core_intermediates/classes.jar --classpath $CP 2>&1 | grep '^javac:\|Exception' "
cd "$R" && python3 -I "$A/inventory.py" "$W" docs/spikes/A64-framework.csv
