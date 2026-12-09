#!/usr/bin/env python3
"""api-stubgen: add *default-behaviour* stubs for public API 18-29 methods that Android 4.2.2 lacks, so apps that call them
unguarded (minSdk >= 18..29) get a benign result instead of VerifyError/NoSuchMethodError.
usage: scripts/api-stubgen.py [--apply] [--only pkg.Class,...] [--pkgs android.,java.] [--skip scripts/api-stubgen.skip]
  dry-run (default) prints counts and writes docs/generated/api-stubs-manifest.txt; --apply edits the Java sources.
Scope: methods of non-interface classes (no ctors, no abstract, no fields: constants are inlined by app compilers).
Rules: parameter/return types must exist in the 4.2.2 API (or be bare java.lang names / type variables); a method whose
(name, simple param types) is already declared in the class file (hand-written backport) or in the 4.2.2 hierarchy is skipped.
Bodies: void {}, boolean false, numbers 0, List/Set/Map/Collection -> empty, arrays -> empty, other references -> null.
Inserted at the end of the class body inside `// jbr-stubgen begin/end` markers (idempotent: re-running replaces the block)."""
import argparse, collections, os, re, sys
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(R, "scripts"))
import importlib.util
_s = importlib.util.spec_from_file_location("gapscan", os.path.join(R, "scripts/gap-scan.py")); G = importlib.util.module_from_spec(_s); _s.loader.exec_module(G)

ap = argparse.ArgumentParser(); ap.add_argument("--apply", action="store_true"); ap.add_argument("--only", default="")
ap.add_argument("--pkgs", default="android.,java.,javax."); ap.add_argument("--skip", default=os.path.join(R, "scripts/api-stubgen.skip"))
a = ap.parse_args()
SKIP = set(l.strip() for l in open(a.skip)) if os.path.exists(a.skip) else set()
SKIP = {s for s in SKIP if s and not s.startswith("#")}
IMPL = {}
_impl = os.path.join(R, "scripts/api-stubgen.impl")
if os.path.exists(_impl):
    for _l in open(_impl):
        if _l.strip() and not _l.startswith("#") and "\t" in _l:
            _k, _b = _l.rstrip("\n").split("\t", 1); IMPL[_k] = _b

MODS = {"public", "protected", "static", "final", "abstract", "synchronized", "native", "default", "strictfp", "transient"}
PRIM = {"void", "boolean", "byte", "char", "short", "int", "long", "float", "double"}
class _Ann:
    """strip @Annotation and @Annotation(...) incl. nested parentheses and quoted strings"""
    def sub(self, _repl, text):
        out, i, n = [], 0, len(text)
        while i < n:
            if text[i] == "@" and i + 1 < n and (text[i + 1].isalpha() or text[i + 1] == "_"):
                j = i + 1
                while j < n and (text[j].isalnum() or text[j] in "._"): j += 1
                if j < n and text[j] == "(":
                    d, inq = 0, False
                    while j < n:
                        c = text[j]
                        if c == '"' and text[j - 1] != "\\": inq = not inq
                        elif not inq: d += (c == "(") - (c == ")")
                        j += 1
                        if d == 0: break
                while j < n and text[j] == " ": j += 1
                i = j
            else: out.append(text[i]); i += 1
        return "".join(out)
ANN = _Ann()

def split_top(s, sep=","):
    out, d, cur = [], 0, ""
    for ch in s:
        if ch in "<(": d += 1
        elif ch in ">)": d -= 1
        if ch == sep and d == 0: out.append(cur.strip()); cur = ""
        else: cur += ch
    if cur.strip(): out.append(cur.strip())
    return out

def simple(t):
    t = re.sub(r"<.*>", "", t.strip()); v = t.endswith("...") or t.endswith("[]")
    t = t.replace("...", "").replace("[]", "")
    t = t.split(".")[-1]
    if re.fullmatch(r"[A-Z][A-Z0-9]?", t): t = "T"          # type variable names differ between 4.2.2 sources and the A10 api
    return t + ("[]" if v else "")

