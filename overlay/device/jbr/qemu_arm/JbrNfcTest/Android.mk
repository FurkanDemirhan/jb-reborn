# NFC test against the fake chip (see jbr_qemu_arm.mk); only in QEMU images built with JBR_QEMU_NFC=true
LOCAL_PATH := $(call my-dir)

ifeq ($(TARGET_DEVICE)-$(JBR_QEMU_NFC),qemu_arm-true)

include $(CLEAR_VARS)
LOCAL_SRC_FILES := $(call all-java-files-under, src)
LOCAL_PACKAGE_NAME := JbrNfcTest
LOCAL_MODULE_TAGS := optional
LOCAL_PROGUARD_ENABLED := disabled
include $(BUILD_PACKAGE)

endif
