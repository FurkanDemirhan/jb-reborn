#!/usr/bin/env python3
"""A07 (ART framework port, tree aosp-art/): framework and framework-compat compile against the legacy net jar (module jbr-legacy-net). Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/Android.mk"
s = open(p).read()
n = s.count("LOCAL_JAVA_LIBRARIES := bouncycastle core core-junit ext")
s = s.replace("LOCAL_JAVA_LIBRARIES := bouncycastle core core-junit ext framework", "LOCAL_JAVA_LIBRARIES := bouncycastle core jbr-legacy-net core-junit ext framework")
s = s.replace("LOCAL_JAVA_LIBRARIES := bouncycastle core core-junit ext\n", "LOCAL_JAVA_LIBRARIES := bouncycastle core jbr-legacy-net core-junit ext\n")
open(p, "w").write(s)
print("patched framework Android.mk (%d lines)" % s.count("core jbr-legacy-net"))

# the doc/stub modules (android_stubs_current, api-stubs, ...) share framework_docs_LOCAL_JAVA_LIBRARIES
s = open(p).read()
if "framework_docs_LOCAL_JAVA_LIBRARIES := \\\n\t\t\tbouncycastle \\\n\t\t\tcore \\\n\t\t\tjbr-legacy-net \\\n" not in s:
    s = s.replace("framework_docs_LOCAL_JAVA_LIBRARIES := \\\n\t\t\tbouncycastle \\\n\t\t\tcore \\\n", "framework_docs_LOCAL_JAVA_LIBRARIES := \\\n\t\t\tbouncycastle \\\n\t\t\tcore \\\n\t\t\tjbr-legacy-net \\\n", 1)
    open(p, "w").write(s)
    print("patched: framework_docs_LOCAL_JAVA_LIBRARIES")
