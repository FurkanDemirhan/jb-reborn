#!/usr/bin/env python3
"""Audit compat stubs that return null where Android 10 never does.

Stage 1 (scan): walk the framework trees (canonical aosp-art tree) and collect
public/protected methods whose body is only `return null;`, or a short body
whose only return is `return null;` (no branches, no throw).

Stage 2 (reference): find the same class/method under ref/android-10 and read
its @NonNull/@Nullable annotations, its javadoc and its return expressions.

Stage 3 (classify):
  real      - A10 has @NonNull, javadoc says never null / empty if none, or every
              A10 return expression is non-null (new X(), "", Collections.empty*, this)
  not-real  - A10 has @Nullable or javadoc says null is possible: keep the null
  unsure    - not in the reference, or no decisive evidence (or A10 has a null path)

Ranking: type of the return (String/collections/arrays first), package
(UI, text, locale, telephony, input, media first), getter-like names, and the
number of corpus APKs whose dex references the class and method (when the
corpus is present under corpus/apks).

Writes JSON (default: scratchpad path given with --json) and prints a summary.
It changes no source file. Run from anywhere: paths are derived from this file.

Usage:
  python3 scripts/audit-null-returns.py [--json OUT.json] [--top N]
"""
import argparse
import collections
import glob
import json
import os
import re
import sys
import zipfile

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
ART = os.path.join(ROOT, "aosp-art")
REF = os.path.join(ROOT, "ref", "android-10")
OVERLAY_DIRS = [os.path.join(ROOT, "overlay", "jbr-compat-src"), os.path.join(ROOT, "overlay", "jbr-libcore-src")]
CORPUS_APKS = os.path.join(ROOT, "corpus", "apks")

SCAN_ROOTS = [
    "frameworks/base/core/java",
    "frameworks/base/media/java",
    "frameworks/base/graphics/java",
    "frameworks/base/opengl",
    "frameworks/opt/telephony",
    "frameworks/base/packages",
    "libcore/luni/src/main/java",
]
REF_ROOTS = ["frameworks/base", "libcore"]
EXCLUDE_PARTS = ("/camera2/",)  # user rule: do not touch camera2

KEYWORDS = {"if", "for", "while", "switch", "catch", "synchronized", "return", "try", "super", "this",
            "new", "throw", "else", "case", "do", "yield", "assert"}
PRIMS = {"void", "boolean", "byte", "char", "short", "int", "long", "float", "double"}

HDR = re.compile(
    r"(?P<ann>(?:@[\w.]+(?:\([^()]*\))?\s*)*)"
    r"(?P<mods>(?:(?:public|protected|private|static|final|synchronized|abstract|native|default|strictfp)\s+)*)"
    r"(?:<[^<>{};()]*>\s*)?"
    r"(?P<ret>[A-Za-z_][\w.$]*(?:<(?:[^<>;{}()]|<[^<>;{}()]*>)*>)?(?:\s*\[\s*\])*)\s+"
    r"(?P<name>[A-Za-z_]\w*)\s*\((?P<params>(?:[^(){};]|\([^(){};]*\))*)\)\s*"
    r"(?:throws\s+[\w.$,\s]+?)?\{"
)
CLASS = re.compile(r"\b(class|interface|enum)\s+([A-Za-z_]\w*)[^{;()]*\{")
PKG = re.compile(r"^\s*package\s+([\w.]+)\s*;", re.M)


def blank(src):
    """Return (code, raw): comments and string/char literal bodies blanked, same length as src."""
    out = list(src)
    i, n = 0, len(src)
    while i < n:
        c = src[i]
        if c == "/" and i + 1 < n and src[i + 1] == "/":
            j = src.find("\n", i)
            j = n if j < 0 else j
            for k in range(i, j):
                out[k] = " "
            i = j
        elif c == "/" and i + 1 < n and src[i + 1] == "*":
            j = src.find("*/", i + 2)
            j = n if j < 0 else j + 2
            for k in range(i, j):
                if out[k] != "\n":
                    out[k] = " "
            i = j
        elif c in "\"'":
            j = i + 1
            while j < n and src[j] != c and src[j] != "\n":
                if src[j] == "\\":
                    j += 1
                j += 1
            for k in range(i + 1, min(j, n)):
                out[k] = " "
            i = j + 1
        else:
            i += 1
    return "".join(out), src


