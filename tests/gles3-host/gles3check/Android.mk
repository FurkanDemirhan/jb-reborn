# on-device check of the ES 3 -> ES 2 layer (docs/spikes/G1-gles3-on-gles2.md)
LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_SRC_FILES := gles3check.cpp
# libGLESv3 alone: it re-exports the ES 2.0 entry points
LOCAL_SHARED_LIBRARIES := libEGL libGLESv3
LOCAL_MODULE := gles3check
LOCAL_MODULE_TAGS := optional
LOCAL_CFLAGS += -DGL_GLEXT_PROTOTYPES
include $(BUILD_EXECUTABLE)
