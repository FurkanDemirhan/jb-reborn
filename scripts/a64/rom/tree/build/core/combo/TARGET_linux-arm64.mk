# arm64 target for the 4.2.2 build system (test target only). bionic (5.1) comes as prebuilts, see jbr-a64/Android.mk.
TARGET_ARCH_SPECIFIC_MAKEFILE := $(BUILD_COMBOS)/arch/$(TARGET_ARCH)/$(TARGET_ARCH_VARIANT).mk
include $(TARGET_ARCH_SPECIFIC_MAKEFILE)

TARGET_CC := $(TARGET_TOOLS_PREFIX)gcc
TARGET_CXX := $(TARGET_TOOLS_PREFIX)g++
TARGET_AR := $(TARGET_TOOLS_PREFIX)ar
TARGET_OBJCOPY := $(TARGET_TOOLS_PREFIX)objcopy
TARGET_LD := $(TARGET_TOOLS_PREFIX)ld
TARGET_STRIP := $(TARGET_TOOLS_PREFIX)strip
TARGET_STRIP_COMMAND = $(TARGET_STRIP) --strip-all $< -o $@

TARGET_NO_UNDEFINED_LDFLAGS := -Wl,--no-undefined

TARGET_arm_CFLAGS := -O2
TARGET_thumb_CFLAGS := -O2

TARGET_GLOBAL_CFLAGS += \
	-fpic -fPIE -ffunction-sections -fdata-sections -funwind-tables -fstack-protector -Wa,--noexecstack \
	-fno-short-enums -fno-strict-volatile-bitfields -no-canonical-prefixes -fno-canonical-system-headers -fno-builtin-sin \
	$(arch_variant_cflags)

android_config_h := $(call select-android-config-h,linux-arm64)
TARGET_ANDROID_CONFIG_CFLAGS := -include $(android_config_h) -I $(dir $(android_config_h))
TARGET_GLOBAL_CFLAGS += $(TARGET_ANDROID_CONFIG_CFLAGS)

TARGET_GLOBAL_LDFLAGS += -Wl,-z,noexecstack -Wl,-z,relro -Wl,-z,now -Wl,-maarch64linux $(arch_variant_ldflags)
# 16 KB pages (A64_PAGE16=1): the RELRO end follows common-page-size
ifneq ($(A64_PAGE16),)
TARGET_GLOBAL_LDFLAGS += -Wl,-z,common-page-size=16384
endif
# shortcut: pointer->int casts only warn, so that left-out parts (hwui headers, RS) do not stop the build. Every such warning is a
# truncation candidate: list them with grep "loses precision" $OUT_DIR/build.log
TARGET_GLOBAL_CPPFLAGS += -fvisibility-inlines-hidden -fpermissive
# jlong/intptr_t passed to an int parameter is silent otherwise: truncation.py reads these warnings (C and C++)
TARGET_GLOBAL_CFLAGS += -Wconversion -Wno-sign-conversion -Wno-error=conversion
TARGET_RELEASE_CFLAGS := -DNDEBUG -O2 -fno-strict-aliasing

libc_root := bionic/libc
libm_root := bionic/libm
libstdc++_root := bionic/libstdc++
libthread_db_root := bionic/libthread_db

TARGET_LIBGCC := $(shell $(TARGET_CC) -print-libgcc-file-name) $(shell $(TARGET_CC) -print-file-name=libatomic.a)
TARGET_FDO_CFLAGS :=
TARGET_FDO_LIB :=

KERNEL_HEADERS_COMMON := $(libc_root)/kernel/uapi
KERNEL_HEADERS_ARCH := $(libc_root)/kernel/uapi/asm-arm64
KERNEL_HEADERS := $(KERNEL_HEADERS_COMMON) $(KERNEL_HEADERS_ARCH)

TARGET_C_INCLUDES := $(libc_root)/arch-arm64/include $(libc_root)/include $(libstdc++_root)/include $(KERNEL_HEADERS) \
	$(libm_root)/include $(libm_root)/include/arm64 jbr-a64/kheaders

TARGET_CRTBEGIN_STATIC_O := $(TARGET_OUT_INTERMEDIATE_LIBRARIES)/crtbegin_static.o
TARGET_CRTBEGIN_DYNAMIC_O := $(TARGET_OUT_INTERMEDIATE_LIBRARIES)/crtbegin_dynamic.o
TARGET_CRTEND_O := $(TARGET_OUT_INTERMEDIATE_LIBRARIES)/crtend_android.o
TARGET_CRTBEGIN_SO_O := $(TARGET_OUT_INTERMEDIATE_LIBRARIES)/crtbegin_so.o
TARGET_CRTEND_SO_O := $(TARGET_OUT_INTERMEDIATE_LIBRARIES)/crtend_so.o

