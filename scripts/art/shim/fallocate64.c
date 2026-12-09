/* jbr [ART R5a]: libjavacore's Posix_posix_fallocate needs this (absent in 4.2.2 bionic) */
#include <sys/types.h>
#include <sys/syscall.h>
#include <errno.h>
/* 4.2.2 bionic has no posix_fallocate; use the fallocate syscall (ARM EABI: fd, mode, offset(lo,hi aligned), len(lo,hi)), else report unsupported */
int posix_fallocate64(int fd, off64_t offset, off64_t len) {
#ifdef __NR_fallocate
    long r = syscall(__NR_fallocate, fd, 0, 0, (unsigned)offset, (unsigned)(offset >> 32), (unsigned)len, (unsigned)(len >> 32));
    return r == 0 ? 0 : errno;
#else
    return EOPNOTSUPP;
#endif
}
void* __dso_handle = 0;   /* no crtbegin_so in this private build (atexit registrations never unregistered) */
#include <netdb.h>
#include <stdlib.h>
#include <string.h>
/* 5.x netd / linker entry points that libjavacore (5.1) and libart reference; 4.2.2 has no per-network DNS and no namespaces */
int android_getaddrinfofornet(const char* hostname, const char* servname, const struct addrinfo* hints, unsigned netid, unsigned mark, struct addrinfo** res) {
    (void)netid; (void)mark;
    return getaddrinfo(hostname, servname, hints, res);
}
void android_get_LD_LIBRARY_PATH(char* buffer, size_t buffer_size) {
    const char* p = getenv("LD_LIBRARY_PATH");
    if (!p) p = "";
    strncpy(buffer, p, buffer_size - 1);
    buffer[buffer_size - 1] = 0;
}
#include <pwd.h>
/* 4.2.2 bionic's getpwuid_r/getpwnam_r crash (snprintf on a NULL buffer): libcore_io_Posix.cpp is compiled with -Dgetpw{uid,nam}_r=jbr_getpw{uid,nam}_r,
 * implemented on top of the (static-buffer) getpwuid/getpwnam, which work for the Android system ids. */
static int jbr_pw_copy(struct passwd* src, struct passwd* pwd, char* buf, size_t len, struct passwd** result) {
    *result = 0;
    if (!src) return 0;
    const char* f[4] = { src->pw_name ? src->pw_name : "", src->pw_passwd ? src->pw_passwd : "", src->pw_dir ? src->pw_dir : "", src->pw_shell ? src->pw_shell : "" };
    size_t need = 0; int i;
    for (i = 0; i < 4; i++) need += strlen(f[i]) + 1;
    if (need > len) return ERANGE;
    char* p = buf; char* o[4];
    for (i = 0; i < 4; i++) { size_t n = strlen(f[i]) + 1; memcpy(p, f[i], n); o[i] = p; p += n; }
    *pwd = *src; pwd->pw_name = o[0]; pwd->pw_passwd = o[1]; pwd->pw_dir = o[2]; pwd->pw_shell = o[3];
    *result = pwd;
    return 0;
}
int jbr_getpwuid_r(uid_t uid, struct passwd* pwd, char* buf, size_t len, struct passwd** result) { return jbr_pw_copy(getpwuid(uid), pwd, buf, len, result); }
int jbr_getpwnam_r(const char* name, struct passwd* pwd, char* buf, size_t len, struct passwd** result) { return jbr_pw_copy(getpwnam(name), pwd, buf, len, result); }
#include <unistd.h>
/* 4.2.2 bionic sysconf(_SC_GETPW_R_SIZE_MAX) == -1 -> libcore's Passwd helper does `new char[-1]`; give it a sane size (libcore_io_Posix.cpp: -Dsysconf=jbr_sysconf) */
long jbr_sysconf(int name) {
    if (name == _SC_GETPW_R_SIZE_MAX) return 1024;
    return sysconf(name);
}
