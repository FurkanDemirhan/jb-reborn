#!/usr/bin/env python3
"""Parse JNI tables, native function definitions and field-ID lookups out of C++ sources.

Which int positions carry a pointer: the C++ parameter/return type is a pointer (silent truncation at 64 bits), or the
body casts it. diags (from syntax.py) add the casts the regexes miss.
usage: jni.py scan units.json spec.json [diags.json] [--root TREE]
"""
import json, re, sys

JSTR = r'"(?:[^"\\]|\\.)*"'


def blank_comments(s):
    """comments -> spaces, offsets and line numbers kept"""
    return re.sub(r'//[^\n]*|/\*.*?\*/|("(?:[^"\\\n]|\\.)*"|\'(?:[^\'\\\n]|\\.)*\')',
                  lambda m: m.group(1) or re.sub(r"[^\n]", " ", m.group()), s, flags=re.S)


def close(s, i, a="{", b="}"):
    """index of the bracket closing s[i]"""
    n = 0
    for m in re.compile(r'"(?:[^"\\\n]|\\.)*"|\'(?:[^\'\\\n]|\\.)*\'|[%s]' % re.escape(a + b)).finditer(s, i):
        if m.group() == a:
            n += 1
        elif m.group() == b:
            n -= 1
            if not n:
                return m.start()
    return -1


def split_args(s):
    out, depth, last = [], 0, 0
    for i, c in enumerate(s):
        depth += c in "(<[{"
        depth -= c in ")>]}"
        if c == "," and not depth:
            out.append((last, i))
            last = i + 1
    out.append((last, len(s)))
    return [(a, b) for a, b in out if s[a:b].strip()]


def sig_params(sig):
    """'(IF[I)V' -> (['I','F','[I'], 'V')"""
    a, ret = sig[1:].split(")")
    return re.findall(r"\[*(?:[ZBCSIJFD]|L[^;]+;)", a), ret


def entries(s):
    macros = dict(re.findall(r"^\s*#\s*define\s+(\w+)\s+(" + JSTR + r")\s*$", s, re.M))
    for n, t in enumerate(re.finditer(r"JNINativeMethod\s+(\w+)\s*\[\s*\]\s*=\s*\{", s)):
        end = close(s, t.end() - 1)
        # "a/b/C" registered with this table (REG(env, "a/b/C", Scope::methods)); tables are numbered, many share a name
        scope = re.findall(r"\b(?:class|struct)\s+(\w+)[^;{(]*\{", s[:t.start()])
        hint = None
        for name in ([r"%s::%s" % (scope[-1], t.group(1))] if scope else []) + [r"(?<!:)%s" % t.group(1)]:
            found = set(re.findall(r'"([\w$]+(?:/[\w$]+)+)"\s*,\s*%s\b' % name, s))
            if len(found) == 1:
                hint = found.pop()
                break
        ident = "%s#%d" % (t.group(1), n)
        body = s[t.end():end]
        lit = r"(?:%s|\b(?:%s)\b)" % (JSTR, "|".join(macros) or "(?!)")
        # NATIVE_METHOD(Class, name, "sig") (libcore) and {"name", "sig", fn}
        for m in re.finditer(r"NATIVE_METHOD\s*\(\s*(\w+)\s*,\s*(\w+)\s*,\s*((?:%s\s*)+)\)" % lit, body):
            yield entry(ident, hint, macros, m.group(2), m.group(3), "%s_%s" % (m.group(1), m.group(2)), t.end() + m.start(3), m)
        for m in re.finditer(r'\{\s*(%s)\s*,\s*((?:%s\s*)+),\s*(?:\(\s*void\s*\*+\s*\)|reinterpret_cast\s*<\s*void\s*\*\s*>)?[\s(&]*([\w:]+)' % (JSTR, lit), body):
            yield entry(ident, hint, macros, m.group(1).strip('"'), m.group(2), m.group(3), t.end() + m.start(2), m)


