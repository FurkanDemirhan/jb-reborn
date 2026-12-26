#!/usr/bin/env python3
"""Target-only source fixes on the overlay tree (setup.sh runs it; a fix already there is skipped). usage: hand-native.py TREE"""
import re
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
    # no audioflinger: AudioTrack/AudioRecord of an app must get an error, not wait for the service for ever
    ("frameworks/av/media/libmedia/AudioSystem.cpp", '            ALOGW("AudioFlinger not published, waiting...");\n',
     "            return gAudioFlinger;   // a64: null, there is none\n"),
    ("frameworks/av/media/libmedia/AudioSystem.cpp", '            ALOGW("AudioPolicyService not published, waiting...");\n',
     "            gLock.unlock(); return gAudioPolicyService;   // a64: null, there is none\n"),
    # getService itself retries for 5 s
    ("frameworks/av/media/libmedia/AudioSystem.cpp", 'sm->getService(String16("media.audio_flinger"))',
     'sm->checkService(String16("media.audio_flinger"))'),
    ("frameworks/av/media/libmedia/AudioSystem.cpp", 'sm->getService(String16("media.audio_policy"))',
     'sm->checkService(String16("media.audio_policy"))'),
]

for path, old, new in FIXES:
    p = sys.argv[1] + "/" + path
    s = open(p).read()
    if new in s:
        continue
    assert old in s, (path, old)
    open(p, "w").write(s.replace(old, new))

# installd hardcodes the phone's instruction set for ART's cache and dex2oat
for path, old, new in (("frameworks/base/cmds/installd/installd.h", "/data/dalvik-cache/arm/", "/data/dalvik-cache/arm64/"),
                       ("frameworks/base/cmds/installd/commands.c", "--instruction-set=arm\"", "--instruction-set=arm64\""),
                       ("frameworks/base/cmds/installd/commands.c", "/data/dalvik-cache/arm/.jbr", "/data/dalvik-cache/arm64/.jbr")):
    p = sys.argv[1] + "/" + path
    s = open(p).read()
    assert old in s or new in s, (path, old)
    open(p, "w").write(s.replace(old, new))

# no audioflinger in this image: the Java AudioSystem's natives answer "done" at once instead of waiting for it, so that
# AudioService can run (SystemUI and most apps ask it for the ringer mode and volumes)
p = sys.argv[1] + "/frameworks/base/core/jni/android_media_AudioSystem.cpp"
s = open(p).read()
if "JBR_NO_AUDIO" not in s:
    s = s.replace("AudioSystem::getParameters(0, c_keys8)", "String8()")
    s, n = re.subn(r"\bAudioSystem::\w+\(", "JBR_NO_AUDIO(", s)
    assert n > 10, n
    s = s.replace("static const char* const kClassPathName", "#define JBR_NO_AUDIO(...) 0\nstatic const char* const kClassPathName", 1)
    open(p, "w").write(s)
