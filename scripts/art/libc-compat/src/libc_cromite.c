/* jbr [compat API 24-26]: libc symbols that Chromium 153 imports. __tls_get_addr and __cxa_thread_atexit_impl need the
 * thread structure and live in libc itself (bionic/libc/bionic/jbr_tls.c). */
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>

#define _REALLY_INCLUDE_SYS__SYSTEM_PROPERTIES_H_
#include <sys/_system_properties.h>

size_t __fwrite_chk(const void* buf, size_t size, size_t count, FILE* stream, size_t buf_size) {
    if (size != 0 && count > buf_size / size) {
        abort();   /* FORTIFY: read past the end of |buf| */
    }
    return fwrite(buf, size, count, stream);
}

void __system_property_read_callback(const prop_info* pi,
                                     void (*callback)(void* cookie, const char* name, const char* value, uint32_t serial),
                                     void* cookie) {
    char name[PROP_NAME_MAX], value[PROP_VALUE_MAX];
    __system_property_read(pi, name, value);
    callback(cookie, name, value, pi->serial);
}
