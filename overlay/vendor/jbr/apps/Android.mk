# JB-Reborn bundled apps (F-Droid, Aurora Store, microG GmsCore/GsfProxy/FakeStore): the APKs go to /system/jbr-apps and are
# installed as normal apps on first boot by /system/etc/jbr-apps-install.sh (see README.md). Fetch them first: ./fetch-apks.sh
LOCAL_PATH := $(call my-dir)

define jbr-bundled-app
include $(CLEAR_VARS)
LOCAL_MODULE := $(1).apk
LOCAL_MODULE_CLASS := ETC
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := apk/$(1).apk
LOCAL_MODULE_PATH := $(TARGET_OUT)/jbr-apps
include $(BUILD_PREBUILT)
endef

JBR_BUNDLED_APPS := $(shell grep -v '^\#' $(LOCAL_PATH)/apps.lock | cut -d' ' -f1)
$(foreach a,$(JBR_BUNDLED_APPS),$(if $(wildcard $(LOCAL_PATH)/apk/$(a).apk),$(eval $(call jbr-bundled-app,$(a))),$(warning jbr-apps: $(a).apk missing - run vendor/jbr/apps/fetch-apks.sh)))

include $(CLEAR_VARS)
LOCAL_MODULE := jbr-apps-install.sh
LOCAL_MODULE_CLASS := ETC
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := jbr-apps-install.sh
LOCAL_MODULE_PATH := $(TARGET_OUT)/etc
include $(BUILD_PREBUILT)

# jbr: custom Aurora Store device profile "Android 7 (API 24)" - copied into Aurora's SpoofConfigs by jbr-apps-install.sh
include $(CLEAR_VARS)
LOCAL_MODULE := jbr-android7.properties
LOCAL_MODULE_CLASS := ETC
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := profiles/jbr-android7.properties
LOCAL_MODULE_PATH := $(TARGET_OUT)/jbr-apps/profiles
include $(BUILD_PREBUILT)

include $(CLEAR_VARS)
LOCAL_MODULE := jbr-aurora-prefs.xml
LOCAL_MODULE_STEM := com.aurora.store_preferences.xml
LOCAL_MODULE_CLASS := ETC
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := profiles/com.aurora.store_preferences.xml
LOCAL_MODULE_PATH := $(TARGET_OUT)/jbr-apps/profiles
include $(BUILD_PREBUILT)
