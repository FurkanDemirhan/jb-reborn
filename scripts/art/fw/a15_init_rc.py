#!/usr/bin/env python3
"""A15 (ART framework port, tree aosp-art/): ART needs /data/dalvik-cache/<isa> (utils.cc GetDalvikCacheOrDie); init.rc creates it. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/system/core/rootdir/init.rc"
s = open(p).read()
if "/data/dalvik-cache/arm" not in s:
    s = s.replace("    mkdir /data/dalvik-cache 0771 system system\n", "    mkdir /data/dalvik-cache 0771 system system\n    mkdir /data/dalvik-cache/arm 0771 system system   # jbr [A15]: ART\n", 1)
    open(p, "w").write(s); print("patched init.rc")
else:
    print("already")
