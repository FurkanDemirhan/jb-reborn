// jbr [AC213]: libamidi (Android 10). There is no MIDI device to open natively, so every call fails with AMEDIA_ERROR_UNSUPPORTED
// and clears its output pointer; AMidiDevice_fromJava never yields a device.
#include <stddef.h>
#include <sys/types.h>

#define UNSUPPORTED -10002

int AMidiDevice_fromJava(void* env, void* device, void** out) { (void) env; (void) device; if (out) *out = NULL; return UNSUPPORTED; }
int AMidiDevice_release(const void* device) { (void) device; return UNSUPPORTED; }
int AMidiDevice_getType(const void* device) { (void) device; return UNSUPPORTED; }
ssize_t AMidiDevice_getNumInputPorts(const void* device) { (void) device; return UNSUPPORTED; }
ssize_t AMidiDevice_getNumOutputPorts(const void* device) { (void) device; return UNSUPPORTED; }
int AMidiOutputPort_open(const void* device, int port, void** out) { (void) device; (void) port; if (out) *out = NULL; return UNSUPPORTED; }
void AMidiOutputPort_close(const void* port) { (void) port; }
ssize_t AMidiOutputPort_receive() { return UNSUPPORTED; }
int AMidiInputPort_open(const void* device, int port, void** out) { (void) device; (void) port; if (out) *out = NULL; return UNSUPPORTED; }
ssize_t AMidiInputPort_send() { return UNSUPPORTED; }
ssize_t AMidiInputPort_sendWithTimestamp() { return UNSUPPORTED; }
int AMidiInputPort_sendFlush(const void* port) { (void) port; return UNSUPPORTED; }
void AMidiInputPort_close(const void* port) { (void) port; }