def entry(table, hint, macros, name, sigexpr, func, sigpos, m):
    parts = re.findall(JSTR + r"|\w+", sigexpr)
    sig = "".join(macros.get(p, p)[1:-1] for p in parts)
    return {"table": table, "hint": hint, "name": name, "sig": sig, "func": func, "sigpos": sigpos, "sigend": sigpos + len(sigexpr.rstrip())}


def definitions(s, func):
    """all JNI-style definitions of func (possibly Class::func)"""
    scope, _, name = func.rpartition("::")
    lo, hi = 0, len(s)
    if scope:
        c = re.search(r"\b(?:class|struct|namespace)\s+%s\b[^;{(]*\{" % re.escape(scope.split("::")[-1]), s)
        if c:
            lo, hi = c.end(), close(s, c.end() - 1)
    for m in re.compile(r"(?<![\w:.>])%s\s*\(" % re.escape(name)).finditer(s, lo, hi):
        p0 = m.end() - 1
        p1 = close(s, p0, "(", ")")
        b = re.compile(r"\s*(?:const\s*)?\{").match(s, p1 + 1)
        if p1 < 0 or not b or "JNIEnv" not in s[p0:p1]:
            continue
        head = max(s.rfind(c, 0, m.start()) for c in ";{}:\n#")
        while head > 0 and not s[head + 1:m.start()].strip():     # return type on its own line
            head = max(s.rfind(c, 0, head) for c in ";{}:\n#")
        rstart = head + 1
        rtext = s[rstart:m.start()]
        rm = re.search(r"(?:^|\s)((?:const\s+|unsigned\s+)*[\w:]+(?:\s*<[^()]*>)?(?:\s*\*+|\s*&)?(?:\s*const)?)\s*(?:JNICALL\s*)?$", rtext)
        params = []
        inner = s[p0 + 1:p1]
        for a, c in split_args(inner):
            text = inner[a:c]
            pm = re.match(r"\s*(.*?)\s*(?:\b(\w+))?\s*$", text, re.S)
            typ, pname = pm.group(1), pm.group(2)
            if not typ or pname in ("jint", "jobject", "jclass", "jfloat", "jboolean", "jlong"):   # unnamed
                typ, pname = text.strip(), None
            params.append({"type": re.sub(r"\s+", " ", typ), "name": pname, "start": p0 + 1 + a, "end": p0 + 1 + c})
        if rm:
            yield {"ret": re.sub(r"\s+", " ", rm.group(1)), "ret_start": rstart + rm.start(1), "ret_end": rstart + rm.end(1),
                   "params": params, "body_start": b.end() - 1, "body_end": close(s, b.end() - 1)}


# env->GetFieldID(c, "x", "I") and helpers such as getFieldIDCheck(env, c, "x", "I")
FIELD_ID = re.compile(r"([\w.>-]+)\s*=\s*(?:\w+(?:->|\.|::))?[Gg]et(?:Static)?FieldID\w*\s*\(\s*(?:env\s*,\s*)?([^,;\"]+?|\"[\w/$]+\")\s*,\s*\"(\w+)\"\s*,\s*\"([IJ])\"")


# the same lookup through a GET_FIELD_ID(var, clazz, "name", "I") helper macro, or with the name in a #define
FIELD_MACRO = re.compile(r"\bGET_FIELD_ID\s*\(\s*([\w.>-]+)\s*,\s*([^,;\"]+?|\"[\w/$]+\")\s*,\s*\"(\w+)\"\s*,\s*\"([IJ])\"")
FIELD_NAMED = re.compile(r"([\w.>-]+)\s*=\s*(?:\w+(?:->|\.|::))?[Gg]et(?:Static)?FieldID\w*\s*\(\s*(?:env\s*,\s*)?([^,;\"]+?)\s*,\s*([A-Z][A-Z0-9_]+)\s*,\s*\"([IJ])\"")
HEADER_NAMES = {"ANDROID_VIEW_SURFACE_JNI_ID": "mNativeSurface", "ANDROID_GRAPHICS_SURFACETEXTURE_JNI_ID": "mSurfaceTexture"}     # field names defined in a header


