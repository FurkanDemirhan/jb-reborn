# ART 5.1 (patched copy in /work/artsrc) + the native libraries it needs to run a Java program, for arm64, on top of build.mk.
# Same composition as scripts/art (32-bit): libart carries the small support sources instead of separate libraries.
ART := /work/artsrc/art
R51 := /w/ref/android-5.1
R42 := /w/aosp-4.2.2
W64 := /w/scripts/art/shim
include $(ART)/lists.mk

ART_INC := $(R51)/external/libcxx/include $(ART)/runtime $(ART)/compiler $(ART) $(ART)/sigchainlib $(ART)/disassembler \
  $(R51)/libnativehelper/include $(R51)/libnativehelper/include/nativehelper $(R51)/system/core/include $(R51)/system/core/libbacktrace/include \
  $(R51)/external/gtest/include $(R51)/external/valgrind/main/include $(R51)/external/valgrind/main $(R51)/external/vixl/src $(R42)/external/zlib
ART_CFLAGS := -O3 -fvisibility=protected -fstrict-aliasing -DART_TARGET -DIMT_SIZE=64 -DANDROID_SMP=1 -DUSE_DLMALLOC \
  -DART_BASE_ADDRESS=0x70000000 -DART_BASE_ADDRESS_MIN_DELTA=-0x1000000 -DART_BASE_ADDRESS_MAX_DELTA=0x1000000 \
  -DART_DEFAULT_INSTRUCTION_SET_FEATURES=default -DART_DEFAULT_GC_TYPE_IS_CMS -D_USING_LIBCXX -DHAVE_POSIX_FILEMAP=1 \
  -D__STDC_FORMAT_MACROS -D__STDC_CONSTANT_MACROS
ART_CPP := -std=gnu++11 -nostdinc++
ART_SYS := libc libm libdl

# support sources that live inside libart: separate static libs, linked whole
define art_support
include $$(CLEAR_VARS)
LOCAL_PATH := $(2)
LOCAL_MODULE := $(1)
LOCAL_SRC_FILES := $(3)
LOCAL_C_INCLUDES := $$(ART_INC)
LOCAL_CFLAGS := $$(ART_CFLAGS) $(4)
LOCAL_CPPFLAGS := $$(ART_CPP)
include $$(BUILD_STATIC_LIBRARY)
endef
$(eval $(call art_support,libart_zip,$(R51)/system/core/libziparchive,zip_archive.cc))
$(eval $(call art_support,libart_utils,$(R51)/system/core/libutils,FileMap.cpp))
$(eval $(call art_support,libart_nb,$(R51)/system/core/libnativebridge,native_bridge.cc))
$(eval $(call art_support,libsigchain,$(ART)/sigchainlib,sigchain.cc))
$(eval $(call art_support,libart_bt,$(W64),backtrace_stub.cc))
$(eval $(call art_support,libart_vstub,$(W64),vixl_cpu_stub.cc))
$(eval $(call art_support,libart_atrace,/w/scripts/a64,jbr_atrace.c))

include $(CLEAR_VARS)
LOCAL_PATH := $(R51)/libnativehelper
LOCAL_MODULE := libnativehelper
LOCAL_SRC_FILES := JNIHelp.cpp JniConstants.cpp JniInvocation.cpp toStringArray.cpp
LOCAL_C_INCLUDES := $(ART_INC)
LOCAL_CPPFLAGS := $(ART_CPP)
LOCAL_SHARED_LIBRARIES := liblog libcutils libc++
LOCAL_SYSTEM_SHARED_LIBRARIES := $(ART_SYS)
include $(BUILD_SHARED_LIBRARY)

include $(CLEAR_VARS)
LOCAL_PATH := $(R51)/system/core/libcutils
LOCAL_MODULE := libcutils
LOCAL_SRC_FILES := ashmem-dev.c atomic.c open_memstream.c properties.c sched_policy.c sockets.c trace.c
LOCAL_SHARED_LIBRARIES := liblog
LOCAL_CFLAGS := -DANDROID_SMP=1
# trace.c and atomic.c both emit the atomic-inline functions
LOCAL_LDFLAGS := -Wl,--allow-multiple-definition
include $(BUILD_SHARED_LIBRARY)

