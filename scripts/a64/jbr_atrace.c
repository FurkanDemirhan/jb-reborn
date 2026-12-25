/* arm64 test target: ART 5.1 calls 5.1 cutils tracing, the image has the 4.2.2 libcutils. These four keep tracing off inside libart. */
#include <stdint.h>
volatile int32_t atrace_is_ready = 1;
uint64_t atrace_enabled_tags = 0;
int atrace_marker_fd = -1;
void atrace_setup(void) {}
