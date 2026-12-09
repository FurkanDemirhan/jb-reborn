/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/* jbr [C77]: ported from AOSP 5.1.1 LegacyCameraDevice JNI onto 4.2.2 Surface / GraphicBuffer / ANativeWindow */

#define LOG_TAG "Legacy-CameraDevice-JNI"
#include <utils/Log.h>
#include <utils/Errors.h>
#include <utils/Trace.h>

#include "jni.h"
#include "JNIHelp.h"
#include "android_runtime/AndroidRuntime.h"
#include "android_runtime/android_view_Surface.h"
#include "android_runtime/android_graphics_SurfaceTexture.h"

#include <gui/Surface.h>
#include <gui/ISurfaceTexture.h>
#include <ui/GraphicBuffer.h>
#include <system/window.h>
#include <system/graphics.h>

#include <stdint.h>
#include <string.h>

#ifndef HAL_PIXEL_FORMAT_YCbCr_420_888
#define HAL_PIXEL_FORMAT_YCbCr_420_888 0x23
#endif

enum {
    CAMERA3_JPEG_BLOB_ID = 0x00FF,
};

struct camera3_jpeg_blob {
    uint16_t jpeg_blob_id;
    uint32_t jpeg_size;
};

using namespace android;

#define CAMERA_DEVICE_CLASS_NAME "android/hardware/camera2/legacy/LegacyCameraDevice"
#define CAMERA_DEVICE_BUFFER_SLACK  3
#define DONT_CARE 0
#define ARRAY_SIZE(a) (sizeof(a)/sizeof(*(a)))
#define ALIGN(x, mask) ( ((x) + (mask) - 1) & ~((mask) - 1) )

static void rgbToYuv420(uint8_t* rgbBuf, size_t width, size_t height, uint8_t* yPlane,
        uint8_t* uPlane, uint8_t* vPlane, size_t chromaStep, size_t yStride, size_t chromaStride) {
    uint8_t R, G, B;
    size_t index = 0;
    for (size_t j = 0; j < height; j++) {
        uint8_t* u = uPlane;
        uint8_t* v = vPlane;
        uint8_t* y = yPlane;
        bool jEven = (j & 1) == 0;
        for (size_t i = 0; i < width; i++) {
            R = rgbBuf[index++];
            G = rgbBuf[index++];
            B = rgbBuf[index++];
            *y++ = (77 * R + 150 * G +  29 * B) >> 8;
            if (jEven && (i & 1) == 0) {
                *v = (( -43 * R - 85 * G + 128 * B) >> 8) + 128;
                *u = (( 128 * R - 107 * G - 21 * B) >> 8) + 128;
                u += chromaStep;
                v += chromaStep;
            }
            index++;
        }
        yPlane += yStride;
        if (jEven) {
            uPlane += chromaStride;
            vPlane += chromaStride;
        }
    }
}

static status_t configureSurface(const sp<ANativeWindow>& anw,
                                 int32_t width,
                                 int32_t height,
                                 int32_t pixelFmt,
                                 int32_t maxBufferSlack) {
    status_t err = NO_ERROR;
    err = native_window_set_buffers_dimensions(anw.get(), width, height);
    if (err != NO_ERROR) {
        ALOGE("%s: Failed to set native window buffer dimensions, error %s (%d).", __FUNCTION__,
                strerror(-err), err);
        return err;
    }

    err = native_window_set_buffers_format(anw.get(), pixelFmt);
    if (err != NO_ERROR) {
        ALOGE("%s: Failed to set native window buffer format, error %s (%d).", __FUNCTION__,
                strerror(-err), err);
        return err;
    }

    err = native_window_set_usage(anw.get(), GRALLOC_USAGE_SW_WRITE_OFTEN);
    if (err != NO_ERROR) {
        ALOGE("%s: Failed to set native window usage flag, error %s (%d).", __FUNCTION__,
                strerror(-err), err);
        return err;
    }

    int minUndequeuedBuffers = 0;
    err = anw.get()->query(anw.get(),
            NATIVE_WINDOW_MIN_UNDEQUEUED_BUFFERS,
            &minUndequeuedBuffers);
    if (err != NO_ERROR) {
        ALOGE("%s: Failed to get native window min undequeued buffers, error %s (%d).",
                __FUNCTION__, strerror(-err), err);
        return err;
    }

    err = native_window_set_buffer_count(anw.get(), maxBufferSlack + 1 + minUndequeuedBuffers);
    if (err != NO_ERROR) {
        ALOGE("%s: Failed to set native window buffer count, error %s (%d).", __FUNCTION__,
                strerror(-err), err);
        return err;
    }
    return NO_ERROR;
}

