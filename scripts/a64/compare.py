#!/usr/bin/env python3
"""usage: scripts/a64/compare.py NAME [BASE=art154]: corpus/run-a64-NAME.json against a 32-bit run, same rule for "clean" as
scripts/cycle/corpus-compare.py; lists what is clean there and not here, grouped by the first cause, and what is new here."""
import collections, json, os, re, sys
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
rows = lambda n: {a["pkg"]: a for a in json.load(open("%s/corpus/run-%s.json" % (R, n)))}
ok = lambda a: a.get("install") == "OK" and a.get("launch") == "ok" and not a.get("fatal") and a.get("foreground")


def cause(a):
    if a.get("install") != "OK":
        return "install " + str(a.get("install"))
    if a.get("launch") != "ok":
        return "launch " + str(a.get("launch"))
    if a.get("fatal"):
        e = a.get("native_crash") or " | ".join(a.get("cause", [])[-1:]) or a.get("exception", "")
        e = a.get("exception", "") + " " + e
        for k, p in (("WebView", r"webkit|WebView|webcore"), ("no EGL config", r"No configs match|EGL"), ("RenderScript", r"renderscript|RenderScript|\bRS\b"),
                     ("missing native library", r"UnsatisfiedLinkError"), ("keystore", r"KeyStore|keystore")):
            if re.search(p, e):
                return k
        return "crash: " + e.strip()[:90]
    return "no window in front"


if __name__ == "__main__":
    new, base = rows("a64-" + sys.argv[1]), rows(sys.argv[2] if len(sys.argv) > 2 else "art154")
    both = [p for p in new if p in base]
    print("%d apps; clean here %d, clean there %d (of the same apps); abi %d" % (
        len(both), sum(bool(ok(new[p])) for p in both), sum(bool(ok(base[p])) for p in both), sum(new[p].get("install") == "ABI" for p in both)))
    groups = collections.defaultdict(list)
    for p in both:
        if ok(base[p]) and not ok(new[p]) and new[p].get("install") != "ABI":
            groups[cause(new[p])].append(p)
    print("clean on 32-bit, not here: %d" % sum(map(len, groups.values())))
    for c, l in sorted(groups.items(), key=lambda x: -len(x[1])):
        print("  %-3d %s\n      %s" % (len(l), c, " ".join(sorted(l))))
    print("clean here, not on 32-bit:", sorted(p for p in both if ok(new[p]) and not ok(base[p])))
