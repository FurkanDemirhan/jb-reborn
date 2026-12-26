# Minimal Android build system for arm64: includes the real 5.1 Android.mk files and turns their LOCAL_* variables into rules.
# cwd = ref/android-5.1 (read-only), outputs in $(OUT). Usage: make -f build.mk MK=<this dir> MKFILES="bionic/libc/Android.mk ..." <targets>
TARGET_ARCH := arm64
TARGET_CPU_VARIANT := generic
TARGET_CPU_SMP := true
TARGET_BUILD_VARIANT := user
# (no trailing comments: make keeps the spaces and the Android.mk ifeq tests would fail)
# 4.2.2 style /dev/log/* (kernel logger driver)
TARGET_USES_LOGD := false
# no external/jemalloc in ref; bionic carries dlmalloc
MALLOC_IMPL := dlmalloc
PLATFORM_SDK_VERSION := 22
HOST_OS := linux
OUT ?= /work/out
TC := /work/gcc/bin/aarch64-linux-android-
CC := $(TC)gcc
CXX := $(TC)g++
AR := $(TC)ar
TARGET_CC := $(CC)
LIBGCC := $(shell $(CC) -print-libgcc-file-name)
LIBATOMIC := $(shell $(CC) -print-file-name=libatomic.a)
BC := bionic/libc

CLEAR_VARS := $(MK)/clear.mk
BUILD_STATIC_LIBRARY := $(MK)/static.mk
BUILD_SHARED_LIBRARY := $(MK)/shared.mk
BUILD_EXECUTABLE := $(MK)/exe.mk
BUILD_HOST_STATIC_LIBRARY := $(MK)/none.mk
BUILD_HOST_SHARED_LIBRARY := $(MK)/none.mk
BUILD_HOST_EXECUTABLE := $(MK)/none.mk
BUILD_JAVA_LIBRARY := $(MK)/none.mk
BUILD_HOST_JAVA_LIBRARY := $(MK)/none.mk
BUILD_PREBUILT := $(MK)/none.mk
BUILD_MULTI_PREBUILT := $(MK)/none.mk

my-dir = $(patsubst %/,%,$(dir $(lastword $(MAKEFILE_LIST))))
all-c-files-under = $(patsubst $(LOCAL_PATH)/%,%,$(shell find $(LOCAL_PATH)/$(1) -name '*.c'))
all-S-files-under = $(patsubst $(LOCAL_PATH)/%,%,$(shell find $(LOCAL_PATH)/$(1) -name '*.S'))
all-makefiles-under =
first-makefiles-under =
all-subdir-makefiles =

GLOBAL_INC := $(BC)/arch-arm64/include $(BC)/include bionic/libstdc++/include $(BC)/kernel/uapi $(BC)/kernel/uapi/asm-arm64 \
  bionic/libm/include bionic/libm/include/arm64 system/core/include libnativehelper/include
CFG := build/core/combo/include/arch/linux-arm64
GLOBAL_CFLAGS := -DANDROID -DNDEBUG -O2 -g0 -w -fPIC -fno-strict-aliasing -fstack-protector -ffunction-sections -fdata-sections -funwind-tables \
  -Wa,--noexecstack -fno-short-enums -no-canonical-prefixes -fno-canonical-system-headers -fno-strict-volatile-bitfields -include $(CFG)/AndroidConfig.h -I$(CFG)
GLOBAL_LDFLAGS := -Wl,-z,noexecstack -Wl,-z,relro -Wl,-z,now -Wl,-maarch64linux
# 16 KB pages: segments are 64 KB aligned already, but the RELRO end follows common-page-size (4 KB by default)
ifneq ($(A64_PAGE16),)
GLOBAL_LDFLAGS += -Wl,-z,common-page-size=16384
endif

.DEFAULT_GOAL := all
MODULES :=
include $(MKFILES)

# libc++ 5.1 is meant for clang. Build it with gcc the way scripts/art does for the 32-bit libart: no exceptions, constexpr fix
# (scripts/art/fix-libcxx-headers.sh), a reduced libc++abi without unwinder code and shim/abi_stub.cc for the throw entry points.
static/libc++.inc := /tmp/artbuild/libcxx-fix $(static/libc++.inc)
# libc++ and the reduced libc++abi both define bad_alloc and friends (as in the 32-bit libart link)
shared/libc++.ld += -Wl,--allow-multiple-definition
static/libc++.cpp += -fno-exceptions -D_LIBCPP_NO_EXCEPTIONS -frtti -DLIBCXX_BUILDING_LIBCXX -D_LIBCPP_BUILDING_LIBRARY
static/libc++abi.src := $(addprefix src/,abort_message.cpp cxa_aux_runtime.cpp cxa_guard.cpp cxa_new_delete.cpp private_typeinfo.cpp typeinfo.cpp) ../../../../scripts/art/shim/abi_stub.cc
static/libc++abi.cpp += -fno-exceptions -D_LIBCPP_NO_EXCEPTIONS -D_LIBCPP_BUILDING_LIBRARY -D__sync_swap=__sync_lock_test_and_set
$(OUT)/obj/static/libc++abi/src/cxa_new_delete.cpp.o $(OUT)/obj/static/libc++abi/src/cxa_aux_runtime.cpp.o: EXTRA := -fexceptions
# aarch64 gcc 4.9 at -O2: "inlining failed ... basic_string(): function body not available" in these two; let them be plain inline
$(OUT)/obj/static/libc++/src/ios.cpp.o $(OUT)/obj/static/libc++/src/locale.cpp.o: EXTRA := -D_LIBCPP_INLINE_VISIBILITY=
include $(MK)/rules.mk