def parse_methods(path):
    """-> {fqn: dict(kind, sup, ifs, methods=[(mods,gen,ret,name,params[],throws)])} with full signatures."""
    res, pkg, cur = {}, "", None
    for line in open(path, errors="replace"):
        if line.startswith("package "): pkg = line.split()[1]; continue
        m = G.class_header(line)
        if m:
            kind, name, sup, ifs = m.groups(); fq = pkg + "." + name
            ifl = (ifs or "").replace(",", " ").split()
            if sup and " " in sup.strip(): ifl = sup.split() + ifl; sup = None
            elif sup and kind == "interface": ifl = [sup] + ifl; sup = None
            cur = res.setdefault(fq, dict(kind=kind, sup=sup, ifs=ifl, methods=[])); continue
        s = line.strip()
        if cur is not None and s.startswith("field "):
            _f = ANN.sub("", s[6:]).rstrip(";").strip(); _f = re.sub(r"\s*//.*$", "", _f)
            _val = None
            if " = " in _f: _f, _val = _f.split(" = ", 1)
            _t = _f.split(); _m = []
            while _t and _t[0] in MODS: _m.append(_t.pop(0))
            if len(_t) >= 2: cur.setdefault("fields", []).append((tuple(_m), " ".join(_t[:-1]), _t[-1], _val))
            continue
        if cur is not None and s.startswith("ctor "):
            _c = ANN.sub("", s[5:]).rstrip(";").strip(); _c = _c[_c.index("(") + 1:_c.rindex(")")]
            cur.setdefault("ctors", []).append(split_top(_c))
            continue
        if cur is None or not s.startswith("method "): continue
        s = ANN.sub("", s[len("method "):]).rstrip(";").strip()
        thr = []
        if " throws " in s: s, t = s.split(" throws ", 1); thr = [x.strip() for x in t.split(",")]
        i = s.index("("); head, params = s[:i], s[i + 1:s.rindex(")")]
        toks = head.split(); mods = []
        while toks and toks[0] in MODS: mods.append(toks.pop(0))
        rest = " ".join(toks); gen = ""
        if rest.startswith("<"):
            d = 0
            for j, ch in enumerate(rest):
                d += ch == "<"; d -= ch == ">"
                if d == 0: gen = rest[:j + 1]; rest = rest[j + 1:].strip(); break
        ret, name = rest.rsplit(" ", 1)
        cur["methods"].append((tuple(mods), gen, ret.strip(), name, split_top(params), thr))
    return res

print("parsing APIs...", flush=True)
A17 = parse_methods(G.API17); A29 = parse_methods(G.API29)

GEN = set()
_gm = os.path.join(R, "docs/generated/api-stub-classes-manifest.txt")
if os.path.exists(_gm): GEN = {l.strip() for l in open(_gm) if l.strip()}
UNUSABLE = {"android.app.Notification.Action", "android.app.FragmentContainer"}   # exist in 4.2.2 but are private / package-private
def has_source(tok):
    """top-level class exists in the 4.2.2 *sources* (hidden API included); nested names must come from the api file"""
    return tok in IDX

def types_ok(m, typevars):
    mods, gen, ret, name, params, thr = m
    if any(ch in (ret + gen + "".join(params)) for ch in '@="{}'): return False   # leftovers of an unparsed annotation
    for t in [ret] + params + thr:
        for tok in re.findall(r"[A-Za-z_][\w.]*", re.sub(r"\b(extends|super)\b", " ", t)):
            if tok in PRIM or tok in typevars: continue
            if "." not in tok:
                if tok[0].isupper() and len(tok) > 1 and tok not in JAVALANG: return False   # unknown bare name
                continue
            if tok in UNUSABLE: return False
            if tok in A17 or tok in GEN or has_source(tok): continue
            # nested/member reference like pkg.Outer.Inner is a key in A17; anything else is unknown
            return False
    return True
JAVALANG = {"String", "Object", "Class", "Runnable", "Throwable", "Exception", "RuntimeException", "CharSequence", "Number", "Integer",
            "Long", "Float", "Double", "Boolean", "Byte", "Short", "Character", "Void", "Iterable", "Comparable", "Enum", "Thread",
            "StringBuilder", "StringBuffer", "Process", "ClassLoader", "Error", "Math", "System", "Override", "Deprecated",
            "IllegalArgumentException", "IllegalStateException", "SecurityException", "InterruptedException", "AutoCloseable",
            "UnsupportedOperationException", "IndexOutOfBoundsException", "NullPointerException", "Cloneable", "StackTraceElement",
            "NumberFormatException", "ClassNotFoundException", "CloneNotSupportedException", "Appendable", "Readable", "Package"}

def typevars_of(gen, cls_gen=""):
    return set(re.findall(r"[<,]\s*([A-Z]\w*)", gen)) | set(re.findall(r"^<\s*([A-Z]\w*)", gen))

