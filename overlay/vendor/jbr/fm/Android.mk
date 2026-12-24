LOCAL_PATH := $(call my-dir)

# FM radio. Install it only on devices that have a jbr_fm.<board> HAL (jni/jbr_fm.h).
include $(CLEAR_VARS)
LOCAL_PACKAGE_NAME := JbrFm
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := $(call all-java-files-under, src)
LOCAL_CERTIFICATE := platform
LOCAL_JNI_SHARED_LIBRARIES := libjbrfm_jni
LOCAL_PROGUARD_ENABLED := disabled
include $(BUILD_PACKAGE)

include $(call all-makefiles-under,$(LOCAL_PATH))