TARGET_STRIP_MODULE := true
TARGET_DEFAULT_SYSTEM_SHARED_LIBRARIES := libc libstdc++ libm
TARGET_CUSTOM_LD_COMMAND := true

define transform-o-to-shared-lib-inner
$(hide) $(PRIVATE_CXX) -nostdlib -Wl,-soname,$(notdir $@) -Wl,--gc-sections -Wl,-shared,-Bsymbolic \
	$(PRIVATE_TARGET_GLOBAL_LD_DIRS) \
	$(if $(filter true,$(PRIVATE_NO_CRT)),,$(PRIVATE_TARGET_CRTBEGIN_SO_O)) \
	$(PRIVATE_ALL_OBJECTS) \
	-Wl,--whole-archive $(call normalize-target-libraries,$(PRIVATE_ALL_WHOLE_STATIC_LIBRARIES)) -Wl,--no-whole-archive \
	$(if $(PRIVATE_GROUP_STATIC_LIBRARIES),-Wl$(comma)--start-group) \
	$(call normalize-target-libraries,$(PRIVATE_ALL_STATIC_LIBRARIES)) \
	$(if $(PRIVATE_GROUP_STATIC_LIBRARIES),-Wl$(comma)--end-group) \
	$(call normalize-target-libraries,$(PRIVATE_ALL_SHARED_LIBRARIES)) \
	-o $@ $(PRIVATE_TARGET_GLOBAL_LDFLAGS) $(PRIVATE_LDFLAGS) $(PRIVATE_TARGET_LIBGCC) \
	$(if $(filter true,$(PRIVATE_NO_CRT)),,$(PRIVATE_TARGET_CRTEND_SO_O))
endef

define transform-o-to-executable-inner
$(hide) $(PRIVATE_CXX) -nostdlib -Bdynamic -fPIE -pie -Wl,-dynamic-linker,/system/bin/linker64 -Wl,--gc-sections -Wl,-z,nocopyreloc \
	-o $@ $(PRIVATE_TARGET_GLOBAL_LD_DIRS) -Wl,-rpath-link=$(TARGET_OUT_INTERMEDIATE_LIBRARIES) \
	$(call normalize-target-libraries,$(PRIVATE_ALL_SHARED_LIBRARIES)) \
	$(if $(filter true,$(PRIVATE_NO_CRT)),,$(PRIVATE_TARGET_CRTBEGIN_DYNAMIC_O)) \
	$(PRIVATE_ALL_OBJECTS) \
	-Wl,--whole-archive $(call normalize-target-libraries,$(PRIVATE_ALL_WHOLE_STATIC_LIBRARIES)) -Wl,--no-whole-archive \
	$(if $(PRIVATE_GROUP_STATIC_LIBRARIES),-Wl$(comma)--start-group) \
	$(call normalize-target-libraries,$(PRIVATE_ALL_STATIC_LIBRARIES)) \
	$(if $(PRIVATE_GROUP_STATIC_LIBRARIES),-Wl$(comma)--end-group) \
	$(PRIVATE_TARGET_GLOBAL_LDFLAGS) $(PRIVATE_LDFLAGS) $(PRIVATE_TARGET_LIBGCC) \
	$(if $(filter true,$(PRIVATE_NO_CRT)),,$(PRIVATE_TARGET_CRTEND_O))
endef

define transform-o-to-static-executable-inner
$(hide) $(PRIVATE_CXX) -nostdlib -Bstatic -Wl,--gc-sections -o $@ $(PRIVATE_TARGET_GLOBAL_LD_DIRS) \
	$(if $(filter true,$(PRIVATE_NO_CRT)),,$(PRIVATE_TARGET_CRTBEGIN_STATIC_O)) \
	$(PRIVATE_TARGET_GLOBAL_LDFLAGS) $(PRIVATE_LDFLAGS) $(PRIVATE_ALL_OBJECTS) \
	-Wl,--whole-archive $(call normalize-target-libraries,$(PRIVATE_ALL_WHOLE_STATIC_LIBRARIES)) -Wl,--no-whole-archive \
	-Wl,--start-group $(call normalize-target-libraries,$(PRIVATE_ALL_STATIC_LIBRARIES)) $(PRIVATE_TARGET_LIBGCC) -Wl,--end-group \
	$(if $(filter true,$(PRIVATE_NO_CRT)),,$(PRIVATE_TARGET_CRTEND_O))
endef