def pair_braces(code):
    """Map index of each '{' to index of its matching '}'."""
    pairs, stack = {}, []
    for i, ch in enumerate(code):
        if ch == "{":
            stack.append(i)
        elif ch == "}" and stack:
            pairs[stack.pop()] = i
    return pairs


def simple_type(t):
    t = re.sub(r"@[\w.]+(\([^)]*\))?", "", t).replace("final ", "").strip()
    t = re.sub(r"<.*>", "", t)
    v = t.endswith("...") or t.endswith("[]")
    t = t.replace("...", "").replace("[]", "").strip().split(".")[-1]
    if re.fullmatch(r"[A-Z][A-Z0-9]?", t):
        t = "T"
    return t + ("[]" if v else "")


def split_params(params):
    out, depth, cur = [], 0, ""
    for ch in params:
        if ch == "<":
            depth += 1
        elif ch == ">":
            depth -= 1
        if ch == "," and depth == 0:
            out.append(cur)
            cur = ""
        else:
            cur += ch
    if cur.strip():
        out.append(cur)
    types = []
    for p in out:
        p = re.sub(r"@[\w.]+(\([^)]*\))?", "", p).replace("final ", "").strip()
        parts = p.rsplit(None, 1)
        if len(parts) == 2:
            types.append(simple_type(parts[0]))
        elif p:
            types.append(simple_type(p))
    return types


def class_spans(code, pairs):
    spans = []
    for m in CLASS.finditer(code):
        ob = m.end() - 1
        cb = pairs.get(ob, -1)
        if cb < 0:
            continue
        head = code[max(0, m.start() - 200):m.start()]
        cut = max(head.rfind(";"), head.rfind("}"), head.rfind("{"))
        mods = head[cut + 1:] if cut >= 0 else head
        spans.append((ob, cb, m.group(2), m.group(1), "public" in mods))
    return spans


def parse_file(raw):
    """Return list of method dicts for one Java source text (raw text, comments kept)."""
    code, _ = blank(raw)
    pairs = pair_braces(code)
    spans = class_spans(code, pairs)
    pkg = PKG.search(code)
    pkg = pkg.group(1) if pkg else ""
    methods = []
    for m in HDR.finditer(code):
        ret, name = m.group("ret"), m.group("name")
        if ret in KEYWORDS or name in KEYWORDS:
            continue
        start = m.start()
        j = start - 1
        while j >= 0 and code[j] in " \t\r\n":
            j -= 1
        if j >= 0 and code[j] not in ";}{)":
            continue  # a call or expression, not a member declaration
        ob = m.end() - 1
        cb = pairs.get(ob, -1)
        if cb < 0:
            continue
        mods = set(m.group("mods").split())
        enclosing = [s for s in spans if s[0] < start < s[1]]
        enclosing.sort()
        chain = [s[2] for s in enclosing]
        kinds = [s[3] for s in enclosing]
        vis_ok = ("public" in mods or "protected" in mods or (enclosing and enclosing[-1][3] == "interface"))
        cls_public = all(s[4] or s[3] == "interface" for s in enclosing)
        line = raw.count("\n", 0, m.start("name")) + 1
        bound = max(code.rfind(";", 0, start), code.rfind("}", 0, start), code.rfind("{", 0, start))
        methods.append({
            "pkg": pkg,
            "cls": ".".join(chain),
            "name": name,
            "ret": re.sub(r"\s+", "", m.group("ret")),
            "params": split_params(m.group("params")),
            "line": line,
            "start": start,
            "prefix_raw": raw[bound + 1:start],  # javadoc + annotations before the header
            "hdr_raw": raw[start:ob],
            "body_start": ob + 1,
            "body_end": cb,
            "body_code": code[ob + 1:cb],
            "body_raw": raw[ob + 1:cb],
            "api": bool(vis_ok and cls_public),
            "abstract": "abstract" in mods or "native" in mods,
        })
    return code, raw, methods


def stub_kind(body_code):
    s = re.sub(r"\s+", " ", body_code).strip()
    if re.fullmatch(r"return\s+null\s*;", s):
        return "pure"
    rets = re.findall(r"\breturn\b[^;]*;", s)
    if rets == ["return null;"] and s.count(";") <= 3 and not re.search(r"\b(throw|if|for|while|do|switch|try|case)\b|\?", s):
        return "short"
    return None


