#!/usr/bin/env python3
"""Make the C++ side follow converted Java declarations (javap -s -p of the converted classes).

usage: cxx.py convert|check ROOT units.json result.tsv javap.txt
  result.tsv  A64.java output (its C lines say which classes a JNI table belongs to)
  convert     edits the sources under ROOT (a COPY) in place
  check       JNI tables, C++ parameter types, field and method ids against the Java declarations; exit 1 on a mismatch
"""
import collections, json, os, re, sys
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))   # python -I leaves it out
import jni

INT_CASTS = re.compile(r"\s*(?:static_cast\s*<\s*(?:jint|int)\s*>|reinterpret_cast\s*<\s*(?:jint|int|uintptr_t)\s*>|\(\s*(?:jint|int)\s*\))\s*")
METHOD_ID = re.compile(r'([\w.>-]+)\s*=\s*(?:\w+(?:->|\.|::))?Get(?:Static)?MethodID\s*\(\s*(?:env\s*,\s*)?([^,;"]+?|"[\w/$]+")\s*,\s*"(<?\w+>?)"\s*,\s*"(\([^"]*)"')


def javap(path):
    """class/with/slashes -> {'methods': {name: [(descriptor, native)]}, 'fields': {name: descriptor}}"""
    classes, cur, last = {}, None, None
    for line in open(path, errors="replace"):
        h = re.match(r"(?:[\w ]*\b)?(?:class|interface) ([\w.$]+)", line)
        if h and not line.startswith(" "):
            cname = h.group(1)
            cur = classes.setdefault(cname.replace(".", "/"), {"methods": collections.defaultdict(list), "fields": {}})
        elif line.startswith(("    descriptor: ", "    Signature: ")) and last:     # javap 8+ / 7
            d = line.split()[1]
            if d.startswith("("):
                head = last[:last.index("(")].split()[-1] if "(" in last else "<clinit>"
                cur["methods"]["<init>" if head == cname else head].append((d, " native " in last))
            else:
                cur["fields"][last.rstrip(" ;\n").split()[-1]] = d
        elif line.startswith("  "):
            last = line
    return classes


def loose(sig):
    return sig.replace("J", "I")


def peel(expr):
    """value of an argument without its int casts"""
    e = expr.strip()
    while True:
        m = INT_CASTS.match(e)
        if not m:
            return e
        e = e[m.end():].strip()
        if e.startswith("(") and jni.close(e, 0, "(", ")") == len(e) - 1:
            e = e[1:-1].strip()


def as_jlong(expr):
    e = peel(expr)
    return "0" if e in ("0", "NULL") else "jbr_jlong(%s)" % e


class File:
    def __init__(self, root, path):
        self.path = path
        self.text = open(os.path.join(root, path), errors="replace").read()
        self.s = jni.blank_comments(self.text)
        self.edits = {}    # (start, end) -> replacement

    def put(self, a, b, new):
        if self.edits.get((a, b), new) != new:
            raise SystemExit("%s: conflicting edits at %d: %r / %r" % (self.path, a, self.edits[a, b], new))
        self.edits[a, b] = new

    def result(self):
        out, pos = [], 0
        for (a, b), new in sorted(self.edits.items()):
            if a < pos:
                raise SystemExit("%s: overlapping edits at %d: %r" % (self.path, a, new))
            out += [self.text[pos:a], new]
            pos = b
        out.append(self.text[pos:])
        t = "".join(out)
        if self.edits and "jbr_jlong.h" not in t:
            t = re.sub(r"^#include [^\n]*\n", lambda m: m.group() + '#include <jbr_jlong.h>\n', t, count=1, flags=re.M)
        return t


def tables(result_tsv):
    owners = collections.defaultdict(list)
    for line in open(result_tsv):
        f = line.rstrip("\n").split("\t")
        if f[0] == "C":
            path, table = f[1].rsplit(":", 1)
            owners[path, table].append(f[2])
    return owners


def java_sigs(classes, owners, name, old):
    return sorted({d for c in owners for d, native in classes.get(c, {}).get("methods", {}).get(name, []) if native and loose(d) == loose(old)})


def field_desc(classes, clazz, field):
    if clazz in classes and field in classes[clazz]["fields"]:
        return {classes[clazz]["fields"][field]}
    return {c["fields"][field] for c in classes.values() if field in c["fields"] and c["fields"][field] in "IJ"}


def method_descs(classes, clazz, name, old):
    pool = [classes[clazz]] if clazz in classes else classes.values()
    return sorted({d for c in pool for d, _ in c["methods"].get(name, []) if loose(d) == loose(old)})


