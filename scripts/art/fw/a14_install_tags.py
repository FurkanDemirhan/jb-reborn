#!/usr/bin/env python3
"""A14 (ART framework port, tree aosp-art/): the ART/ICU/libjavacore prebuilts and jbr-legacy-net were `optional` (not installed without PRODUCT_PACKAGES); tag them `eng`
so every eng product installs them. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libcore/art-native.mk"
s = open(p).read()
s = s.replace("LOCAL_MODULE_TAGS := optional", "LOCAL_MODULE_TAGS := eng")
open(p, "w").write(s)
p = T + "/libcore/JavaLibrary.mk"
s = open(p).read()
s = s.replace("LOCAL_MODULE_TAGS := optional\nLOCAL_MODULE := jbr-legacy-net", "LOCAL_MODULE_TAGS := eng\nLOCAL_MODULE := jbr-legacy-net")
open(p, "w").write(s)
print("tags set to eng")
