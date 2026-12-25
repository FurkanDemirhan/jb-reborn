# libpixelflinger from 5.1 (arm64 JIT), written for the 4.2.2 build system; copied over the 5.1 Android.mk by setup.sh.
LOCAL_PATH:= $(call my-dir)
PF_SRC := codeflinger/ARMAssemblerInterface.cpp codeflinger/ARMAssemblerProxy.cpp codeflinger/CodeCache.cpp codeflinger/GGLAssembler.cpp \
	codeflinger/load_store.cpp codeflinger/blending.cpp codeflinger/texturing.cpp codeflinger/Arm64Assembler.cpp codeflinger/Arm64Disassembler.cpp \
	arch-arm64/col32cb16blend.S arch-arm64/t32cb16blend.S fixed.cpp picker.cpp pixelflinger.cpp trap.cpp scanline.cpp format.cpp clear.cpp raster.cpp buffer.cpp

include $(CLEAR_VARS)
LOCAL_MODULE := libpixelflinger
LOCAL_SRC_FILES := $(PF_SRC)
LOCAL_C_INCLUDES := external/safe-iop/include
LOCAL_SHARED_LIBRARIES := libcutils liblog libutils
include $(BUILD_SHARED_LIBRARY)

include $(CLEAR_VARS)
LOCAL_MODULE := libpixelflinger_static
LOCAL_SRC_FILES := $(PF_SRC)
LOCAL_C_INCLUDES := external/safe-iop/include
include $(BUILD_STATIC_LIBRARY)
