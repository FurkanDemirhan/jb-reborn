#!/usr/bin/env python3
"""api-sigcheck: public Android 10 constructors/methods (frameworks/base/api/current.txt) whose exact parameter list is missing on our ROM, for classes we have.
Needs artifacts/apidiff/sigs-ours.tsv (api-diff.py sigs ours). Name-level gaps are the tracker's job; this finds a missing OVERLOAD (same name, other parameters).
usage: scripts/api-sigcheck.py [--selfcheck]  -> artifacts/apidiff/sigcheck.tsv (class, signature)"""
import collections, os, re, sys
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
API = os.path.join(R, "ref/android-10/frameworks/base/api/current.txt")
LANG = set("String Object CharSequence Class Integer Long Boolean Float Double Character Byte Short Number Runnable Throwable Exception Iterable Comparable StringBuilder StringBuffer Thread Void Enum Math Process Readable Appendable AutoCloseable Cloneable Error RuntimeException Iterable".split())
PRIM = {"int", "long", "boolean", "float", "double", "char", "byte", "short", "void"}
ARR = {"I": "int", "J": "long", "Z": "boolean", "F": "float", "D": "double", "C": "char", "B": "byte", "S": "short"}

def strip_generics(s):
    out, d = [], 0
    for ch in s:
        if ch == "<": d += 1
        elif ch == ">": d -= 1
        elif d == 0: out.append(ch)
    return "".join(out)

def strip_annotations(s):
    out, i = [], 0
    while i < len(s):
        if s[i] == "@":
            m = re.compile(r"@[\w.]+").match(s, i); i = m.end()
            if i < len(s) and s[i] == "(":
                d = 0
                while i < len(s):
                    d += (s[i] == "(") - (s[i] == ")"); i += 1
                    if d == 0: break
        else: out.append(s[i]); i += 1
    return "".join(out)

def norm_api(t):
    t = strip_generics(t).strip()
    t = t.replace("...", "[]")
    base, arr = re.match(r"([^\[]*)((\[\])*)", t).group(1, 2)
    if base in PRIM: pass
    elif "." not in base: base = "java.lang." + base if base in LANG else "*"      # type variable: matches anything
    return base + arr

def norm_refl(t):
    n = 0
    while t.startswith("["): n += 1; t = t[1:]
    if n:
        t = ARR.get(t) or t[1:-1]
    return t.replace("$", ".") + "[]" * n

def api_members():
    cls, pkg = None, None
    for ln in open(API, errors="replace"):
        m = re.match(r"\s*package ([\w.]+) \{", ln)
        if m: pkg = m.group(1); continue
        m = re.match(r"\s*(?!ctor |method |field )[^;(]*?\b(?:class|interface|enum|@interface) ([\w.]+)", ln)
        if m and ln.rstrip().endswith("{"): cls = pkg + "." + m.group(1); continue
        m = re.match(r"\s*(ctor|method) (.*?)\((.*)\)(?: throws [\w., ]+)?;", ln)
        if m and cls:
            head = m.group(2).split()
            name = "<init>" if m.group(1) == "ctor" else head[-1]
            params = [norm_api(p) for p in strip_generics(strip_annotations(m.group(3))).split(",") if p.strip()]
            yield cls, name, params

def ours():
    d = collections.defaultdict(list)
    for ln in open(os.path.join(R, "artifacts/apidiff/sigs-ours.tsv"), errors="replace"):
        p = ln.rstrip("\n").split("\t")
        if p[0] == "S":
            name, _, rest = p[2].partition("(")
            cls, ps = p[1].replace("$", "."), [norm_refl(x) for x in rest.partition(")")[0].split(",") if x]
            d[(cls, name)].append(ps)
            if name == "<init>" and ps and ps[0] == cls.rpartition(".")[0]: d[(cls, name)].append(ps[1:])   # inner class: the outer instance is not in the API
    return d

def same(a, b): return len(a) == len(b) and all(x == y or (x.startswith("*") and y.endswith(x[1:]) and (x[1:] or "." in y or y.isalpha())) for x, y in zip(a, b))

def missing():
    have = ours(); out = []
    classes = {c for c, _ in have}
    for c, n, ps in api_members():
        if c in classes and not any(same(ps, h) for h in have.get((c, n), [])) and any(k[0] == c for k in [(c, n)]) and ((c, n) in have or n == "<init>"):
            out.append((c, "%s(%s)" % (n, ", ".join(ps))))
    return out

if __name__ == "__main__":
    if "--selfcheck" in sys.argv:
        assert norm_api("java.util.List<java.lang.String>[]") == "java.util.List[]" and norm_api("String...") == "java.lang.String[]" and norm_api("T") == "*"
        assert norm_refl("[Ljava.lang.String;") == "java.lang.String[]" and norm_refl("[[I") == "int[][]" and norm_refl("a.B$C") == "a.B.C"
        assert same(["*[]", "int"], ["java.lang.Object[]", "int"]) and not same(["*[]"], ["int"]) and strip_annotations("@A(x=1, y=2) int, @B long") == " int,  long"
        assert same(["*", "int"], ["x", "int"]) and not same(["int"], ["long"]); print("ok"); sys.exit()
    out = missing()
    with open(os.path.join(R, "artifacts/apidiff/sigcheck.tsv"), "w") as f: f.write("".join("%s\t%s\n" % x for x in out))
    print("%d public Android 10 overloads missing in %d classes" % (len(out), len({c for c, _ in out})))
