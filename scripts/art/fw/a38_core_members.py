#!/usr/bin/env python3
"""A38 (aosp-art/libcore): copy the Java 8 core members that the J1 library (and apps) need from the project's patched 4.2.2 core into the 5.1 core classes: Math exact/floor family,
Locale.Category, TimeZone.toZoneId, Objects.isNull/nonNull, BufferedReader.lines, Unsafe fences, Thread random fields (+A33 additions are separate). Members are copied by brace matching
from aosp-4.2.2 libcore when the 5.1 class lacks a member with the same name+arity. Idempotent."""
import os, re
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
OLD = SRC + "/aosp-4.2.2/libcore/luni/src/main/java/"
NEW = T + "/libcore/luni/src/main/java/"
NEW2 = {"sun/misc/Unsafe.java": T + "/libcore/libart/src/main/java/", "java/lang/Thread.java": T + "/libcore/libart/src/main/java/"}

def block(text, start):
    """text[start:] begins at a member declaration; return (decl_start..end) by brace/semicolon matching."""
    i = text.index("{", start) if True else start
    semi = text.find(";", start)
    if 0 <= semi < i and "(" in text[start:semi] and text[start:semi].count("(") == text[start:semi].count(")") and "=" not in text[start:semi]:
        return text[start:semi + 1]   # abstract / field-like
    depth = 0
    for j in range(i, len(text)):
        if text[j] == "{": depth += 1
        elif text[j] == "}":
            depth -= 1
            if depth == 0: return text[start:j + 1]
    raise ValueError

def copy(rel, patterns, marker):
    old = open(OLD + rel, encoding="utf-8").read()
    base = NEW2.get(rel, NEW)
    f = base + rel
    new = open(f, encoding="utf-8").read()
    if marker in new:
        print("already", rel); return
    add = []
    for pat in patterns:
        for m in re.finditer(pat, old, re.M):
            line_start = old.rfind("\n", 0, m.start()) + 1
            decl = block(old, line_start)
            key = re.search(r"([A-Za-z_][A-Za-z0-9_]*)\s*\(", decl)
            name = key.group(1) if key else None
            if name and re.search(r"\b" + name + r"\s*\(", new) and decl.count(",") == len(re.findall(r"\b" + name + r"\s*\([^)]*\)", new)[0].split(",")) - 1 and False:
                continue
            add.append(decl)
    # skip members whose exact first line already exists
    out = []
    for d in add:
        sig = d.split("{")[0].strip()
        sig = re.sub(r"\s+", " ", sig)
        if re.sub(r"\s+", " ", new).find(sig) < 0:
            out.append(d)
    i = new.rstrip().rfind("}")
    new = new[:i] + "\n    // " + marker + "\n" + "\n".join("    " + d for d in out) + "\n}\n"
    open(f, "w", encoding="utf-8").write(new); print("patched", rel, len(out), "members")

copy("java/lang/Math.java", [r"^\s*public static (int|long) (add|subtract|multiply|negate|increment|decrement)Exact\(", r"^\s*public static (int|long) floor(Div|Mod)\(", r"^\s*public static int toIntExact\("], "jbr [A38] Java 8 Math")
copy("java/util/Objects.java", [r"^\s*public static boolean (isNull|nonNull)\("], "jbr [A38] Objects")
copy("java/io/BufferedReader.java", [r"^\s*public java\.util\.stream\.Stream<String> lines\("], "jbr [A38] BufferedReader")
copy("java/util/TimeZone.java", [r"^\s*public java\.time\.ZoneId toZoneId\("], "jbr [A38] TimeZone")
copy("sun/misc/Unsafe.java", [r"^\s*public (final )?void (load|store|full)Fence\(", r"^\s*(private|static).*sJbrFence"], "jbr [A38] Unsafe fences")
# Locale.Category + getDefault/setDefault(Category)
lf = NEW + "java/util/Locale.java"
s = open(lf, encoding="utf-8").read()
if "jbr [A38] Locale" in s:
    print("already Locale")
else:
    old = open(OLD + "java/util/Locale.java", encoding="utf-8").read()
    a = old.index("    public enum Category {")
    parts = []
    parts.append(block(old, a))
    b = old.index("    public static Locale getDefault(Category category) {")
    parts.append(block(old, b))
    c = old.index("    public static synchronized void setDefault(Category category, Locale locale) {")
    parts.append(block(old, c))
    # state used by the copied bodies
    for m in re.finditer(r"^\s*private static .*(defaultDisplayLocale|defaultFormatLocale)[^;]*;", old, re.M):
        parts.insert(0, m.group(0).strip())
    i = s.rstrip().rfind("}")
    s = s[:i] + "\n    // jbr [A38] Locale\n" + "\n".join("    " + p for p in parts) + "\n}\n"
    open(lf, "w", encoding="utf-8").write(s); print("patched Locale")
# Thread random fields
tf = T + "/libcore/libart/src/main/java/java/lang/Thread.java"
s = open(tf, encoding="utf-8").read()
if "threadLocalRandomSeed" in s:
    print("already Thread")
else:
    i = s.rstrip().rfind("}")
    s = s[:i] + "\n    // jbr [A38] fields read by java.util.concurrent.ThreadLocalRandom / LockSupport (Java 8) through Unsafe\n    long threadLocalRandomSeed;\n    int threadLocalRandomProbe;\n    int threadLocalRandomSecondarySeed;\n}\n"
    open(tf, "w", encoding="utf-8").write(s); print("patched Thread")
# the regex above also picks up a duplicate trailing loadFence from the 4.2.2 file end; drop it
uf = T + "/libcore/libart/src/main/java/sun/misc/Unsafe.java"
s = open(uf, encoding="utf-8").read()
dup = "\n    /** @hide */\n    public void loadFence() { int ignored = sJbrFence; }\n}"
if dup in s:
    open(uf, "w", encoding="utf-8").write(s.replace(dup, "\n}", 1)); print("dup loadFence removed")

# doclava error 110: public member with a hidden type needs a multi-line @hide javadoc
tz = NEW + "java/util/TimeZone.java"
s = open(tz, encoding="utf-8").read()
if "@hide\n     */\n    public java.time.ZoneId toZoneId" not in s:
    s = s.replace("        public java.time.ZoneId toZoneId() {", "    /**\n     * @hide\n     */\n    public java.time.ZoneId toZoneId() {", 1)
    open(tz, "w", encoding="utf-8").write(s); print("TimeZone @hide ok")
