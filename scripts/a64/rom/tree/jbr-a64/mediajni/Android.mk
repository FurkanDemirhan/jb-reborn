LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_SRC_FILES := stub.cpp
LOCAL_C_INCLUDES := $(JNI_H_INCLUDE)
# installed as libmedia_jni.so by image.sh; the real module of that name is in frameworks/base/media/jni (for libsoundpool)
LOCAL_MODULE := libmedia_jni_stub
LOCAL_MODULE_TAGS := optional
include $(BUILD_SHARED_LIBRARY)
