// jbr [AC183] JNI side of android.graphics.pdf.PdfRenderer, after Android 10's PdfRenderer.cpp / PdfUtils.cpp
// (Apache 2.0). Plain jni.h + jnigraphics: no Skia, so pdfium can be built with a newer compiler than the ROM.
// All calls come in under PdfRenderer.sPdfiumLock.
#include <android/bitmap.h>
#include <errno.h>
#include <jni.h>
#include <stdint.h>
#include <sys/stat.h>
#include <unistd.h>

#include "public/fpdfview.h"

namespace {

int gDocuments = 0;      // the library is freed again when the last renderer closes
jfieldID gPointX, gPointY;

void Throw(JNIEnv* env, const char* cls, const char* msg) {
  if (jclass c = env->FindClass(cls)) env->ThrowNew(c, msg);
}
const char kIOException[] = "java/io/IOException";
const char kIllegalState[] = "java/lang/IllegalStateException";
const char kIllegalArgument[] = "java/lang/IllegalArgumentException";

template <class T> T Ptr(jlong v) { return reinterpret_cast<T>(static_cast<intptr_t>(v)); }
jlong Handle(void* p) { return static_cast<jlong>(reinterpret_cast<intptr_t>(p)); }

int GetBlock(void* param, unsigned long position, unsigned char* out, unsigned long size) {
  const int fd = static_cast<int>(reinterpret_cast<intptr_t>(param));
  while (size > 0) {  // a short read must not leave stale bytes in pdfium's buffer
    const ssize_t n = pread64(fd, out, size, static_cast<off64_t>(position));
    if (n < 0 && errno == EINTR) continue;
    if (n <= 0) return 0;
    out += n;
    position += n;
    size -= n;
  }
  return 1;
}

void Release() {
  if (--gDocuments == 0) FPDF_DestroyLibrary();
}

jlong nativeCreate(JNIEnv* env, jclass, jint fd, jlong size) {
  struct stat64 st;
  if (fd < 0 || fstat64(fd, &st) != 0 || !S_ISREG(st.st_mode) || size <= 0 ||
      static_cast<uint64_t>(size) > 0xffffffffULL) {  // FPDF_FILEACCESS has a 32 bit length here
    Throw(env, kIOException, "file not found or cannot be opened");
    return 0;
  }
  if (gDocuments++ == 0) FPDF_InitLibrary();

  FPDF_FILEACCESS loader;
  loader.m_FileLen = static_cast<unsigned long>(size);
  loader.m_GetBlock = &GetBlock;
  loader.m_Param = reinterpret_cast<void*>(static_cast<intptr_t>(fd));
  FPDF_DOCUMENT document = FPDF_LoadCustomDocument(&loader, nullptr);  // copies the struct
  if (document) return Handle(document);

  switch (FPDF_GetLastError()) {
    case FPDF_ERR_PASSWORD:
      Throw(env, "java/lang/SecurityException", "password required or incorrect password");
      break;
    case FPDF_ERR_SECURITY:
      Throw(env, "java/lang/SecurityException", "unsupported security scheme");
      break;
    case FPDF_ERR_FILE:
      Throw(env, kIOException, "file not found or cannot be opened");
      break;
    default:
      Throw(env, kIOException, "file not in PDF format or corrupted");
  }
  Release();
  return 0;
}

void nativeClose(JNIEnv*, jclass, jlong document) {
  FPDF_CloseDocument(Ptr<FPDF_DOCUMENT>(document));
  Release();
}

jint nativeGetPageCount(JNIEnv*, jclass, jlong document) {
  return FPDF_GetPageCount(Ptr<FPDF_DOCUMENT>(document));
}

jboolean nativeScaleForPrinting(JNIEnv*, jclass, jlong document) {
  return FPDF_VIEWERREF_GetPrintScaling(Ptr<FPDF_DOCUMENT>(document)) ? JNI_TRUE : JNI_FALSE;
}

jlong nativeOpenPageAndGetSize(JNIEnv* env, jclass, jlong document, jint index, jobject outSize) {
  FPDF_PAGE page = FPDF_LoadPage(Ptr<FPDF_DOCUMENT>(document), index);
  FS_SIZEF size;
  if (!page || !FPDF_GetPageSizeByIndexF(Ptr<FPDF_DOCUMENT>(document), index, &size)) {
    if (page) FPDF_ClosePage(page);
    Throw(env, kIllegalState, "cannot load page");
    return 0;
  }
  env->SetIntField(outSize, gPointX, static_cast<jint>(size.width));
  env->SetIntField(outSize, gPointY, static_cast<jint>(size.height));
  return Handle(page);
}

void nativeClosePage(JNIEnv*, jclass, jlong page) {
  FPDF_ClosePage(Ptr<FPDF_PAGE>(page));
}

void nativeRenderPage(JNIEnv* env, jclass, jlong, jlong page, jobject jbitmap, jint left, jint top,
                      jint right, jint bottom, jfloatArray jmatrix, jint mode) {
  AndroidBitmapInfo info;
  if (AndroidBitmap_getInfo(env, jbitmap, &info) != 0 || info.format != ANDROID_BITMAP_FORMAT_RGBA_8888 ||
      info.width == 0 || info.height == 0 || info.width > 0x7fffffffu / 4 || info.stride < info.width * 4 ||
      info.stride > 0x7fffffffu / info.height) {
    Throw(env, kIllegalArgument, "Unsupported pixel format");
    return;
  }
  jfloat m[9];  // android.graphics.Matrix order: sx kx tx, ky sy ty, persp
  env->GetFloatArrayRegion(jmatrix, 0, 9, m);
  if (env->ExceptionCheck()) return;
  const FS_MATRIX matrix = {m[0], m[3], m[1], m[4], m[2], m[5]};
  const FS_RECTF clip = {static_cast<float>(left), static_cast<float>(top), static_cast<float>(right),
                         static_cast<float>(bottom)};

  void* pixels = nullptr;
  if (AndroidBitmap_lockPixels(env, jbitmap, &pixels) != 0 || !pixels) {
    Throw(env, kIllegalState, "cannot lock bitmap pixels");
    return;
  }
  FPDF_BITMAP bitmap = FPDFBitmap_CreateEx(info.width, info.height, FPDFBitmap_BGRA, pixels, info.stride);
  if (bitmap) {
    const int flags = FPDF_REVERSE_BYTE_ORDER | (mode == 2 /* RENDER_MODE_FOR_PRINT */ ? FPDF_PRINTING : FPDF_LCD_TEXT);
    FPDF_RenderPageBitmapWithMatrix(bitmap, Ptr<FPDF_PAGE>(page), &matrix, &clip, flags);
    FPDFBitmap_Destroy(bitmap);
  }
  AndroidBitmap_unlockPixels(env, jbitmap);  // also marks the pixels changed
  if (!bitmap) Throw(env, "java/lang/RuntimeException", "cannot render into this bitmap");
}

const JNINativeMethod kMethods[] = {
    {"nativeCreate", "(IJ)J", reinterpret_cast<void*>(nativeCreate)},
    {"nativeClose", "(J)V", reinterpret_cast<void*>(nativeClose)},
    {"nativeGetPageCount", "(J)I", reinterpret_cast<void*>(nativeGetPageCount)},
    {"nativeScaleForPrinting", "(J)Z", reinterpret_cast<void*>(nativeScaleForPrinting)},
    {"nativeRenderPage", "(JJLandroid/graphics/Bitmap;IIII[FI)V", reinterpret_cast<void*>(nativeRenderPage)},
    {"nativeOpenPageAndGetSize", "(JILandroid/graphics/Point;)J", reinterpret_cast<void*>(nativeOpenPageAndGetSize)},
    {"nativeClosePage", "(J)V", reinterpret_cast<void*>(nativeClosePage)},
};

}  // namespace

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void*) {
  JNIEnv* env;
  if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) return -1;
  jclass renderer = env->FindClass("android/graphics/pdf/PdfRenderer");
  jclass point = env->FindClass("android/graphics/Point");
  if (!renderer || !point) return -1;
  gPointX = env->GetFieldID(point, "x", "I");
  gPointY = env->GetFieldID(point, "y", "I");
  if (!gPointX || !gPointY ||
      env->RegisterNatives(renderer, kMethods, sizeof(kMethods) / sizeof(kMethods[0])) != 0)
    return -1;
  return JNI_VERSION_1_6;
}
