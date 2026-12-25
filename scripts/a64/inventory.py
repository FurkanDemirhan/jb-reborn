#!/usr/bin/env python3
"""Join the scans into docs/spikes/A64-framework.csv and print the per-module table.
usage: inventory.py WORK OUT.csv   (WORK has spec.json java-boot.tsv diags.json units-boot.json; run from the repo root)"""
import collections, csv, json, os, re, subprocess, sys
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import jni

work, out = sys.argv[1:]
TREE, REF, BASE = "aosp-art", "ref/android-5.1", "android-4.2.2_r1.2"
spec = json.load(open(work + "/spec.json"))
units = json.load(open(work + "/units-boot.json"))
module_of = {u["src"]: u["module"] for u in units["cc"]}
java_module = {f: m.split("/")[1] for m, fs in units["java"].items() for f in fs}

added = {}


def ours(path, line):
    """is the line ours, i.e. not in upstream 4.2.2"""
    if re.search(r"jbr", path, re.I):
        return "yes"
    if path not in added:
        d = os.path.dirname(os.path.join(TREE, path))
        while d != TREE and not os.path.lexists(d + "/.git"):
            d = os.path.dirname(d)
        lines = set()
        if d != TREE:
            diff = subprocess.run(["git", "-C", d, "diff", "-U0", BASE, "--", os.path.relpath(os.path.join(TREE, path), d)],
                                  capture_output=True, text=True, errors="replace").stdout
            for a, n in re.findall(r"^@@ [^+]*\+(\d+)(?:,(\d+))?", diff, re.M):
                lines.update(range(int(a), int(a) + int(n or 1)))
        added[path] = lines
    return "yes" if line in added[path] else "no"


ref_entries = {}


def in_51(e):
    """does 5.1 have this native with long exactly where we need it"""
    p = os.path.join(REF, e["file"])
    if p not in ref_entries:
        by = collections.defaultdict(list)
        if os.path.exists(p):
            for r in jni.entries(jni.blank_comments(open(p, errors="replace").read())):
                by[r["name"]].append(r["sig"])
        ref_entries[p] = by
    if not os.path.exists(p):
        return "no 5.1 file"
    args, ret = jni.sig_params(e["sig"])
    want = "(%s)%s" % ("".join("J" if i in e["pos"] else a for i, a in enumerate(args)), "J" if "R" in e["pos"] else ret)
    have = ref_entries[p].get(e["name"])
    return "same" if have and want in have else "changed" if have else "not in 5.1"


rows = []
for e in spec["entries"]:
    if e["pos"]:
        rows.append((e["module"], "jni method with pointer", e["file"], e["line"], "%s %s pos=%s %s" % (
            e["name"], e["sig"], "/".join(map(str, e["pos"])), "/".join(sorted(set(e["how"].values())))), in_51(e)))
for f in spec["fields"]:
    if f["handle"]:
        rows.append((f["module"], "native int field id", f["file"], f["line"], f["field"], ""))
for line in open(work + "/java-boot.tsv"):
    f = line.rstrip("\n").split("\t")
    if f[0] in "DK":
        path = f[2].replace("/work/src/", "")
        cat = ("java int declaration: " if f[0] == "D" else "java sink: ") + f[1]
        rows.append((java_module.get(path, "framework"), cat, path, int(f[3]), f[4], ""))
seen = set()
for r in json.load(open(work + "/diags.json")):
    for d in r["diags"]:
        k = (d["file"], d["line"], d["col"])
        if d["kind"] in ("ptrcast", "arch") and k not in seen and not d["file"].startswith(("/", "out/")):
            seen.add(k)
            rows.append((r["module"], "c++ pointer/int cast" if d["kind"] == "ptrcast" else "arch blocker", d["file"], d["line"], d["msg"][:120], ""))
for u in units["cc"]:
    if u["src"].endswith((".S", ".s")) and not u["src"].startswith("bionic/"):
        rows.append((u["module"], "arm assembly file", u["src"], 0, "", ""))

# symlinked paths in javac output lack the module prefix
fixed = []
for m, cat, path, line, detail, ref in rows:
    if not os.path.exists(os.path.join(TREE, path)):
        for pre in ("frameworks/base/", "libcore/"):
            if os.path.exists(os.path.join(TREE, pre + path)):
                path = pre + path
                m = java_module.get(path, m)
    ref51 = ref or ("yes" if os.path.exists(os.path.join(REF, path)) else "no")
    fixed.append((m, cat, path, line, detail, ref51, ours(path, line) if not path.startswith("out/") else "generated"))
fixed.sort(key=lambda r: (r[0], r[1], r[2], r[3]))
with open(out, "w", newline="") as f:
    w = csv.writer(f)
    w.writerow(["module", "category", "file", "line", "detail", "android-5.1", "our line"])
    w.writerows(fixed)

cats = ["jni method with pointer", "native int field id", "c++ pointer/int cast", "java int declaration", "java sink", "arm assembly file", "arch blocker"]
mods = collections.defaultdict(collections.Counter)
for r in fixed:
    mods[r[0]][r[1].split(":")[0]] += 1
    mods[r[0]]["ours"] += r[6] == "yes"
print("| module | " + " | ".join(["JNI methods", "field ids", "C++ casts", "Java decls", "Java sinks", "asm files", "arch", "our lines"]) + " |")
print("|---" * 9 + "|")
total = collections.Counter()
for m, c in sorted(mods.items(), key=lambda x: -sum(x[1][k] for k in cats)):
    total.update(c)
    print("| %s | %s |" % (m, " | ".join(str(c[k]) for k in cats + ["ours"])))
print("| **total** | %s |" % " | ".join(str(total[k]) for k in cats + ["ours"]))
print(len(fixed), "rows")
m = [r for r in fixed if r[1] == "jni method with pointer"]
print("5.1 status of JNI methods with pointer:", dict(collections.Counter(r[5] for r in m)))
print("java decl files:", len({r[2] for r in fixed if r[1].startswith("java int")}), " of them in 5.1:", len({r[2] for r in fixed if r[1].startswith("java int") and r[5] == "yes"}))
