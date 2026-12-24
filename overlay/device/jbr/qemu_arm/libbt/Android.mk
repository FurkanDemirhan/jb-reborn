LOCAL_PATH := $(call my-dir)

# bluetooth.default requires libbt-vendor by name, so it must not even be defined in other builds
ifeq ($(TARGET_DEVICE)-$(JBR_QEMU_BLE),qemu_arm-true)

include $(CLEAR_VARS)
LOCAL_SRC_FILES := bt_vendor_qemu.c
LOCAL_C_INCLUDES := external/bluetooth/bluedroid/hci/include
LOCAL_SHARED_LIBRARIES := libcutils liblog
LOCAL_MODULE := libbt-vendor
LOCAL_MODULE_TAGS := optional
LOCAL_MODULE_CLASS := SHARED_LIBRARIES
include $(BUILD_SHARED_LIBRARY)

endif
