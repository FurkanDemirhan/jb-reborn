LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_SRC_FILES := binder_test.cpp
LOCAL_SHARED_LIBRARIES := libbinder libutils libcutils liblog
LOCAL_MODULE := binder_test
LOCAL_MODULE_TAGS := optional
include $(BUILD_EXECUTABLE)
