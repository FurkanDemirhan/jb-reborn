# jbr [AC232]: fake hardware for the simulator only (never in a phone image). Silent unless persist.jbr.fakehal=1.
LOCAL_PATH := $(call my-dir)
ifeq ($(TARGET_DEVICE),qemu_arm)

include $(CLEAR_VARS)
LOCAL_MODULE := sensors.jbrqemu
LOCAL_MODULE_PATH := $(TARGET_OUT_SHARED_LIBRARIES)/hw
LOCAL_SRC_FILES := sensors_fake.c
LOCAL_SHARED_LIBRARIES := liblog libcutils
LOCAL_MODULE_TAGS := optional
include $(BUILD_SHARED_LIBRARY)

include $(CLEAR_VARS)
LOCAL_MODULE := consumerir.jbrqemu
LOCAL_MODULE_PATH := $(TARGET_OUT_SHARED_LIBRARIES)/hw
LOCAL_SRC_FILES := consumerir_fake.c
LOCAL_SHARED_LIBRARIES := liblog libcutils
LOCAL_MODULE_TAGS := optional
include $(BUILD_SHARED_LIBRARY)

endif
