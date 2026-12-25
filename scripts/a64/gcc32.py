#!/usr/bin/env python3
"""The phone build's own compiler (arm gcc 4.6, -fsyntax-only, the real flags) on the converted C++ files.
usage (in jbr-builder, cwd = tree): gcc32.py units-slice.json COPY"""
import json, os, subprocess, sys

copy, failed = sys.argv[2], 0
units = json.load(open(sys.argv[1]))["cc"]
for u in units:
    a, out = u["args"], []
    skip = False
    for x in a[1:]:
        if skip:
            skip = False
        elif x in ("-o", "-MF"):
            skip = True
        elif x not in ("-c", "-MD", u["src"]):
            out.append(x)
    src = os.path.join(copy, u["src"])
    cmd = [a[0], "-fsyntax-only", "-I" + copy + "/frameworks/base/include", "-iquote", os.path.dirname(u["src"])] + out + [src]
    p = subprocess.Popen(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE)    # jbr-builder has an old python
    err = p.communicate()[1].decode("utf-8", "replace")
    casts = err.count("integer of different size") + err.count("from integer of different size")
    if p.returncode or casts:
        failed += 1
        print(u["src"], "rc", p.returncode, "size casts", casts, "\n", "\n".join(l for l in err.splitlines() if "error" in l)[:600])
print(len(units), "converted files compiled with arm gcc 4.6,", failed, "with errors or size-cast warnings")
