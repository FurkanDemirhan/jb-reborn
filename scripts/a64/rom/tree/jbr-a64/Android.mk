# bionic 5.1 + linker64 as built by scripts/a64/build-userspace.sh (milestone A), imported as prebuilts.
LOCAL_PATH := $(call my-dir)

define a64-prebuilt
include $$(CLEAR_VARS)
LOCAL_MODULE := $(1)
LOCAL_MODULE_CLASS := $(2)
LOCAL_MODULE_SUFFIX := $(3)
LOCAL_SRC_FILES := lib/$(1)$(3)
LOCAL_MODULE_TAGS := optional
include $$(BUILD_PREBUILT)
endef
# plus what only the milestone-A build can make for arm64 (5.1 sources): libnativehelper for ART, 5.1 OpenSSL
$(foreach l,libc libm libdl libstdc++ libc++ libnativehelper libcrypto libssl,$(eval $(call a64-prebuilt,$(l),SHARED_LIBRARIES,.so)))
$(foreach l,libc libm,$(eval $(call a64-prebuilt,$(l),STATIC_LIBRARIES,.a)))

include $(CLEAR_VARS)
LOCAL_MODULE := linker64
LOCAL_MODULE_CLASS := EXECUTABLES
LOCAL_SRC_FILES := lib/linker64
LOCAL_MODULE_TAGS := optional
include $(BUILD_PREBUILT)

$(TARGET_OUT_INTERMEDIATE_LIBRARIES)/crt%.o: $(LOCAL_PATH)/lib/crt%.o
	@mkdir -p $(dir $@)
	cp $< $@
