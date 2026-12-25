#!/usr/bin/env python3
"""copy the sources a conversion touches and cut spec.tsv down to the slice.
usage: slice.py TREE WORK files.txt units.json spec.tsv TABLE_DIR FIELD_CLASS_PREFIX"""
import json, os, shutil, sys

tree, work, files, units, spec, tdir, prefix = sys.argv[1:]
paths = [p for p in open(files).read().split() if not p.startswith("out/")]
paths += [u["src"] for u in json.load(open(units))["cc"] if u["src"].endswith((".cpp", ".cc")) and not u["src"].startswith("out/")]
for p in set(paths):
    dst = os.path.join(work, "copy", p)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(os.path.join(tree, p), dst)
if not os.path.islink(work + "/copy/out"):
    os.symlink("/work/src/out", work + "/copy/out")     # generated sources, read-only in the container
here = os.path.dirname(os.path.abspath(__file__))
for d in ("copy/frameworks/base/include", "shim"):
    os.makedirs(os.path.join(work, d), exist_ok=True)
    shutil.copy(here + "/jbr_jlong.h", os.path.join(work, d))
keep = []
for line in open(spec):
    f = line.rstrip("\n").split("\t")
    if (f[0] == "M" and f[1].startswith(tdir)) or (f[0] == "F" and f[3].startswith(prefix)):
        keep.append(line)
open(work + "/spec-slice.tsv", "w").writelines(keep)
print(len(set(paths)), "files copied,", len(keep), "spec lines")
