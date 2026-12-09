#!/usr/bin/env python3
"""A01 (ART framework port, tree aosp-art/): libcore.io.{OsConstants,ErrnoException,Struct*} moved to android.system in Android 5.0. Rewrites the imports/qualified names in framework,
services and packages, and removes our C85 android.system overlay (the 5.1 core already contains android.system.*). Idempotent. JBR_ART = tree root (default aosp-art)."""
import os, re, sys
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
NAMES = "OsConstants|ErrnoException|StructStatFs|StructStat|StructTimeval|StructPollfd|StructUtsname|StructLinger|StructGroupReq|StructPasswd|StructTimespec|StructFlock|StructAddrinfo|StructCapUserHeader|StructCapUserData|StructIfaddrs"
pat = re.compile(r"\blibcore\.io\.(%s)\b" % NAMES)
n = 0
for root in ("frameworks", "packages"):
    for dp, dn, fn in os.walk(os.path.join(T, root)):
        if "/out/" in dp or dp.endswith("/.git") or "/.git/" in dp: continue
        for f in fn:
            if not f.endswith(".java"): continue
            p = os.path.join(dp, f)
            if "/android/system/" in p: continue
            try: s = open(p, encoding="utf-8").read()
            except Exception: continue
            t = pat.sub(r"android.system.\1", s)
            if t != s:
                open(p, "w", encoding="utf-8").write(t); n += 1; print("patched:", os.path.relpath(p, T))
# our C85 overlay is superseded by the 5.1 core's android.system.*
sysd = os.path.join(T, "frameworks/base/core/java/android/system")
if os.path.isdir(sysd):
    import shutil
    shutil.rmtree(sysd); print("removed:", os.path.relpath(sysd, T))
print("files patched:", n)