include $(CLEAR_VARS)
LOCAL_PATH := $(R51)/external/vixl/src
LOCAL_MODULE := libvixl
LOCAL_SRC_FILES := a64/assembler-a64.cc a64/decoder-a64.cc a64/disasm-a64.cc a64/instructions-a64.cc a64/instrument-a64.cc a64/macro-assembler-a64.cc utils-vixl.cc
LOCAL_C_INCLUDES := $(ART_INC)
LOCAL_CFLAGS := $(ART_CFLAGS)
LOCAL_CPPFLAGS := $(ART_CPP)
include $(BUILD_STATIC_LIBRARY)

include $(CLEAR_VARS)
LOCAL_PATH := $(ART)/runtime
LOCAL_MODULE := libart
LOCAL_SRC_FILES := $(ART_RT_SRC)
LOCAL_C_INCLUDES := $(ART_INC)
LOCAL_CFLAGS := $(ART_CFLAGS)
LOCAL_CPPFLAGS := $(ART_CPP)
LOCAL_ASFLAGS := $(ART_CFLAGS)
LOCAL_LDFLAGS := -Wl,--allow-multiple-definition
LOCAL_WHOLE_STATIC_LIBRARIES := libart_zip libart_utils libart_nb libsigchain libart_bt libart_atrace
LOCAL_SHARED_LIBRARIES := libnativehelper libc++ liblog libcutils libz
LOCAL_SYSTEM_SHARED_LIBRARIES := $(ART_SYS)
include $(BUILD_SHARED_LIBRARY)

include $(CLEAR_VARS)
LOCAL_PATH := $(ART)/compiler
LOCAL_MODULE := libart-compiler
LOCAL_SRC_FILES := $(ART_CP_SRC) $(addprefix ../disassembler/,$(ART_DIS_SRC))
LOCAL_C_INCLUDES := $(ART_INC)
LOCAL_CFLAGS := $(ART_CFLAGS)
LOCAL_CPPFLAGS := $(ART_CPP)
LOCAL_LDFLAGS := -Wl,--allow-multiple-definition
LOCAL_WHOLE_STATIC_LIBRARIES := libvixl libart_vstub
LOCAL_SHARED_LIBRARIES := libart libc++ liblog libcutils
LOCAL_SYSTEM_SHARED_LIBRARIES := $(ART_SYS)
include $(BUILD_SHARED_LIBRARY)

include $(CLEAR_VARS)
LOCAL_PATH := $(ART)/dex2oat
LOCAL_MODULE := dex2oat
LOCAL_SRC_FILES := $(ART_D2O_SRC)
LOCAL_C_INCLUDES := $(ART_INC)
LOCAL_CFLAGS := $(ART_CFLAGS)
LOCAL_CPPFLAGS := $(ART_CPP)
LOCAL_LDFLAGS := -Wl,--export-dynamic -Wl,--allow-multiple-definition
LOCAL_WHOLE_STATIC_LIBRARIES := libsigchain
LOCAL_SHARED_LIBRARIES := libart-compiler libart libc++ liblog libcutils libz
LOCAL_SYSTEM_SHARED_LIBRARIES := $(ART_SYS)
include $(BUILD_EXECUTABLE)

include $(CLEAR_VARS)
LOCAL_PATH := $(ART)/oatdump
LOCAL_MODULE := oatdump
LOCAL_SRC_FILES := $(ART_OATDUMP_SRC)
LOCAL_C_INCLUDES := $(ART_INC)
LOCAL_CFLAGS := $(ART_CFLAGS)
LOCAL_CPPFLAGS := $(ART_CPP)
LOCAL_LDFLAGS := -Wl,--export-dynamic -Wl,--allow-multiple-definition
LOCAL_WHOLE_STATIC_LIBRARIES := libsigchain
LOCAL_SHARED_LIBRARIES := libart-compiler libart libc++ liblog libcutils libz
LOCAL_SYSTEM_SHARED_LIBRARIES := $(ART_SYS)
include $(BUILD_EXECUTABLE)

