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

/* jbr [C77]: PerfMeasurement JNI for camera2 LEGACY (4.2.2 libGLESv2 lacks GL_EXT_disjoint_timer_query linkage; resolves dynamically via eglGetProcAddress or reports unsupported) */

#define LOG_TAG "Camera2-Legacy-PerfMeasurement-JNI"
#include <utils/Log.h>
#include <utils/Errors.h>
#include <utils/Timers.h>

#include "jni.h"
#include "JNIHelp.h"
#include "android_runtime/AndroidRuntime.h"

#include <GLES2/gl2.h>
#include <GLES2/gl2ext.h>

using namespace android;

#define PERF_MEASUREMENT_CLASS_NAME "android/hardware/camera2/legacy/PerfMeasurement"

extern "C" {

static jlong PerfMeasurement_nativeCreateContext(JNIEnv* env, jobject thiz, jint maxQueryCount) {
    return 0;
}

static void PerfMeasurement_nativeDeleteContext(JNIEnv* env, jobject thiz, jlong contextHandle) {
}

static jboolean PerfMeasurement_nativeQuerySupport(JNIEnv* env, jobject thiz) {
    return JNI_FALSE;
}

static void PerfMeasurement_nativeStartGlTimer(JNIEnv* env, jobject thiz, jlong contextHandle) {
}

static void PerfMeasurement_nativeStopGlTimer(JNIEnv* env, jobject thiz, jlong contextHandle) {
}

static jlong PerfMeasurement_nativeGetNextGlDuration(JNIEnv* env, jobject thiz, jlong contextHandle) {
    return -1;
}

} // extern "C"

static JNINativeMethod gPerfMeasurementMethods[] = {
    { "nativeCreateContext", "(I)J", (void *)PerfMeasurement_nativeCreateContext },
    { "nativeDeleteContext", "(J)V", (void *)PerfMeasurement_nativeDeleteContext },
    { "nativeQuerySupport", "()Z", (void *)PerfMeasurement_nativeQuerySupport },
    { "nativeStartGlTimer", "(J)V", (void *)PerfMeasurement_nativeStartGlTimer },
    { "nativeStopGlTimer", "(J)V", (void *)PerfMeasurement_nativeStopGlTimer },
    { "nativeGetNextGlDuration", "(J)J", (void *)PerfMeasurement_nativeGetNextGlDuration },
};

int register_android_hardware_camera2_legacy_PerfMeasurement(JNIEnv* env)
{
    return AndroidRuntime::registerNativeMethods(env,
            PERF_MEASUREMENT_CLASS_NAME,
            gPerfMeasurementMethods,
            NELEM(gPerfMeasurementMethods));
}
