/*
 * Copyright 2013, The Android Open Source Project
 * Copyright 2026, JB-Reborn Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

//#define LOG_NDEBUG 0
#define LOG_TAG "MediaMuxer-JNI"
#include <utils/Log.h>

#include <limits.h>
#include <stdint.h>
#include <string.h>

#include "android_media_Utils.h"
#include "android_runtime/AndroidRuntime.h"
#include "jni.h"
#include "JNIHelp.h"

#include <media/stagefright/foundation/ABuffer.h>
#include <media/stagefright/foundation/ADebug.h>
#include <media/stagefright/foundation/AMessage.h>
#include <media/stagefright/MPEG4Writer.h>
#include <media/stagefright/MediaBuffer.h>
#include <media/stagefright/MediaDefs.h>
#include <media/stagefright/MediaErrors.h>
#include <media/stagefright/MediaSource.h>
#include <media/stagefright/MetaData.h>
#include <media/stagefright/Utils.h>

#include <utils/Condition.h>
#include <utils/List.h>
#include <utils/Mutex.h>
#include <utils/Vector.h>

namespace android {

struct JbrMuxerFields {
    jclass bufferInfoClass;
    jfieldID sizeID;
    jfieldID offsetID;
    jfieldID ptsID;
    jfieldID flagsID;
};

static JbrMuxerFields gFields;

enum {
    BUFFER_FLAG_SYNC_FRAME   = 1,
    BUFFER_FLAG_CODEC_CONFIG = 2,
    BUFFER_FLAG_END_OF_STREAM = 4,
};

class JbrMuxerSource : public MediaSource {
public:
    JbrMuxerSource(const sp<MetaData> &meta, const sp<ABuffer> &csd0, bool isAvc)
        : mMeta(meta),
          mCsd0(csd0),
          mIsAvc(isAvc),
          mStarted(false),
          mStopping(false),
          mStopped(false),
          mSentConfig(false),
          mLastPtsUs(-1) {
        uint32_t type = 0;
        const void *data = NULL;
        size_t size = 0;
        if (mMeta->findData(kKeyAVCC, &type, &data, &size)
                || mMeta->findData(kKeyESDS, &type, &data, &size)) {
            mSentConfig = true;
        }
    }

    virtual ~JbrMuxerSource() {
        stop();
    }

    virtual status_t start(MetaData *params = NULL) {
        Mutex::Autolock _l(mLock);
        mStarted = true;
        mStopping = false;
        mStopped = false;
        if (mIsAvc && mCsd0 != NULL && !mSentConfig && mCsd0->size() > 0) {
            MediaBuffer *cfg = new MediaBuffer(mCsd0->size());
            memcpy(cfg->data(), mCsd0->data(), mCsd0->size());
            cfg->set_range(0, mCsd0->size());
            cfg->meta_data()->setInt32(kKeyIsCodecConfig, 1);
            mQueue.push_front(cfg);
            mSentConfig = true;
        }
        return OK;
    }

    virtual status_t stop() {
        Mutex::Autolock _l(mLock);
        mStarted = false;
        mStopping = true;
        mStopped = true;
        clearQueueLocked();
        mCond.broadcast();
        return OK;
    }

    void markEos() {
        Mutex::Autolock _l(mLock);
        mStopping = true;
        mCond.broadcast();
    }

    virtual sp<MetaData> getFormat() {
        return mMeta;
    }

    virtual status_t read(MediaBuffer **out, const ReadOptions *options = NULL) {
        Mutex::Autolock _l(mLock);
        while (mQueue.empty() && !mStopping && !mStopped) {
            mCond.wait(mLock);
        }
        if (mStopped || (mQueue.empty() && mStopping)) {
            *out = NULL;
            return ERROR_END_OF_STREAM;
        }
        *out = *mQueue.begin();
        mQueue.erase(mQueue.begin());
        return OK;
    }

    status_t push(const uint8_t *bytes, size_t size, int64_t ptsUs, int32_t flags) {
        Mutex::Autolock _l(mLock);
        if (mStopped || mStopping) {
            return INVALID_OPERATION;
        }
        if ((flags & BUFFER_FLAG_CODEC_CONFIG) != 0) {
            if (mSentConfig || !mIsAvc) {
                return OK;
            }
            MediaBuffer *cfg = new MediaBuffer(size);
            memcpy(cfg->data(), bytes, size);
            cfg->set_range(0, size);
            cfg->meta_data()->setInt32(kKeyIsCodecConfig, 1);
            mQueue.push_back(cfg);
            mSentConfig = true;
            mCond.signal();
            return OK;
        }
        if ((flags & BUFFER_FLAG_END_OF_STREAM) != 0 && size == 0) {
            return OK;
        }
        if (size == 0) {
            return OK;
        }
        if (mLastPtsUs >= 0 && ptsUs <= mLastPtsUs) {
            ptsUs = mLastPtsUs + 1;
        }
        mLastPtsUs = ptsUs;

        MediaBuffer *buf = new MediaBuffer(size);
        memcpy(buf->data(), bytes, size);
        buf->set_range(0, size);
        sp<MetaData> md = buf->meta_data();
        md->setInt64(kKeyTime, ptsUs);
        md->setInt64(kKeyDecodingTime, ptsUs);
        if ((flags & BUFFER_FLAG_SYNC_FRAME) != 0) {
            md->setInt32(kKeyIsSyncFrame, 1);
        }
        mQueue.push_back(buf);
        mCond.signal();
        return OK;
    }

private:
    sp<MetaData> mMeta;
    sp<ABuffer> mCsd0;
    bool mIsAvc;
    Mutex mLock;
    Condition mCond;
    List<MediaBuffer *> mQueue;
    bool mStarted;
    bool mStopping;
    bool mStopped;
    bool mSentConfig;
    int64_t mLastPtsUs;

    void clearQueueLocked() {
        while (!mQueue.empty()) {
            MediaBuffer *b = *mQueue.begin();
            mQueue.erase(mQueue.begin());
            b->release();
        }
    }
};

struct JbrMuxerContext {
    sp<MPEG4Writer> writer;
    Vector< sp<JbrMuxerSource> > tracks;
    int32_t orientationHint;
    bool hasGeo;
    int32_t lat10000;
    int32_t lon10000;
    bool started;

    JbrMuxerContext(int fd)
        : writer(new MPEG4Writer(fd)),
          orientationHint(0),
          hasGeo(false),
          lat10000(0),
          lon10000(0),
          started(false) {
    }
};

static jlong android_media_MediaMuxer_nativeSetup(
        JNIEnv *env, jclass clazz, jobject fileDescriptor, jint format) {
    if (format != 0 && format != 2) {
        jniThrowException(env, "java/lang/IllegalArgumentException",
                          "Unsupported output format (only MPEG_4/3GPP supported)");
        return 0;
    }
    int fd = jniGetFDFromFileDescriptor(env, fileDescriptor);
    if (fd < 0) {
        jniThrowException(env, "java/lang/IllegalArgumentException", "Invalid FileDescriptor");
        return 0;
    }
    JbrMuxerContext *ctx = new JbrMuxerContext(fd);
    return reinterpret_cast<jlong>(ctx);
}

static void android_media_MediaMuxer_nativeRelease(
        JNIEnv *env, jclass clazz, jlong nativeObject) {
    JbrMuxerContext *ctx = reinterpret_cast<JbrMuxerContext *>(nativeObject);
    if (ctx == NULL) {
        return;
    }
    for (size_t i = 0; i < ctx->tracks.size(); ++i) {
        ctx->tracks[i]->stop();
    }
    if (ctx->started && ctx->writer != NULL) {
        ctx->writer->stop();
        ctx->started = false;
    }
    ctx->writer.clear();
    ctx->tracks.clear();
    delete ctx;
}

static jint android_media_MediaMuxer_nativeAddTrack(
        JNIEnv *env, jclass clazz, jlong nativeObject,
        jobjectArray keys, jobjectArray values) {
    JbrMuxerContext *ctx = reinterpret_cast<JbrMuxerContext *>(nativeObject);
    if (ctx == NULL || ctx->writer == NULL) {
        jniThrowException(env, "java/lang/IllegalStateException", "Muxer not initialized");
        return -1;
    }

    sp<AMessage> format;
    if (ConvertKeyValueArraysToMessage(env, keys, values, &format) != OK || format == NULL) {
        jniThrowException(env, "java/lang/IllegalArgumentException", "Bad MediaFormat");
        return -1;
    }

    sp<MetaData> meta = new MetaData;
    convertMessageToMetaData(format, meta);

    AString mime;
    bool isAvc = format->findString("mime", &mime)
            && !strcasecmp(mime.c_str(), MEDIA_MIMETYPE_VIDEO_AVC);
    sp<ABuffer> csd0;
    format->findBuffer("csd-0", &csd0);

    sp<JbrMuxerSource> source = new JbrMuxerSource(meta, csd0, isAvc);
    status_t err = ctx->writer->addSource(source);
    if (err != OK) {
        jniThrowException(env, "java/lang/IllegalStateException", "Failed to add track");
        return -1;
    }
    ctx->tracks.push_back(source);
    return static_cast<jint>(ctx->tracks.size() - 1);
}

static void android_media_MediaMuxer_nativeSetOrientationHint(
        JNIEnv *env, jclass clazz, jlong nativeObject, jint degrees) {
    JbrMuxerContext *ctx = reinterpret_cast<JbrMuxerContext *>(nativeObject);
    if (ctx != NULL) {
        ctx->orientationHint = degrees;
    }
}

static void android_media_MediaMuxer_nativeSetLocation(
        JNIEnv *env, jclass clazz, jlong nativeObject, jint lat10000, jint lon10000) {
    JbrMuxerContext *ctx = reinterpret_cast<JbrMuxerContext *>(nativeObject);
    if (ctx != NULL) {
        ctx->hasGeo = true;
        ctx->lat10000 = lat10000;
        ctx->lon10000 = lon10000;
    }
}

static void android_media_MediaMuxer_nativeStart(
        JNIEnv *env, jclass clazz, jlong nativeObject) {
    JbrMuxerContext *ctx = reinterpret_cast<JbrMuxerContext *>(nativeObject);
    if (ctx == NULL || ctx->writer == NULL) {
        jniThrowException(env, "java/lang/IllegalStateException", "Muxer not initialized");
        return;
    }
    if (ctx->tracks.isEmpty()) {
        jniThrowException(env, "java/lang/IllegalStateException", "No tracks added");
        return;
    }
    if (ctx->hasGeo) {
        ctx->writer->setGeoData(ctx->lat10000, ctx->lon10000);
    }
    sp<MetaData> params = new MetaData;
    params->setInt32(kKeyRotation, ctx->orientationHint);
    params->setInt32(kKeyNotRealTime, 1);
    status_t err = ctx->writer->start(params.get());
    if (err != OK) {
        jniThrowException(env, "java/lang/IllegalStateException", "Failed to start muxer");
        return;
    }
    ctx->started = true;
}

static void android_media_MediaMuxer_nativeStop(
        JNIEnv *env, jclass clazz, jlong nativeObject) {
    JbrMuxerContext *ctx = reinterpret_cast<JbrMuxerContext *>(nativeObject);
    if (ctx == NULL || ctx->writer == NULL || !ctx->started) {
        return;
    }
    for (size_t i = 0; i < ctx->tracks.size(); ++i) {
        ctx->tracks[i]->markEos();
    }
    status_t err = ctx->writer->stop();
    ctx->started = false;
    if (err != OK) {
        jniThrowException(env, "java/lang/IllegalStateException", "Failed to stop muxer");
    }
}

static void android_media_MediaMuxer_nativeWriteSampleData(
        JNIEnv *env, jclass clazz, jlong nativeObject, jint trackIndex,
        jobject byteBuf, jint offset, jint size, jlong ptsUs, jint flags) {
    JbrMuxerContext *ctx = reinterpret_cast<JbrMuxerContext *>(nativeObject);
    if (ctx == NULL || !ctx->started) {
        jniThrowException(env, "java/lang/IllegalStateException", "Muxer not started");
        return;
    }
    if (trackIndex < 0 || static_cast<size_t>(trackIndex) >= ctx->tracks.size()) {
        jniThrowException(env, "java/lang/IllegalArgumentException", "Invalid track index");
        return;
    }
    if (byteBuf == NULL || offset < 0 || size < 0) {
        jniThrowException(env, "java/lang/IllegalArgumentException", "Invalid buffer arguments");
        return;
    }

    const uint8_t *ptr = reinterpret_cast<const uint8_t *>(env->GetDirectBufferAddress(byteBuf));
    jbyteArray arr = NULL;
    jint arrOffset = 0;
    if (ptr == NULL) {
        jclass bbClass = env->GetObjectClass(byteBuf);
        jmethodID hasArr = env->GetMethodID(bbClass, "hasArray", "()Z");
        if (hasArr != NULL && env->CallBooleanMethod(byteBuf, hasArr)) {
            jmethodID getArr = env->GetMethodID(bbClass, "array", "()[B");
            jmethodID getArrOff = env->GetMethodID(bbClass, "arrayOffset", "()I");
            arr = reinterpret_cast<jbyteArray>(env->CallObjectMethod(byteBuf, getArr));
            arrOffset = env->CallIntMethod(byteBuf, getArrOff);
            if (arr != NULL) {
                jint len = env->GetArrayLength(arr);
                if (arrOffset + offset + size > len) {
                    env->DeleteLocalRef(arr);
                    env->DeleteLocalRef(bbClass);
                    jniThrowException(env, "java/lang/IllegalArgumentException", "Buffer overflow");
                    return;
                }
                ptr = reinterpret_cast<const uint8_t *>(env->GetByteArrayElements(arr, NULL));
                ptr += arrOffset;
            }
        }
        env->DeleteLocalRef(bbClass);
    } else {
        jlong cap = env->GetDirectBufferCapacity(byteBuf);
        if (cap < 0 || offset + size > cap) {
            jniThrowException(env, "java/lang/IllegalArgumentException", "Direct buffer overflow");
            return;
        }
    }

    if (ptr == NULL) {
        jniThrowException(env, "java/lang/IllegalArgumentException", "Unsupported ByteBuffer");
        return;
    }

    status_t err = ctx->tracks[trackIndex]->push(ptr + offset, static_cast<size_t>(size), ptsUs, flags);
    if (arr != NULL) {
        env->ReleaseByteArrayElements(arr, reinterpret_cast<jbyte *>(const_cast<uint8_t *>(ptr - arrOffset)), JNI_ABORT);
        env->DeleteLocalRef(arr);
    }
    if (err != OK) {
        jniThrowException(env, "java/lang/IllegalStateException", "writeSampleData failed");
    }
}

static JNINativeMethod gMethods[] = {
    { "nativeSetup", "(Ljava/io/FileDescriptor;I)J",
      (void *)android_media_MediaMuxer_nativeSetup },
    { "nativeRelease", "(J)V",
      (void *)android_media_MediaMuxer_nativeRelease },
    { "nativeStart", "(J)V",
      (void *)android_media_MediaMuxer_nativeStart },
    { "nativeStop", "(J)V",
      (void *)android_media_MediaMuxer_nativeStop },
    { "nativeAddTrack", "(J[Ljava/lang/String;[Ljava/lang/Object;)I",
      (void *)android_media_MediaMuxer_nativeAddTrack },
    { "nativeSetOrientationHint", "(JI)V",
      (void *)android_media_MediaMuxer_nativeSetOrientationHint },
    { "nativeSetLocation", "(JII)V",
      (void *)android_media_MediaMuxer_nativeSetLocation },
    { "nativeWriteSampleData", "(JILjava/nio/ByteBuffer;IIJI)V",
      (void *)android_media_MediaMuxer_nativeWriteSampleData },
};

}  // namespace android

int register_android_media_MediaMuxer(JNIEnv *env) {
    return android::AndroidRuntime::registerNativeMethods(
            env, "android/media/MediaMuxer",
            android::gMethods, NELEM(android::gMethods));
}