static status_t produceFrame(const sp<ANativeWindow>& anw,
                             uint8_t* pixelBuffer,
                             int32_t bufWidth,
                             int32_t bufHeight,
                             int32_t pixelFmt,
                             int32_t bufSize) {
    status_t err = NO_ERROR;
    ANativeWindowBuffer* anb = NULL;

    if (anw == 0 || pixelBuffer == NULL || bufWidth < 0 || bufHeight < 0 || bufSize < 0) {
        return BAD_VALUE;
    }

    size_t width = static_cast<size_t>(bufWidth);
    size_t height = static_cast<size_t>(bufHeight);
    size_t bufferLength = static_cast<size_t>(bufSize);

    err = native_window_dequeue_buffer_and_wait(anw.get(), &anb);
    if (err != NO_ERROR) return err;

    sp<GraphicBuffer> buf(new GraphicBuffer(anb, /*keepOwnership*/false));
    uint32_t grallocBufWidth = buf->getWidth();
    uint32_t grallocBufHeight = buf->getHeight();
    uint32_t grallocBufStride = buf->getStride();
    if (grallocBufWidth != width || grallocBufHeight != height) {
        ALOGE("%s: Received gralloc buffer with bad dimensions %ux%u, expecting %zu x %zu",
                __FUNCTION__, grallocBufWidth, grallocBufHeight, width, height);
        anw->cancelBuffer(anw.get(), buf->getNativeBuffer(), -1);
        return BAD_VALUE;
    }

    int32_t bufFmt = 0;
    err = anw->query(anw.get(), NATIVE_WINDOW_FORMAT, &bufFmt);
    if (err != NO_ERROR) {
        anw->cancelBuffer(anw.get(), buf->getNativeBuffer(), -1);
        return err;
    }

    uint64_t tmpSize = (pixelFmt == HAL_PIXEL_FORMAT_BLOB) ? grallocBufWidth :
            4ULL * grallocBufHeight * grallocBufWidth;
    if (bufFmt != pixelFmt && bufFmt == HAL_PIXEL_FORMAT_RGBA_8888 &&
            pixelFmt == HAL_PIXEL_FORMAT_BLOB) {
        tmpSize = 4ULL * (grallocBufWidth + grallocBufStride * (grallocBufHeight - 1));
    }
    if (tmpSize > SIZE_MAX) {
        anw->cancelBuffer(anw.get(), buf->getNativeBuffer(), -1);
        return BAD_VALUE;
    }
    size_t totalSizeBytes = static_cast<size_t>(tmpSize);

    switch (pixelFmt) {
        case HAL_PIXEL_FORMAT_YCrCb_420_SP: {
            if (bufferLength < totalSizeBytes) {
                anw->cancelBuffer(anw.get(), buf->getNativeBuffer(), -1);
                return BAD_VALUE;
            }
            uint8_t* img = NULL;
            err = buf->lock(GRALLOC_USAGE_SW_WRITE_OFTEN, (void**)(&img));
            if (err != NO_ERROR) {
                anw->cancelBuffer(anw.get(), buf->getNativeBuffer(), -1);
                return err;
            }
            uint8_t* yPlane = img;
            uint8_t* uPlane = img + height * width;
            uint8_t* vPlane = uPlane + 1;
            rgbToYuv420(pixelBuffer, width, height, yPlane, uPlane, vPlane, 2, width, width);
            break;
        }
        case HAL_PIXEL_FORMAT_YV12: {
            if (bufferLength < totalSizeBytes || (width & 1) || (height & 1)) {
                anw->cancelBuffer(anw.get(), buf->getNativeBuffer(), -1);
                return BAD_VALUE;
            }
            uint8_t* img = NULL;
            err = buf->lock(GRALLOC_USAGE_SW_WRITE_OFTEN, (void**)(&img));
            if (err != NO_ERROR) {
                anw->cancelBuffer(anw.get(), buf->getNativeBuffer(), -1);
                return err;
            }
            uint32_t stride = buf->getStride();
            LOG_ALWAYS_FATAL_IF(stride % 16, "Stride is not 16 pixel aligned %d", stride);
            uint32_t cStride = ALIGN(stride / 2, 16);
            uint8_t* yPlane = img;
            uint8_t* crPlane = img + static_cast<uint32_t>(height) * stride;
            uint8_t* cbPlane = crPlane + cStride * static_cast<uint32_t>(height) / 2;
            rgbToYuv420(pixelBuffer, width, height, yPlane, crPlane, cbPlane, 1, stride, cStride);
            break;
        }
        case HAL_PIXEL_FORMAT_BLOB: {
            int8_t* img = NULL;
            struct camera3_jpeg_blob footer = {
                CAMERA3_JPEG_BLOB_ID,
                static_cast<uint32_t>(bufferLength)
            };
            size_t totalJpegSize = bufferLength + sizeof(footer);
            totalJpegSize = (totalJpegSize + 3) & ~0x3;
            if (totalJpegSize > totalSizeBytes) {
                anw->cancelBuffer(anw.get(), buf->getNativeBuffer(), -1);
                return BAD_VALUE;
            }
            err = buf->lock(GRALLOC_USAGE_SW_WRITE_OFTEN, (void**)(&img));
            if (err != NO_ERROR) {
                anw->cancelBuffer(anw.get(), buf->getNativeBuffer(), -1);
                return err;
            }
            memcpy(img, pixelBuffer, bufferLength);
            memcpy(img + totalSizeBytes - sizeof(footer), &footer, sizeof(footer));
            break;
        }
        default: {
            ALOGE("%s: Invalid pixel format in produceFrame: %x", __FUNCTION__, pixelFmt);
            anw->cancelBuffer(anw.get(), buf->getNativeBuffer(), -1);
            return BAD_VALUE;
        }
    }

    err = buf->unlock();
    if (err != NO_ERROR) {
        ALOGE("%s: Failed to unlock buffer, error %s (%d).", __FUNCTION__, strerror(-err), err);
        return err;
    }

    err = anw->queueBuffer(anw.get(), buf->getNativeBuffer(), /*fenceFd*/-1);
    if (err != NO_ERROR) {
        ALOGE("%s: Failed to queue buffer, error %s (%d).", __FUNCTION__, strerror(-err), err);
        return err;
    }
    return NO_ERROR;
}