def hier_has(fq, key, seen=None):
    c = A17.get(fq)
    if c is None: return False
    if key in {(m[3], tuple(simple(p) for p in m[4])) for m in c["methods"]}: return True
    seen = seen or set()
    for p in ([c["sup"]] if c["sup"] else []) + c["ifs"]:
        if p not in seen:
            seen.add(p)
            if hier_has(p, key, seen): return True
    return False

# ---- source index
print("indexing sources...", flush=True)
ROOTS = [os.path.join(R, "aosp-4.2.2/frameworks/base"), os.path.join(R, "aosp-4.2.2/libcore")]
if os.environ.get("JBR_STUB_ROOTS"):   # e.g. aosp-art/libcore (ART tree: 5.1 core already has many members; existing declarations are skipped)
    ROOTS = [os.path.join(R, r) for r in os.environ["JBR_STUB_ROOTS"].split(":")]
IDX = {}
for root in ROOTS:
    for dp, dn, fn in os.walk(root):
        dn[:] = [d for d in dn if d not in ("tests", "test", "samples", "docs", ".git", "out", "cmds", "packages", "native", "tools", "cts")]
        for f in fn:
            if not f.endswith(".java"): continue
            p = os.path.join(dp, f)
            with open(p, errors="replace") as fh: head = fh.read(6000)
            m = re.search(r"^\s*package\s+([\w.]+)\s*;", re.sub(r"/\*.*?\*/", "", head, flags=re.S), re.M)
            if not m: continue
            key = m.group(1) + "." + f[:-5]
            if key not in IDX or len(p) < len(IDX[key]): IDX[key] = p

def find_file(fq):
    """fq = pkg.Outer.Inner -> (file, [Outer, Inner])"""
    parts = fq.split(".")
    for i in range(len(parts), 1, -1):
        k = ".".join(parts[:i])
        if k in IDX: return IDX[k], parts[i:]
    return None, None

def mask(src):
    """Return src with comments/strings/chars blanked (same length) so brace matching ignores them."""
    out, i, n = [], 0, len(src)
    while i < n:
        c = src[i]
        if src.startswith("//", i):
            j = src.find("\n", i); j = n if j < 0 else j; out.append(" " * (j - i)); i = j
        elif src.startswith("/*", i):
            j = src.find("*/", i + 2); j = n if j < 0 else j + 2; out.append("".join(" " if ch != "\n" else "\n" for ch in src[i:j])); i = j
        elif c in "\"'":
            j = i + 1
            while j < n and src[j] != c:
                j += 2 if src[j] == "\\" else 1
            j = min(j + 1, n); out.append(c + " " * (j - i - 2) + c if j - i >= 2 else c); i = j
        else: out.append(c); i += 1
    return "".join(out)

def class_body(masked, names):
    """Locate the body span (open+1, close) of nested class path `names`; each name must be a DIRECT child of its container."""
    lo, hi = 0, len(masked)
    for nm in names:
        rx = re.compile(r"\b(?:class|interface|enum)\s+%s\b[^{;]*\{" % re.escape(nm))
        pos, found = lo, None
        while True:
            m = rx.search(masked, pos, hi)
            if not m: break
            depth = masked.count("{", lo, m.start()) - masked.count("}", lo, m.start())
            if depth == 0 or lo == 0 and depth == 0: found = m; break
            pos = m.end()
        if not found: return None
        d, j = 1, found.end()
        while j < hi and d:
            ch = masked[j]; d += (ch == "{") - (ch == "}"); j += 1
        lo, hi = found.end(), j - 1
    return lo, hi

def declared(masked_body):
    out = set()
    for m in re.finditer(r"\b(\w+)\s*\(([^()]*)\)\s*(?:throws[^{;]*)?[{;]", masked_body):
        ps = split_top(re.sub(r"\bfinal\b", "", ANN.sub("", m.group(2))))
        ts = []
        for p in ps:
            p = p.strip()
            t = p.rsplit(None, 1)[0] if " " in p else p
            ts.append(simple(t))
        out.add((m.group(1), tuple(ts)))
    return out

def supers(fq, seen=None):
    seen = seen if seen is not None else set(); c = A29.get(fq) or A17.get(fq)
    if not c: return seen
    for p in ([c["sup"]] if c["sup"] else []) + c["ifs"]:
        if p not in seen: seen.add(p); supers(p, seen)
    return seen

