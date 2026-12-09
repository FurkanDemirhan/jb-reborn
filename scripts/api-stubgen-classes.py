#!/usr/bin/env python3
"""api-stubgen-classes: add *default-behaviour* versions of whole android.* classes (API 18-29) that the corpus references and
the built image lacks (NoClassDefFoundError today).  Companion of api-stubgen.py (which adds methods to existing classes).
usage: scripts/api-stubgen-classes.py [--apply] [--all] [--min-apps N] [--only a.B,c.D]
  default scope: android.* classes referenced by >= --min-apps corpus apps (corpus/gap-built.json) + their supertype closure;
  --all: every android.* class of Android 10's API that the image lacks (large).  Dry run by default.
Output: new files under frameworks/base/core/java/<pkg>/<Name>.java for new top-level classes; nested classes of an EXISTING outer
class are inserted into the outer file inside `// jbr-stubgen-classes begin/end`.  Every class is `@hide` (no SDK API change).
Classes listed in scripts/api-stubgen-classes.skip are never generated (use it for hand-written classes and conflicts).
Limits: no annotations/interface default+static methods (javac 7), enums get constants only, members with unavailable types are dropped."""
import argparse, collections, json, os, re, struct, sys, zipfile, importlib.util
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ap = argparse.ArgumentParser(); ap.add_argument("--apply", action="store_true"); ap.add_argument("--all", action="store_true")
ap.add_argument("--min-apps", type=int, default=1); ap.add_argument("--only", default="")
ap.add_argument("--pkg", default="android."); ap.add_argument("--exclude", default="android.health.,android.service.credentials,android.credentials,android.adservices,android.app.ondeviceintelligence,android.window,android.companion.virtual,android.safetycenter,android.app.appfunctions,android.icu,android.hardware.camera2,android.hardware.biometrics,android.hardware.fingerprint,android.net.wifi.aware,android.net.wifi.rtt,android.telephony.mbms,android.telephony.euicc,android.service.autofill,android.view.autofill,android.app.slice,android.media.metrics,android.media.tv,android.service.carrier,android.telephony.ims,android.nfc.cardemulation,android.renderscript,android.media.audiofx")
a = ap.parse_args()
_s = importlib.util.spec_from_file_location("gapscan", os.path.join(R, "scripts/gap-scan.py")); G = importlib.util.module_from_spec(_s); _s.loader.exec_module(G)
SK = os.path.join(R, "scripts/api-stubgen-classes.skip")
SKIP = {l.strip() for l in open(SK)} if os.path.exists(SK) else set()
SKIP = {s for s in SKIP if s and not s.startswith("#")}
UNUSABLE = {"android.app.Notification.Action", "android.app.FragmentContainer"}   # exist in 4.2.2 but are private / package-private
PRIM = {"void", "boolean", "byte", "char", "short", "int", "long", "float", "double"}
MODS = {"public", "protected", "static", "final", "abstract", "synchronized", "native", "default", "strictfp", "transient", "volatile", "private"}
JAVALANG = {"String", "Object", "Class", "Runnable", "Throwable", "Exception", "RuntimeException", "CharSequence", "Number", "Integer", "Long",
            "Float", "Double", "Boolean", "Byte", "Short", "Character", "Void", "Iterable", "Comparable", "Enum", "Thread", "StringBuilder",
            "StringBuffer", "Process", "ClassLoader", "Error", "Math", "System", "IllegalArgumentException", "IllegalStateException",
            "SecurityException", "InterruptedException", "AutoCloseable", "UnsupportedOperationException", "IndexOutOfBoundsException",
            "NullPointerException", "Cloneable", "StackTraceElement", "NumberFormatException", "ClassNotFoundException", "Appendable",
            "Readable", "Package", "CloneNotSupportedException", "ReflectiveOperationException"}

# ---------- annotation stripping (balanced parentheses) and helpers shared with api-stubgen.py
def strip_ann(text):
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

def split_top(s, sep=","):
    out, d, cur = [], 0, ""
    for ch in s:
        if ch in "<(": d += 1
        elif ch in ">)": d -= 1
        if ch == sep and d == 0: out.append(cur.strip()); cur = ""
        else: cur += ch
    if cur.strip(): out.append(cur.strip())
    return out

def strip_gen(t):
    while True:
        n = re.sub(r"<[^<>]*>", "", t)
        if n == t: return t
        t = n

