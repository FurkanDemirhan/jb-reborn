LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE := jbr-art-probe
LOCAL_SRC_FILES := a2-probe.c
LOCAL_CFLAGS := -std=gnu99 -Wno-unused-result
LOCAL_MODULE_TAGS := optional
include $(BUILD_EXECUTABLE)
