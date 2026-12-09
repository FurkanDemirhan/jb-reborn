#!/usr/bin/env python3
"""A40 (aosp-art/libcore): copy every java.*/javax.* member that the corpus gap scan (scripts/art/gap-scan-art.py) reports missing on ART but present in the project's patched 4.2.2 core
(list: scripts/art/art-core-gaps.txt, "pkg.Class.member"). All overloads of the member name are copied by brace matching if the 5.1 class lacks the exact declaration. Idempotent (marker comment)."""
import os, re
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
OLD = SRC + "/aosp-4.2.2/libcore/luni/src/main/java/"
ROOTS = [T + "/libcore/luni/src/main/java/", T + "/libcore/libart/src/main/java/", T + "/libcore/dalvik/src/main/java/"]
MARK = "// jbr [A40] Java 8+ members copied from the 4.2.2 core"

def block(text, start):
    i = text.find("{", start); semi = text.find(";", start)
    if 0 <= semi and (i < 0 or semi < i):
        return text[start:semi + 1]
    depth = 0
    for j in range(i, len(text)):
        if text[j] == "{": depth += 1
        elif text[j] == "}":
            depth -= 1
            if depth == 0: return text[start:j + 1]
    return None

def find_new(rel):
    for r in ROOTS:
        if os.path.exists(r + rel): return r + rel
    return None

norm = lambda s: re.sub(r"\s+", " ", s)
by_file = {}
for line in open(SRC + "/scripts/art/art-core-gaps.txt").read().split():
    cls, mem = line.rsplit(".", 1)
    # nested classes: try progressively shorter paths (pkg.Outer.Inner -> pkg/Outer.java)
    parts = cls.split(".")
    for k in range(len(parts), 0, -1):
        rel = "/".join(parts[:k]) + ".java"
        if os.path.exists(OLD + rel) and find_new(rel):
            by_file.setdefault(rel, []).append(mem); break
done = skipped = 0
for rel, mems in sorted(by_file.items()):
    f = find_new(rel); new = open(f, encoding="utf-8").read(); old = open(OLD + rel, encoding="utf-8").read()
    if MARK in new: continue
    add = []
    for mem in sorted(set(mems)):
        for m in re.finditer(r"^[ \t]*(?:public|protected)[^;{=\n]*\b" + re.escape(mem) + r"\s*\(", old, re.M):
            ls = old.rfind("\n", 0, m.start()) + 1
            decl = block(old, ls)
            if not decl: continue
            sig = norm(decl.split("{")[0].strip().rstrip(";"))
            if sig and norm(new).find(sig) < 0:
                add.append(decl)
    if add:
        i = new.rstrip().rfind("}")
        new = new[:i] + "\n    " + MARK + "\n" + "\n".join("    " + d for d in add) + "\n}\n"
        open(f, "w", encoding="utf-8").write(new); done += 1; print("patched", rel, len(add))
    else:
        skipped += 1
print("files patched:", done, "skipped:", skipped)

# phase 2: doclava error 110 (public member with a hidden type) -> every copied member gets a multi-line @hide javadoc
M2 = "// jbr [A40b] hidden"
for rel in sorted(by_file):
    f = find_new(rel); s = open(f, encoding="utf-8").read()
    if MARK not in s or M2 in s: continue
    i = s.index(MARK)
    head, tail = s[:i], s[i:]
    tail = re.sub(r"(?m)^    (public|protected)", r"    /**\n     * @hide\n     */\n    \1", tail)
    tail = tail.replace(MARK, MARK + "\n    " + M2, 1)
    open(f, "w", encoding="utf-8").write(head + tail)
print("@hide phase done")

# phase 3: copies that do not compile on the 5.1 core
pb = NEW + "java/lang/ProcessBuilder.java"
s = open(pb, encoding="utf-8").read()
i = s.find("// jbr [A40] Java 8+ members")
if i >= 0:   # ProcessBuilder.Redirect and friends are not copied: drop the block
    open(pb, "w", encoding="utf-8").write(s[:s.rfind("\n", 0, i)] + "\n}\n"); print("ProcessBuilder block removed")
uc = NEW + "java/net/URLConnection.java"
s = open(uc, encoding="utf-8").read()
if "public final long getContentLengthLong" in s:   # FileURLConnection (5.1) overrides it
    open(uc, "w", encoding="utf-8").write(s.replace("public final long getContentLengthLong", "public long getContentLengthLong")); print("final removed")

# phase 4: members copied at 8-space indentation also need @hide; FileURLConnection's private getContentLengthLong clashes with the (now public) URLConnection one
import glob
for f in glob.glob(T + "/libcore/**/*.java", recursive=True):
    if "main.4.2.2" in f: continue
    try: s = open(f, encoding="utf-8").read()
    except Exception: continue
    if M2 not in s: continue
    i = s.index(M2); head, tail = s[:i], s[i:]
    out = []
    for l in tail.split("\n"):
        if re.match(r"^ {4,8}(public|protected)\b", l) and not (out and out[-1].strip() == "*/"):
            ind = re.match(r"^ *", l).group(0); out += [ind + "/**", ind + " * @hide", ind + " */"]
        out.append(l)
    if "\n".join(out) != tail: open(f, "w", encoding="utf-8").write(head + "\n".join(out))
fu = NEW + "libcore/net/url/FileURLConnection.java"
s = open(fu, encoding="utf-8").read()
if "private long getContentLengthLong()" in s:
    open(fu, "w", encoding="utf-8").write(s.replace("private long getContentLengthLong()", "public long getContentLengthLong()", 1)); print("FileURLConnection public")

# phase 5 (supersedes the phase-4 test): a member needs @hide unless the line above is the end of a comment
for f in glob.glob(T + "/libcore/**/*.java", recursive=True):
    if "main.4.2.2" in f: continue
    try: s = open(f, encoding="utf-8").read()
    except Exception: continue
    if M2 not in s: continue
    i = s.index(M2); head, tail = s[:i], s[i:]
    out = []
    for l in tail.split("\n"):
        if re.match(r"^ {4,8}(public|protected)\b", l) and not (out and out[-1].strip() == "*/"):
            ind = re.match(r"^ *", l).group(0); out += [ind + "/**", ind + " * @hide", ind + " */"]
        out.append(l)
    if "\n".join(out) != tail: open(f, "w", encoding="utf-8").write(head + "\n".join(out))
