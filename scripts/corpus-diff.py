#!/usr/bin/env python3
"""corpus-diff: compare two corpus runs.  usage: scripts/corpus-diff.py <base-tag> <new-tag>
Prints clean / own-window counts, fixed, regressed and still-failing apps (with the exception head)."""
import json, os, sys
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
def load(t):
    d = json.load(open(os.path.join(R, "corpus/run-%s.json" % t))); return {r["pkg"]: r for r in (d if isinstance(d, list) else d["results"])}
def clean(r): return r.get("install") == "OK" and not r.get("fatal")
b, n = load(sys.argv[1]), load(sys.argv[2])
for name, d in ((sys.argv[1], b), (sys.argv[2], n)):
    print("%s: %d/%d clean, %d with own window" % (name, sum(clean(r) for r in d.values()), len(d), sum(clean(r) and bool(r.get("foreground")) for r in d.values())))
print("fixed:", ", ".join(sorted(p for p in n if clean(n[p]) and p in b and not clean(b[p]))) or "-")
print("regressed:", ", ".join(sorted(p for p in n if not clean(n[p]) and p in b and clean(b[p]))) or "-")
print("new apps:", ", ".join(sorted(p for p in n if p not in b)) or "-")
for p in sorted(p for p in n if not clean(n[p]) and n[p].get("install") == "OK"):
    print("  FAIL %-45s %s" % (p, (n[p].get("exception") or "")[:110]))
for p in sorted(p for p in n if clean(n[p]) and not n[p].get("foreground") and n[p].get("launch") == "ok"):
    print("  NOT-IN-FRONT %-37s %s" % (p, n[p].get("focus", "")))