def bare(t): return strip_gen(strip_ann(t)).strip()

# ---------- Android 10 API with full member info
HDR = re.compile(r"^  (.*?)\b(class|interface|enum|@interface) (\S.*?) \{$")
def parse_a29(path):
    res, pkg, cur = {}, "", None
    for line in open(path, errors="replace"):
        if line.startswith("package "): pkg = line.split()[1]; continue
        if line.startswith("  ") and not line.startswith("    "):
            h = strip_ann(line.rstrip()).replace("  ", " ", 1) if False else strip_ann(line.rstrip())
            m = re.match(r"^\s{2}((?:[a-z]+ )*)(class|interface|enum|@interface) (.+) \{$", h)
            if not m: cur = None; continue
            mods, kind, rest = m.groups()
            # rest = Name<G> [extends X] [implements A B]
            sup, ifs = None, []
            # split at " extends " / " implements " that are NOT inside <...> (generics may contain "extends" themselves)
            depth, marks = 0, []
            for ci, ch in enumerate(rest):
                if ch == "<": depth += 1
                elif ch == ">": depth -= 1
                elif depth == 0 and rest.startswith(" extends ", ci): marks.append(("extends", ci))
                elif depth == 0 and rest.startswith(" implements ", ci): marks.append(("implements", ci))
            parts_ = {}
            for k, (kw, ci) in enumerate(marks):
                end = marks[k + 1][1] if k + 1 < len(marks) else len(rest)
                parts_[kw] = rest[ci + len(kw) + 2:end].strip()
            if marks: rest = rest[:marks[0][1]]
            if "implements" in parts_: ifs = split_top(parts_["implements"], " ")
            if "extends" in parts_:
                if kind == "interface": ifs = split_top(parts_["extends"], " ")
                else: sup = parts_["extends"].strip()
            name = rest.strip()
            base = re.sub(r"<.*>$", "", name); gen = name[len(base):]
            cur = res.setdefault(pkg + "." + base, dict(pkg=pkg, base=base, kind=kind, mods=set(mods.split()), gen=gen, sup=sup, ifs=ifs, ctors=[], methods=[], fields=[], consts=[]))
            continue
        s = line.strip()
        if cur is None or not s: continue
        s = strip_ann(s)
        if s.startswith("enum_constant "):
            cur["consts"].append(s.rstrip(";").split()[-1]); continue
        if s.startswith("field "):
            body = s[len("field "):].rstrip(";")
            body = re.sub(r"\s*//.*$", "", body)
            val = None
            if " = " in body: body, val = body.split(" = ", 1); val = val.rstrip(";").strip()
            toks = body.split(); mods = []
            while toks and toks[0] in MODS: mods.append(toks.pop(0))
            cur["fields"].append((tuple(mods), " ".join(toks[:-1]), toks[-1], val)); continue
        kind = "ctor" if s.startswith("ctor ") else "method" if s.startswith("method ") else None
        if not kind: continue
        s = s[len(kind) + 1:].rstrip(";").strip(); thr = []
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
        if kind == "ctor": cur["ctors"].append((tuple(mods), gen, split_top(params), thr))
        else:
            ret, name = rest.rsplit(" ", 1)
            cur["methods"].append((tuple(mods), gen, ret.strip(), name, split_top(params), thr))
    return res

print("parsing Android 10 api...", flush=True)
A29 = parse_a29(G.API29)

# ---------- what the image already has (built jars) + 4.2.2 sources
def uleb(d, o):
    v = s = 0
    while True:
        b = d[o]; o += 1; v |= (b & 0x7F) << s; s += 7
        if not b & 0x80: return v, o
def dex_classes(data, out):
    u32 = lambda o: struct.unpack_from("<I", data, o)[0]
    ssz, soff, tsz, toff = struct.unpack_from("<4I", data, 0x38)
    csz, coff = struct.unpack_from("<2I", data, 0x60)
    def string(i):
        o = u32(soff + 4 * i); _, o = uleb(data, o); return data[o:data.index(b"\0", o)].decode("utf-8", "replace")
    for i in range(csz):
        t = string(u32(toff + 4 * struct.unpack_from("<I", data, coff + 32 * i)[0]))
        out.add(t[1:-1].replace("/", ".").replace("$", "."))
