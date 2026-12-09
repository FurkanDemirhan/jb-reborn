#!/usr/bin/env python3
"""A08 (ART framework port, tree aosp-art/): bouncycastle's OpenSSL digest classes use the legacy NativeCrypto -> bouncycastle depends on jbr-legacy-net, and
jbr-legacy-net no longer depends on bouncycastle (it compiles against core only). Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libcore/JavaLibrary.mk"; s = open(p).read()
s = s.replace("LOCAL_JAVA_LIBRARIES := core bouncycastle\nLOCAL_JAVACFLAGS := $(local_javac_flags)\nLOCAL_DX_FLAGS := --core-library\nLOCAL_MODULE_TAGS := optional\nLOCAL_MODULE := jbr-legacy-net",
              "LOCAL_JAVA_LIBRARIES := core\nLOCAL_JAVACFLAGS := $(local_javac_flags)\nLOCAL_DX_FLAGS := --core-library\nLOCAL_MODULE_TAGS := optional\nLOCAL_MODULE := jbr-legacy-net")
open(p, "w").write(s)
p = T + "/external/bouncycastle/Android.mk"; s = open(p).read()
if "jbr-legacy-net" not in s:
    s = s.replace("LOCAL_JAVA_LIBRARIES := core\n", "LOCAL_JAVA_LIBRARIES := core jbr-legacy-net\n")
    open(p, "w").write(s)
print("bouncycastle refs:", s.count("jbr-legacy-net"))
