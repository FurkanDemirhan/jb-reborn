# Copyright 2026 JB-Reborn Project
LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_SRC_FILES := $(call all-subdir-java-files)
LOCAL_MODULE := screenrecord
include $(BUILD_JAVA_LIBRARY)

include $(CLEAR_VARS)
LOCAL_SRC_FILES := screenrecord.c
LOCAL_MODULE := screenrecord
LOCAL_MODULE_TAGS := optional
include $(BUILD_EXECUTABLE)
