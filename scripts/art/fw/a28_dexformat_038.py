#!/usr/bin/env python3
"""A28 (aosp-art): libcore's com.android.dex (used by the runtime for Class.getDex()/annotations/reflection) only accepted dex "035"/"036", so modern apps (LibreTube, dex 038)
died with DexException 'Unexpected magic [100,101,120,10,48,51,56,0]' (ART4). Treat 037-039 like 035 (same header layout) and skip unknown map items instead of throwing. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
d = T + "/libcore/dex/src/main/java/com/android/dex/"
f = d + "DexFormat.java"
s = open(f, encoding="utf-8").read()
if "jbr [A28]" in s:
    print("already DexFormat")
else:
    old = "        } else if (version.equals(VERSION_FOR_API_13)) {\n            return 13;\n        }\n"
    assert old in s
    s = s.replace(old, "        } else if (version.equals(VERSION_FOR_API_13)) {\n            return 13;\n        } else if (version.equals(\"037\") || version.equals(\"038\") || version.equals(\"039\")) {\n            return 13;   // jbr [A28]: newer dex versions share the 035 header layout\n        }\n", 1)
    open(f, "w", encoding="utf-8").write(s); print("patched DexFormat")
f = d + "TableOfContents.java"
s = open(f, encoding="utf-8").read()
if "jbr [A28]" in s:
    print("already TOC")
else:
    old = "        throw new IllegalArgumentException(\"No such map item: \" + type);"
    assert old in s
    s = s.replace(old, "        return new Section(type);   // jbr [A28]: unknown (newer) map item, ignored", 1)
    open(f, "w", encoding="utf-8").write(s); print("patched TOC")
