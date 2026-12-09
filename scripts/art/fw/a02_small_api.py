#!/usr/bin/env python3
"""A02 (ART framework port, tree aosp-art/): small API differences between the 4.2.2 framework and the 5.1 core.
- java.nio.charset.Charsets (removed) -> StandardCharsets
- Debug.java: 5.1 VMDebug method-tracing signatures (sampling args), isMethodTracingActive -> getMethodTracingMode()
- TimeUtils: ZoneInfoDB.getInstance().getVersion(); SamplingProfilerIntegration: newThreadGroupThreadSet; MediaMetadata: Long.hashCode(long) is Java 8
Idempotent. JBR_ART = tree root."""
import os, re
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
FB = T + "/frameworks/base/"

def sub(path, pairs):
    s = open(path, encoding="utf-8").read(); o = s
    for old, new in pairs:
        if old in s: s = s.replace(old, new)
    if s != o:
        open(path, "w", encoding="utf-8").write(s); print("patched:", os.path.relpath(path, T))

# Charsets
n = 0
for dp, dn, fn in os.walk(T + "/frameworks"):
    if "/.git" in dp: continue
    for f in fn:
        if not f.endswith(".java"): continue
        p = os.path.join(dp, f); s = open(p, encoding="utf-8", errors="ignore").read()
        if "java.nio.charset.Charsets" in s or re.search(r"(?<![A-Za-z.])Charsets\.(UTF_8|US_ASCII|ISO_8859_1|UTF_16)", s):
            t = s.replace("import java.nio.charset.Charsets;", "import java.nio.charset.StandardCharsets;")
            t = t.replace("java.nio.charset.Charsets.", "java.nio.charset.StandardCharsets.")
            if "import java.nio.charset.StandardCharsets;" in t or "java.nio.charset.StandardCharsets" in t:
                t = re.sub(r"(?<![A-Za-z.])Charsets\.(UTF_8|US_ASCII|ISO_8859_1|UTF_16|UTF_16BE|UTF_16LE)", r"StandardCharsets.\1", t)
            if t != s:
                open(p, "w", encoding="utf-8").write(t); n += 1; print("charsets:", os.path.relpath(p, T))
print("Charsets files:", n)

sub(FB + "core/java/android/os/Debug.java", [
    ("VMDebug.startMethodTracing(DEFAULT_TRACE_FILE_PATH, 0, 0);", "VMDebug.startMethodTracing(DEFAULT_TRACE_FILE_PATH, 0, 0, false, 0);"),
    ("VMDebug.startMethodTracing(pathName, bufferSize, flags);", "VMDebug.startMethodTracing(pathName, bufferSize, flags, false, 0);"),
    ("VMDebug.startMethodTracing(traceName, fd, bufferSize, flags);", "VMDebug.startMethodTracing(traceName, fd, bufferSize, flags, false, 0);"),
    ("VMDebug.startMethodTracingDdms(bufferSize, flags);", "VMDebug.startMethodTracingDdms(bufferSize, flags, false, 0);"),
    ("return VMDebug.isMethodTracingActive();", "return VMDebug.getMethodTracingMode() != 0;"),
])
sub(FB + "core/java/android/util/TimeUtils.java", [("return ZoneInfoDB.getVersion();", "return ZoneInfoDB.getInstance().getVersion();")])
sub(FB + "core/java/com/android/internal/os/SamplingProfilerIntegration.java", [("SamplingProfiler.newThreadGroupTheadSet(group)", "SamplingProfiler.newThreadGroupThreadSet(group)")])
sub(FB + "core/java/android/media/MediaMetadata.java", [("Long.hashCode(getLong(key))", "Long.valueOf(getLong(key)).hashCode()")])

# StatFs: statfs() -> statvfs() (5.0 Os API); same f_* field names. Process: Zygote moved to com.android.internal.os
sub(FB + "core/java/android/os/StatFs.java", [
    ("import libcore.io.Libcore;\nimport android.system.StructStatFs;", "import libcore.io.Libcore;\nimport android.system.StructStatVfs;"),
    ("private StructStatFs mStat;", "private StructStatVfs mStat;"),
    ("private static StructStatFs doStat(String path) {", "private static StructStatVfs doStat(String path) {"),
    ("return Libcore.os.statfs(path);", "return Libcore.os.statvfs(path);"),
])
sub(FB + "core/java/android/os/Process.java", [("import dalvik.system.Zygote;", "import com.android.internal.os.Zygote;")])
