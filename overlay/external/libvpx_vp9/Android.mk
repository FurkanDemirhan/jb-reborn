# jbr [AC191]: libvpx v1.17.0, VP9 decoder only, ARMv7 NEON. external/libvpx (VP8, mkvparser) is untouched.
# src/ is unmodified upstream; config/ is its configure output (see README.jbr).
LOCAL_PATH := $(call my-dir)
include $(CLEAR_VARS)

LOCAL_ARM_MODE := arm

LOCAL_SRC_FILES := \
    src/vpx/src/vpx_decoder.c \
    src/vpx/src/vpx_codec.c \
    src/vpx/src/vpx_image.c \
    src/vpx_mem/vpx_mem.c \
    src/vpx_scale/generic/vpx_scale.c \
    src/vpx_scale/generic/yv12config.c \
    src/vpx_scale/generic/yv12extend.c \
    src/vpx_scale/generic/gen_scalers.c \
    src/vpx_scale/vpx_scale_rtcd.c \
    src/vpx_dsp/prob.c \
    src/vpx_dsp/bitreader.c \
    src/vpx_dsp/bitreader_buffer.c \
    src/vpx_dsp/intrapred.c \
    src/vpx_dsp/arm/intrapred_neon.c \
    src/vpx_dsp/vpx_convolve.c \
    src/vpx_dsp/arm/vpx_scaled_convolve8_neon.c \
    src/vpx_dsp/arm/vpx_convolve8_neon_asm.c \
    src/vpx_dsp/arm/vpx_convolve_neon.c \
    src/vpx_dsp/loopfilter.c \
    src/vpx_dsp/arm/idct8x8_1_add_neon.c \
    src/vpx_dsp/inv_txfm.c \
    src/vpx_dsp/arm/idct8x8_add_neon.c \
    src/vpx_dsp/arm/idct16x16_1_add_neon.c \
    src/vpx_dsp/arm/idct16x16_add_neon.c \
    src/vpx_dsp/arm/idct32x32_1_add_neon.c \
    src/vpx_dsp/arm/idct32x32_34_add_neon.c \
    src/vpx_dsp/arm/idct32x32_135_add_neon.c \
    src/vpx_dsp/arm/idct32x32_add_neon.c \
    src/vpx_dsp/vpx_dsp_rtcd.c \
    src/vpx_util/vpx_thread.c \
    src/vp9/vp9_iface_common.c \
    src/vp9/common/vp9_alloccommon.c \
    src/vp9/common/vp9_blockd.c \
    src/vp9/common/vp9_entropy.c \
    src/vp9/common/vp9_entropymode.c \
    src/vp9/common/vp9_entropymv.c \
    src/vp9/common/vp9_frame_buffers.c \
    src/vp9/common/vp9_idct.c \
    src/vp9/common/vp9_filter.c \
    src/vp9/common/vp9_pred_common.c \
    src/vp9/common/vp9_rtcd.c \
    src/vp9/common/vp9_scale.c \
    src/vp9/common/vp9_seg_common.c \
    src/vp9/common/vp9_tile_common.c \
    src/vp9/common/vp9_loopfilter.c \
    src/vp9/common/vp9_thread_common.c \
    src/vp9/common/vp9_mvref_common.c \
    src/vp9/common/vp9_quant_common.c \
    src/vp9/common/vp9_reconinter.c \
    src/vp9/common/vp9_reconintra.c \
    src/vp9/common/vp9_common_data.c \
    src/vp9/common/vp9_scan.c \
    src/vp9/common/arm/neon/vp9_iht4x4_add_neon.c \
    src/vp9/common/arm/neon/vp9_iht8x8_add_neon.c \
    src/vp9/common/arm/neon/vp9_iht16x16_add_neon.c \
    src/vp9/vp9_dx_iface.c \
    src/vp9/decoder/vp9_decodemv.c \
    src/vp9/decoder/vp9_decodeframe.c \
    src/vp9/decoder/vp9_detokenize.c \
    src/vp9/decoder/vp9_decoder.c \
    src/vp9/decoder/vp9_dsubexp.c \
    src/vp9/decoder/vp9_job_queue.c \
    config/vpx_dsp/arm/idct4x4_1_add_neon.asm.S \
    config/vpx_dsp/arm/idct4x4_add_neon.asm.S \
    config/vpx_dsp/arm/idct_neon.asm.S \
    config/vpx_dsp/arm/intrapred_neon_asm.asm.S \
    config/vpx_dsp/arm/loopfilter_16_neon.asm.S \
    config/vpx_dsp/arm/loopfilter_4_neon.asm.S \
    config/vpx_dsp/arm/loopfilter_8_neon.asm.S \
    config/vpx_dsp/arm/save_reg_neon.asm.S \
    config/vpx_dsp/arm/vpx_convolve8_avg_horiz_filter_type1_neon.asm.S \
    config/vpx_dsp/arm/vpx_convolve8_avg_horiz_filter_type2_neon.asm.S \
    config/vpx_dsp/arm/vpx_convolve8_avg_vert_filter_type1_neon.asm.S \
    config/vpx_dsp/arm/vpx_convolve8_avg_vert_filter_type2_neon.asm.S \
    config/vpx_dsp/arm/vpx_convolve8_horiz_filter_type1_neon.asm.S \
    config/vpx_dsp/arm/vpx_convolve8_horiz_filter_type2_neon.asm.S \
    config/vpx_dsp/arm/vpx_convolve8_vert_filter_type1_neon.asm.S \
    config/vpx_dsp/arm/vpx_convolve8_vert_filter_type2_neon.asm.S \
    config/vpx_dsp/arm/vpx_convolve_avg_neon_asm.asm.S \
    config/vpx_dsp/arm/vpx_convolve_copy_neon_asm.asm.S \
    src/vpx_ports/aarch32_cpudetect.c \
    config/vpx_config.c

LOCAL_C_INCLUDES := \
    $(LOCAL_PATH)/config \
    $(LOCAL_PATH)/src \
    ndk/sources/android/cpufeatures \

# upstream's bounds checks stay; DECODE_WIDTH/HEIGHT_LIMIT 2048 is set in config/vpx_config.h
# vpx_ports uses C11 static_assert, which 4.2 assert.h lacks (GCC 4.6 has _Static_assert)
LOCAL_CFLAGS := -std=gnu99 -Dstatic_assert=_Static_assert -fvisibility=hidden -fno-strict-aliasing -w

# jbr [AC191]: NEON is chosen for these files whatever the board says (the QEMU board is plain armv7-a)
LOCAL_CFLAGS += -mfpu=neon

LOCAL_MODULE := libvpx_vp9
LOCAL_MODULE_TAGS := optional

include $(BUILD_STATIC_LIBRARY)