EXIST = set()
for d in ("artifacts/fwjars-new", "artifacts/fwjars"):
    for jar in sorted(os.listdir(os.path.join(R, d))) if os.path.isdir(os.path.join(R, d)) else []:
        if jar.endswith(".jar"):
            z = zipfile.ZipFile(os.path.join(R, d, jar))
            for n in z.namelist():
                if re.fullmatch(r"classes\d*\.dex", n): dex_classes(z.read(n), EXIST)
_j8 = os.path.join(R, "aosp-4.2.2/libcore/jbr-java8/java8.jar")   # merged into core.dex at dex time only: javac 7 cannot see these types
if os.path.exists(_j8):
    _j8c = set(); dex_classes(zipfile.ZipFile(_j8).read("classes.dex"), _j8c)
    _ov = os.path.join(R, "aosp-4.2.2/libcore/jbr-java8/overlap.list")   # interfaces core's own sources also define: javac sees those
    _seen = {l.strip()[:-6].replace("/", ".").replace("$", ".") for l in open(_ov) if l.strip() and not l.startswith("java/time/")} if os.path.exists(_ov) else set()
    EXIST -= (_j8c - _seen)
print("image classes:", len(EXIST), flush=True)
def generated_nested(body, pkg):
    """exact dotted names of the classes declared inside '// jbr-stubgen-classes' blocks of one source file"""
    src = re.sub(r"//[^\n]*|/\*.*?\*/|\"(?:\\.|[^\"\\])*\"|'(?:\\.|[^'\\])'",
                 lambda mo: (" " if not mo.group(0).startswith("// jbr-stubgen-classes") else mo.group(0)), body, flags=re.S)
    out, stack, pending, inblock = set(), [], None, False
    for tok in re.finditer(r"// jbr-stubgen-classes (begin|end)|\b(?:class|interface|enum)\s+(\w+)|[{}]", src):
        t = tok.group(0)
        if tok.group(1): inblock = tok.group(1) == "begin"; continue
        if tok.group(2):
            pending = tok.group(2)
            if inblock: out.add(pkg + "." + ".".join([n for n in stack if n] + [pending]))
        elif t == "{": stack.append(pending); pending = None
        else:
            if stack: stack.pop()
    return out

IDX = {}
GEN_TOP, GEN_NESTED = set(), set()   # what this script generated earlier: never "existing", even if a built jar contains it
for root in (os.path.join(R, "aosp-4.2.2/frameworks/base"), os.path.join(R, "aosp-4.2.2/libcore")):
    for dp, dn, fn in os.walk(root):
        dn[:] = [x for x in dn if x not in ("tests", "test", "samples", "docs", ".git", "out", "cmds", "packages", "native", "tools", "cts")]
        for f in fn:
            if f.endswith(".java"):
                p = os.path.join(dp, f)
                with open(p, errors="replace") as fh: head = fh.read(6000)
                m = re.search(r"^\s*package\s+([\w.]+)\s*;", re.sub(r"/\*.*?\*/", "", head, flags=re.S), re.M)
                if "Generated by scripts/api-stubgen-classes.py" in head:   # our own output: regenerate, do not treat as existing
                    if m: GEN_TOP.add(m.group(1) + "." + f[:-5])
                    continue
                if m:
                    IDX.setdefault(m.group(1) + "." + f[:-5], p)
                    body = open(p, errors="replace").read()
                    if "jbr-stubgen-classes begin" in body: GEN_NESTED.update(generated_nested(body, m.group(1)))
EXIST = {c for c in EXIST if c not in GEN_NESTED and not any(c == t or c.startswith(t + ".") for t in GEN_TOP)}
print("image classes after removing our own generated ones:", len(EXIST), flush=True)
HAVE = EXIST | set(IDX)           # classes available to javac/at run time (top-level sources count)

# ---------- target set
corpus_refs = {}
gb = os.path.join(R, "corpus/gap-built.json")
if os.path.exists(gb):
    for pkg, v in json.load(open(gb)).items():
        for c in v["classes"]: corpus_refs.setdefault(c, set()).add(pkg)
excl = tuple(x for x in a.exclude.split(",") if x)
OVERLAYS = [os.path.join(R, "overlay/jbr-promoted-src"), os.path.join(R, "overlay/jbr-compat-src")]   # promoted (api-promote.py) first, hand-written last: hand-written wins
overlay_src = {}       # relative path -> source file
for _ov in OVERLAYS:
    for _dp, _dn, _fn in os.walk(_ov) if os.path.isdir(_ov) else []:
        for _f in _fn:
            if _f.endswith(".java"): overlay_src[os.path.relpath(os.path.join(_dp, _f), _ov)] = os.path.join(_dp, _f)
