/* JNI glue between com.jbr.fm.Tuner and the jbr_fm HAL. One thread only. */
#include <jni.h>
#include "jbr_fm.h"

static struct jbr_fm_device *sDev;

#define FN(name) Java_com_jbr_fm_Tuner_##name

JNIEXPORT jint JNICALL FN(powerUp)(JNIEnv *env, jclass c, jint low, jint high, jint step) {
    if (!sDev) {
        const hw_module_t *module;
        hw_device_t *device;
        if (hw_get_module(JBR_FM_HARDWARE_MODULE_ID, &module)
                || module->methods->open(module, JBR_FM_HARDWARE_MODULE_ID, &device))
            return -1;
        sDev = (struct jbr_fm_device *) device;
    }
    return sDev->power_up(sDev, low, high, step);
}

JNIEXPORT void JNICALL FN(powerDown)(JNIEnv *env, jclass c) {
    if (sDev) sDev->power_down(sDev);
}

JNIEXPORT jint JNICALL FN(tune)(JNIEnv *env, jclass c, jint khz) {
    return sDev ? sDev->tune(sDev, khz) : -1;
}

JNIEXPORT jint JNICALL FN(signal)(JNIEnv *env, jclass c) {
    return sDev ? sDev->signal(sDev) : -1;
}

JNIEXPORT jint JNICALL FN(seekSignal)(JNIEnv *env, jclass c) {
    return sDev ? sDev->seek_signal : 0;
}

JNIEXPORT jint JNICALL FN(setAudio)(JNIEnv *env, jclass c, jint route, jint volume) {
    return sDev ? sDev->set_audio(sDev, route, volume) : -1;
}

/* out = { type, stereo, A, B, C, D } */
JNIEXPORT jint JNICALL FN(readEvent)(JNIEnv *env, jclass c, jintArray out) {
    struct jbr_fm_event e;
    jint v[6];
    int ret, i;

    if (!sDev) return -1;
    ret = sDev->read_event(sDev, &e);
    if (ret <= 0) return ret;
    v[0] = e.type;
    v[1] = e.stereo;
    for (i = 0; i < 4; i++) v[2 + i] = e.rds[i];
    (*env)->SetIntArrayRegion(env, out, 0, 6, v);
    return 1;
}
