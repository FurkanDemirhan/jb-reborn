# bug-hunter — ok

Three real hazards: fesetenv/feupdateenv dereference the FE_DFL_ENV sentinel and crash; dl_iterate_phdr hands the first callback a NULL dlpi_name (the fake libdl_info soinfo); and the non-64 signal wrappers pass sigsetsize 8 to the kernel while bionic's sigset_t is 32-bit, so the kernel reads 4 bytes past the caller's set. The rest are lower-impact semantic mismatches (sigaction64 layout, AAudio string stubs, wcsto* truncation, iconv laxness, path-time functions).

## IMPORTANT [F1] scripts/art/libc-compat/src/libm_compat.c:151
`int fesetenv(const jbr_fenv_t* e) { jbr_wr(e->__cw); return 0; }`
- fact: e is a caller-supplied pointer and is dereferenced unconditionally; nothing special-cases the default-environment sentinel.
- why: Restoring the default environment is the normal way to leave a math routine, so this is hit by any app that uses <fenv.h> at all.
- impact: process crash (app or any preloaded NDK lib) on a common fenv call (confidence 0.75, trap None)
```
sketch:
int fesetenv(const jbr_fenv_t* e) {
    if (e == FE_DFL_ENV) { jbr_wr(0); return 0; }   /* FPSCR reset value */
    jbr_wr(e->__cw);
    return 0;
}
int feupdateenv(const jbr_fenv_t* e) {
    uint32_t f = jbr_rd() & 0x1f;
    if (e == FE_DFL_ENV) jbr_wr(0); else jbr_wr(e->__cw);
    jbr_wr(jbr_rd() | f);
    return 0;
}
```
- verify: grep -n 'FE_DFL_ENV' ref/android-10/bionic/libc/include/fenv.h