overlay_files = sorted(overlay_src)
overlay_classes = {f[:-5].replace(os.sep, ".") for f in overlay_files}
HAVE |= overlay_classes      # hand-written classes count as existing for type checks (also on the first run)
def wanted(c):
    if c in overlay_classes or any(c.startswith(o + ".") for o in overlay_classes): return False
    info = A29.get(c)
    if info and info["sup"] and bare(info["sup"]) in UNUSABLE: return False
    return wanted_(c)
def wanted_(c): return c.startswith(a.pkg) and not c.startswith(excl) and c not in HAVE and c in A29 and c not in SKIP and A29[c]["kind"] != "@interface"
if a.only: target = {c for c in a.only.split(",") if c in A29}
elif a.all: target = {c for c in A29 if wanted(c)}
else: target = {c for c, apps in corpus_refs.items() if len(apps) >= a.min_apps and wanted(c)}
# closure over supertypes and over enclosing classes that are themselves new
changed = True
while changed:
    changed = False
    for c in list(target):
        for sup in ([A29[c]["sup"]] if A29[c]["sup"] else []) + A29[c]["ifs"]:
            sb = bare(sup)
            if sb not in target and wanted(sb): target.add(sb); changed = True
        outer = c.rsplit(".", 1)[0]
        if outer in A29 and outer not in target and wanted(outer): target.add(outer); changed = True
print("classes to generate:", len(target), flush=True)
AVAIL = HAVE | target

# ---------- emission
def tok_ok(tok, tvars):
    if tok in UNUSABLE: return False
    if tok in PRIM or tok in tvars: return True
    if "." not in tok: return tok in JAVALANG or (len(tok) <= 2 and tok.isupper())
    return tok in AVAIL
def type_ok(t, tvars):
    return all(tok_ok(tok, tvars) for tok in re.findall(r"[A-Za-z_][\w.]*", re.sub(r"\b(extends|super)\b", " ", t)))
def tvars_of(*gens):
    out = set()
    for g in gens: out |= set(re.findall(r"[<,]\s*([A-Z]\w*)", g)) | set(re.findall(r"^<\s*([A-Z]\w*)", g))
    return out
def fix_gen(g, tv, texts):
    """declare single-letter type variables a member uses but neither class nor member declares (api file quirk)"""
    used = set()
    for t in texts: used |= set(re.findall(r"(?<![\w.])([A-Z][A-Z0-9]?)(?![\w.])", strip_ann(t)))
    miss = sorted(used - tv - tvars_of(g or "") - PRIMNAMES)
    if not miss: return g
    if g: return g[:-1] + ", " + ", ".join(miss) + ">"
    return "<" + ", ".join(miss) + ">"
PRIMNAMES = set()
def default_for(t):
    t = t.strip()
    if t == "boolean": return "false"
    if t in PRIM: return "0"
    return "null"
def supers_of(c, seen=None):
    seen = seen if seen is not None else set()
    info = A29.get(c)
    if not info: return seen
    for p in ([info["sup"]] if info["sup"] else []) + info["ifs"]:
        pb = bare(p)
        if pb not in seen: seen.add(pb); supers_of(pb, seen)
    return seen
def body_for(ret, c, static):
    if ret == "void": return ""
    if not static and (ret == c or ret in supers_of(c)): return "return this;"
    if ret == "boolean": return "return false;"
    if ret in PRIM: return "return 0;"
    b = strip_gen(ret)
    if b.endswith("[]"):
        el = b[:-2]
        return "return null;" if ((len(el) <= 2 and el.isupper()) or "[]" in el) else "return new %s[0];" % el
    return {"java.util.List": "return java.util.Collections.emptyList();", "java.util.Set": "return java.util.Collections.emptySet();",
            "java.util.Map": "return java.util.Collections.emptyMap();", "java.util.Collection": "return java.util.Collections.emptyList();"}.get(b, "return null;")
