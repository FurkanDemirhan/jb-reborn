#!/usr/bin/env python3
"""C76 (rung 3 of docs/spikes/C1-camera2-legacy.md): real ImageReader + Image (Android 5.1 Java + CpuConsumer JNI in libmedia_jni).
Replaces the Canvas-only ImageReader stub so Image.getPlanes()/ByteBuffer work for YUV_420_888 (YV12 override), JPEG (RGBA blob
override + camera3_jpeg_blob footer), RGBA_8888 (Compose lockHardwareCanvas), RGB_565, RAW_SENSOR, RAW10.
Preserves API 23/28/29 @hide link-compat methods (Image.setTimestamp/getHardwareBuffer, ImageReader.newInstance(..., usage)).
Uses JbrCpuConsumer subclass inside android_media_ImageReader.cpp so frameworks/native stays untouched.
Needs C74/C75. Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
import shutil

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
FB = R + "/aosp-4.2.2/frameworks/base/"


def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path))
        return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))


for f in ("Image.java", "ImageReader.java"):
    dst = FB + "core/java/android/media/" + f
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(SRC + "/overlay/jbr-compat-src/android/media/" + f, dst)
    print("copied:", f)

jni_dst = FB + "media/jni/android_media_ImageReader.cpp"
os.makedirs(os.path.dirname(jni_dst), exist_ok=True)
shutil.copyfile(SRC + "/overlay/jbr-camera2-jni/android_media_ImageReader.cpp", jni_dst)
print("copied: android_media_ImageReader.cpp")

patch(FB + "media/jni/Android.mk", [(
    "    android_media_MediaProfiles.cpp \\\n    android_media_AmrInputStream.cpp \\\n    android_media_Utils.cpp \\",
    "    android_media_MediaProfiles.cpp \\\n    android_media_AmrInputStream.cpp \\\n    android_media_ImageReader.cpp \\\n    android_media_Utils.cpp \\",
)], "android_media_ImageReader.cpp")

patch(FB + "media/jni/android_media_MediaPlayer.cpp", [
    (
        "extern int register_android_media_AmrInputStream(JNIEnv *env);\nextern int register_android_mtp_MtpDatabase(JNIEnv *env);",
        "extern int register_android_media_AmrInputStream(JNIEnv *env);\nextern int register_android_media_ImageReader(JNIEnv *env);\nextern int register_android_mtp_MtpDatabase(JNIEnv *env);",
    ),
    (
        '    if (register_android_media_Crypto(env) < 0) {\n        ALOGE("ERROR: MediaCodec native registration failed");\n        goto bail;\n    }',
        '    if (register_android_media_Crypto(env) < 0) {\n        ALOGE("ERROR: MediaCodec native registration failed");\n        goto bail;\n    }\n\n    if (register_android_media_ImageReader(env) < 0) {\n        ALOGE("ERROR: ImageReader native registration failed");\n        goto bail;\n    }',
    ),
], "register_android_media_ImageReader")
