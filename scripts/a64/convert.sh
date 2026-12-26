#!/bin/sh
# Convert the android.graphics handles of a COPY of the tree to long, and verify the result. Needs the files made by
# scripts/a64/scan.sh in WORK: units-boot.json, files-boot.txt, spec.tsv. Never writes into aosp-art.
set -e
R=$(cd "$(dirname "$0")/../.." && pwd)
W=${1:-$R/artifacts/scratch/a64fw}
A=$R/scripts/a64
TREE=$R/aosp-art
run() { img=$1; shift; docker run --rm --ulimit core=0 --platform linux/amd64 --network none -w /work/a64/copy \
  -v "$TREE:/work/src:ro" -v jbr-out-art:/work/src/out:ro -v "$R/scripts:/work/scripts:ro" -v "$R/tools/j1:/opt/j1:ro" \
  -v "$W:/work/a64" -e PYTHONDONTWRITEBYTECODE=1 -e JOBS="${JOBS:-6}" "$img" sh -ec "$*"; }
J=out/target/common/obj/JAVA_LIBRARIES
CP=$J/framework_intermediates/classes.jar:$J/ext_intermediates/classes.jar:$J/services_intermediates/classes.jar:$J/telephony-common_intermediates/classes.jar:$J/bouncycastle_intermediates/classes.jar:$J/core-junit_intermediates/classes.jar
JFLAGS="-source 7 -target 7 -nowarn -proc:none -encoding UTF-8 -Xmaxerrs 100000 -bootclasspath $J/core_intermediates/classes.jar -classpath $CP"
# compile with the project's javac (jbr-builder) and list errors without line numbers, so before/after compare
compile() { run jbr-builder "rm -rf /tmp/cls; mkdir /tmp/cls; javac $JFLAGS -J-Xmx6g -J-Xss16m -d /tmp/cls @/work/a64/files-boot.txt > /work/a64/javac-$1.log 2>&1 || true
  grep -E '^[^ ].*error:' /work/a64/javac-$1.log | sed 's/:[0-9]*:/:/' | sort > /work/a64/javac-$1.err || true
  cd /tmp/cls && rm -f /work/a64/cls-$1.jar; [ -z \"\$(ls)\" ] || jar cf /work/a64/cls-$1.jar .
  find . -name '*.class' | sed 's|^\./||; s|\.class\$||' | tr / . | xargs javap -s -p -classpath /tmp/cls > /work/a64/javap-$1.txt"; }

rm -rf "$W/copy"
python3 -I "$A/slice.py" "$TREE" "$W" "$W/files-boot.txt" "$W/units-boot.json" "$W/spec.tsv" \
  "${TABLES-frameworks/base/core/jni/android/graphics/}" "${FIELDS-android/graphics/}"     # TABLES= FIELDS= : everything
echo "== javac before"; compile before; wc -l < "$W/javac-before.err"
echo "== Java"; run jbr-spdf-ndk:latest "mkdir /tmp/c; javac -d /tmp/c /work/scripts/a64/A64.java
  java -Xss16m -Xmx6g -cp /tmp/c A64 --files /work/a64/files-boot.txt --out /work/a64/slice.tsv --spec /work/a64/spec-slice.tsv \
    --boot $J/core_intermediates/classes.jar --classpath $CP --rewrite 2>&1 | grep -v '^ \|\^' | grep -v ': error' "
python3 -I "$A/hand-graphics.py" "$W/copy"
[ -z "${HAND-}" ] || python3 -I "$HAND" "$W/copy"
echo "== javac after"; compile after; wc -l < "$W/javac-after.err"
echo "new javac errors:"; comm -13 "$W/javac-before.err" "$W/javac-after.err" | tee "$W/javac-new.err"
# a public signature must survive the conversion (only meaningful when everything compiled)
[ -s "$W/javac-after.err" ] || python3 -I "$A/apicheck.py" "$W/javap-before.txt" "$W/javap-after.txt" "$R/docs/api-tracker/members.csv" > "$W/apicheck.log" || { cat "$W/apicheck.log"; exit 1; }
[ -z "${JAVA_ONLY-}" ] || exit 0
echo "== check of the UNCONVERTED C++ against the converted Java (must fail)"
python3 -I "$A/cxx.py" check "$TREE" "$W/units-boot.json" "$W/slice.tsv" "$W/javap-after.txt" > "$W/check-before.log" && exit 1; tail -1 "$W/check-before.log"
echo "== C++"; python3 -I "$A/cxx.py" convert "$W/copy" "$W/units-boot.json" "$W/slice.tsv" "$W/javap-after.txt" | tee "$W/cxx.log"
echo "== check"; rc=0; python3 -I "$A/cxx.py" check "$W/copy" "$W/units-boot.json" "$W/slice.tsv" "$W/javap-after.txt" > "$W/check-after.log" || rc=1; cat "$W/check-after.log"
[ "${SYNTAX-1}" != 0 ] || exit $rc
echo "== C++ syntax, original vs converted, arm64 and arm32"
python3 -I - "$W" <<'PY'
import json,sys
w=sys.argv[1]; ch=set(open(w+"/copy/converted-cxx.txt").read().split()); u=json.load(open(w+"/units-boot.json"))
u["cc"]=list({x["src"]:x for x in u["cc"] if x["src"] in ch}.values()); json.dump(u,open(w+"/units-slice.json","w"))
PY
for abi in arm64 arm32; do
  run jbr-spdf-ndk:latest "cd /work/src; python3 /work/scripts/a64/syntax.py /work/a64/units-slice.json /work/a64/cc-$abi-before.json --abi $abi >/dev/null
    python3 /work/scripts/a64/syntax.py /work/a64/units-slice.json /work/a64/cc-$abi-after.json --abi $abi --src-root /work/a64/copy >/dev/null"
  python3 -I "$A/ccdiff.py" "$W/cc-$abi-before.json" "$W/cc-$abi-after.json" $abi
done
echo "== the 32-bit build's own compiler on the converted files"
run jbr-builder "cd /work/src; python3 /work/scripts/a64/gcc32.py /work/a64/units-slice.json /work/a64/copy"
exit $rc