def in_generated_block(raw, pos):
    b = raw.rfind("jbr-stubgen begin", 0, pos)
    e = raw.rfind("jbr-stubgen end", 0, pos)
    return b >= 0 and b > e


def scan_tree():
    hits, counts = [], collections.Counter()
    overlay_index = {}
    for od in OVERLAY_DIRS:
        for dp, _, fns in os.walk(od):
            for fn in fns:
                if fn.endswith(".java"):
                    rel = os.path.relpath(os.path.join(dp, fn), od)
                    overlay_index.setdefault(rel, os.path.join(dp, fn))
    for root in SCAN_ROOTS:
        base = os.path.join(ART, root)
        print("scan %s" % root, file=sys.stderr)
        if not os.path.isdir(base):
            counts["missing_root"] += 1
            continue
        for dp, _, fns in os.walk(base):
            for fn in fns:
                if not fn.endswith(".java"):
                    continue
                full = os.path.join(dp, fn)
                rel_tree = os.path.relpath(full, ART)
                if any(x in full for x in EXCLUDE_PARTS):
                    counts["excluded_camera2"] += 1
                    continue
                counts["files"] += 1
                try:
                    raw = open(full, encoding="utf-8", errors="replace").read()
                except OSError:
                    counts["unreadable"] += 1
                    continue
                if "return null" not in raw:
                    continue
                code, raw, methods = parse_file(raw)
                jrel = None
                if "/java/" in rel_tree:
                    jrel = rel_tree.split("/java/", 1)[1]
                overlay_src = overlay_index.get(jrel) if jrel else None
                for mt in methods:
                    if mt["ret"] in PRIMS or mt["ret"] == "void":
                        continue
                    kind = stub_kind(mt["body_code"])
                    if not kind:
                        continue
                    counts["stub_hits_all_visibility"] += 1
                    if not mt["api"]:
                        counts["skipped_not_public_api"] += 1
                        continue
                    hits.append({
                        "file": rel_tree,
                        "line": mt["line"],
                        "pkg": mt["pkg"],
                        "cls": mt["cls"],
                        "name": mt["name"],
                        "ret": mt["ret"],
                        "params": mt["params"],
                        "kind": kind,
                        "generated": in_generated_block(raw, mt["start"]),
                        "hide": "@hide" in mt["prefix_raw"],
                        "overlay_src": os.path.relpath(overlay_src, ROOT) if overlay_src else None,
                        "body": re.sub(r"\s+", " ", mt["body_raw"]).strip(),
                    })
    return hits, counts


def build_ref_index():
    idx = collections.defaultdict(list)
    for root in REF_ROOTS:
        base = os.path.join(REF, root)
        for dp, _, fns in os.walk(base):
            for fn in fns:
                if not fn.endswith(".java"):
                    continue
                rel = os.path.relpath(os.path.join(dp, fn), REF)
                if "/java/" not in rel:
                    continue
                idx[rel.split("/java/", 1)[1]].append(rel)
    return idx


def rank_ref(paths):
    def key(p):
        for i, tag in enumerate(("frameworks/base/core/java", "ojluni", "libcore/luni", "frameworks/base/telephony",
                                 "frameworks/base/media", "frameworks/base/graphics", "frameworks/base/packages")):
            if tag in p:
                return i
        return 99
    return sorted(paths, key=key)


NONNULL_FORMS = re.compile(r'^(?:"|new\s|Collections\.(?:empty|EMPTY|unmodifiable)|this$|-?\d|true$|false$|\'|[\w.]+\.EMPTY$)')
NONNULL_DOC = re.compile(r"never (be )?null|never returns null|non-?null|not be null|cannot be null|will not be null|"
                         r"\bempty\b[^.;]{0,60}\bif\b[^.;]{0,40}\b(none|no|there|nothing|not|absent|unset)\b", re.I)
NULLABLE_DOC = re.compile(r"\bor null\b|\bnull (if|when|for|otherwise|on)\b|\breturns? null\b|\bmay be null\b|\bcan be null\b|"
                          r"\bis null\b|\bnull value\b", re.I)


