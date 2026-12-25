#!/usr/bin/env python3
"""Read the source lists from a (patched) ART 5.1 tree, write ART/lists.mk for art.mk and generate the operator<< sources.
usage (in the build container): gen-art-lists.py /work/artsrc/art"""
import os, re, subprocess, sys
A = sys.argv[1]

def lists(path):
    out = {}
    for line in open(path).read().replace("\\\n", " ").split("\n"):
        m = re.match(r"^(\w+)\s*([:+]?=)\s*(.*)$", line)
        if m:
            name, op, rest = m.groups()
            toks = [t for t in rest.split() if not t.startswith("#")]
            if op == "+=": out.setdefault(name, []).extend(toks)
            elif toks or name not in out: out[name] = toks    # trailing "VAR :=" clean-ups must not wipe the list
    return out

def expand(var, d):
    res = []
    for t in d.get(var, []):
        m = re.match(r"^\$\((\w+)\)$", t)
        res += expand(m.group(1), d) if m else [re.sub(r"\.arm$", "", t)]
    return res

rt, cp = lists(A + "/runtime/Android.mk"), lists(A + "/compiler/Android.mk")
runtime = sum((expand(v, rt) for v in ("LIBART_COMMON_SRC_FILES", "LIBART_TARGET_SRC_FILES", "LIBART_TARGET_SRC_FILES_arm64", "LIBART_GCC_ONLY_SRC_FILES")), [])
compiler = sum((expand(k, cp) for k in cp if k.startswith("LIBART_COMPILER_SRC_FILES")), [])
compiler = [x for x in compiler if not any(o in x for o in ("llvm/", "sea_ir/", "portable/", "mclinker"))]   # optional back ends, off in 5.1
out = {"ART_RT_SRC": runtime, "ART_CP_SRC": compiler,
       "ART_DIS_SRC": expand("LIBART_DISASSEMBLER_SRC_FILES", lists(A + "/disassembler/Android.mk")),
       "ART_D2O_SRC": expand("DEX2OAT_SRC_FILES", lists(A + "/dex2oat/Android.mk")),
       "ART_OATDUMP_SRC": expand("OATDUMP_SRC_FILES", lists(A + "/oatdump/Android.mk"))}
for sub, d, var, dst in (("runtime", rt, "LIBART_ENUM_OPERATOR_OUT_HEADER_FILES", "ART_RT_SRC"),
                         ("compiler", cp, "LIBART_COMPILER_ENUM_OPERATOR_OUT_HEADER_FILES", "ART_CP_SRC")):
    os.makedirs("%s/%s/gen_ops" % (A, sub), exist_ok=True)
    for h in expand(var, d):
        n = "gen_ops/%s.cc" % h.replace("/", "_")
        with open("%s/%s/%s" % (A, sub, n), "wb") as f:
            f.write(subprocess.check_output(["python3", A + "/tools/generate-operator-out.py", "%s/%s" % (A, sub), "%s/%s/%s" % (A, sub, h)]))
        out[dst].append(n)
assert runtime and compiler and out["ART_DIS_SRC"] and out["ART_D2O_SRC"]
with open(A + "/lists.mk", "w") as f:
    for k, v in out.items():
        f.write("%s := %s\n" % (k, " ".join(dict.fromkeys(x for x in v if x.endswith((".cc", ".cpp", ".c", ".S"))))))
print({k: len(v) for k, v in out.items()})