def super_ctor_args(c):
    """explicit super(...) call args if the superclass has no usable no-arg constructor"""
    info = A29[c]; sup = info["sup"]
    if not sup: return None
    sb = bare(sup); s = A29.get(sb)
    if not s or not s["ctors"] or any(not p for (_m, _g, p, _t) in s["ctors"]): return None
    params = min((p for (_m, _g, p, _t) in s["ctors"]), key=len)
    out = []
    for p in params:
        t = strip_gen(strip_ann(p)).replace("...", "[]")
        out.append(default_for(t) if t in PRIM else "(%s) null" % t)
    return ", ".join(out)

def mask(src):
    out, i, n = [], 0, len(src)
    while i < n:
        c = src[i]
        if src.startswith("//", i):
            j = src.find("\n", i); j = n if j < 0 else j; out.append(" " * (j - i)); i = j
        elif src.startswith("/*", i):
            j = src.find("*/", i + 2); j = n if j < 0 else j + 2; out.append("".join(" " if ch != "\n" else "\n" for ch in src[i:j])); i = j
        elif c in "\"'":
            j = i + 1
            while j < n and src[j] != c: j += 2 if src[j] == "\\" else 1
            j = min(j + 1, n); out.append(c + " " * (j - i - 2) + c if j - i >= 2 else c); i = j
        else: out.append(c); i += 1
    return "".join(out)
_abs_cache = {}
def source_has_abstract(fq):
    """does the 4.2.2 source of an existing class (top-level or nested) declare abstract methods that a concrete subclass must implement?"""
    if fq in _abs_cache: return _abs_cache[fq]
    parts = fq.split("."); res = False
    for i in range(len(parts), 1, -1):
        k = ".".join(parts[:i])
        if k in IDX:
            t = mask(open(IDX[k], errors="surrogateescape").read()); lo, hi = 0, len(t); ok = True
            for nm in [parts[i - 1]] + parts[i:]:
                rx = re.compile(r"\b(?:class|interface|enum)\s+%s\b[^{;]*\{" % re.escape(nm)); pos, m = lo, None
                while True:
                    cand = rx.search(t, pos, hi)
                    if not cand: break
                    if t.count("{", lo, cand.start()) - t.count("}", lo, cand.start()) == 0: m = cand; break
                    pos = cand.end()
                if not m: ok = False; break
                d, j = 1, m.end()
                while j < hi and d: d += (t[j] == "{") - (t[j] == "}"); j += 1
                lo, hi = m.end(), j - 1
            if ok: res = bool(re.search(r"\babstract\s+[\w<>\[\],.? ]+?\s+\w+\s*\(", t[lo:hi]))
            break
    _abs_cache[fq] = res
    return res

def abstract_names(fq):
    """names of abstract methods declared in the 4.2.2 source of an existing class (top-level or nested)"""
    key = ("names", fq)
    if key in _abs_cache: return _abs_cache[key]
    names = set()
    _ovp = overlay_src.get(fq.replace(".", os.sep) + ".java")          # promoted / hand-written class: read its overlay source
    if _ovp:
        t = mask(open(_ovp, errors="surrogateescape").read())
        names = set(re.findall(r"\babstract\s+[\w<>\[\],.? ]+?\s+(\w+)\s*\(", t))
        _abs_cache[key] = names
        return names
    parts = fq.split(".")
    for i in range(len(parts), 1, -1):
        k = ".".join(parts[:i])
        if k in IDX:
            t = mask(open(IDX[k], errors="surrogateescape").read()); lo, hi = 0, len(t); ok = True
            for nm in [parts[i - 1]] + parts[i:]:
                rx = re.compile(r"\b(?:class|interface|enum)\s+%s\b[^{;]*\{" % re.escape(nm)); pos, m = lo, None
                while True:
                    cand = rx.search(t, pos, hi)
                    if not cand: break
                    if t.count("{", lo, cand.start()) - t.count("}", lo, cand.start()) == 0: m = cand; break
                    pos = cand.end()
                if not m: ok = False; break
                d, j = 1, m.end()
                while j < hi and d: d += (t[j] == "{") - (t[j] == "}"); j += 1
                lo, hi = m.end(), j - 1
            if ok: names = set(re.findall(r"\babstract\s+[\w<>\[\],.? ]+?\s+(\w+)\s*\(", t[lo:hi]))
            break
    _abs_cache[key] = names
    return names