def ref_lookup(ref_index, cache, hit):
    cands = ref_index.get(hit["file"].split("/java/", 1)[1] if "/java/" in hit["file"] else "", [])
    if not cands:
        return {"status": "no-file"}
    cands = rank_ref(cands)
    for rel in cands:
        full = os.path.join(REF, rel)
        if full not in cache:
            try:
                cache[full] = parse_file(open(full, encoding="utf-8", errors="replace").read())
            except OSError:
                cache[full] = ("", "", [])
        code, raw, methods = cache[full]
        same = [m for m in methods if m["name"] == hit["name"] and len(m["params"]) == len(hit["params"])]
        if not same:
            continue
        exact = [m for m in same if m["params"] == hit["params"]]
        m = (exact or same)[0]
        if m["abstract"] or not m["body_code"].strip():
            return {"status": "found-no-body", "ref_file": rel, "ref_line": m["line"]}
        prefix = m["prefix_raw"]  # javadoc + annotations before the header
        header = m["hdr_raw"]
        jd = re.findall(r"/\*\*.*?\*/", prefix, re.S)
        jd = jd[-1] if jd else ""
        ret_doc = ""
        rt = re.search(r"@return\b(.*?)(?=@\w|\*/|$)", jd, re.S)
        if rt:
            ret_doc = rt.group(1)
        nonnull_ann = bool(re.search(r"@(?:[\w.]*\.)?NonNull\b", prefix + header))
        nullable_ann = bool(re.search(r"@(?:[\w.]*\.)?Nullable\b", prefix + header))
        # only the @return text counts: "non-null" in a description is not a promise about the return value
        doc_text = ret_doc
        never_doc = bool(NONNULL_DOC.search(doc_text))
        null_doc = bool(NULLABLE_DOC.search(doc_text)) and not never_doc
        exprs_code = list(re.finditer(r"\breturn\b([^;]*);", m["body_code"]))
        exprs = [m["body_raw"][e.start(1):e.end(1)].strip() for e in exprs_code]
        null_path = any(x == "null" for x in exprs)
        all_nonnull = bool(exprs) and all(NONNULL_FORMS.match(x) and x != "null" for x in exprs)
        if nullable_ann or null_doc:
            verdict = "not-real"
            why = "A10 @Nullable" if nullable_ann else "A10 javadoc says null is possible"
        elif nonnull_ann or never_doc:
            verdict = "real"
            why = "A10 @NonNull" if nonnull_ann else "A10 javadoc: never null / empty if none"
        elif null_path:
            verdict = "unsure"
            why = "A10 body has a null return path, no annotation or doc"
        elif all_nonnull:
            verdict = "real"
            why = "A10 body never returns null: " + "; ".join(sorted(set(exprs))[:3])
        else:
            verdict = "unsure"
            why = "A10 body returns a non-literal value, no annotation or doc"
        return {"status": "found", "ref_file": rel, "ref_line": m["line"], "verdict": verdict, "why": why,
                "ref_returns": sorted(set(exprs))[:4], "ref_nonnull_ann": nonnull_ann,
                "ref_nullable_ann": nullable_ann, "ref_never_doc": never_doc, "ref_null_doc": null_doc}
    return {"status": "method-not-in-ref"}


def score(hit, ev):
    s = 0
    ret = hit["ret"]
    if ret in ("String", "CharSequence"):
        s += 5
    elif ret.endswith("[]") or re.match(r"(List|ArrayList|Set|HashSet|Map|HashMap|Collection|Iterable|SortedMap|SortedSet|NavigableMap|LinkedList)(<|$)", ret):
        s += 4
    elif ret.split("<")[0].split(".")[-1] in ("Locale", "Typeface", "Bitmap", "Drawable", "Intent", "Uri", "Bundle", "Icon"):
        s += 3
    else:
        s += 2
    pkg = hit["pkg"]
    if pkg.startswith(("android.view.inputmethod", "android.text", "android.widget", "android.telephony", "android.media",
                       "android.content.res", "java.util", "java.text", "java.lang", "android.icu")):
        s += 3
    elif pkg.startswith(("android.app", "android.content", "android.os", "android.graphics", "android.net", "android.provider",
                         "android.view", "android.bluetooth", "android.hardware", "android.location", "android.accounts",
                         "android.webkit", "java.io", "java.nio", "android.util", "android.database", "android.security")):
        s += 2
    elif ".internal." in pkg:
        s += 0
    else:
        s += 1
    if re.match(r"(get|list|to|find|query|read|resolve|lookup|load|parse|create|build|current|default|system|for)", hit["name"]):
        s += 1
    if hit["hide"]:
        s -= 2
    if ev.get("ref_nonnull_ann"):
        s += 1
    return s


