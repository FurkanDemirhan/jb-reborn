#!/usr/bin/env python3
"""C72: no red StrictMode flash border on eng builds (user report via device agent, 2026-12-06 06:20).
StrictMode.conditionallyEnableDebugLogging() forces doFlashes=true on ro.build.type=eng, so every main-thread disk/network
violation (unlock, app start) draws a thick red border. Flashes are now opt-in only via persist.sys.strictmode.visual=1;
dropbox logging and all detection are unchanged. frameworks/base, core/java/android/os/StrictMode.java."""
import os
A = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
p = A + "frameworks/base/core/java/android/os/StrictMode.java"
s = open(p).read()
if "jbr [C72]" in s:
    print("already: StrictMode.java")
else:
    old = """        if (IS_ENG_BUILD) {
            doFlashes = true;
        }
"""
    new = """        // jbr [C72]: no forced red flash on eng builds; opt in with persist.sys.strictmode.visual=1.
"""
    assert s.count(old) == 1
    open(p, "w").write(s.replace(old, new))
    print("patched: StrictMode.java")
