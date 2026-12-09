#!/usr/bin/env python3
"""stub-usage: rank the generated default-behaviour method stubs (docs/generated/api-stubs-manifest.txt) by how many corpus apps
reference them, and show what each stub currently returns. The top of the list is where a real body pays off most
(a stub returning null/0/false to a caller that uses the value is a delayed crash or a silently wrong answer).
usage: scripts/stub-usage.py [N]   -> corpus/stub-usage.md"""
import collections, importlib.util, json, os, re, sys, zipfile
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
src = open(os.path.join(R, "scripts/gap-scan.py")).read(); cut = src.find("\nif __name__")
G = {"__file__": os.path.join(R, "scripts/gap-scan.py"), "__name__": "gs"}; exec(src if cut < 0 else src[:cut], G)
N = int(sys.argv[1]) if len(sys.argv) > 1 else 150

stubs = collections.defaultdict(list)   # "pkg.Class.name" -> [manifest entries]
for l in open(os.path.join(R, "docs/generated/api-stubs-manifest.txt")):
    l = l.strip()
    if "#" not in l: continue
    cls, rest = l.split("#", 1)
    stubs[cls + "." + rest.split("(", 1)[0]].append(l)

# current body of each stub (first match in the tree)
bodies = {}
TREE = [os.path.join(R, "aosp-4.2.2/frameworks/base", d) for d in ("core/java", "graphics/java", "media/java", "location/java", "telephony/java", "wifi/java")]
TREE.append(os.path.join(R, "aosp-4.2.2/libcore/luni/src/main/java"))
want = {k.rsplit(".", 1)[1] for k in stubs}
for root in TREE:
    for dp, dn, fn in os.walk(root):
        for f in fn:
            if not f.endswith(".java"): continue
            s = open(os.path.join(dp, f), errors="replace").read()
            for blk in re.findall(r"// jbr-stubgen begin(.*?)// jbr-stubgen end", s, re.S):
                for m in re.finditer(r"public (?:static )?(?:final )?([\w.<>\[\], ?]+?) (\w+)\(([^)]*)\)[^{]*\{(.*?)\}\n", blk):
                    if m.group(2) in want:
                        bodies.setdefault(m.group(2) + "|" + os.path.relpath(os.path.join(dp, f), R), m.group(4).strip()[:60])

use = collections.defaultdict(set)
for app in json.load(open(os.path.join(R, "corpus/corpus.json"))):
    z = zipfile.ZipFile(os.path.join(R, "corpus/apks", app["apk"]))
    for dn in [n for n in z.namelist() if re.fullmatch(r"classes\d*\.dex", n)]:
        _v, ac, refs = G["dex_refs"](z.read(dn))
        for owner, name, kind, desc in refs:
            k = owner + "." + name
            if k in stubs: use[k].add(app["pkg"])
rows = sorted(use.items(), key=lambda kv: -len(kv[1]))
def body_for(k):
    cls, name = k.rsplit(".", 1)
    path = cls.replace(".", "/")
    for key, b in bodies.items():
        n, f = key.split("|", 1)
        if n == name and path.split("/")[-1].split("$")[0] in f: return b
    return "?"
md = ["# Generated stubs ranked by corpus usage (scripts/stub-usage.py)\n", "| stub | apps | current body |", "|---|---|---|"]
md += ["| `%s` | %d | `%s` |" % (k, len(v), body_for(k)) for k, v in rows[:N]]
open(os.path.join(R, "corpus/stub-usage.md"), "w").write("\n".join(md) + "\n")
print("\n".join(md[3:3 + min(N, 80)]))