def convert_functions(f, owners, classes, report):
    todo = {}      # body_start -> (definition, positions)
    for e in jni.entries(f.s):
        cls = owners.get((f.path, e["table"]))
        if not cls:
            continue
        new = java_sigs(classes, cls, e["name"], e["sig"])
        if len(new) != 1:
            report.append("%s: %s %s: Java declarations %s" % (f.path, e["name"], e["sig"], new or "missing"))
            continue
        new = new[0]
        if new == e["sig"]:
            continue
        f.put(e["sigpos"], e["sigend"], '"%s"' % new)
        (oa, oret), (na, nret) = jni.sig_params(e["sig"]), jni.sig_params(new)
        changed = {i for i, (a, b) in enumerate(zip(oa, na)) if a != b} | ({"R"} if oret != nret else set())
        nargs = len(oa) + 2
        defs = sorted(jni.definitions(f.s, e["func"]), key=lambda d: abs(len(d["params"]) - nargs))
        if not defs or len(defs[0]["params"]) != nargs:
            report.append("%s: %s %s: no C++ definition for %s" % (f.path, e["name"], e["sig"], e["func"]))
            continue
        todo.setdefault(defs[0]["body_start"], (defs[0], set()))[1].update(changed)
    for d, changed in todo.values():
        prologue = []
        body_a, body_b = d["body_start"] + 1, d["body_end"]
        for i in sorted(x for x in changed if x != "R"):
            p = d["params"][i + 2]
            seg = f.s[p["start"]:p["end"]]
            a = p["start"] + len(seg) - len(seg.lstrip())
            b = p["start"] + len(seg.rstrip())
            if jni.ptr_type(p["type"]):
                f.put(a, b, "jlong %sHandle" % p["name"] if p["name"] else "jlong")
                if p["name"]:
                    prologue.append("\n        %s %s = jbr_ptr<%s>(%sHandle);" % (p["type"], p["name"], p["type"], p["name"]))
            elif re.match(r"(?:const\s+)?j?int\b", p["type"]):
                f.put(a, b, "jlong %s" % (p["name"] or ""))
                for m in jni.cast_re(p["name"] or "(?!)").finditer(f.s, body_a, body_b):
                    t = re.search(r"(?:reinterpret_cast\s*<\s*(.*?)\s*>|^\(\s*(.*?)\s*\))", m.group(), re.S)
                    f.put(m.start(), m.end(), "jbr_ptr<%s>(%s)" % (t.group(1) or t.group(2), p["name"]))
            else:
                report.append("%s: parameter '%s %s' is a pointer in Java but neither pointer nor int here" % (f.path, p["type"], p["name"]))
        if prologue:
            f.put(body_a, body_a, "".join(prologue))
        if "R" in changed:
            f.put(d["ret_start"], d["ret_end"], "jlong")
            for m in re.finditer(r"\breturn\b(\s*)([^;]+);", f.s[body_a:body_b]):
                a, b = body_a + m.start(2), body_a + m.end(2)
                new = as_jlong(f.text[a:b])
                if new != f.text[a:b]:
                    f.put(a, b, new)


def convert_ids(f, classes, report):
    for m in jni.FIELD_ID.finditer(f.s):
        var, name = re.split(r"\.|->", m.group(1))[-1], m.group(3)
        desc = field_desc(classes, jni.class_of(f.s, m.group(2), m.start()), name)
        if desc != {"J"} or m.group(4) == "J":
            if len(desc) > 1:
                report.append("%s: field %s: ambiguous Java type %s" % (f.path, name, desc))
            continue
        f.put(m.start(4) - 1, m.end(4) + 1, '"J"')
        ref = r"(?:[\w.>\[\]-]*(?:\.|->))?%s\b" % re.escape(var)
        for a in re.finditer(r"\b(Get|Set)(Static)?IntField\s*\(", f.s):
            close = jni.close(f.s, a.end() - 1, "(", ")")
            args = f.s[a.end():close]
            parts = jni.split_args(args)
            if len(parts) < 2 or not re.match(r"\s*%s\s*$" % ref, args[parts[1][0]:parts[1][1]]):
                continue
            f.put(a.start(), a.end(), "%s%sLongField(" % (a.group(1), a.group(2) or ""))
            if a.group(1) == "Set":
                x, y = a.end() + parts[2][0], a.end() + parts[2][1]
                seg = f.s[x:y]
                x += len(seg) - len(seg.lstrip())
                f.put(x, y, as_jlong(f.s[x:y]))
            else:
                before = re.search(r"(?:\(\s*((?:const\s+)?[\w:]+\s*\*+)\s*\)|reinterpret_cast\s*<\s*([^<>]*\*)\s*>\s*\()\s*(?:\w+\s*(?:->|\.)\s*)?$", f.s[:a.start()])
                if before:      # (T*)env->GetLongField(..) -> jbr_ptr<T*>(env->GetLongField(..))
                    env = re.search(r"(?:\w+\s*(?:->|\.)\s*)?$", f.s[:a.start()]).start()
                    paren = before.group(2) is not None
                    f.put(before.start(), env, "jbr_ptr<%s>(" % (before.group(1) or before.group(2)))
                    if not paren:
                        f.put(close + 1, close + 1, ")")
                elif re.search(r"\bj?int\s+\w+\s*=\s*(?:\w+\s*(?:->|\.)\s*)?$", f.s[:a.start()]):
                    report.append("%s:%d: handle field %s read into an int" % (f.path, f.s.count("\n", 0, a.start()) + 1, name))
    for m in METHOD_ID.finditer(f.s):
        var, name, old = re.split(r"\.|->", m.group(1))[-1], m.group(3), m.group(4)
        new = method_descs(classes, jni.class_of(f.s, m.group(2), m.start()), name, old)
        if old in new or not new:
            continue
        if len(new) != 1:
            report.append("%s: method %s %s: several Java candidates %s" % (f.path, name, old, new))
            continue
        new = new[0]
        f.put(m.start(4), m.end(4), new)
        (oa, oret), (na, nret) = jni.sig_params(old), jni.sig_params(new)
        for c in re.finditer(r"\b(NewObject|Call(?:Static)?(\w+?)Method)\s*\(", f.s):
            args = f.s[c.end():jni.close(f.s, c.end() - 1, "(", ")")]
            parts = jni.split_args(args)
            if len(parts) < 2 or not re.match(r"\s*(?:[\w.>-]*(?:\.|->))?%s\s*$" % re.escape(var), args[parts[1][0]:parts[1][1]]):
                continue
            if oret != nret:
                f.put(c.start(2), c.end(2), "Long")
            for i, (a, b) in enumerate(zip(oa, na)):
                if a != b:
                    x, y = c.end() + parts[i + 2][0], c.end() + parts[i + 2][1]
                    seg = f.s[x:y]
                    x += len(seg) - len(seg.lstrip())
                    f.put(x, y, as_jlong(f.s[x:y]))


