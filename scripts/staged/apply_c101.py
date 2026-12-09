#!/usr/bin/env python3
"""C101 (docs/04 AC82): Real API 18 MediaMuxer (Stagefright MPEG4Writer JNI) + /system/bin/screenrecord.
- frameworks/base:
  - core/java/android/media/MediaMuxer.java: replace link-only stub with JNI-backed MediaMuxer
  - media/jni/android_media_MediaMuxer.cpp (+ Android.mk, android_media_MediaPlayer.cpp):
    Stagefright MPEG4Writer muxer JNI with kKeyDecodingTime, kKeyIsCodecConfig, kKeyRotation, geo tags
  - cmds/screenrecord/{Android.mk,screenrecord.c,src/com/android/commands/screenrecord/ScreenRecord.java}:
    setpgid + SIGINT->'q' wrapper + MediaCodec/SurfaceControl virtual-display recorder
- build:
  - target/product/core.mk: add screenrecord to PRODUCT_PACKAGES
Apply when no build runs; commit on jbr-dev in frameworks/base and build."""
import os
import shutil

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
FB = R + "/aosp-4.2.2/frameworks/base/"
BD = R + "/aosp-4.2.2/build/"


def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.relpath(path, R))
        return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.relpath(path, R), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.relpath(path, R))


# 1. MediaMuxer.java
muxer_dst = FB + "core/java/android/media/MediaMuxer.java"
os.makedirs(os.path.dirname(muxer_dst), exist_ok=True)
shutil.copyfile(SRC + "/overlay/jbr-compat-src/android/media/MediaMuxer.java", muxer_dst)
print("copied: MediaMuxer.java")

# 2. android_media_MediaMuxer.cpp + libmedia_jni wiring
jni_dst = FB + "media/jni/android_media_MediaMuxer.cpp"
os.makedirs(os.path.dirname(jni_dst), exist_ok=True)
shutil.copyfile(SRC + "/overlay/jbr-media-jni/android_media_MediaMuxer.cpp", jni_dst)
print("copied: android_media_MediaMuxer.cpp")

patch(FB + "media/jni/Android.mk", [(
    "    android_media_ImageReader.cpp \\\n    android_media_Utils.cpp \\",
    "    android_media_ImageReader.cpp \\\n    android_media_MediaMuxer.cpp \\\n    android_media_Utils.cpp \\",
)], "android_media_MediaMuxer.cpp")

patch(FB + "media/jni/android_media_MediaPlayer.cpp", [
    (
        "extern int register_android_media_ImageReader(JNIEnv *env);\nextern int register_android_mtp_MtpDatabase(JNIEnv *env);",
        "extern int register_android_media_ImageReader(JNIEnv *env);\nextern int register_android_media_MediaMuxer(JNIEnv *env);\nextern int register_android_mtp_MtpDatabase(JNIEnv *env);",
    ),
    (
        '    if (register_android_media_ImageReader(env) < 0) {\n        ALOGE("ERROR: ImageReader native registration failed");\n        goto bail;\n    }',
        '    if (register_android_media_ImageReader(env) < 0) {\n        ALOGE("ERROR: ImageReader native registration failed");\n        goto bail;\n    }\n\n    if (register_android_media_MediaMuxer(env) < 0) {\n        ALOGE("ERROR: MediaMuxer native registration failed");\n        goto bail;\n    }',
    ),
], "register_android_media_MediaMuxer")

# 3. frameworks/base/cmds/screenrecord tree
sr_dst = FB + "cmds/screenrecord"
sr_src = SRC + "/overlay/jbr-screenrecord"
for rel in (
    "Android.mk",
    "screenrecord.c",
    "src/com/android/commands/screenrecord/ScreenRecord.java",
):
    dst = os.path.join(sr_dst, rel)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(os.path.join(sr_src, rel), dst)
print("copied: cmds/screenrecord/*")

# 4. build/target/product/core.mk
patch(BD + "target/product/core.mk", [(
    "    requestsync \\\n    screencap \\\n    sensorservice \\",
    "    requestsync \\\n    screencap \\\n    screenrecord \\\n    sensorservice \\",
)], "    screenrecord \\")
