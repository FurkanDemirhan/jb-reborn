#!/usr/bin/env python3
"""No public API signature may change in the conversion: apps link against it (EGL14.eglGetDisplay(int) once became (long)).
usage: apicheck.py javap-before.txt javap-after.txt docs/api-tracker/members.csv     exit 1 = a public signature is gone"""
import csv, os, sys
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from cxx import javap

API = {(r["cls"], r["member"]) for r in csv.DictReader(open(sys.argv[3]))}


def members(path):
    """javap() keeps no access flags: a second pass for the public/protected (class, name, descriptor)"""
    cls, last, out = None, None, set()
    for line in open(path, errors="replace"):
        if not line.startswith(" ") and (" class " in " " + line or " interface " in " " + line):
            words = line.split("{")[0].split()
            i = words.index("class") if "class" in words else words.index("interface")
            cls = words[i + 1].split("<")[0]
        elif line.startswith(("    descriptor: ", "    Signature: ")) and last:
            if last.split()[0] in ("public", "protected"):
                name = last[:last.index("(")].split()[-1] if "(" in last else last.rstrip(" ;\n").split()[-1]
                out.add((cls, "<init>" if name == cls else name, line.split()[1]))
        elif line.startswith("  "):
            last = line
    return out


gone = sorted((c, n, d) for c, n, d in members(sys.argv[1]) - members(sys.argv[2]) if (c.replace("$", "."), n) in API)
for c, n, d in gone:
    print("public API changed: %s.%s%s" % (c, n, d))
print(len(gone), "public signatures changed")
sys.exit(1 if gone else 0)
