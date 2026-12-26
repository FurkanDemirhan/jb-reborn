#!/bin/sh
# Host script (M4a): int handles -> long over the whole boot class path + system server, then the matching jars.
# Output in artifacts/scratch/a64/m4: copy/ (converted sources; setup.sh applies the C++ part), jars/. About 12 minutes. build.sh runs it if missing.
# Needs scripts/a64/scan.sh output in artifacts/scratch/a64fw (units-boot.json, files-boot.txt, diags.json) and a built jbr-out-art.
# Writes nothing outside artifacts/scratch/a64/m4; aosp-art and jbr-out-art are read-only. usage: java.sh
set -e
R=$(cd "$(dirname "$0")/../../.." && pwd); W=$R/artifacts/scratch/a64/m4; A=$R/scripts/a64; mkdir -p "$W"
python3 -I - "$R" <<'PY'
import json, os, re, sys
R = sys.argv[1]; F = R + "/artifacts/scratch/a64fw/"; W = R + "/artifacts/scratch/a64/m4/"
u = json.load(open(F + "units-boot.json"))
# libjbrnet is built by a script, not by make, so the scan does not know it
u["cc"].append(dict(u["cc"][0], src="libcore/luni/src/main.4.2.2/native/org_apache_harmony_xnet_provider_jsse_NativeCrypto.cpp", module="libjbrnet"))
json.dump(u, open(W + "units-boot.json", "w"))
files = open(F + "files-boot.txt").read().split()
# sources added to aosp-art since the scan
os.chdir(R + "/aosp-art")
files = [f for f in files if f.startswith("out/") or os.path.exists(f)]
have = set(files)
# the folders the scan knows (some are .../src) plus everything under the .../java roots, so that new folders are found.
# New AIDL classes are not listed: they come from the build's classes.jar.
roots = {m.group(1) for f in files for m in [re.match(r"(frameworks/base/(?:[\w-]+/)*?java)/", f)] if m}
dirs = {os.path.dirname(f) for f in files if f.startswith("frameworks/base/")} | {d for r in roots for d, _, _ in os.walk(r)}
files += sorted(d + "/" + n for d in dirs for n in os.listdir(d) if n.endswith(".java") and d + "/" + n not in have)
open(W + "files-boot.txt", "w").write("\n".join(files) + "\n")
PY
cp "$R/artifacts/scratch/a64fw/diags.json" "$W/"
python3 -I "$A/jni.py" scan "$W/units-boot.json" "$W/spec.json" "$W/diags.json" --root "$R/aosp-art"
python3 -I "$A/spec.py" "$W/spec.json" "$W/spec.tsv"
# exit 1 = the signature check has entries left (explained in docs/spikes/A64-zygote.md): go on, but only if the Java side compiled
rm -f "$W/apicheck.log"
TABLES= FIELDS= SYNTAX=0 HAND="$A/hand-all.py" sh "$A/convert.sh" "$W" > "$W/convert.log" 2>&1 || true
[ -s "$W/cls-after.jar" ] && [ ! -s "$W/javac-after.err" ] || { grep -E '^[^ ].*error:' "$W/javac-after.log" | head; tail -5 "$W/convert.log"; exit 1; }
! grep -q "public API changed" "$W/apicheck.log" || { cat "$W/apicheck.log"; exit 1; }
tail -1 "$W/apicheck.log"
tail -1 "$W/check-after.log"
docker run --rm --name jbr-a64-jars --ulimit core=0 --platform linux/amd64 --network none -v jbr-out-art:/o:ro -v "$R:/w:ro" -v "$W:/work" -v "$R/tools/j1:/opt/j1:ro" \
  jbr-builder python3 -I /w/scripts/a64/rom/jars.py /work /work/jars