def corpus_usage(hits):
    """Count corpus APKs whose dex mentions the class descriptor and the method name."""
    apks = sorted(glob.glob(os.path.join(CORPUS_APKS, "*.apk")))
    if not apks:
        return None
    wanted = {}
    for h in hits:
        desc = "L" + (h["pkg"].replace(".", "/") + "/" + h["cls"].replace(".", "$")) + ";"
        wanted[(desc, h["name"])] = wanted.get((desc, h["name"]), 0) + 1
    usage = collections.Counter()
    for k, apk in enumerate(apks, 1):
        try:
            with zipfile.ZipFile(apk) as z:
                blobs = b"".join(z.read(n) for n in z.namelist() if re.match(r"classes\d*\.dex$", n))
        except (zipfile.BadZipFile, OSError, KeyError):
            continue
        # one pass per APK: class descriptors and identifiers that appear in the dex string tables
        descs = set(x.decode("ascii", "replace") for x in re.findall(rb"L[\w/$]+;", blobs))
        names = set(x.decode("ascii", "replace") for x in re.findall(rb"[A-Za-z_$][\w$]*", blobs))
        for (desc, name) in wanted:
            if desc in descs and name in names:
                usage[(desc, name)] += 1
        print("  corpus %d/%d" % (k, len(apks)), file=sys.stderr)
    return usage


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--json", default="", help="write full results as JSON to this path")
    ap.add_argument("--top", type=int, default=40, help="print this many top real candidates")
    a = ap.parse_args()

    hits, counts = scan_tree()
    ref_index = build_ref_index()
    cache = {}
    for h in hits:
        ev = ref_lookup(ref_index, cache, h)
        h["ref"] = ev
        h["verdict"] = ev.get("verdict", "unsure")
        h["score"] = score(h, ev)
        h["values"] = suggested_values(h)
    usage = corpus_usage(hits)
    if usage is not None:
        for h in hits:
            desc = "L" + (h["pkg"].replace(".", "/") + "/" + h["cls"].replace(".", "$")) + ";"
            h["corpus_apps"] = usage.get((desc, h["name"]), 0)
            h["score"] += min(h["corpus_apps"], 10)
    hits.sort(key=lambda h: (h["verdict"] != "real", -h["score"], h["file"], h["line"]))

    tally = collections.Counter(h["verdict"] for h in hits)
    status = collections.Counter(h["ref"]["status"] for h in hits)
    print("scan: files=%d stub-hits(all)=%d public-api-hits=%d skipped-not-public=%d camera2-excluded=%d"
          % (counts["files"], counts["stub_hits_all_visibility"], len(hits), counts["skipped_not_public_api"],
             counts["excluded_camera2"]))
    print("reference lookup: %s" % dict(status))
    print("classification: real=%d not-real=%d unsure=%d" % (tally["real"], tally["not-real"], tally["unsure"]))
    print("corpus usage: %s" % ("computed" if usage is not None else "no corpus/apks (score without usage)"))
    print("top real candidates:")
    for h in [x for x in hits if x["verdict"] == "real"][:a.top]:
        print("  %3d %s.%s(%s) ret=%s gen=%s file=%s:%d | %s" % (
            h["score"], h["cls"], h["name"], ",".join(h["params"]), h["ret"], int(h["generated"]), h["file"], h["line"],
            h["ref"].get("why", "")))
    if a.json:
        with open(a.json, "w") as f:
            json.dump({"counts": dict(counts), "tally": dict(tally), "status": dict(status), "hits": hits}, f, indent=1)
        print("wrote %s" % a.json)
    return 0


def suggested_values(h):
    """Value that matches Android 10 for the common types; None when the choice needs a human."""
    ret = h["ret"]
    base = re.sub(r"<.*>", "", ret)
    if base in ("String", "CharSequence"):
        return '""'
    if base.endswith("[]") and "<" not in ret:
        return "new %s[0]" % base[:-2]
    if base in ("List", "ArrayList", "Collection", "Iterable"):
        return "java.util.Collections.emptyList()"
    if base in ("Set", "HashSet"):
        return "java.util.Collections.emptySet()"
    if base in ("Map", "HashMap"):
        return "java.util.Collections.emptyMap()"
    return None


if __name__ == "__main__":
    sys.exit(main())