## IMPORTANT [F2] aosp-4.2.2/bionic/linker/linker.cpp:379
`dl_info.dlpi_name = si->linkmap.l_name;`
- fact: The loop starts at solist (line 376); the first element is libdl_info, whose linkmap is zero-initialised (dlfcn.c:274), so l_name is NULL. l_addr is also 0.
- why: This became reachable on ARM only because jbr enabled dl_iterate_phdr for all architectures (#if 1 at line 367).
- impact: native crash in any app whose native library iterates program headers (confidence 0.75, trap None)
```
sketch:
for (soinfo* si = solist; si != NULL; si = si->next) {
    if (si == &libdl_info) continue;   /* A10 never reports the linker's fake soinfo */
    ...
}
```
- verify: grep -n 'libdl_info = ' aosp-4.2.2/bionic/linker/dlfcn.c  # linkmap not initialised

## IMPORTANT [F3] scripts/art/libc-compat/src/libc_sys.c:37
`int ppoll(struct pollfd* f, nfds_t n, const struct timespec* t, const sigset_t* ss) { return syscall(336, f, n, t, ss, 8); }`
- fact: The raw kernel syscall is given sigsetsize 8 while the parameter type is bionic's 32-bit sigset_t (bionic has a separate sigset64_t and *64 functions precisely because sigset_t is 32 bits on 32-bit ABIs).
- why: The sigsetsize argument must match the kernel's 64-bit set, not the size of the pointer's object.
- impact: wrong signal mask during ppoll/epoll_pwait/sigwait in apps that pass a mask; 4-byte stack over-read (confidence 0.7, trap None)
```
sketch:
static const unsigned long long* jbr_set64(unsigned long long* out, const sigset_t* in) {
    *out = 0;
    if (in) memcpy(out, in, sizeof(*in));   /* 4-byte bionic sigset_t */
    return in ? out : NULL;
}
int ppoll(struct pollfd* f, nfds_t n, const struct timespec* t, const sigset_t* ss) {
    unsigned long long s64;
    return syscall(336, f, n, t, jbr_set64(&s64, ss), 8);
}
```
- verify: grep -n 'sigset64_t\|typedef.*sigset_t' ref/android-10/bionic/libc/include/signal.h

## MINOR [F4] scripts/art/libc-compat/src/libc_sys.c:95
`int sigaction64(int sig, const struct sigaction* n, struct sigaction* o) { return sigaction(sig, n, o); }`
- fact: The *64 entry point is declared with the 32-bit struct sigaction (4-byte sa_mask) and forwards the caller's object straight to it.
- why: Layout of the two structs differs by the mask width, and the shim treats the 64-bit object as the 32-bit one.
- impact: apps using the API 28+ *64 signal calls (rare) get a crash or a wrong mask (confidence 0.55, trap None)
```
sketch:
/* 4.2.2 struct sigaction: handler, sigset_t(4), flags, restorer */
int sigaction64(int sig, const struct sigaction64* n, struct sigaction64* o) {
    struct sigaction n32, o32;
    if (n) { memset(&n32, 0, sizeof(n32)); n32.sa_handler = n->sa_handler;
             memcpy(&n32.sa_mask, &n->sa_mask, sizeof(n32.sa_mask));
             n32.sa_flags = n->sa_flags; n32.sa_restorer = n->sa_restorer; }
    int r = sigaction(sig, n ? &n32 : NULL, o ? &o32 : NULL);
    if (o && r == 0) { memset(o, 0, sizeof(*o)); o->sa_handler = o32.sa_handler;
             memcpy(&o->sa_mask, &o32.sa_mask, sizeof(o32.sa_mask));
             o->sa_flags = o32.sa_flags; o->sa_restorer = o32.sa_restorer; }
    return r;
}
```
- verify: grep -n 'struct sigaction64' -A8 ref/android-10/bionic/libc/include/signal.h

## MINOR [F5] scripts/art/libc-compat/src/ndk/ndk_aaudio.c:2
`int AAudio_convertResultToText() { return -898; }`
- fact: Android 10 declares const char* AAudio_convertResultToText(aaudio_result_t); the stub returns the int -898.
- why: A pure conversion function must not return a non-pointer where a pointer is expected.
- impact: crash in apps that log AAudio results; AAudio is unusable anyway on 4.2.2 (confidence 0.7, trap None)
```
sketch:
const char* AAudio_convertResultToText(int code) { (void) code; return "AAudio unsupported"; }
long long AAudioStream_getFramesWritten() { return 0; }
long long AAudioStream_getFramesRead() { return 0; }
```
- verify: grep -rn 'AAudio_convertResultToText' ref/android-10/ndk/ 2>/dev/null || grep -n 'AAudio_convertResultToText' ref/android-10/frameworks/av/media/libaaudio/include/AAudio.h

## MINOR [F6] aosp-4.2.2/bionic/linker/linker.cpp:591
`for(i=0; i<si->nchain; i++) {`
- fact: nchain is only filled from DT_HASH (line 1514); a library that ships only DT_GNU_HASH leaves it 0, and the loop then never runs.
- why: The GNU-hash support added the lookup path but not the symbol-count path used by soinfo_find_symbol.
- impact: loss of symbol names in native backtraces for GNU-hash-only libraries (confidence 0.8, trap None)
```
sketch:
/* remember a symbol count when parsing dynamic:
   DT_HASH -> nchain; DT_GNU_HASH -> walk buckets/chains once and keep max index+1 */
unsigned sym_count = si->nchain;
if (!sym_count && si->gnu_bucket) {
    for (unsigned b = 0; b < si->gnu_nbucket; b++) {
        unsigned n = si->gnu_bucket[b];
        if (n < si->gnu_symndx) continue;
        while (!(si->gnu_chain[n] & 1)) n++;
        if (n + 1 > sym_count) sym_count = n + 1;
    }
}
for (i = 0; i < sym_count; i++) {
```
- verify: arm-linux-androideabi-readelf -d <a GNU-hash-only lib in the corpus>  # no DT_HASH

## MINOR [F7] scripts/art/libc-compat/src/libc_pthread.c:60
`if (!pthread_equal(t, pthread_self())) { if (len) buf[0] = 0; return 0; }`
- fact: For any thread other than the caller the function reports success with an empty name instead of reading /proc/self/task/<tid>/comm.
- why: The thread id is obtainable (pthread_gettid_np exists in A10) so the local-only shortcut is a stub, not a hardware limit.
- impact: wrong diagnostics/thread-name logic in apps (confidence 0.7, trap None)
```
sketch:
/* use the A10 path for every thread: read /proc/self/task/<tid>/comm */
int pthread_getname_np(pthread_t t, char* buf, size_t len) {
    pid_t tid = jbr_tid_of(t);            /* self -> gettid(), else the stored tid */
    if (tid <= 0) return ESRCH;
    ... open/read/close as below ...
}
```
- verify: grep -n 'pthread_getname_np' ref/android-10/bionic/libc/bionic/pthread_gettid_np.cpp ref/android-10/bionic/libc/bionic/pthread_getname_np.cpp

## MINOR [F8] scripts/art/libc-compat/src/libc_locale.c:24
`char buf[128], *end; jbr_narrow(s, buf, sizeof(buf)); long long v = strtoll(buf, &end, b);`
- fact: The wide string is narrowed into a 128-byte buffer and parsing stops at the first non-ASCII wchar.
- why: The comment justifies the ASCII stop, but the 127-char truncation is an unreported limit.
- impact: silently wrong numbers for long or non-ASCII wide strings (confidence 0.8, trap None)
```
sketch:
/* parse directly with the wide function when it exists, else use a heap buffer */
long long wcstoll(const wchar_t* s, wchar_t** e, int b) {
    size_t n = wcslen(s);
    char* buf = malloc(n + 1);
    if (!buf) { errno = ENOMEM; return 0; }
    char* end; long long v = strtoll(jbr_narrow_all(s, buf), &end, b);
    if (e) *e = (wchar_t*) s + (end - buf);
    free(buf); return v;
}
```
- verify: grep -n 'wcstoll' ref/android-10/bionic/libc/upstream-freebsd/lib/libc/locale/wcstoll.c

## MINOR [F9] scripts/art/libc-compat/src/libc_iconv.c:38
`unsigned c = p[0]; int len = c < 0x80 ? 1 : (c >> 5) == 6 ? 2 : (c >> 4) == 14 ? 3 : (c >> 3) == 30 ? 4 : 0; if (!len) return -1;`
- fact: UTF-8 decoding never checks for overlong forms, surrogate code points or values above U+10FFFF.
- why: Encoding validation is the pure-function part of iconv; a lenient decoder changes observable results.
- impact: invalid UTF-8 accepted; app-visible difference vs Android 10 (confidence 0.7, trap None)
```
sketch:
/* after the continuation-byte loop */
if ((len == 2 && v < 0x80) || (len == 3 && v < 0x800) ||
    (len == 4 && v < 0x10000) || v > 0x10ffff ||
    (v >= 0xd800 && v <= 0xdfff)) return -1;
*cp = v; return len;
```
- verify: printf '\300\200' | iconv -f UTF-8 -t UTF-16LE  # errors on A10, not here

## MINOR [F10] scripts/art/libc-compat/src/libc_sys.c:128
`int futimesat(int d, const char* p, const struct timeval tv[2]) { (void) d; return utimes(p, tv); }`
- fact: The directory fd d is discarded and the path is resolved against the cwd.
- why: Android 10 implements it with utimensat(d, p, ..., 0).
- impact: wrong file modified (confidence 0.85, trap None)
```
sketch:
int futimesat(int d, const char* p, const struct timeval tv[2]) {
    if (tv == NULL) return utimensat(d, p, NULL, 0) < 0 ? -1 : 0;
    struct timespec ts[2];
    ts[0].tv_sec = tv[0].tv_sec; ts[0].tv_nsec = tv[0].tv_usec * 1000;
    ts[1].tv_sec = tv[1].tv_sec; ts[1].tv_nsec = tv[1].tv_usec * 1000;
    return utimensat(d, p, ts, 0);
}
```
- verify: grep -n 'futimesat' ref/android-10/bionic/libc/bionic/futimesat.cpp

## MINOR [F11] scripts/art/libc-compat/src/libc_sys.c:127
`int lutimes(const char* p, const struct timeval tv[2]) { return utimes(p, tv); }`
- fact: utimes follows symlinks; lutimes must not.
- why: Android 10 uses utimensat(AT_FDCWD, path, ts, AT_SYMLINK_NOFOLLOW).
- impact: wrong file modified (confidence 0.85, trap None)
```
sketch:
int lutimes(const char* p, const struct timeval tv[2]) {
    struct timespec ts[2];
    if (tv) { ts[0].tv_sec = tv[0].tv_sec; ts[0].tv_nsec = tv[0].tv_usec * 1000;
              ts[1].tv_sec = tv[1].tv_sec; ts[1].tv_nsec = tv[1].tv_usec * 1000; }
    return utimensat(AT_FDCWD, p, tv ? ts : NULL, AT_SYMLINK_NOFOLLOW);
}
```
- verify: grep -n 'lutimes' ref/android-10/bionic/libc/bionic/utimes.cpp

### observations
- soinfo_unload writes si->refcount = 0 after soinfo_free(si) (linker.cpp:967-968) - pre-existing AOSP use-after-free, not a jbr change.
- getentropy (libc_sys.c:64) returns -1 with errno unset when getrandom returns a short read.
- pthread_barrier_wait (libc_pthread.c:26) returns -1 as the serial-thread value; check bionic's PTHREAD_BARRIER_SERIAL_THREAD (may be 1).
- stub_liblog.c __android_log_is_loggable returns -22 (truthy), so everything still logs instead of being filtered.
- ndk stub functions are declared with empty parameter lists (int f() {...}) - C linkage makes the symbols work but there is no prototype checking at build time.
- fmemopen in append mode installs a read function, unlike C11's 'a' mode.

### questions
- Is posix_spawn_file_actions_t / posix_spawnattr_t really a single pointer in the Android 10 headers the corpus compiles against (libc_spawn_ipc.c assumes so)?
- Which shared library gets ndk_nativewindow_fwd.c vs ndk/ndk_nativewindow.c and stub_libandroid.c? They define the same AHardwareBuffer_* and ANativeWindow_toSurface symbols.
- statfs64/fstatfs64 (libc_sys.c:124-125) pass the caller's Android 10 struct statfs64 to 4.2.2's struct statfs - is the field layout known to match?
- ppoll64 and epoll_pwait64 are exported by Android 10 but not provided here; apps calling them fail to load.

### needs
- ref/android-10/bionic/libc/include/signal.h (sigset_t, sigset64_t, struct sigaction64)
- ref/android-10/bionic/libc/include/fenv.h (FE_DFL_ENV)
- ref/android-10/bionic/libc/include/spawn.h
- ref/android-10/bionic/libc/include/sys/statfs.h
- ref/android-10/bionic/libc/include/pthread.h (PTHREAD_BARRIER_SERIAL_THREAD)
- aosp-4.2.2/bionic/libdl/libdl.c
- the build scripts that group the libc-compat sources into libjbrdlext / the NDK stub libraries
