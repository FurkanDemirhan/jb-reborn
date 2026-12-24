# Checks device features that the self-test cannot reach (dialogs, windows, sound). Never part of an image. Build: jbr-make JbrFeatureCheck
# adb shell am start -n com.jbr.featurecheck/.CheckActivity -e do capture|speed|pin|encode ; adb shell am instrument -w com.jbr.featurecheck/.ShotInstrumentation ; results: logcat -s JbrCheck
LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_SRC_FILES := $(call all-java-files-under, src)
LOCAL_PACKAGE_NAME := JbrFeatureCheck
LOCAL_MODULE_TAGS := optional
include $(BUILD_PACKAGE)
