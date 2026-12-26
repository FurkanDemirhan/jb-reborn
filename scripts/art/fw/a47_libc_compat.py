#!/usr/bin/env python3
"""A47 (aosp-art): libc/libm/liblog/libandroid compatibility for native apps built against Android 5-10 NDKs (docs/04 AC91).
The 4.2.2 linker searches the zygote's preloaded libraries for every symbol an app library could not resolve (a31: libjbrdlext.so), so the missing API 18-29 symbols simply
live in that shim: ~380 libc/libm functions (scripts/art/libc-compat/src), A10 libm complex/long double/fenv, getifaddrs, iconv, posix_spawn, pthread barriers/spinlocks, signal(), *_l ctype,
ASharedMemory, and "unsupported" stubs for the rest of A10's liblog/libandroid. Separate stub libraries (libmediandk, libvulkan, libcamera2ndk, libaaudio, libnativewindow, libamidi,
libneuralnetworks, libbinder_ndk) make dlopen()/DT_NEEDED succeed for NDK libraries the platform does not have. Sources: scripts/art/libc-compat/{src,gen_stubs.py}. Idempotent."""
import glob, os, shutil, subprocess, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), "../../.."))
T = os.environ.get("JBR_ART", R + "/aosp-art")
S = R + "/scripts/art/libc-compat"
d = T + "/external/jbr-dlext"
os.makedirs(d, exist_ok=True)
subprocess.check_call([sys.executable, S + "/gen_stubs.py", S + "/src/ndk"])
for f in glob.glob(S + "/src/*.c") + [f for e in ("c", "cpp", "map") for f in glob.glob(S + "/src/ndk/*." + e)]:
    shutil.copyfile(f, d + "/" + os.path.basename(f))
shim = ["dlext.c"] + sorted(os.path.basename(f) for f in glob.glob(S + "/src/libc_*.c") + glob.glob(S + "/src/libm_*.c")) + ["ndk_ashmem.c", "stub_libandroid.c", "stub_liblog.c"]
mk = ["LOCAL_PATH := $(call my-dir)", "",
      "# preloaded into the zygote (init.rc, a31): symbols missing from the 4.2.2 libc/libm/liblog/libandroid", "include $(CLEAR_VARS)",
      "LOCAL_SRC_FILES := " + " ".join(shim), "LOCAL_MODULE := libjbrdlext", "LOCAL_MODULE_TAGS := eng optional",
      "LOCAL_CFLAGS := -std=gnu99 -fno-builtin -Wno-unused-function -Wno-unused-value -Wno-pointer-sign",
      "LOCAL_SHARED_LIBRARIES := libdl libc libm", "include $(BUILD_SHARED_LIBRARY)", ""]
for lib, files in [("libmediandk", ["ndk_mediandk.c"]), ("libvulkan", ["ndk_vulkan.c"]), ("libcamera2ndk", ["ndk_camera2ndk.c"]), ("libnativewindow", ["ndk_nativewindow.c", "ndk_nativewindow_fwd.c"]), ("libamidi", ["ndk_amidi.c"]), ("libneuralnetworks", ["ndk_neuralnetworks.c"]),
                   ("libbinder_ndk", ["ndk_binder.c"])]:
    mk += ["include $(CLEAR_VARS)", "LOCAL_SRC_FILES := " + " ".join(files), "LOCAL_MODULE := " + lib, "LOCAL_MODULE_TAGS := eng optional",
           "LOCAL_CFLAGS := -std=gnu99 -fno-builtin -Wno-unused-function", "LOCAL_SHARED_LIBRARIES := libdl libc", "include $(BUILD_SHARED_LIBRARY)", ""]
# jbr [AC237]: libamidi is real and needs jni.h
mk[mk.index("LOCAL_MODULE := libamidi") + 3] = "LOCAL_C_INCLUDES := $(JNI_H_INCLUDE)\nLOCAL_SHARED_LIBRARIES := libc"
# jbr [AC213]: libaaudio is real (C++ on libmedia), ndk_aaudio.cpp
mk += ["include $(CLEAR_VARS)", "LOCAL_SRC_FILES := ndk_aaudio.cpp", "LOCAL_MODULE := libaaudio", "LOCAL_MODULE_TAGS := eng optional",
       "LOCAL_C_INCLUDES := frameworks/av/include", "LOCAL_LDFLAGS := -Wl,--version-script=$(LOCAL_PATH)/aaudio.map",
       "LOCAL_SHARED_LIBRARIES := libmedia libbinder libutils libcutils liblog", "include $(BUILD_SHARED_LIBRARY)", ""]
open(d + "/Android.mk", "w").write("\n".join(mk))
print("a47: %d shim sources, 8 libraries -> %s" % (len(shim), d))