static sp<ANativeWindow> getNativeWindow(JNIEnv* env, jobject surface) {
    sp<ANativeWindow> anw;
    if (surface) {
        anw = android_view_Surface_getNativeWindow(env, surface);
        if (env->ExceptionCheck()) return NULL;
    } else {
        jniThrowNullPointerException(env, "surface");
        return NULL;
    }
    if (anw == NULL) {
        jniThrowExceptionFmt(env, "java/lang/IllegalArgumentException",
                "Surface had no valid native window.");
        return NULL;
    }
    return anw;
}

static sp<ANativeWindow> getNativeWindowFromTexture(JNIEnv* env, jobject surfaceTexture) {
    sp<ANativeWindow> anw;
    if (surfaceTexture) {
        anw = android_SurfaceTexture_getNativeWindow(env, surfaceTexture);
        if (env->ExceptionCheck()) return NULL;
    } else {
        jniThrowNullPointerException(env, "surfaceTexture");
        return NULL;
    }
    if (anw == NULL) {
        jniThrowExceptionFmt(env, "java/lang/IllegalArgumentException",
                "SurfaceTexture had no valid native window.");
        return NULL;
    }
    return anw;
}

static sp<Surface> getSurface(JNIEnv* env, jobject surface) {
    sp<Surface> s;
    if (surface) {
        s = android_view_Surface_getSurface(env, surface);
        if (env->ExceptionCheck()) return NULL;
    } else {
        jniThrowNullPointerException(env, "surface");
        return NULL;
    }
    if (s == NULL) {
        jniThrowExceptionFmt(env, "java/lang/IllegalArgumentException",
                "Surface had no valid native Surface.");
        return NULL;
    }
    return s;
}

