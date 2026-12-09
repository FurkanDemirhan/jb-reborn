#!/usr/bin/env python3
"""A09 (ART framework port, tree aosp-art/): fixes found by the first full systemimage build of the ART tree. Idempotent.
- android.policy, KeyChain: depend on jbr-legacy-net (libcore.util.MutableInt, org.apache.harmony.xnet.*).
- telephony MccTable: libcore.icu.TimeZones -> TimeZoneNames (5.0 rename, same forLocale()).
- DefaultContainerService: statfs -> statvfs (StructStatVfs).
- libnativehelper host build: JniInvocation needs -ldl."""
import os

T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")


def edit(path, pairs):
    s = open(T + "/" + path, encoding="utf-8").read()
    o = s
    for old, new in pairs:
        s = s.replace(old, new)
    if s != o:
        open(T + "/" + path, "w", encoding="utf-8").write(s)
        print("patched:", path)
    else:
        print("already:", path)


edit("frameworks/base/policy/Android.mk", [("LOCAL_SRC_FILES := $(call all-java-files-under, src)\n            \n",
                                            "LOCAL_SRC_FILES := $(call all-java-files-under, src)\nLOCAL_JAVA_LIBRARIES := jbr-legacy-net\n")])
edit("packages/apps/KeyChain/Android.mk", [("LOCAL_JAVA_LIBRARIES := bouncycastle\n", "LOCAL_JAVA_LIBRARIES := bouncycastle jbr-legacy-net\n")])
edit("frameworks/opt/telephony/src/java/com/android/internal/telephony/MccTable.java",
     [("import libcore.icu.TimeZones;", "import libcore.icu.TimeZoneNames;"), ("TimeZones.forLocale(locale)", "TimeZoneNames.forLocale(locale)")])
edit("frameworks/base/packages/DefaultContainerService/src/com/android/defcontainer/DefaultContainerService.java",
     [("import android.system.StructStatFs;", "import android.system.StructStatVfs;"), ("final StructStatFs stat = Libcore.os.statfs(path);", "final StructStatVfs stat = Libcore.os.statvfs(path);")])
edit("libnativehelper/Android.mk", [("LOCAL_SHARED_LIBRARIES := liblog\ninclude $(BUILD_HOST_SHARED_LIBRARY)",
                                     "LOCAL_SHARED_LIBRARIES := liblog\nLOCAL_LDLIBS += -ldl   # jbr [A09]: JniInvocation\ninclude $(BUILD_HOST_SHARED_LIBRARY)")])