def check(f, owners, classes, problems, stats):
    line = lambda p: f.s.count("\n", 0, p) + 1
    for e in jni.entries(f.s):
        cls = owners.get((f.path, e["table"]))
        if not cls:
            continue
        stats["table entries"] += 1
        where = "%s:%d %s %s" % (f.path, line(e["sigpos"]), e["name"], e["sig"])
        have = {d for c in cls for d, n in classes.get(c, {}).get("methods", {}).get(e["name"], []) if n}
        if e["sig"] not in have:
            problems.append("%s: Java declares %s" % (where, sorted(have) or "nothing"))
        args, ret = jni.sig_params(e["sig"])
        defs = sorted(jni.definitions(f.s, e["func"]), key=lambda d: abs(len(d["params"]) - len(args) - 2))
        if not defs or len(defs[0]["params"]) != len(args) + 2:
            problems.append("%s: C++ definition of %s with %d parameters not found" % (where, e["func"], len(args) + 2))
            continue
        for i, (j, t) in enumerate(list(zip(args, [p["type"] for p in defs[0]["params"][2:]])) + [(ret, defs[0]["ret"])]):
            if j not in "IJ":
                continue
            stats["int/long positions"] += 1
            ok = re.search(r"\b(jlong|int64_t|long long)\b", t) if j == "J" else not (jni.ptr_type(t) or "jlong" in t)
            if not ok:
                problems.append("%s: %s is '%s', signature says %s" % (where, "return" if i == len(args) else "parameter %d" % i, t, j))
    for m in jni.FIELD_ID.finditer(f.s):
        desc = field_desc(classes, jni.class_of(f.s, m.group(2), m.start()), m.group(3))
        stats["field ids"] += 1
        stats["field ids unverified (class unknown)"] += len(desc) != 1
        if desc and m.group(4) not in desc:
            problems.append("%s:%d field %s: C++ %s, Java %s" % (f.path, line(m.start()), m.group(3), m.group(4), sorted(desc)))
    for m in METHOD_ID.finditer(f.s):
        clazz = jni.class_of(f.s, m.group(2), m.start())
        have = method_descs(classes, clazz, m.group(3), m.group(4))
        stats["method ids"] += 1
        if clazz in classes and m.group(4) not in have:
            problems.append("%s:%d method %s: C++ %s, Java %s" % (f.path, line(m.start()), m.group(3), m.group(4), have or "nothing"))


def main():
    mode, root, units, result, javap_txt = sys.argv[1:6]
    classes, owners = javap(javap_txt), tables(result)
    files = sorted({u["src"] for u in json.load(open(units))["cc"] if u["src"].endswith((".cpp", ".cc"))})
    report, stats, changed = [], collections.Counter(), []
    for path in files:
        try:
            f = File(root, path)
        except OSError:
            continue
        if "JNINativeMethod" not in f.s and "FieldID" not in f.s and "MethodID" not in f.s:
            continue
        if mode == "check":
            check(f, owners, classes, report, stats)
            continue
        convert_functions(f, owners, classes, report)
        convert_ids(f, classes, report)
        if f.edits:
            t = f.result()
            open(os.path.join(root, path), "w").write(t)
            changed.append(path)
    if mode == "check":
        print("checked", dict(stats))
    else:
        print("converted", len(changed), "C++ files")
        open(os.path.join(root, "converted-cxx.txt"), "w").write("\n".join(changed) + "\n")
    for r in report:
        print(r)
    print(len(report), "mismatches" if mode == "check" else "places to do by hand")
    sys.exit(1 if mode == "check" and report else 0)


if __name__ == "__main__":
    main()
