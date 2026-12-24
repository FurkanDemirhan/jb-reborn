# Basic Call Recorder (https://github.com/chenxiaolong/BCR, GPL-3.0), the unmodified upstream release, as a system app: it needs
# CAPTURE_AUDIO_OUTPUT and CONTROL_INCALL_EXPERIENCE (signature|system). Recording is off until the user turns it on. Fetch first: ./fetch.sh
LOCAL_PATH := $(call my-dir)
ifneq ($(wildcard $(LOCAL_PATH)/apk/BCR.apk),)

include $(CLEAR_VARS)
LOCAL_MODULE := BCR
# ETC, not APPS: zipalign would drop the v2 signature block, the only signature this APK has
LOCAL_MODULE_CLASS := ETC
LOCAL_MODULE_PATH := $(TARGET_OUT)/app
LOCAL_MODULE_TAGS := optional
LOCAL_MODULE_SUFFIX := $(COMMON_ANDROID_PACKAGE_SUFFIX)
LOCAL_SRC_FILES := apk/BCR.apk
include $(BUILD_PREBUILT)

# 4.2.2 does not unpack native libraries of system apps
include $(CLEAR_VARS)
LOCAL_MODULE := libandroidx.graphics.path
LOCAL_MODULE_CLASS := SHARED_LIBRARIES
LOCAL_MODULE_TAGS := optional
LOCAL_MODULE_SUFFIX := .so
LOCAL_MODULE_PATH := $(TARGET_OUT_SHARED_LIBRARIES)
LOCAL_SRC_FILES := apk/libandroidx.graphics.path.so
include $(BUILD_PREBUILT)

endif
