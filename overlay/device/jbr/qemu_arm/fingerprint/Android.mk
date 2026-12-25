# jbr [AC233]: fake fingerprint HAL, for the simulator only. The name ends in ro.hardware of the simulator, so that even a
# copy on a phone would not be loaded. Built into the image only with JBR_QEMU_FP=true (jbr_qemu_arm.mk).
ifeq ($(TARGET_DEVICE),qemu_arm)
LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE := fingerprint.jbrqemu
LOCAL_MODULE_PATH := $(TARGET_OUT_SHARED_LIBRARIES)/hw
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := fingerprint_fake.c
LOCAL_SHARED_LIBRARIES := liblog libcutils
include $(BUILD_SHARED_LIBRARY)
endif