include $(CLEAR_VARS)
LOCAL_PATH := $(R51)
LOCAL_MODULE := dalvikvm64
LOCAL_SRC_FILES := art/dalvikvm/dalvikvm.cc
LOCAL_C_INCLUDES := $(ART_INC)
LOCAL_CFLAGS := $(ART_CFLAGS)
LOCAL_CPPFLAGS := $(ART_CPP)
LOCAL_LDFLAGS := -Wl,--export-dynamic
LOCAL_WHOLE_STATIC_LIBRARIES := libsigchain
LOCAL_SHARED_LIBRARIES := libnativehelper libc++ liblog
LOCAL_SYSTEM_SHARED_LIBRARIES := $(ART_SYS)
include $(BUILD_EXECUTABLE)

# ---- libjavacore and its libraries ----
include $(R42)/external/zlib/Android.mk
include $(R42)/external/expat/Android.mk
include $(R42)/external/fdlibm/Android.mk
include $(R51)/external/icu/icu4c/source/common/Android.mk
include $(R51)/external/icu/icu4c/source/i18n/Android.mk
LOCAL_PATH := /work/openssl
include $(LOCAL_PATH)/build-config-64.mk
include $(LOCAL_PATH)/Crypto.mk
# libssl for the 4.2.2 framework and libjbrnet (the 4.2.2 openssl has no 64-bit configuration)
LOCAL_PATH := /work/openssl
include $(LOCAL_PATH)/Ssl.mk
shared/libssl.inc := $(patsubst external/openssl%,/work/openssl%,$(shared/libssl.inc))
# the real build resolves these from the tree root; ICU is built with rtti and the platform STL (libc++)
shared/libcrypto.inc := $(patsubst external/openssl%,/work/openssl%,$(shared/libcrypto.inc))
shared/libcrypto.shared += libdl
$(foreach m,shared/libicuuc shared/libicui18n,$(eval $(m).inc := $(R51)/external/libcxx/include $($(m).inc))$(eval $(m).cpp += -frtti -std=gnu++11 -nostdinc++ -D_USING_LIBCXX)$(eval $(m).shared += libc++))

# the ROM's layout: ART uses ICU 53 as lib*-jbr.so, the 4.2.2 framework keeps its own ICU 50 (build-art.sh copies the files to these names)
shared/libicuuc.ld += -Wl,-soname,libicuuc-jbr.so
shared/libicui18n.ld += -Wl,-soname,libicui18n-jbr.so

L := $(R51)/libcore
include $(CLEAR_VARS)
include $(L)/dalvik/src/main/native/sub.mk
CORE_SRC := $(addprefix dalvik/src/main/native/,$(LOCAL_SRC_FILES))
include $(CLEAR_VARS)
include $(L)/luni/src/main/native/sub.mk
CORE_SRC += $(addprefix luni/src/main/native/,$(LOCAL_SRC_FILES))
include $(CLEAR_VARS)
LOCAL_PATH := $(L)
LOCAL_MODULE := libjavacore
LOCAL_SRC_FILES := $(filter %.cpp,$(CORE_SRC))
LOCAL_C_INCLUDES := $(R51)/external/libcxx/include $(L)/include $(L)/luni/src/main/native $(L)/dalvik/src/main/native $(ART_INC) \
  $(R51)/external/icu/icu4c/source/common $(R51)/external/icu/icu4c/source/i18n /work/openssl/include $(W64) $(R42)/external/expat/lib $(R42)/external/fdlibm
LOCAL_CFLAGS := -fvisibility=hidden -D_USING_LIBCXX -D__STDC_FORMAT_MACROS -D__STDC_CONSTANT_MACROS
LOCAL_CPPFLAGS := -std=gnu++11 -nostdinc++
LOCAL_LDFLAGS := -Wl,--allow-multiple-definition
LOCAL_STATIC_LIBRARIES := libfdlibm
LOCAL_SHARED_LIBRARIES := libart libnativehelper libc++ liblog libcutils libcrypto libexpat libicuuc libicui18n libz
LOCAL_SYSTEM_SHARED_LIBRARIES := $(ART_SYS)
include $(BUILD_SHARED_LIBRARY)
