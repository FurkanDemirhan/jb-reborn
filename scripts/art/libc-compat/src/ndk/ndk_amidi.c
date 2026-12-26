// jbr [AC237]: libamidi (NDK 29) over the Java MidiDevice. Android's library talks to the device server over native
// binder, which 4.2.2 has no AIDL compiler for, so ports are opened and closed through two hidden Java methods; the data
// goes over the same SOCK_SEQPACKET socket (packet: type, data, 8 byte timestamp; see MidiPortImpl.java).
#include <jni.h>
#include <poll.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <sys/types.h>
#include <unistd.h>

#define API __attribute__((visibility("default")))
// NdkMediaError.h
#define AMEDIA_OK 0
#define AMEDIA_ERROR_UNKNOWN -10000
#define AMEDIA_ERROR_UNSUPPORTED -10002
#define AMEDIA_ERROR_INVALID_OBJECT -10003
#define AMEDIA_ERROR_INVALID_PARAMETER -10004

#define OPCODE_DATA 1
#define OPCODE_FLUSH 2
#define PACKET_SIZE 1024
#define OVERHEAD 9

typedef struct {
    JavaVM* vm;
    jobject device;     // global reference to the Java MidiDevice
    int32_t type, inputs, outputs;
} AMidiDevice;

enum { CLOSED, IDLE, ACTIVE };

typedef struct {
    int state;
    int fd;
    const AMidiDevice* device;
    jobject token;      // global reference to the port's Binder
} Port;

static JNIEnv* enter(JavaVM* vm, int* attached) {
    JNIEnv* env = NULL;
    *attached = 0;
    if ((*vm)->GetEnv(vm, (void**) &env, JNI_VERSION_1_6) != JNI_OK) {
        if ((*vm)->AttachCurrentThread(vm, &env, NULL) != JNI_OK) return NULL;
        *attached = 1;
    }
    return env;
}

static void leave(JavaVM* vm, int attached) {
    if (attached) (*vm)->DetachCurrentThread(vm);
}

static int failed(JNIEnv* env) {
    if (!(*env)->ExceptionCheck(env)) return 0;
    (*env)->ExceptionDescribe(env);
    (*env)->ExceptionClear(env);
    return 1;
}

static jfieldID handle_field(JNIEnv* env, jobject device) {
    jclass c = (*env)->GetObjectClass(env, device);
    jfieldID f = (*env)->GetFieldID(env, c, "mNativeHandle", "J");
    (*env)->DeleteLocalRef(env, c);
    return f;
}

static int32_t info_int(JNIEnv* env, jobject info, const char* method) {
    jclass c = (*env)->GetObjectClass(env, info);
    int32_t v = (*env)->CallIntMethod(env, info, (*env)->GetMethodID(env, c, method, "()I"));
    (*env)->DeleteLocalRef(env, c);
    return v;
}

API int AMidiDevice_fromJava(JNIEnv* env, jobject midiDevice, AMidiDevice** out) {
    if (out == NULL) return AMEDIA_ERROR_INVALID_PARAMETER;
    *out = NULL;
    if (midiDevice == NULL) return AMEDIA_ERROR_INVALID_OBJECT;
    jfieldID handle = handle_field(env, midiDevice);
    if (failed(env)) return AMEDIA_ERROR_INVALID_OBJECT;
    AMidiDevice* d = calloc(1, sizeof(*d));
    if (d == NULL) return AMEDIA_ERROR_UNKNOWN;
    jclass c = (*env)->GetObjectClass(env, midiDevice);
    jobject info = (*env)->CallObjectMethod(env, midiDevice,
            (*env)->GetMethodID(env, c, "getInfo", "()Landroid/media/midi/MidiDeviceInfo;"));
    d->type = info_int(env, info, "getType");
    d->inputs = info_int(env, info, "getInputPortCount");
    d->outputs = info_int(env, info, "getOutputPortCount");
    (*env)->DeleteLocalRef(env, info);
    (*env)->DeleteLocalRef(env, c);
    (*env)->MonitorEnter(env, midiDevice);
    int busy = (*env)->GetLongField(env, midiDevice, handle) != 0;   // one native client per device
    if (!busy) (*env)->SetLongField(env, midiDevice, handle, (jlong) (intptr_t) d);
    (*env)->MonitorExit(env, midiDevice);
    if (busy || failed(env)) {
        free(d);
        return AMEDIA_ERROR_INVALID_OBJECT;
    }
    (*env)->GetJavaVM(env, &d->vm);
    d->device = (*env)->NewGlobalRef(env, midiDevice);
    *out = d;
    return AMEDIA_OK;
}

API int AMidiDevice_release(const AMidiDevice* d) {
    if (d == NULL) return AMEDIA_ERROR_INVALID_PARAMETER;
    int attached;
    JNIEnv* env = enter(d->vm, &attached);
    if (env == NULL) return AMEDIA_ERROR_UNKNOWN;
    (*env)->SetLongField(env, d->device, handle_field(env, d->device), 0);
    (*env)->DeleteGlobalRef(env, d->device);
    leave(d->vm, attached);
    free((void*) d);
    return AMEDIA_OK;
}

API int32_t AMidiDevice_getType(const AMidiDevice* d) {
    return d == NULL ? AMEDIA_ERROR_INVALID_PARAMETER : d->type;
}

API ssize_t AMidiDevice_getNumInputPorts(const AMidiDevice* d) {
    return d == NULL ? AMEDIA_ERROR_INVALID_PARAMETER : d->inputs;
}

API ssize_t AMidiDevice_getNumOutputPorts(const AMidiDevice* d) {
    return d == NULL ? AMEDIA_ERROR_INVALID_PARAMETER : d->outputs;
}