static status_t getRotationTransform(int32_t facing, int32_t orientation, int32_t* transform) {
    // CameraCharacteristics.LENS_FACING: FRONT = 0, BACK = 1
    bool mirror = (facing == 0);
    int32_t flags = 0;
    switch (orientation) {
        case 0:
            flags = mirror ? NATIVE_WINDOW_TRANSFORM_FLIP_H : 0;
            break;
        case 90:
            flags = mirror ? (NATIVE_WINDOW_TRANSFORM_ROT_90 | NATIVE_WINDOW_TRANSFORM_FLIP_V)
                           : NATIVE_WINDOW_TRANSFORM_ROT_90;
            break;
        case 180:
            flags = mirror ? NATIVE_WINDOW_TRANSFORM_FLIP_V : NATIVE_WINDOW_TRANSFORM_ROT_180;
            break;
        case 270:
            flags = mirror ? (NATIVE_WINDOW_TRANSFORM_ROT_90 | NATIVE_WINDOW_TRANSFORM_FLIP_H)
                           : NATIVE_WINDOW_TRANSFORM_ROT_270;
            break;
        default:
            return BAD_VALUE;
    }
    *transform = flags;
    return NO_ERROR;
}

extern "C" {

static jint LegacyCameraDevice_nativeDetectSurfaceType(JNIEnv* env, jobject thiz, jobject surface) {
    sp<ANativeWindow> anw = getNativeWindow(env, surface);
    if (anw == NULL) return BAD_VALUE;
    int32_t fmt = 0;
    status_t err = anw->query(anw.get(), NATIVE_WINDOW_FORMAT, &fmt);
    if (err != NO_ERROR) return err;
    return fmt;
}

static jint LegacyCameraDevice_nativeDetectSurfaceDimens(JNIEnv* env, jobject thiz,
          jobject surface, jintArray dimens) {
    if (dimens == NULL || env->GetArrayLength(dimens) < 2) return BAD_VALUE;
    sp<ANativeWindow> anw = getNativeWindow(env, surface);
    if (anw == NULL) return BAD_VALUE;
    int32_t dimenBuf[2] = {0, 0};
    status_t err = anw->query(anw.get(), NATIVE_WINDOW_WIDTH, dimenBuf);
    if (err != NO_ERROR) return err;
    err = anw->query(anw.get(), NATIVE_WINDOW_HEIGHT, dimenBuf + 1);
    if (err != NO_ERROR) return err;
    env->SetIntArrayRegion(dimens, 0, ARRAY_SIZE(dimenBuf), dimenBuf);
    return NO_ERROR;
}

static jint LegacyCameraDevice_nativeDetectSurfaceUsageFlags(JNIEnv* env, jobject thiz,
          jobject surface) {
    sp<ANativeWindow> anw = getNativeWindow(env, surface);
    if (anw == NULL) {
        if (!env->ExceptionCheck()) {
            jniThrowException(env, "java/lang/UnsupportedOperationException",
                "Could not retrieve native window from surface.");
        }
        return BAD_VALUE;
    }
    // 4.2.2 BufferQueue::query has no NATIVE_WINDOW_CONSUMER_USAGE_BITS; infer consumer type from format.
    int32_t fmt = 0;
    status_t err = anw->query(anw.get(), NATIVE_WINDOW_FORMAT, &fmt);
    if (err != NO_ERROR) {
        jniThrowException(env, "java/lang/UnsupportedOperationException",
            "Error while querying surface format");
        return err;
    }
    if (fmt == HAL_PIXEL_FORMAT_BLOB || fmt == HAL_PIXEL_FORMAT_YV12 ||
            fmt == HAL_PIXEL_FORMAT_YCrCb_420_SP || fmt == HAL_PIXEL_FORMAT_YCbCr_420_888) {
        return GRALLOC_USAGE_SW_READ_OFTEN;
    }
    return GRALLOC_USAGE_HW_TEXTURE;
}

static jint LegacyCameraDevice_nativeDetectTextureDimens(JNIEnv* env, jobject thiz,
        jobject surfaceTexture, jintArray dimens) {
    if (dimens == NULL || env->GetArrayLength(dimens) < 2) return BAD_VALUE;
    sp<ANativeWindow> anw = getNativeWindowFromTexture(env, surfaceTexture);
    if (anw == NULL) return BAD_VALUE;
    int32_t dimenBuf[2] = {0, 0};
    status_t err = anw->query(anw.get(), NATIVE_WINDOW_WIDTH, dimenBuf);
    if (err != NO_ERROR) return err;
    err = anw->query(anw.get(), NATIVE_WINDOW_HEIGHT, dimenBuf + 1);
    if (err != NO_ERROR) return err;
    env->SetIntArrayRegion(dimens, 0, ARRAY_SIZE(dimenBuf), dimenBuf);
    return env->ExceptionCheck() ? BAD_VALUE : NO_ERROR;
}

static jint LegacyCameraDevice_nativeConfigureSurface(JNIEnv* env, jobject thiz, jobject surface,
        jint width, jint height, jint pixelFormat) {
    sp<ANativeWindow> anw = getNativeWindow(env, surface);
    if (anw == NULL) return BAD_VALUE;
    return configureSurface(anw, width, height, pixelFormat, CAMERA_DEVICE_BUFFER_SLACK);
}

static jint LegacyCameraDevice_nativeProduceFrame(JNIEnv* env, jobject thiz, jobject surface,
        jbyteArray pixelBuffer, jint width, jint height, jint pixelFormat) {
    sp<ANativeWindow> anw = getNativeWindow(env, surface);
    if (anw == NULL) return BAD_VALUE;
    if (pixelBuffer == NULL) {
        jniThrowNullPointerException(env, "pixelBuffer");
        return DONT_CARE;
    }
    int32_t bufSize = static_cast<int32_t>(env->GetArrayLength(pixelBuffer));
    jbyte* pixels = env->GetByteArrayElements(pixelBuffer, NULL);
    if (pixels == NULL) {
        jniThrowNullPointerException(env, "pixels");
        return DONT_CARE;
    }
    status_t err = produceFrame(anw, reinterpret_cast<uint8_t*>(pixels), width, height,
            pixelFormat, bufSize);
    env->ReleaseByteArrayElements(pixelBuffer, pixels, JNI_ABORT);
    return err;
}

static jint LegacyCameraDevice_nativeSetSurfaceFormat(JNIEnv* env, jobject thiz, jobject surface,
        jint pixelFormat) {
    sp<ANativeWindow> anw = getNativeWindow(env, surface);
    if (anw == NULL) return BAD_VALUE;
    return native_window_set_buffers_format(anw.get(), pixelFormat);
}

static jint LegacyCameraDevice_nativeSetSurfaceDimens(JNIEnv* env, jobject thiz, jobject surface,
        jint width, jint height) {
    sp<ANativeWindow> anw = getNativeWindow(env, surface);
    if (anw == NULL) return BAD_VALUE;
    return native_window_set_buffers_user_dimensions(anw.get(), width, height);
}

static jlong LegacyCameraDevice_nativeGetSurfaceId(JNIEnv* env, jobject thiz, jobject surface) {
    sp<Surface> s = getSurface(env, surface);
    if (s == NULL) return 0;
    sp<ISurfaceTexture> st = s->getISurfaceTexture();
    if (st == NULL) return 0;
    sp<IBinder> b = st->asBinder();
    if (b == NULL) return 0;
    return reinterpret_cast<jlong>(b.get());
}

static jint LegacyCameraDevice_nativeSetSurfaceOrientation(JNIEnv* env, jobject thiz,
        jobject surface, jint facing, jint orientation) {
    sp<ANativeWindow> anw = getNativeWindow(env, surface);
    if (anw == NULL) return BAD_VALUE;
    int32_t transform = 0;
    status_t err = getRotationTransform(facing, orientation, &transform);
    if (err != NO_ERROR) return err;
    return native_window_set_buffers_transform(anw.get(), transform);
}

static jint LegacyCameraDevice_nativeSetNextTimestamp(JNIEnv* env, jobject thiz, jobject surface,
        jlong timestamp) {
    sp<ANativeWindow> anw = getNativeWindow(env, surface);
    if (anw == NULL) return BAD_VALUE;
    return native_window_set_buffers_timestamp(anw.get(), static_cast<int64_t>(timestamp));
}

static jint LegacyCameraDevice_nativeGetJpegFooterSize(JNIEnv* env, jobject thiz) {
    return static_cast<jint>(sizeof(struct camera3_jpeg_blob));
}

} // extern "C"

