# jbr [AC183] pdfium + JNI for android.graphics.pdf.PdfRenderer. libjbr_pdf.so is built outside the ROM build with
# NDK clang (build.sh, sources.txt). Loaded only by PdfRenderer, never by zygote.
LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)
LOCAL_MODULE := libjbr_pdf
LOCAL_MODULE_TAGS := optional
LOCAL_MODULE_CLASS := SHARED_LIBRARIES
LOCAL_MODULE_SUFFIX := .so
LOCAL_SRC_FILES := libjbr_pdf.so
include $(BUILD_PREBUILT)
