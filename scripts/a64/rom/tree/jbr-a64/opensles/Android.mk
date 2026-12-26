# libOpenSLES for the test target: there is no audio stack, but apps that link against OpenSL ES must still load.
# The interface IDs are wilhelm's own; every engine call fails.
LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_SRC_FILES := stub.c ../../frameworks/wilhelm/src/OpenSLES_IID.c ../../frameworks/wilhelm/src/sl_iid.c
LOCAL_C_INCLUDES := $(call include-path-for, wilhelm) frameworks/wilhelm/src $(call include-path-for, audio-effects) \
    frameworks/av/media/libstagefright frameworks/av/media/libstagefright/include frameworks/native/include/media/openmax
LOCAL_CFLAGS := -x c++ -DLI_API= -DUSE_PROFILES=0 -DUSE_LOG=SLAndroidLogLevel_Silent -DPLATFORM_SDK_VERSION=$(PLATFORM_SDK_VERSION)
LOCAL_MODULE := libOpenSLES
LOCAL_MODULE_TAGS := optional
include $(BUILD_SHARED_LIBRARY)