static int open_port(const AMidiDevice* d, int32_t number, int input, Port** out) {
    if (d == NULL || out == NULL) return AMEDIA_ERROR_INVALID_PARAMETER;
    *out = NULL;
    Port* p = calloc(1, sizeof(*p));
    if (p == NULL) return AMEDIA_ERROR_UNKNOWN;
    int attached;
    JNIEnv* env = enter(d->vm, &attached);
    if (env == NULL) {
        free(p);
        return AMEDIA_ERROR_UNKNOWN;
    }
    (*env)->PushLocalFrame(env, 8);
    jclass binder = (*env)->FindClass(env, "android/os/Binder");
    jobject token = (*env)->NewObject(env, binder, (*env)->GetMethodID(env, binder, "<init>", "()V"));
    jclass c = (*env)->GetObjectClass(env, d->device);
    jmethodID open = (*env)->GetMethodID(env, c, "jbrOpenNativePort", "(Landroid/os/IBinder;IZ)I");
    p->fd = -1;
    if (!failed(env)) p->fd = (*env)->CallIntMethod(env, d->device, open, token, number, (jboolean) input);
    if (failed(env)) p->fd = -1;
    if (p->fd >= 0) p->token = (*env)->NewGlobalRef(env, token);
    (*env)->PopLocalFrame(env, NULL);
    leave(d->vm, attached);
    if (p->fd < 0) {
        free(p);
        return AMEDIA_ERROR_UNKNOWN;
    }
    p->device = d;
    p->state = IDLE;
    *out = p;
    return AMEDIA_OK;
}

static void close_port(Port* p) {
    if (p == NULL) return;
    while (!__sync_bool_compare_and_swap(&p->state, IDLE, CLOSED)) {
        if (p->state == CLOSED) return;
        usleep(1000);   // a receive is in progress; it never blocks
    }
    int attached;
    JNIEnv* env = enter(p->device->vm, &attached);
    if (env != NULL) {
        jclass c = (*env)->GetObjectClass(env, p->device->device);
        (*env)->CallVoidMethod(env, p->device->device,
                (*env)->GetMethodID(env, c, "jbrCloseNativePort", "(Landroid/os/IBinder;)V"), p->token);
        failed(env);
        (*env)->DeleteLocalRef(env, c);
        (*env)->DeleteGlobalRef(env, p->token);
        leave(p->device->vm, attached);
    }
    close(p->fd);
    free(p);
}

API int AMidiOutputPort_open(const AMidiDevice* d, int32_t number, Port** out) {
    return open_port(d, number, 0, out);
}

API void AMidiOutputPort_close(const Port* p) {
    close_port((Port*) p);
}

API ssize_t AMidiOutputPort_receive(const Port* port, int32_t* opcode, uint8_t* buffer, size_t max, size_t* received,
        int64_t* timestamp) {
    Port* p = (Port*) port;
    if (p == NULL || opcode == NULL || buffer == NULL || received == NULL) return AMEDIA_ERROR_INVALID_PARAMETER;
    if (!__sync_bool_compare_and_swap(&p->state, IDLE, ACTIVE)) return AMEDIA_ERROR_UNKNOWN;
    ssize_t result = 0;
    struct pollfd fds = { p->fd, POLLIN, 0 };
    if (poll(&fds, 1, 0) >= 1) {
        uint8_t packet[PACKET_SIZE];
        ssize_t count = read(p->fd, packet, sizeof(packet));
        if (count < 1) {
            result = AMEDIA_ERROR_UNKNOWN;
        } else {
            size_t n = 0;
            *opcode = packet[0];
            if (packet[0] == OPCODE_DATA && count >= OVERHEAD) {
                n = count - OVERHEAD;
                if (n > max) n = max;
                memcpy(buffer, packet + 1, n);
                if (timestamp != NULL) memcpy(timestamp, packet + count - 8, 8);
            }
            *received = n;
            result = 1;
        }
    }
    __sync_lock_test_and_set(&p->state, IDLE);
    return result;
}

API int AMidiInputPort_open(const AMidiDevice* d, int32_t number, Port** out) {
    return open_port(d, number, 1, out);
}

API void AMidiInputPort_close(const Port* p) {
    close_port((Port*) p);
}

API ssize_t AMidiInputPort_sendWithTimestamp(const Port* p, const uint8_t* data, size_t length, int64_t timestamp) {
    if (p == NULL || data == NULL) return AMEDIA_ERROR_INVALID_PARAMETER;
    uint8_t packet[PACKET_SIZE];
    size_t sent = 0;
    while (sent < length) {
        size_t n = length - sent;
        if (n > PACKET_SIZE - OVERHEAD) n = PACKET_SIZE - OVERHEAD;
        packet[0] = OPCODE_DATA;
        memcpy(packet + 1, data + sent, n);
        memcpy(packet + 1 + n, &timestamp, 8);
        if (write(p->fd, packet, n + OVERHEAD) != (ssize_t) (n + OVERHEAD)) break;
        sent += n;
    }
    return sent;
}

API ssize_t AMidiInputPort_send(const Port* p, const uint8_t* data, size_t length) {
    return AMidiInputPort_sendWithTimestamp(p, data, length, 0);
}

API int AMidiInputPort_sendFlush(const Port* p) {
    if (p == NULL) return AMEDIA_ERROR_INVALID_PARAMETER;
    uint8_t op = OPCODE_FLUSH;
    return write(p->fd, &op, 1) == 1 ? AMEDIA_OK : AMEDIA_ERROR_UNSUPPORTED;
}
