#!/usr/bin/env python3
"""A04 (ART framework port, tree aosp-art/): start libart instead of linking libdvm.
- libnativehelper: + JniInvocation.cpp/.h from 5.1 (picks the VM library with persist.sys.dalvik.vm.lib.2, default libart.so), linked with libcutils for property_get.
- libandroid_runtime: no libdvm link; AndroidRuntime::start() creates a JniInvocation before startVm(); VM options: ignoreUnrecognized (Dalvik-only -X options are skipped
  by ART), plus -Xnorelocate (the boot image is built at its final address; relocation needs patchoat + dalvik-cache, a later rung).
Idempotent. JBR_ART = tree root."""
import os, shutil
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
NH5 = SRC + "/ref/android-5.1/libnativehelper/"

def rw(path, pairs, marker):
    s = open(path, encoding="utf-8").read()
    if marker in s:
        print("already:", os.path.basename(path)); return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w", encoding="utf-8").write(s); print("patched:", os.path.basename(path))

nh = T + "/libnativehelper/"
shutil.copy(NH5 + "JniInvocation.cpp", nh + "JniInvocation.cpp")
shutil.copy(NH5 + "include/nativehelper/JniInvocation.h", nh + "include/nativehelper/JniInvocation.h")
print("copied: JniInvocation.cpp/.h (5.1)")
rw(nh + "Android.mk", [
    ("local_src_files := \\\n    JNIHelp.cpp\n", "local_src_files := \\\n    JNIHelp.cpp \\\n    JniInvocation.cpp   # jbr [A04]\n"),
    ("LOCAL_SHARED_LIBRARIES := liblog\nLOCAL_MODULE_TAGS := optional\nLOCAL_MODULE := libnativehelper\n",
     "LOCAL_SHARED_LIBRARIES := liblog libcutils libdl   # jbr [A04]: JniInvocation\nLOCAL_MODULE_TAGS := optional\nLOCAL_MODULE := libnativehelper\n"),
], "jbr [A04]")
J = T + "/frameworks/base/core/jni/"
mk = open(J + "Android.mk").read()
if "\tlibdvm \\\n" in mk:
    open(J + "Android.mk", "w").write(mk.replace("\tlibdvm \\\n", "")); print("patched: core/jni/Android.mk (libdvm link removed)")
rw(J + "AndroidRuntime.cpp", [
    ('#include <android_runtime/AndroidRuntime.h>', '#include <android_runtime/AndroidRuntime.h>\n#include "JniInvocation.h"   // jbr [A04]'),
    ("    initArgs.ignoreUnrecognized = JNI_FALSE;",
     "    initArgs.ignoreUnrecognized = JNI_TRUE;   // jbr [A04]: ART skips the Dalvik-only -X options\n    opt.optionString = \"-Xnorelocate\";   // jbr [A04]: boot image sits at its final address (patchoat comes later)\n    mOptions.add(opt);\n    initArgs.options = mOptions.editArray();\n    initArgs.nOptions = mOptions.size();"),
    ("    /* start the virtual machine */\n    JNIEnv* env;\n    if (startVm(&mJavaVM, &env) != 0) {",
     "    /* start the virtual machine */\n    JniInvocation jni_invocation;   // jbr [A04]: loads libart.so (persist.sys.dalvik.vm.lib.2)\n    jni_invocation.Init(NULL);\n    JNIEnv* env;\n    if (startVm(&mJavaVM, &env) != 0) {"),
], "jbr [A04]")