def must_be_abstract(c):
    info = A29[c]
    if info["kind"] != "class" or "abstract" in info["mods"] or not info["sup"]: return False
    sb = bare(info["sup"])
    if sb in target: return must_be_abstract(sb)     # inherits "cannot implement its abstract methods"
    if sb in ABSTRACT_OF_EXISTING: return False
    if any(a in supers_of(c) for a in ABSTRACT_OF_EXISTING): return False
    missing = abstract_names(sb) - {m[3] for m in info["methods"]}    # abstract methods of the superclass this class does not declare itself
    return bool(missing)

def emit(c, indent, nested):
    info = A29[c]; kind = info["kind"]; pad = " " * indent
    name = info["base"].rsplit(".", 1)[-1]
    mods = [m for m in ("public", "protected", "static", "final", "abstract") if m in info["mods"]]
    if not nested: mods = [m for m in mods if m != "static"]
    if nested and kind in ("interface", "enum") and "static" in mods: mods.remove("static")
    if kind == "interface": mods = [m for m in mods if m not in ("abstract", "final")]
    if must_be_abstract(c): mods = [m for m in mods if m != "final"] + ["abstract"]
    tv = tvars_of(info["gen"]); gen = info["gen"]
    head = "%s%s %s %s%s" % (pad, " ".join(mods), kind, name, gen)
    sup = info["sup"]
    if sup and kind == "class":
        if type_ok(sup, tv): head += " extends " + strip_ann(sup)
    ifs = [strip_ann(i) for i in info["ifs"] if type_ok(i, tv)]
    if ifs: head += (" extends " if kind == "interface" else " implements ") + ", ".join(ifs)
    lines = ([pad + "/**", pad + " * jbr [compat stub]. @hide", pad + " */"] if nested else []) + [head + " {"]
    inner = pad + "    "
    if kind == "enum":
        lines.append(inner + (", ".join(info["consts"]) or "") + ";")
    seen = set()
    for m_, t, n, v in info["fields"]:
        if kind == "enum" or not type_ok(t, tv): continue
        mm = [x for x in m_ if x in ("public", "protected", "static", "final")]
        if kind == "interface": mm = []
        static = "static" in m_; final = "final" in m_
        if v is not None: init = " = " + v
        elif static and final: init = " = " + default_for(t)
        else: init = ""; mm = [x for x in mm if x != "final"]
        if n in seen: continue
        seen.add(n); lines.append("%s%s %s %s%s;" % (inner, " ".join(mm), t, n, init))
    if kind == "class":
        sargs = super_ctor_args(c)
        had_ctor = False
        for m_, g, params, thr in info["ctors"]:
            g = fix_gen(g, tv, params)
            if not all(type_ok(p, tv | tvars_of(g)) for p in params + thr): continue
            had_ctor = True
            vis = "protected" if "protected" in m_ else "public"
            ps = ", ".join("%s p%d" % (p, i) for i, p in enumerate(params))
            sc = ("super(%s); " % sargs) if sargs else ""
            lines.append("%s%s%s %s(%s)%s { %s}" % (inner, vis, (" " + g) if g else "", name, ps, (" throws " + ", ".join(thr)) if thr else "", sc))
        if not had_ctor and sargs: lines.append("%s%s() { super(%s); }" % (inner, name, sargs))
    done = set()
    if kind != "enum":
        for mods_, g, ret, mname, params, thr in info["methods"]:
            if kind == "interface" and ("default" in mods_ or "static" in mods_): continue   # javac 7 cannot compile them
            g = fix_gen(g, tv, [ret] + params)
            if not all(type_ok(x, tv | tvars_of(g)) for x in [ret] + params + thr): continue
            key = (mname, tuple(strip_gen(strip_ann(p)).split(".")[-1] for p in params))
            if key in done: continue
            done.add(key)
            ps = ", ".join("%s p%d" % (p, i) for i, p in enumerate(params))
            static = "static" in mods_; abstract = "abstract" in mods_ or kind == "interface"
            vis = "" if kind == "interface" else ("protected " if "protected" in mods_ else "public ")
            th = (" throws " + ", ".join(thr)) if thr else ""
            gg = (g + " ") if g else ""
            if abstract and kind == "class": lines.append("%s%sabstract %s%s %s(%s)%s;" % (inner, vis, gg, ret, mname, ps, th))
            elif kind == "interface": lines.append("%s%s%s %s(%s)%s;" % (inner, gg, ret, mname, ps, th))
            else: lines.append("%s%s%s%s%s %s(%s)%s { %s }" % (inner, vis, "static " if static else "", gg, ret, mname, ps, th, body_for(ret, c, static)))
    if kind == "class" and "abstract" not in info["mods"]:
        # abstract methods of generated superclasses/interfaces that this class does not declare itself
        for sc in sorted(supers_of(c) & target):
            sinfo = A29[sc]
            for mods_, g, ret, mname, params, thr in sinfo["methods"]:
                if not ("abstract" in mods_ or sinfo["kind"] == "interface"): continue
                if "default" in mods_ or "static" in mods_: continue
                g = fix_gen(g, tv, [ret] + params)
                key = (mname, tuple(strip_gen(strip_ann(p)).split(".")[-1] for p in params))
                if key in done or not all(type_ok(x, tv | tvars_of(g)) for x in [ret] + params + thr): continue
                done.add(key)
                ps = ", ".join("%s p%d" % (p, i) for i, p in enumerate(params))
                lines.append("%spublic %s%s %s(%s)%s { %s }" % (inner, (g + " ") if g else "", ret, mname, ps, (" throws " + ", ".join(thr)) if thr else "", body_for(ret, c, False)))
        # abstract methods of EXISTING framework superclasses that subclasses must implement
        for anc, decl in ABSTRACT_OF_EXISTING.items():
            if anc in supers_of(c) and all(("(" + d.split("(")[0].split()[-1]) not in "".join(lines) for d in decl):
                for d in decl: lines.append(inner + d)
    lines.append(pad + "}")
    return lines

