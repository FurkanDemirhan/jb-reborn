#!/usr/bin/env python3
"""A10 (ART framework port, tree aosp-art/): fixes from the second full build. Idempotent.
- Zygote JNI: selinux_android_setcontext only when HAVE_SELINUX (libselinux is not linked in this product, same as the 4.2.2 Dalvik zygote code).
- Settings: depends on jbr-legacy-net (libcore.util.Mutable*, org.apache.harmony.xnet.*). The legacy jar also gets all libcore.util.Mutable* (a05 file list)."""
import os

T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")


def edit(path, pairs):
    p = T + "/" + path
    s = open(p, encoding="utf-8").read()
    o = s
    for old, new in pairs:
        s = s.replace(old, new)
    if s != o:
        open(p, "w", encoding="utf-8").write(s)
        print("patched:", path)
    else:
        print("already:", path)


edit("frameworks/base/core/jni/com_android_internal_os_Zygote.cpp", [(
    "    rc = selinux_android_setcontext(uid, is_system_server, se_info_c_str, se_name_c_str);\n    if (rc == -1) {",
    "#ifdef HAVE_SELINUX   // jbr [A10]\n    rc = selinux_android_setcontext(uid, is_system_server, se_info_c_str, se_name_c_str);\n#else\n    rc = 0;\n#endif\n    if (rc == -1) {")])
edit("packages/apps/Settings/Android.mk", [("LOCAL_JAVA_LIBRARIES := bouncycastle telephony-common\n", "LOCAL_JAVA_LIBRARIES := bouncycastle telephony-common jbr-legacy-net\n")])

# the 4.2.2 libcore.util.Mutable* classes (5.1 core has only some): add them to the legacy jar list in a05
a05 = os.path.dirname(os.path.abspath(__file__)) + "/a05_legacy_net.sh"
s = open(a05).read()
if "libcore/util/MutableBoolean.java" not in s:
    mut = " ".join("libcore/util/Mutable%s.java" % n for n in ("Boolean", "Byte", "Char", "Double", "Float", "Int", "Long", "Short"))
    s = s.replace("libcore/util/MutableInt.java", mut)
    open(a05, "w").write(s)
    print("patched: a05_legacy_net.sh (Mutable*)")
else:
    print("already: a05")