def body_for(ret, fq=None, static=False):
    if ret == "void": return ""
    if fq and not static and (ret == fq or ret in supers(fq)): return "return this;"   # fluent setters/builders
    if ret == "boolean": return "return false;"
    if ret in PRIM: return "return 0;"
    base = re.sub(r"<.*>", "", ret)
    if base.endswith("[]"):
        el = re.sub(r"<.*>", "", ret)[:-2]
        return "return null;" if simple(el) == "T" or "<" in ret.split("[")[0] or "[]" in el else "return new %s[0];" % el
    return {"java.util.List": "return java.util.Collections.emptyList();", "java.util.Set": "return java.util.Collections.emptySet();",
            "java.util.Map": "return java.util.Collections.emptyMap();",
            "java.util.Collection": "return java.util.Collections.emptyList();"}.get(base, "return null;")

EXCLUDE = ("android.renderscript.",)    # niche + silent no-ops would mislead; add packages here
plan, stats = collections.defaultdict(list), collections.Counter()
only = set(a.only.split(",")) if a.only else None
pk = tuple(a.pkgs.split(","))
for fq, c29 in sorted(A29.items()):
    if c29["kind"] != "class" or fq not in A17 or not fq.startswith(pk) or fq.startswith(EXCLUDE): continue
    if only and fq not in only: continue
    for m in c29["methods"]:
        mods, gen, ret, name, params, thr = m
        if "default" in mods: stats["abstract"] += 1; continue   # (abstract methods of classes become concrete stubs: subclasses override them)
        key = (name, tuple(simple(p) for p in params))
        if hier_has(fq, key): continue
        sig = "%s#%s(%s)" % (fq, name, ",".join(simple(p) for p in params))
        if sig in SKIP: stats["skiplist"] += 1; continue
        if not types_ok(m, typevars_of(gen) | set(re.findall(r"\b([A-Z])\b", gen))): stats["types"] += 1; continue
        plan[fq].append(m); stats["candidate"] += 1

touched, stripped = set(), set()
_fd = {}
def file_declared(fq):
    f, _ = find_file(fq)
    if not f: return set()
    if f not in _fd: _fd[f] = declared(mask(open(f, errors="surrogateescape").read()))
    return _fd[f]
def chain_declared(fq):
    """methods (incl. @hide ones) declared in the *source* of every superclass of fq: a stub here must not shadow them"""
    out, c, seen = set(), A17.get(fq) or A29.get(fq), set()
    while c and c["sup"] and c["sup"] not in seen:
        seen.add(c["sup"]); out |= file_declared(c["sup"]); c = A17.get(c["sup"]) or A29.get(c["sup"])
    return out
# missing NON-constant fields of existing classes (constants are inlined by the apps' compilers and need nothing)
field_need = {}
for fq, c29 in A29.items():
    if c29["kind"] != "class" or fq not in A17 or not fq.startswith(pk) or fq.startswith(EXCLUDE) or (only and fq not in only): continue
    have17 = set()
    _c, _seen = A17[fq], set()
    while _c:
        have17 |= {f[2] for f in _c.get("fields", [])}
        _n = _c["sup"]
        if not _n or _n in _seen: break
        _seen.add(_n); _c = A17.get(_n)
    for mods, ty, name, val in c29.get("fields", []):
        if val is not None or name in have17 or "%s#field %s" % (fq, name) in SKIP: continue
        if not types_ok(((), "", ty, "", [], []), set(re.findall(r"\b([A-Z])\b", ty))): continue
        field_need.setdefault(fq, []).append((mods, ty, name)); plan.setdefault(fq, [])
# classes whose Android 10 API has the (Context, AttributeSet, int defStyleAttr, int defStyleRes) constructor: add it, delegating to the
# 3-argument one (the style resource is ignored: shortcut, see docs)
FOUR = ["Context", "AttributeSet", "int", "int"]
ctor_need = set()
for fq, c29 in A29.items():
    if c29["kind"] != "class" or fq not in A17 or not fq.startswith(pk) or (only and fq not in only): continue
    if any([simple(t) for t in cs] == FOUR for cs in c29.get("ctors", [])) and not any([simple(t) for t in cs] == FOUR for cs in A17[fq].get("ctors", [])):
        ctor_need.add(fq); plan.setdefault(fq, [])
applied, skipped_decl, skipped_chain, nofile, manifest = 0, 0, 0, [], []

