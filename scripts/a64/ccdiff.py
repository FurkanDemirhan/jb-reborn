#!/usr/bin/env python3
"""syntax.py results before/after a conversion (line numbers ignored: the conversion moves lines)."""
import collections, json, sys


def load(p):
    seen = {}
    for r in json.load(open(p)):
        for d in r["diags"]:
            f = d["file"].split("/a64/copy/")[-1]
            seen[f, d["line"], d["col"], d["msg"]] = d["kind"]
    return collections.Counter((f, k, m) for (f, _, _, m), k in seen.items())


a, b, abi = load(sys.argv[1]), load(sys.argv[2]), sys.argv[3]
for kind in ("ptrcast", "other", "arch", "trunc"):
    print(abi, kind, sum(n for k, n in a.items() if k[1] == kind), "->", sum(n for k, n in b.items() if k[1] == kind))
for (f, kind, msg), n in sorted((b - a).items()):
    if kind != "trunc":
        print(abi, "NEW", f, msg[:160], "x%d" % n if n > 1 else "")
