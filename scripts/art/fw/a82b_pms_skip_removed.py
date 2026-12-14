#!/usr/bin/env python3
"""A82b (aosp-art only, builds on A25): the PackageManagerService background dexopt queue must skip a package that was uninstalled while its job was queued, otherwise the finished compile leaves an
ORPHAN oat in /data/dalvik-cache (seen after a corpus run: 94 orphans = 1.3 GB of a 5 GB /data).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/services/java/com/android/server/pm/PackageManagerService.java"
s = open(p, encoding="utf-8").read()
old = """                    try {
                        synchronized (mInstallLock) {
                            performDexOptLI(fp, false, false);
                        }"""
new = """                    try {
                        synchronized (mPackages) {   // jbr [A82b]: the app may have been uninstalled while the job was queued: do not leave an orphan oat behind
                            if (mPackages.get(fp.packageName) != fp) {
                                return;
                            }
                        }
                        synchronized (mInstallLock) {
                            performDexOptLI(fp, false, false);
                        }"""
if "A82b" in s: print("already")
else:
    assert old in s; open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched")
