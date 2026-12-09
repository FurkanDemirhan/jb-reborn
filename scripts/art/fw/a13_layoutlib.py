#!/usr/bin/env python3
"""A13 (ART framework port, tree aosp-art/): host layoutlib (ICU_Delegate) - 5.1 LocaleData.percent/perMill are Strings. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/tools/layoutlib/bridge/src/libcore/icu/ICU_Delegate.java"
s = open(p, encoding="utf-8").read()
t = s.replace("result.percent = '%';", 'result.percent = "%";').replace("result.minusSign = '-';", 'result.minusSign = "-";')
if t != s:
    open(p, "w", encoding="utf-8").write(t); print("patched")
else:
    print("already")
