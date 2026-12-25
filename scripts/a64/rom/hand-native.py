#!/usr/bin/env python3
"""Target-only source fixes on the overlay tree (setup.sh runs it; a fix already there is skipped). usage: hand-native.py TREE"""
import sys

FIXES = [
    # an Android ioctl that the 5.1 uapi headers no longer declare
    ("system/core/libnetutils/ifc_utils.c", "#include <linux/sockios.h>\n",
     "#include <linux/sockios.h>\n#ifndef SIOCKILLADDR\n#define SIOCKILLADDR 0x8939\n#endif\n"),
    # 5.1 bionic has no *_tz functions and no strftime_locale (4.2.2 extensions).
    # shortcut: zone and locale are ignored (the VM runs in GMT, English); port bionic 4.2.2's tzcode if an app needs it
    ("system/core/include/cutils/tztime.h", "#include <bionic_time.h>\n",
     "struct strftime_locale {\n    const char *mon[12], *month[12], *standalone_month[12], *wday[7], *weekday[7];\n"
     "    const char *X_fmt, *x_fmt, *c_fmt, *am, *pm, *date_fmt;\n};\n"
     "#define mktime_tz(tmp, tz) mktime(tmp)\n#define localtime_tz(timep, tmp, tz) localtime_r(timep, tmp)\n"
     "#define strftime_tz(s, max, format, tm, locale) strftime(s, max, format, tm)\n"),
    # pthread_cond_timedwait_relative_np is declared but not in the LP64 libc
    ("system/media/audio_utils/echo_reference.c", "        pthread_cond_timedwait_relative_np(&er->cond, &er->lock, &ts);\n",
     "        { struct timespec now; clock_gettime(CLOCK_REALTIME, &now);\n"
     "          ts.tv_sec += now.tv_sec; ts.tv_nsec = ts.tv_nsec * 1000000 + now.tv_nsec;\n"
     "          if (ts.tv_nsec >= 1000000000) { ts.tv_sec++; ts.tv_nsec -= 1000000000; }\n"
     "          pthread_cond_timedwait(&er->cond, &er->lock, &ts); }\n"),
    # prop_info is opaque in 5.1
    ("hardware/libhardware_legacy/wifi/wifi.c", "pi->serial", "__system_property_serial(pi)"),
    # an Android evdev ioctl of 4.2.2's linux/input.h
    ("frameworks/base/services/input/EventHub.cpp", "#include <sha1.h>\n",
     "#include <sha1.h>\n#ifndef EVIOCSSUSPENDBLOCK\n#define EVIOCSSUSPENDBLOCK _IOW('E', 0x91, int)\n#endif\n"),
    ("frameworks/base/services/input/Android.mk", "libhardware_legacy \\\n", "libhardware_legacy \\\n    libcrypto \\\n"),
    ("frameworks/base/services/input/Android.mk", "include $(BUILD_SHARED_LIBRARY)",
     "LOCAL_C_INCLUDES += external/openssl/include\ninclude $(BUILD_SHARED_LIBRARY)"),
    ("frameworks/base/core/jni/com_android_internal_content_NativeLibraryHelper.cpp",
     "    struct stat st;\n    if (!isFileDifferent(", "    struct stat64 st;\n    if (!isFileDifferent("),
    ("frameworks/base/core/jni/com_android_internal_os_Zygote.cpp", "#include <linux/capability.h>",
     "#include <sys/capability.h>\n#include <linux/capability.h>"),
    # arm64.patch builds libEGL without GLES tracing, so there is no setGLDebugLevel
    ("frameworks/base/core/jni/android/opengl/util.cpp", "    setGLDebugLevel(1);\n", "    // no GLES tracing in this image\n"),
    # name the registration that fails (stock logs it only in debug builds, and not the pending exception)
    ("frameworks/base/core/jni/AndroidRuntime.cpp", "        if (array[i].mProc(env) < 0) {\n",
     "        if (array[i].mProc(env) < 0) {\n            ALOGE(\"a64: JNI registration %d of %d failed\", (int) i, (int) count);\n"
     "            if (env->ExceptionCheck()) env->ExceptionDescribe();\n"),
]

for path, old, new in FIXES:
    p = sys.argv[1] + "/" + path
    s = open(p).read()
    if new in s:
        continue
    assert old in s, (path, old)
    open(p, "w").write(s.replace(old, new))
