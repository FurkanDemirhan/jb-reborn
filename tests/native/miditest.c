// jbr [AC237]: libamidi through its public NDK functions, for Ac237Tests.testVirtualDevice (echo device).
#include <jni.h>
#include <stdint.h>
#include <string.h>
#include <sys/types.h>
#include <unistd.h>

typedef struct AMidiDevice AMidiDevice;
typedef struct AMidiPort Port;
int AMidiDevice_fromJava(JNIEnv*, jobject, AMidiDevice**);
int AMidiDevice_release(const AMidiDevice*);
int32_t AMidiDevice_getType(const AMidiDevice*);
ssize_t AMidiDevice_getNumInputPorts(const AMidiDevice*);
ssize_t AMidiDevice_getNumOutputPorts(const AMidiDevice*);
int AMidiOutputPort_open(const AMidiDevice*, int32_t, Port**);
void AMidiOutputPort_close(const Port*);
ssize_t AMidiOutputPort_receive(const Port*, int32_t*, uint8_t*, size_t, size_t*, int64_t*);
int AMidiInputPort_open(const AMidiDevice*, int32_t, Port**);
void AMidiInputPort_close(const Port*);
ssize_t AMidiInputPort_sendWithTimestamp(const Port*, const uint8_t*, size_t, int64_t);
int AMidiInputPort_sendFlush(const Port*);

#define CHECK(c) if (!(c)) return (*env)->NewStringUTF(env, "failed: " #c)

JNIEXPORT jstring JNICALL Java_com_jbr_selftest_tests_Ac237Tests_amidiEcho(JNIEnv* env, jclass c, jobject jdevice) {
    AMidiDevice* d = NULL;
    AMidiDevice* second = NULL;
    Port* in = NULL;
    Port* out = NULL;
    uint8_t note[3] = { 0x90, 64, 1 }, got[16];
    int32_t opcode = 0;
    size_t n = 0;
    int64_t time = 0;
    int i;
    ssize_t r = 0;
    (void) c;
    CHECK(AMidiDevice_fromJava(env, jdevice, &d) == 0);
    CHECK(AMidiDevice_fromJava(env, jdevice, &second) != 0);
    CHECK(AMidiDevice_getType(d) == 2);
    CHECK(AMidiDevice_getNumInputPorts(d) == 1 && AMidiDevice_getNumOutputPorts(d) == 1);
    CHECK(AMidiInputPort_open(d, 0, &in) == 0);
    CHECK(AMidiOutputPort_open(d, 0, &out) == 0);
    CHECK(AMidiOutputPort_receive(out, &opcode, got, sizeof(got), &n, &time) == 0);
    CHECK(AMidiInputPort_sendWithTimestamp(in, note, 3, 5678) == 3);
    for (i = 0; i < 500 && (r = AMidiOutputPort_receive(out, &opcode, got, sizeof(got), &n, &time)) == 0; i++) {
        usleep(10000);
    }
    CHECK(r == 1 && opcode == 1 && n == 3 && memcmp(got, note, 3) == 0 && time == 5678);
    CHECK(AMidiInputPort_sendFlush(in) == 0);
    AMidiInputPort_close(in);
    AMidiOutputPort_close(out);
    CHECK(AMidiDevice_release(d) == 0);
    return (*env)->NewStringUTF(env, "ok");
}
