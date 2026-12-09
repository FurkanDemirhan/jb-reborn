#!/usr/bin/env python3
"""Compile-sweep: which Android 10 bionic .c files build with the 4.2.2 toolchain/headers, and which *missing* symbols (list file) do they define?
usage: sweep.py LIB(libm|libc) MISSING_FILE OUT_JSON      (runs gcc 4.6 in the jbr-builder container; no build tree needed)"""
import json, os, re, subprocess, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), "../../.."))
lib, missing_file, out = sys.argv[1:4]
missing = {l.split()[0] for l in open(missing_file) if l.strip()}
A10 = R + "/ref/android-10/bionic"
if lib == "libm":
    srcdirs = [A10 + "/libm"]
    inc = ["libm/include", "libm/include/arm", "libm/upstream-freebsd/lib/msun/src", "libm/upstream-freebsd/lib/msun/ld128", "libm/upstream-freebsd/android/include", "libm/upstream-freebsd/lib/msun/arm", "libm", "libm/arm", "libm/upstream-freebsd/lib/msun/bsdsrc"]
    defs = "-DFLT_EVAL_METHOD=0 -D__BSD_VISIBLE=1 -D__ISO_C_VISIBLE=2011 -D__POSIX_VISIBLE=200809 -D_BSD_SOURCE=1 -D_GNU_SOURCE=1 -D__double_t=double -D__float_t=float -DLDBL_MANT_DIG=53 -DLDBL_MAX_EXP=1024 -DLDBL_MIN_EXP=-1021 -DLDBL_DIG=15 -DLDBL_EPSILON=2.2204460492503131e-16L"
else:
    srcdirs = [A10 + "/libc/upstream-openbsd", A10 + "/libc/upstream-netbsd", A10 + "/libc/upstream-freebsd", A10 + "/libc/bionic", A10 + "/libc/stdio"]
    inc = ["libc/upstream-openbsd/android/include", "libc/upstream-netbsd/android/include", "libc/upstream-freebsd/android/include", "libc/private", "libc/upstream-openbsd/lib/libc/include", "libc/upstream-openbsd/lib/libc/gdtoa", "libc/upstream-netbsd/lib/libc/include"]
    defs = "-D_GNU_SOURCE=1 -D__BSD_VISIBLE=1"
files = []
for d in srcdirs:
    for root, _, fs in os.walk(d):
        if any(x in root for x in ("/tests", "arch-arm64", "arch-x86", "arch-mips", "/ld128", "/ld80")): continue
        files += [os.path.join(root, f) for f in fs if f.endswith(".c")]
ccdir = "/p/gcc/linux-x86/arm/arm-linux-androideabi-4.6/bin/arm-linux-androideabi-"
script = r'''
cd /w/ref/android-10/bionic
CC=%sgcc; NM=%snm; mkdir -p /tmp/o; rm -f /sweepd/err.txt
for f in $(cat /sweepd/list); do
  o=/tmp/o/$(echo $f | tr / _).o
  if $CC -c -std=gnu99 -O1 -fno-builtin -marm -march=armv7-a -w %s -I /b/libm/include -I /b/libm/include/arm -I /b/libc/include -I /b/libc/arch-arm/include -I /b/libc/kernel/common -I /b/libc/kernel/arch-arm %s -idirafter /w/ref/android-10/bionic/libc/include $f -o $o 2>>/sweepd/err.txt; then
    echo "OK $f $($NM --defined-only -g $o | awk '{print $3}' | tr '\n' ' ')"
  else echo "FAIL $f"; fi
done''' % (ccdir, ccdir, defs, " ".join("-I /w/ref/android-10/bionic/" + i for i in inc))
os.makedirs(R + "/artifacts/scratch/sweepd", exist_ok=True); open(R + "/artifacts/scratch/sweepd/list", "w").write("\n".join(os.path.relpath(f, A10) for f in files) + "\n")
open(R + "/artifacts/scratch/sweepd/sweep.sh", "w").write(script)
r = subprocess.run(["docker", "run", "--rm", "--platform", "linux/amd64", "-v", R + ":/w", "-v", R + "/aosp-art/prebuilts:/p", "-v", R + "/aosp-art/bionic:/b", "-v", R + "/artifacts/scratch/sweepd:/sweepd", "jbr-builder", "sh", "/sweepd/sweep.sh"], capture_output=True, text=True)
res = {"ok": {}, "fail": []}
for l in r.stdout.splitlines():
    p = l.split()
    if p[0] == "OK": res["ok"][p[1]] = p[2:]
    elif p[0] == "FAIL": res["fail"].append(p[1])
useful = {f: [s for s in syms if s in missing] for f, syms in res["ok"].items()}
useful = {f: s for f, s in useful.items() if s}
json.dump({"compiled": len(res["ok"]), "failed": len(res["fail"]), "useful": useful}, open(out, "w"), indent=1)
print("compiled", len(res["ok"]), "failed", len(res["fail"]), "useful files", len(useful), "symbols", len({s for v in useful.values() for s in v}), "of", len(missing))