static JNINativeMethod gCameraDeviceMethods[] = {
    { "nativeDetectSurfaceType", "(Landroid/view/Surface;)I",
      (void *)LegacyCameraDevice_nativeDetectSurfaceType },
    { "nativeDetectSurfaceDimens", "(Landroid/view/Surface;[I)I",
      (void *)LegacyCameraDevice_nativeDetectSurfaceDimens },
    { "nativeConfigureSurface", "(Landroid/view/Surface;III)I",
      (void *)LegacyCameraDevice_nativeConfigureSurface },
    { "nativeProduceFrame", "(Landroid/view/Surface;[BIII)I",
      (void *)LegacyCameraDevice_nativeProduceFrame },
    { "nativeSetSurfaceFormat", "(Landroid/view/Surface;I)I",
      (void *)LegacyCameraDevice_nativeSetSurfaceFormat },
    { "nativeSetSurfaceDimens", "(Landroid/view/Surface;II)I",
      (void *)LegacyCameraDevice_nativeSetSurfaceDimens },
    { "nativeGetSurfaceId", "(Landroid/view/Surface;)J",
      (void *)LegacyCameraDevice_nativeGetSurfaceId },
    { "nativeDetectTextureDimens", "(Landroid/graphics/SurfaceTexture;[I)I",
      (void *)LegacyCameraDevice_nativeDetectTextureDimens },
    { "nativeSetSurfaceOrientation", "(Landroid/view/Surface;II)I",
      (void *)LegacyCameraDevice_nativeSetSurfaceOrientation },
    { "nativeSetNextTimestamp", "(Landroid/view/Surface;J)I",
      (void *)LegacyCameraDevice_nativeSetNextTimestamp },
    { "nativeGetJpegFooterSize", "()I",
      (void *)LegacyCameraDevice_nativeGetJpegFooterSize },
    { "nativeDetectSurfaceUsageFlags", "(Landroid/view/Surface;)I",
      (void *)LegacyCameraDevice_nativeDetectSurfaceUsageFlags },
};

int register_android_hardware_camera2_legacy_LegacyCameraDevice(JNIEnv* env)
{
    return AndroidRuntime::registerNativeMethods(env,
            CAMERA_DEVICE_CLASS_NAME,
            gCameraDeviceMethods,
            NELEM(gCameraDeviceMethods));
}