ABSTRACT_OF_EXISTING = {"android.view.ViewGroup": ["protected void onLayout(boolean p0, int p1, int p2, int p3, int p4) { }"]}

# group: top-level new classes -> own file; nested classes of existing outers -> inserted into outer file
files, inserts = collections.OrderedDict(), collections.defaultdict(list)
def outer_chain(c):
    """-> (top-level fq, [nested names]) using the longest prefix that is a known top-level class"""
    parts = c.split(".")
    for i in range(len(parts) - 1, 1, -1):
        k = ".".join(parts[:i])
        if k in HAVE or k in A29 and k in target and A29[k]["base"] == k.rsplit(".", 1)[-1]: return k, parts[i:]
    return c, []
def children(c): return sorted(x for x in target if x.startswith(c + ".") and x.count(".") == c.count(".") + 1)
def emit_tree(c, indent, nested):
    out = emit(c, indent, nested)
    kids = [] ;
    for k in children(c):
        if A29[k]["base"].count(".") >= 0: kids += emit_tree(k, indent + 4, True)
    return out[:-1] + kids + [out[-1]]
emitted = set()
def _mark(c): emitted.update([c] + [x for x in target if x.startswith(c + ".")])
count = 0
for c in sorted(target):
    info = A29[c]; base = info["base"]
    container = (info["pkg"] + "." + base.rsplit(".", 1)[0]) if "." in base else None
    if container is None:   # new top-level class (its nested children are emitted inside)
        body = ["/**", " * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).", " * @hide", " */"]
        body += emit_tree(c, 0, False)
        files[os.path.join(R, "aosp-4.2.2/frameworks/base/core/java", info["pkg"].replace(".", "/"), base + ".java")] = (info["pkg"], body)
        count += 1 + len(children(c)); _mark(c)
    elif container in target:
        continue            # emitted by its parent's emit_tree
    elif container in HAVE:   # nested class of an existing (possibly itself nested) container: find its source file
        parts = container.split(".")
        for i in range(len(parts), 1, -1):
            k = ".".join(parts[:i])
            if k in IDX:
                inserts[IDX[k]].append((parts[i:], c)); count += 1; _mark(c); break
        else: print("no source for container", container, "of", c)
    else: print("cannot place", c, "(container", container, "unavailable)")
print("new top-level files:", len(files), " nested classes into existing containers:", sum(len(v) for v in inserts.values()), " total:", count)
if not a.apply:
    for c in sorted(target)[:25]: print("  ", c)
    print("dry-run (use --apply)"); sys.exit(0)

# remove files of earlier runs that this run no longer generates
_root = os.path.join(R, "aosp-4.2.2/frameworks/base/core/java")
for dp, dn, fn in os.walk(_root):
    for f in fn:
        fp = os.path.join(dp, f)
        if f.endswith(".java") and fp not in files:
            with open(fp, errors="replace") as fh:
                if "Generated by scripts/api-stubgen-classes.py" in fh.read(300): os.remove(fp); print("removed stale generated file:", os.path.relpath(fp, _root))