class Found:
    """match of a field id with its name macro resolved"""
    def __init__(self, m, name):
        self.m, self.name = m, name

    def group(self, i):
        return self.name if i == 3 else self.m.group(i)

    def start(self, i=0):
        return self.m.start(i)

    def end(self, i=0):
        return self.m.end(i)


def field_ids(s):
    names = dict(HEADER_NAMES, **dict(re.findall(r"#\s*define\s+(\w+)\s+\"(\w+)\"", s)))
    yield from FIELD_ID.finditer(s)
    yield from FIELD_MACRO.finditer(s)
    for m in FIELD_NAMED.finditer(s):
        if m.group(3) in names:
            yield Found(m, names[m.group(3)])


def cast_re(name):
    n = re.escape(name)
    ptr = r"(?:const\s+)?[A-Za-z_][\w:]*(?:\s*<[\w:,\s*]*>)?(?:\s+const)?\s*\*+(?:\s*const)?"
    return re.compile(r"(?:reinterpret_cast\s*<\s*%s\s*>\s*\(\s*%s\s*\)|\(\s*%s\s*\)\s*(?:\(\s*%s\s*\)|%s\b(?!\s*[\[.(]|->)))" % (ptr, n, ptr, n, n))


def ptr_type(t):
    return ("*" in t or t.endswith("&")) and not re.search(r"\b(JNIEnv|jchar|jint|jfloat|jbyte|char)\b", t)


def operand(line, col):
    """identifier being cast by the cast that starts at column col"""
    m = re.match(r"(?:(?:reinterpret_cast|static_cast)\s*<.*?>\s*\(|\([^()]*\))[\s(]*(\w+)", line[col - 1:])
    return m.group(1) if m else None


def analyse(s, e, d, diaglines):
    """handle positions of table entry e given definition d; diaglines: {line: [col]} pointer casts in this file"""
    args, ret = sig_params(e["sig"])
    body = s[d["body_start"]:d["body_end"]]
    first = s.count("\n", 0, d["body_start"]) + 1
    lines = body.split("\n")
    # for each diagnosed cast in the body: its line, and what is being cast (the text at the diagnostic's column)
    casts = [(lines[n - first], operand(s.split("\n")[n - 1], col)) for n, cols in diaglines.items()
             if first <= n < first + len(lines) for col in cols]
    pos, how, problems = [], {}, []
    cargs = d["params"][2:]
    if len(cargs) != len(args):
        return pos, how, ["param count: signature %d, C++ %d" % (len(args), len(cargs))]
    for i, (j, p) in enumerate(zip(args, cargs)):
        if j != "I":
            continue
        if ptr_type(p["type"]):
            pos.append(i)
            how[str(i)] = "direct"
        elif p["name"] and re.search("offset", p["name"], re.I):
            continue   # a byte offset passed as (void*), e.g. glDrawElements on a bound buffer: stays int
        elif p["name"] and (cast_re(p["name"]).search(body) or
                            any(o == p["name"] for _, o in casts)):
            pos.append(i)
            how[str(i)] = "cast"
    if ret == "I":
        if ptr_type(d["ret"]):
            pos.append("R")
            how["R"] = "direct"
        elif re.search(r"return\b[^;]*reinterpret_cast\s*<\s*(?:jint|int)\s*>", body) or any("return" in c for c, _ in casts) or \
                re.search(r"return\s*\(\s*jint\s*\)\s*(?:\w+\.release\(\)|ssl_session\s*;)", body) or \
                re.search(r"return\s*\(\s*(?:jint|int)\s*\)\s*(?:new\b|\(?\s*\w*(?:[Pp]tr|[Oo]bj|Context|Handle)\w*\s*\)?\s*;)", body):
            pos.append("R")
            how["R"] = "cast"
    return pos, how, problems


