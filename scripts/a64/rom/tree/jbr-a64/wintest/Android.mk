LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE := wintest
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := wintest.cpp
LOCAL_SHARED_LIBRARIES := libutils libbinder libui libgui
include $(BUILD_EXECUTABLE)
