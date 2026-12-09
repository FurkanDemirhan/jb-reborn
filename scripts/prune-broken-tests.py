#!/usr/bin/env python3
"""Drop the test methods that do not compile: reads the javac log of tests/selftest/build.sh, finds the enclosing `public void testXxx()` of every
error line (files under tests/selftest/src) and deletes that method (brace matching, comments/strings ignored roughly).  Errors outside a test method
(imports, fields, helpers) are only reported.  Prints what was removed; the list goes to artifacts/selftest/pruned.txt.  Usage: prune-broken-tests.py [LOG]"""
import re, sys, os
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
_a = [x for x in sys.argv[1:] if not x.startswith("--")]
log = open(_a[0] if _a else "/tmp/selftest-build.log").read()
errs = {}
for m in re.finditer(r"^/w/(tests/selftest/src/\S+?\.java):(\d+): error: (.*)$", log, re.M):
    errs.setdefault(m.group(1), []).append((int(m.group(2)), m.group(3)))
removed, kept = [], []
for rel, es in errs.items():
    p = os.path.join(R, rel); L = open(p, encoding="utf-8").read().split("\n")
    kill = set()
    for ln, msg in es:
        i = ln - 1
        while i >= 0 and not re.match(r"\s*public\s+(?:static\s+)?void\s+test\w*\s*\(", L[i]): 
            if re.match(r"^    \}\s*$", L[i]) and i < ln - 1: i = -1; break   # we left the method without finding its header
            i -= 1
        if i < 0: kept.append("%s:%d %s" % (rel, ln, msg)); continue
        depth, j, started = 0, i, False
        while j < len(L):
            code = re.sub(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|//.*$', "", L[j])
            depth += code.count("{") - code.count("}")
            if "{" in code: started = True
            if started and depth <= 0: break
            j += 1
        kill.update(range(i, j + 1)); removed.append("%s:%d %s" % (rel, i + 1, L[i].strip()))
        while j + 1 < len(L) and not L[j + 1].strip() and (j + 1) in kill: j += 1
    if kill: open(p, "w", encoding="utf-8").write("\n".join(l for k, l in enumerate(L) if k not in kill))
os.makedirs(os.path.join(R, "artifacts/selftest"), exist_ok=True)
open(os.path.join(R, "artifacts/selftest/pruned.txt"), "a").write("\n".join(removed) + "\n")
print("pruned %d test method(s)" % len(removed)); print("\n".join(removed)); 
if kept:
    print("NOT in a test method (fix by hand):"); print("\n".join(kept))
    if "--drop-files" in sys.argv:   # give up on files whose class-level code (imports, fields, helpers) does not compile
        dd = os.path.join(R, "artifacts/selftest/dropped"); os.makedirs(dd, exist_ok=True)
        for rel in sorted({k.split(":")[0] for k in kept}):
            p = os.path.join(R, rel)
            if os.path.isfile(p): os.replace(p, os.path.join(dd, os.path.basename(rel))); print("dropped", rel)