for path, (pkg, body) in files.items():
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "w").write("/* Generated by scripts/api-stubgen-classes.py. Licensed under the Apache License, Version 2.0. */\n\npackage %s;\n\n%s\n" % (pkg, "\n".join(body)))
# nested into existing outer
sys.path.insert(0, os.path.join(R, "scripts"))
import shutil
for f in overlay_files:      # promoted / hand-written classes win over generated ones; they are dexed into framework-compat.jar too
    dst = os.path.join(R, "aosp-4.2.2/frameworks/base/core/java", f)
    os.makedirs(os.path.dirname(dst), exist_ok=True); shutil.copyfile(overlay_src[f], dst)
BLK = re.compile(r"\n[ \t]*// jbr-stubgen-classes begin.*?// jbr-stubgen-classes end[^\n]*\n", re.S)
for path, items in inserts.items():
    src = open(path, errors="surrogateescape").read(); src = BLK.sub("\n", src)
    simple = os.path.basename(path)[:-5]
    by_container = collections.defaultdict(list)
    for names, c in items: by_container[tuple(names)].append(c)
    for names, cs in sorted(by_container.items(), key=lambda kv: -len(kv[0])):   # deepest first: earlier offsets stay valid
        mk = mask(src); lo, hi = 0, len(mk); ok = True
        for nm in [simple] + list(names):
            rx = re.compile(r"\b(?:class|interface|enum)\s+%s\b[^{;]*\{" % re.escape(nm)); pos, m = lo, None
            while True:
                cand = rx.search(mk, pos, hi)
                if not cand: break
                if mk.count("{", lo, cand.start()) - mk.count("}", lo, cand.start()) == 0: m = cand; break
                pos = cand.end()
            if not m: ok = False; break
            d, j = 1, m.end()
            while j < hi and d: d += (mk[j] == "{") - (mk[j] == "}"); j += 1
            lo, hi = m.end(), j - 1
        if not ok: print("no container body:", path, names); continue
        ind = " " * (4 * (len(names) + 1))
        block = ["", ind + "// jbr-stubgen-classes begin"]
        for c in cs: block += emit_tree(c, 4 * (len(names) + 1), True)
        block.append(ind + "// jbr-stubgen-classes end")
        src = src[:hi] + "\n".join(block) + "\n" + src[hi:]
    open(path, "w", errors="surrogateescape").write(src)
for fp in set(IDX.values()) - set(inserts):   # nested-class blocks of earlier runs that are no longer wanted
    t = open(fp, errors="surrogateescape").read()
    if "jbr-stubgen-classes begin" in t: open(fp, "w", errors="surrogateescape").write(BLK.sub("\n", t)); print("stripped stale nested block:", os.path.relpath(fp, R))
os.makedirs(os.path.join(R, "docs/generated"), exist_ok=True)
open(os.path.join(R, "docs/generated/api-stub-classes-manifest.txt"), "w").write("\n".join(sorted(target)) + "\n")
# binary names (zip entry paths) of every generated class: framework.jar's dex EXCLUDES them, framework-compat.jar contains them (dex 64K-method limit)
_res = os.path.join(R, "scripts/api-stubgen-classes.resident")     # overlay classes that must stay in framework.jar (superclass of framework classes)
resident = {l.strip() for l in open(_res)} if os.path.exists(_res) else set()
resident = {r for r in resident if r and not r.startswith("#")}
extra_bin = []
for f in overlay_files:
    if f[:-5].replace(os.sep, ".") in resident: continue
    b = f[:-5].replace(os.sep, "/"); extra_bin += [b + ".class", b + "$*.class"]
_rel = os.path.join(R, "scripts/api-stubgen-classes.relocate")
if os.path.exists(_rel): extra_bin += [l.strip() for l in open(_rel) if l.strip() and not l.startswith("#")]
binl = sorted(set(extra_bin) | set(A29[c]["pkg"].replace(".", "/") + "/" + A29[c]["base"].replace(".", "$") + ".class" for c in emitted))
open(os.path.join(R, "aosp-4.2.2/frameworks/base/jbr-compat-classes.list"), "w").write("\n".join(binl) + "\n")
print("APPLIED")
