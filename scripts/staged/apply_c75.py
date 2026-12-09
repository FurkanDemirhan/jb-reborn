#!/usr/bin/env python3
"""C75 (rung 2 of docs/spikes/C1-camera2-legacy.md): native CameraMetadataNative for camera2 (API 21).
Adds frameworks/base/core/jni/jbr_camera2/ = a PRIVATE copy of Android 5.1's camera metadata stack (4.2.2's libcamera_metadata lacks the
5.0 tags and API): camera_metadata.c, camera_metadata_tag_info.c, headers, frameworks/av's CameraMetadata.cpp, built as the static lib
libjbr_camera_metadata (-fvisibility=hidden, so it can never clash with libcamera_metadata in mediaserver) and linked into
libandroid_runtime, plus android_hardware_camera2_CameraMetadata.cpp (JNI for android.hardware.camera2.impl.CameraMetadataNative; the
camera-service vendor-tag lookup is removed: no camera service here). Registered in AndroidRuntime.cpp.
Needs C74 (the Java class must exist at registration time, zygote aborts otherwise). Sources come from ref/android-5.1 (fetched files
listed in docs/spikes/C1-camera2-legacy.md). NEW files -> apply between builds."""
import os, re, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRCROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
REF = SRCROOT + "/ref/android-5.1/"
J = R + "/aosp-4.2.2/frameworks/base/core/jni/"
D = J + "jbr_camera2/"

if not os.path.exists(D + "Android.mk"):
    for sub in ("include/system", "include/camera"):
        os.makedirs(D + sub, exist_ok=True)
    cp = [("system/media/camera/src/camera_metadata.c", "camera_metadata.c"),
          ("system/media/camera/src/camera_metadata_tag_info.c", "camera_metadata_tag_info.c"),
          ("system/media/private/camera/include/camera_metadata_hidden.h", "include/camera_metadata_hidden.h"),
          ("system/media/camera/include/system/camera_metadata.h", "include/system/camera_metadata.h"),
          ("system/media/camera/include/system/camera_metadata_tags.h", "include/system/camera_metadata_tags.h"),
          ("system/media/camera/include/system/camera_vendor_tags.h", "include/system/camera_vendor_tags.h"),
          ("frameworks/av/camera/CameraMetadata.cpp", "CameraMetadata.cpp"),
          ("frameworks/av/include/camera/CameraMetadata.h", "include/camera/CameraMetadata.h")]
    for src, dst in cp:
        shutil.copyfile(REF + src, D + dst)
    # JNI: 5.1 file minus the camera-service vendor tag descriptor
    s = open(REF + "frameworks/base/core/jni/android_hardware_camera2_CameraMetadata.cpp").read()
    def cut(old, new):
        global s
        assert s.count(old) == 1, old[:70]
        s = s.replace(old, new)
    cut('#include "android_runtime/android_hardware_camera2_CameraMetadata.h"\n', "")
    cut("#include <binder/IServiceManager.h>\n", "")
    cut("#include <camera/ICameraService.h>\n", "")
    cut("#include <camera/VendorTagDescriptor.h>\n", "")
    cut("#include <nativehelper/ScopedUtfChars.h>\n", "#include <ScopedUtfChars.h>\n")
    cut("#include <nativehelper/ScopedPrimitiveArray.h>\n", "#include <ScopedPrimitiveArray.h>\n")
    cut("    sp<VendorTagDescriptor> vTags = VendorTagDescriptor::getGlobalVendorTagDescriptor();\n\n", "")
    cut("""    if (vTags != NULL) {
        vendorSections = vTags->getAllSectionNames();
        vendorSectionCount = vendorSections.size();
    }
""", "    // jbr [C75]: no vendor tags (no camera service)\n")
    m = re.search(r"    \} else if \(vTags != NULL\) \{.*?\n    \}\n\n    // TODO: Make above", s, re.S)
    assert m
    s = s.replace(m.group(0), "    }\n\n    // TODO: Make above")
    m = re.search(r"(static jint CameraMetadata_setupGlobalVendorTagDescriptor\(JNIEnv \*env, jobject thiz\) \{\n).*?\n\}\n\n\} // extern", s, re.S)
    assert m
    s = s.replace(m.group(0), m.group(1) + "    return 0;   // jbr [C75]: no camera service, no vendor tags\n}\n\n} // extern")
    open(D + "android_hardware_camera2_CameraMetadata.cpp", "w").write(s)

    open(D + "Android.mk", "w").write("""# jbr [C75]: private Android 5.1 camera metadata stack for camera2 (CameraMetadataNative). Static, hidden symbols.
LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_SRC_FILES := camera_metadata.c CameraMetadata.cpp   # camera_metadata.c #includes camera_metadata_tag_info.c
LOCAL_C_INCLUDES := $(LOCAL_PATH)/include $(LOCAL_PATH)
LOCAL_CFLAGS += -fvisibility=hidden -Wno-unused-parameter -std=gnu99   # gcc only warns for the C++ file
LOCAL_SHARED_LIBRARIES := libcutils libutils liblog
LOCAL_MODULE := libjbr_camera_metadata
LOCAL_MODULE_TAGS := optional
include $(BUILD_STATIC_LIBRARY)
""")
    print("created jbr_camera2/")
else:
    print("already: jbr_camera2/")


# 4.2.2 bionic has no dprintf(); the metadata dump code uses it (also repairs a tree created by the first C75 version)
_p = D + "camera_metadata.c"
s = open(_p).read()
if "jbr_dprintf" not in s:
    anchor = "#include <errno.h>\n"
    assert s.count(anchor) == 1
    s = s.replace(anchor, anchor + """#include <stdarg.h>
#include <unistd.h>
#include <string.h>
/* jbr [C75]: 4.2.2 bionic lacks dprintf */
static int jbr_dprintf(int fd, const char *fmt, ...) {
    char buf[1024];
    va_list ap;
    va_start(ap, fmt);
    int n = vsnprintf(buf, sizeof(buf), fmt, ap);
    va_end(ap);
    if (n > 0) {
        size_t len = (size_t)n < sizeof(buf) ? (size_t)n : sizeof(buf) - 1;
        ssize_t w = write(fd, buf, len);
        (void)w;
    }
    return n;
}
#define dprintf jbr_dprintf
""")
    open(_p, "w").write(s)
    print("patched: camera_metadata.c (dprintf shim)")


def edit(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path)); return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))


edit(J + "Android.mk", [
    ("\tandroid_hardware_Camera.cpp \\\n", "\tandroid_hardware_Camera.cpp \\\n\tjbr_camera2/android_hardware_camera2_CameraMetadata.cpp \\\n"),
    ("\t$(JNI_H_INCLUDE) \\\n", "\t$(JNI_H_INCLUDE) \\\n\t$(LOCAL_PATH)/jbr_camera2/include \\\n"),
    ("LOCAL_MODULE:= libandroid_runtime\n", "LOCAL_STATIC_LIBRARIES += libjbr_camera_metadata   # jbr [C75]\nLOCAL_MODULE:= libandroid_runtime\n"),
], "jbr_camera2")
edit(J + "AndroidRuntime.cpp", [
    ("extern int register_android_hardware_Camera(JNIEnv *env);\n",
     "extern int register_android_hardware_Camera(JNIEnv *env);\nextern int register_android_hardware_camera2_CameraMetadata(JNIEnv *env);   // jbr [C75]\n"),
    ("    REG_JNI(register_android_hardware_Camera),\n",
     "    REG_JNI(register_android_hardware_Camera),\n    REG_JNI(register_android_hardware_camera2_CameraMetadata),   // jbr [C75]\n"),
], "jbr [C75]")