for fq, ms in sorted(plan.items()):
    f, names = find_file(fq)
    if not f: nofile.append(fq); continue
    src = open(f, errors="surrogateescape").read()
    # idempotent: drop an existing generated block
    if f not in stripped:   # once per file and run: later classes of the same file (nested ones) must keep earlier blocks
        stripped.add(f); src = re.sub(r"\n[ \t]*// jbr-stubgen begin.*?// jbr-stubgen end[^\n]*\n", "\n", src, flags=re.S)
    mk = mask(src); span = class_body(mk, [os.path.basename(f)[:-5]] + list(names))
    if not span: nofile.append(fq + " (class body not found)"); continue
    have = declared(mk[span[0]:span[1]]); add = []; inherited = chain_declared(fq)
    for mods, gen, ret, name, params, thr in ms:
        if (name, tuple(simple(p) for p in params)) in have: skipped_decl += 1; continue
        if (name, tuple(simple(p) for p in params)) in inherited: skipped_chain += 1; continue
        ps = ", ".join("%s p%d" % (re.sub(r"\.\.\.$", "...", p) , i) for i, p in enumerate(params))
        vis = "protected" if "protected" in mods else "public"
        st = " static" if "static" in mods else ""
        th = (" throws " + ", ".join(thr)) if thr else ""
        add.append("    /**\n     * jbr [compat stub]: API 18-29 method, default behaviour only.\n     * @hide\n     */\n    %s%s %s%s %s(%s)%s { %s }\n" % (
            vis, st, (gen + " ") if gen else "", ret, name, ps, th, IMPL.get("%s#%s(%s)" % (fq, name, ",".join(simple(p) for p in params)), body_for(ret, fq, bool(st)))))
        manifest.append("%s#%s(%s)" % (fq, name, ",".join(simple(p) for p in params)))
    if fq in field_need:
        _body = mk[span[0]:span[1]]
        for mods_f, ty, name in field_need[fq]:
            if re.search(r"\b%s\s*(?:=|;|,)" % re.escape(name), _body): continue      # already declared in the source (possibly hidden)
            static = "static" in mods_f; final = "final" in mods_f
            default = "false" if ty == "boolean" else ("0" if ty in PRIM else "null")
            add.append("    /**\n     * jbr [compat stub]: API 18-29 field, default value only.\n     * @hide\n     */\n    public%s%s %s %s%s;\n" % (
                " static" if static else "", " final" if (static and final) else "", ty, name, (" = " + default) if (static and final) else (" = " + default if static else "")))
            manifest.append("%s#field %s" % (fq, name))
    if fq in ctor_need:
        cls = names[-1] if names else os.path.basename(f)[:-5]
        if (cls, ("Context", "AttributeSet", "int", "int")) not in have and (cls, ("Context", "AttributeSet", "int")) in have:
            add.append("    /**\n     * jbr [compat stub]: API 21 constructor, the style resource is ignored.\n     * @hide\n     */\n    public %s(android.content.Context p0, android.util.AttributeSet p1, int p2, int p3) { this(p0, p1, p2); }\n" % cls)
            manifest.append("%s#<init>(Context,AttributeSet,int,int)" % fq)
    if not add: continue
    touched.add(f)
    block = "\n    // jbr-stubgen begin\n" + "".join(add) + "    // jbr-stubgen end\n"
    applied += len(add)
    if a.apply:
        out = src[:span[1]] + block + src[span[1]:]
        open(f, "w", errors="surrogateescape").write(out)
BLK = re.compile(r"\n[ \t]*// jbr-stubgen begin.*?// jbr-stubgen end[^\n]*\n", re.S)
if a.apply:   # classes no longer planned (excluded / skip-listed): remove their old generated block
    for f in set(IDX.values()) - touched:
        t = open(f, errors="surrogateescape").read()
        if "jbr-stubgen begin" in t: open(f, "w", errors="surrogateescape").write(BLK.sub("\n", t)); print("stripped stale block:", f)
os.makedirs(os.path.join(R, "docs/generated"), exist_ok=True)
open(os.path.join(R, "docs/generated/api-stubs-manifest.txt"), "w").write("\n".join(sorted(manifest)) + "\n")
print(dict(stats), "classes:", len(plan), "stubs to add:", applied, "already hand-written:", skipped_decl, "inherited from source superclass:", skipped_chain, "no source file:", len(nofile))
for n in nofile[:15]: print("  nofile:", n)
print("APPLIED" if a.apply else "dry-run (use --apply)")
