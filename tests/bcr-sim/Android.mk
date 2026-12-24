# Fakes a phone call for a call recorder, without a SIM. Never part of an image. Build: jbr-make JbrBcrSim
LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_SRC_FILES := $(call all-java-files-under, src)
LOCAL_PACKAGE_NAME := JbrBcrSim
LOCAL_CERTIFICATE := platform
LOCAL_MODULE_TAGS := optional
include $(BUILD_PACKAGE)
