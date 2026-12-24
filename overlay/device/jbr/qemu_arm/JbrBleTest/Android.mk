# Bluetooth LE test against tests/ble-virtual/virtual_bt.py; only in QEMU images built with JBR_QEMU_BLE=true
LOCAL_PATH := $(call my-dir)

ifeq ($(TARGET_DEVICE)-$(JBR_QEMU_BLE),qemu_arm-true)

include $(CLEAR_VARS)
LOCAL_SRC_FILES := $(call all-java-files-under, src)
LOCAL_PACKAGE_NAME := JbrBleTest
LOCAL_MODULE_TAGS := optional
LOCAL_PROGUARD_ENABLED := disabled
include $(BUILD_PACKAGE)

endif