def scan_file(path, text, diaglines):
    s = blank_comments(text)
    out = {"entries": [], "fields": [], "ctors": []}
    defs = {}
    for e in entries(s):
        if e["func"] not in defs:
            defs[e["func"]] = list(definitions(s, e["func"]))
        nargs = len(sig_params(e["sig"])[0]) + 2
        cand = sorted(defs[e["func"]], key=lambda d: abs(len(d["params"]) - nargs))
        e.update(file=path, line=s.count("\n", 0, e["sigpos"]) + 1, defined=bool(cand), pos=[], how={}, problems=[])
        if cand:
            e["pos"], e["how"], e["problems"] = analyse(s, e, cand[0], diaglines)
        out["entries"].append(e)
    # field ids of type int, and whether the value read/written through them is a pointer
    for m in field_ids(s):
        if m.group(4) != "I":
            continue
        var, clazz, field = m.group(1).split(".")[-1].split(">")[-1], m.group(2), m.group(3)
        v = r"(?:[\w.>-]*(?:\.|->))?\b%s\b" % re.escape(var)
        ptr = bool(re.search(r"\*\s*>?\s*\)?\s*\(?\s*env->Get(?:Static)?IntField\s*\([^;]*?%s" % v, s) or
                   re.search(r"Set(?:Static)?IntField\s*\([^;]*?%s\s*,\s*(?:\(\s*(?:jint|int)\s*\)|reinterpret_cast|static_cast<\s*(?:jint|int)\s*>\s*\(\s*\w+\.get)" % v, s))
        ptr = ptr or any(re.search(v, s.split("\n")[n - 1]) and "Field" in s.split("\n")[n - 1] for n in diaglines)
        out["fields"].append({"file": path, "line": s.count("\n", 0, m.start()) + 1, "field": field, "var": var,
                              "clazz": class_of(s, clazz, m.start()), "handle": ptr})
    return out


def class_of(s, expr, pos):
    """class name behind a jclass expression: nearest FindClass("x/Y") assigned to it"""
    lit = re.search(r'"([\w/$]+)"', expr)
    if lit:
        return lit.group(1)
    var = expr.split(".")[-1].split(">")[-1]
    macro = list(re.finditer(r'\bFIND_CLASS\s*\(\s*(?:[\w.]+\.)?%s\s*,\s*"([\w/$]+)"' % re.escape(var), s[:pos]))
    if macro:
        return macro[-1].group(1)
    hits = list(re.finditer(r'\b%s\s*=[^;]*?(?:FindClass|findClass\w*|make_globalref)\s*\([^;"]*("[\w/$]+"|\b\w+)' % re.escape(var), s[:pos], re.S))
    if not hits:
        return None
    a = hits[-1].group(1)
    if a.startswith('"'):
        return a[1:-1]
    d = re.search(r'\b%s\s*(?:\[\s*\])?\s*=\s*"([\w/$]+)"' % a, s)
    return d.group(1) if d else None


def main():
    units, outpath = sys.argv[2], sys.argv[3]
    rest = sys.argv[4:]
    root = rest[rest.index("--root") + 1] if "--root" in rest else "."
    diags = {}
    if rest and rest[0] != "--root":
        for r in json.load(open(rest[0])):
            for d in r["diags"]:
                if d["kind"] == "ptrcast":
                    diags.setdefault(d["file"], {}).setdefault(d["line"], set()).add(d["col"])
    files = {}
    for u in json.load(open(units))["cc"]:
        if u["src"].endswith((".cpp", ".c", ".cc")):
            files.setdefault(u["src"], u["module"])
    res = {"entries": [], "fields": [], "ctors": []}
    for f, mod in sorted(files.items()):
        try:
            text = open(root + "/" + f, errors="replace").read()
        except OSError:
            continue
        if "JNINativeMethod" not in text and "FieldID" not in text:
            continue
        for k, v in scan_file(f, text, diags.get(f, {})).items():
            for x in v:
                x["module"] = mod
            res[k] += v
    json.dump(res, open(outpath, "w"))
    E = res["entries"]
    print(len(E), "table entries;", sum(e["defined"] for e in E), "with definition found;", sum(bool(e["pos"]) for e in E), "carry a pointer")
    print("positions: direct", sum(list(e["how"].values()).count("direct") for e in E), "cast", sum(list(e["how"].values()).count("cast") for e in E))
    print("int field ids:", len(res["fields"]), "holding pointers:", sum(x["handle"] for x in res["fields"]))


if __name__ == "__main__":
    main()
