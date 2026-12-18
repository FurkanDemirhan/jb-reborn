#!/usr/bin/env python3
"""A88 (aosp-art, builds on A25/A82b): PackageManagerService background dexopt: when installd's dex2oat fails or is killed (LMK on a 1 GB phone, seen with ChatGPT after a system flash: no oat for the whole boot),
performDexOptLI had already set mDidDexOpt and mJbrDexQueued still held the package, so every later `pm redexopt`/idle pass returned immediately and the app ran interpreted until reboot.  On DEX_OPT_FAILED clear both so it is retried.  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/services/java/com/android/server/pm/PackageManagerService.java"
s = open(p, encoding="utf-8").read()
if "jbr [A88]" in s: print("already"); raise SystemExit
old = """                        synchronized (mInstallLock) {
                            performDexOptLI(fp, false, false);
                        }"""
new = """                        int r;
                        synchronized (mInstallLock) {
                            r = performDexOptLI(fp, false, false);
                        }
                        if (r == DEX_OPT_FAILED) {   // jbr [A88]: retry a killed/failed compile on the next redexopt/idle pass
                            fp.mDidDexOpt = false;
                            synchronized (mJbrDexQueued) { mJbrDexQueued.remove(fp.packageName); }
                        }"""
assert s.count(old) == 1
open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched")
