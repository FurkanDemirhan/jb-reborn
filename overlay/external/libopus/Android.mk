# libopus 1.6.1 from https://downloads.xiph.org/releases/opus/opus-1.6.1.tar.gz
# (BSD, sha256 6ffcb593207be92584df15b32466ed64bbec99109f007c82205f0194572411a1).
# Sources are unmodified; only the directories and *.mk lists needed to build.
# Static library: the linker keeps only the decoder for SoftOpus.
LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)

include $(LOCAL_PATH)/celt_sources.mk
include $(LOCAL_PATH)/silk_sources.mk
include $(LOCAL_PATH)/opus_sources.mk

# shortcut: portable C only; add the NEON intrinsics lists if Opus playback
# shows up in CPU profiles.
LOCAL_SRC_FILES := \
        $(CELT_SOURCES) \
        $(SILK_SOURCES) \
        $(SILK_SOURCES_FIXED) \
        $(OPUS_SOURCES)

LOCAL_C_INCLUDES := \
        $(LOCAL_PATH)/include \
        $(LOCAL_PATH)/celt \
        $(LOCAL_PATH)/silk \
        $(LOCAL_PATH)/silk/fixed

LOCAL_CFLAGS := -DOPUS_BUILD -DFIXED_POINT -DDISABLE_FLOAT_API -DVAR_ARRAYS \
        -DHAVE_LRINT -DHAVE_LRINTF -DPACKAGE_VERSION=\"1.6.1\" -std=gnu99

LOCAL_ARM_MODE := arm
LOCAL_MODULE := libopus
LOCAL_MODULE_TAGS := optional

include $(BUILD_STATIC_LIBRARY)
