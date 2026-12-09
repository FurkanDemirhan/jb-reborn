#!/usr/bin/env python3
"""A31 (aosp-art): android_dlopen_ext (API 21 bionic symbol) for apps whose native libs import it (Facebook Lite libsuperpack-jni.so: 'cannot locate symbol android_dlopen_ext').
Tiny preloaded shim lib (external/jbr-dlext -> /system/lib/libjbrdlext.so) that forwards to dlopen() (extinfo ignored); preloaded ONLY into the zygote (init.rc setenv), so every app sees it
through the linker's preload lookup. If the file were missing the zygote would not start - keep it in the eng/tag-installed set. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
d = T + "/external/jbr-dlext"
os.makedirs(d, exist_ok=True)
open(d + "/dlext.c", "w").write('''#include <dlfcn.h>
/* jbr [A31]: API 21 symbol missing from the 4.2.2 bionic; extinfo (library fd, reserved address, ...) is ignored. */
void* android_dlopen_ext(const char* filename, int flags, const void* extinfo) {
    (void) extinfo;
    return dlopen(filename, flags);
}
''')
open(d + "/Android.mk", "w").write('''LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_SRC_FILES := dlext.c
LOCAL_MODULE := libjbrdlext
LOCAL_MODULE_TAGS := eng optional
LOCAL_SHARED_LIBRARIES := libdl
include $(BUILD_SHARED_LIBRARY)
''')
rc = T + "/system/core/rootdir/init.rc"
s = open(rc, encoding="utf-8").read()
if "jbr [A31]" in s:
    print("already init.rc")
else:
    old = "service zygote /system/bin/app_process -Xzygote /system/bin --zygote --start-system-server\n    class main\n"
    assert old in s
    s = s.replace(old, old + "    setenv LD_PRELOAD /system/lib/libjbrdlext.so   # jbr [A31]\n", 1)
    open(rc, "w", encoding="utf-8").write(s); print("patched init.rc")
