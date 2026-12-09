#!/usr/bin/env python3
"""A18 (aosp-art): CheckJNI is opt-in (dalvik.vm.checkjni=true) - the eng-build kernel-parameter fallback is dropped (forced guarded copies are slow and the
preload of resources crashed in CheckJNI's ReleaseByteArrayElements). Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/core/jni/AndroidRuntime.cpp"
s = open(p, encoding="utf-8").read()
a = "        if (propBuf[0] == '1') {\n            checkJni = true;\n        }\n"
if "jbr [A18]" in s: print("already")
else:
    assert a in s
    s = s.replace(a, "        // jbr [A18]: kernel-parameter fallback removed, CheckJNI is opt-in\n", 1)
    open(p, "w", encoding="utf-8").write(s); print("patched")
