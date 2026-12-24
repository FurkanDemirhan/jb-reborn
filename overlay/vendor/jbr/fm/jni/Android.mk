LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := libjbrfm_jni
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := jbr_fm_jni.c
LOCAL_C_INCLUDES := $(JNI_H_INCLUDE)
LOCAL_SHARED_LIBRARIES := libhardware
include $(BUILD_SHARED_LIBRARY)
