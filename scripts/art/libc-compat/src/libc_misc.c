/* jbr [libc compat, API 21-29]: stdlib/string/stdio/time/unistd functions that the 4.2.2 libc lacks. */
#define _GNU_SOURCE
#include <dirent.h>
#include <errno.h>
#include <fcntl.h>
#include <inttypes.h>
#include <limits.h>
#include <pthread.h>
#include <search.h>
#include <stdarg.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/mman.h>
#include <sys/socket.h>
#include <sys/stat.h>
#include <sys/syscall.h>
#include <time.h>
#include <unistd.h>
#include <netinet/in.h>
#include <arpa/inet.h>

extern void _exit(int);

void _Exit(int s) { _exit(s); }
static void (*jbr_qe[32])(void); static int jbr_qen;
int at_quick_exit(void (*f)(void)) { if (jbr_qen >= 32) return -1; jbr_qe[jbr_qen++] = f; return 0; }
void quick_exit(int s) { while (jbr_qen > 0) jbr_qe[--jbr_qen](); _exit(s); }
int jbr_abs(int x) __asm__("abs");
int jbr_abs(int x) { return x < 0 ? -x : x; }
long jbr_labs(long x) __asm__("labs");
long jbr_labs(long x) { return x < 0 ? -x : x; }
long long jbr_llabs(long long x) __asm__("llabs");
long long jbr_llabs(long long x) { return x < 0 ? -x : x; }
intmax_t imaxabs(intmax_t x) { return x < 0 ? -x : x; }
imaxdiv_t imaxdiv(intmax_t n, intmax_t d) { imaxdiv_t r; r.quot = n / d; r.rem = n % d; return r; }
void* aligned_alloc(size_t a, size_t n) { return memalign(a, n); }
void* reallocarray(void* p, size_t n, size_t s) { if (s && n > SIZE_MAX / s) { errno = ENOMEM; return NULL; } return realloc(p, n * s); }
char* strchrnul(const char* s, int c) { while (*s && *s != (char) c) s++; return (char*) s; }
void* mempcpy(void* d, const void* s, size_t n) { return (char*) memcpy(d, s, n) + n; }
void swab(const void* from, void* to, ssize_t n) { const char* f = from; char* t = to; for (; n > 1; n -= 2, f += 2, t += 2) { t[0] = f[1]; t[1] = f[0]; } }
static const char* jbr_progname;
const char* getprogname(void) { if (!jbr_progname) { extern const char* __progname; return __progname ? __progname : ""; } return jbr_progname; }
void setprogname(const char* n) { const char* s = strrchr(n, '/'); jbr_progname = s ? s + 1 : n; }
int timespec_get(struct timespec* ts, int base) { if (base != 1) return 0; return clock_gettime(CLOCK_REALTIME, ts) == 0 ? 1 : 0; }
int rand_r(unsigned* seed) {   /* POSIX.1-2001 sample implementation */
    unsigned next = *seed; int result;
    next *= 1103515245; next += 12345; result = (unsigned) (next / 65536) % 2048;
    next *= 1103515245; next += 12345; result <<= 10; result ^= (unsigned) (next / 65536) % 1024;
    next *= 1103515245; next += 12345; result <<= 10; result ^= (unsigned) (next / 65536) % 1024;
    *seed = next; return result;
}
int get_nprocs_conf(void) { long n = sysconf(_SC_NPROCESSORS_CONF); return n > 0 ? (int) n : 1; }
int get_nprocs(void) { long n = sysconf(_SC_NPROCESSORS_ONLN); return n > 0 ? (int) n : 1; }
long get_phys_pages(void) { return sysconf(_SC_PHYS_PAGES); }
long get_avphys_pages(void) { return sysconf(_SC_AVPHYS_PAGES); }
int getloadavg(double a[], int n) {
    FILE* f = fopen("/proc/loadavg", "r"); double v[3]; if (!f) return -1;
    int k = fscanf(f, "%lf %lf %lf", &v[0], &v[1], &v[2]); fclose(f); if (k < 1) return -1;
    if (n > k) n = k; if (n > 3) n = 3; for (int i = 0; i < n; i++) a[i] = v[i]; return n;
}
int getdomainname(char* n, size_t len) { if (len < 7) { errno = EINVAL; return -1; } strcpy(n, "(none)"); return 0; }
int setdomainname(const char* n, size_t len) { (void) n; (void) len; errno = EPERM; return -1; }
int sethostname(const char* n, size_t len) { return syscall(74, n, len); }
int getlogin_r(char* b, size_t n) { const char* l = getenv("LOGNAME"); if (!l) l = "root"; if (strlen(l) + 1 > n) return ERANGE; strcpy(b, l); return 0; }
char* ctermid(char* s) { static char b[] = "/dev/tty"; if (!s) s = b; strcpy(s, "/dev/tty"); return s; }

/* stdio */
ssize_t getdelim(char** lp, size_t* n, int delim, FILE* fp) {
    if (!lp || !n || !fp) { errno = EINVAL; return -1; }
    if (!*lp || *n == 0) { *n = 128; *lp = malloc(*n); if (!*lp) return -1; }
    size_t i = 0; int c;
    while ((c = getc(fp)) != EOF) {
        if (i + 2 > *n) { size_t m = *n * 2; char* p = realloc(*lp, m); if (!p) return -1; *lp = p; *n = m; }
        (*lp)[i++] = (char) c; if (c == delim) break;
    }
    if (i == 0 && c == EOF) return -1;
    (*lp)[i] = 0; return (ssize_t) i;
}
int vdprintf(int fd, const char* fmt, va_list ap) {
    char stackbuf[512]; va_list cp; va_copy(cp, ap); int n = vsnprintf(stackbuf, sizeof(stackbuf), fmt, cp); va_end(cp);
    if (n < 0) return -1;
    char* b = stackbuf; if ((size_t) n >= sizeof(stackbuf)) { b = malloc(n + 1); if (!b) return -1; vsnprintf(b, n + 1, fmt, ap); }
    int done = 0; while (done < n) { ssize_t w = write(fd, b + done, n - done); if (w < 0) { if (errno == EINTR) continue; done = -1; break; } done += (int) w; }
    if (b != stackbuf) free(b); return done < 0 ? -1 : n;
}
int dprintf(int fd, const char* fmt, ...) { va_list ap; va_start(ap, fmt); int r = vdprintf(fd, fmt, ap); va_end(ap); return r; }
#define UNLOCKED1(ret, name, base, T) ret name(T x) { return base(x); }
int clearerr_unlocked_x(void);
void clearerr_unlocked(FILE* f) { clearerr(f); }
int feof_unlocked(FILE* f) { return feof(f); }
int ferror_unlocked(FILE* f) { return ferror(f); }
int fileno_unlocked(FILE* f) { return fileno(f); }
int fgetc_unlocked(FILE* f) { return fgetc(f); }
int fputc_unlocked(int c, FILE* f) { return fputc(c, f); }
char* fgets_unlocked(char* b, int n, FILE* f) { return fgets(b, n, f); }
int fputs_unlocked(const char* s, FILE* f) { return fputs(s, f); }
size_t fread_unlocked(void* b, size_t s, size_t n, FILE* f) { return fread(b, s, n, f); }
size_t fwrite_unlocked(const void* b, size_t s, size_t n, FILE* f) { return fwrite(b, s, n, f); }
int fflush_unlocked(FILE* f) { return fflush(f); }
void _flushlbf(void) { fflush(NULL); }
FILE* fopen64(const char* p, const char* m) { return fopen(p, m); }
FILE* freopen64(const char* p, const char* m, FILE* f) { return freopen(p, m, f); }
FILE* tmpfile64(void) { return tmpfile(); }
int fseeko64(FILE* f, long long off, int wh) { if (off > 0x7fffffffLL || off < -0x7fffffffLL) { errno = EOVERFLOW; return -1; } return fseeko(f, (off_t) off, wh); }
long long ftello64(FILE* f) { return ftello(f); }
int fgetpos64(FILE* f, fpos_t* p) { return fgetpos(f, p); }
int fsetpos64(FILE* f, const fpos_t* p) { return fsetpos(f, p); }

/* fmemopen / open_memstream through funopen */
struct jbr_mem { char* buf; size_t size, pos, len; int owned, writable; char** outp; size_t* outn; };
static int jbr_mem_read(void* c, char* b, int n) { struct jbr_mem* m = c; size_t left = m->len > m->pos ? m->len - m->pos : 0; if ((size_t) n > left) n = (int) left; memcpy(b, m->buf + m->pos, n); m->pos += n; return n; }
static int jbr_mem_write(void* c, const char* b, int n) {
    struct jbr_mem* m = c;
    if (m->outp) {   /* open_memstream: growable */
        if (m->pos + n + 1 > m->size) { size_t ns = (m->pos + n + 1) * 2; char* p = realloc(m->buf, ns); if (!p) return -1; m->buf = p; m->size = ns; }
        memcpy(m->buf + m->pos, b, n); m->pos += n; if (m->pos > m->len) m->len = m->pos; m->buf[m->len] = 0; *m->outp = m->buf; *m->outn = m->len; return n;
    }
    if (m->pos + n > m->size) n = (int) (m->size - m->pos); if (n <= 0) { errno = ENOSPC; return -1; }
    memcpy(m->buf + m->pos, b, n); m->pos += n; if (m->pos > m->len) m->len = m->pos; if (m->len < m->size) m->buf[m->len] = 0; return n;
}
static fpos_t jbr_mem_seek(void* c, fpos_t off, int wh) {
    struct jbr_mem* m = c; long long np = wh == SEEK_SET ? off : wh == SEEK_CUR ? (long long) m->pos + off : (long long) m->len + off;
    if (np < 0 || (!m->outp && np > (long long) m->size)) { errno = EINVAL; return -1; } m->pos = (size_t) np; return np;
}
static int jbr_mem_close(void* c) { struct jbr_mem* m = c; if (m->owned && !m->outp) free(m->buf); free(m); return 0; }
FILE* fmemopen(void* buf, size_t size, const char* mode) {
    struct jbr_mem* m = calloc(1, sizeof(*m)); if (!m) return NULL;
    if (!buf) { buf = calloc(1, size ? size : 1); if (!buf) { free(m); return NULL; } m->owned = 1; }
    m->buf = buf; m->size = size; m->writable = mode[0] != 'r' || strchr(mode, '+');
    m->len = mode[0] == 'r' ? size : (mode[0] == 'a' ? strnlen(buf, size) : 0); if (mode[0] == 'a') m->pos = m->len; if (mode[0] == 'w' && size) m->buf[0] = 0;
    FILE* f = funopen(m, mode[0] == 'r' || strchr(mode, '+') ? jbr_mem_read : NULL, m->writable ? jbr_mem_write : NULL, jbr_mem_seek, jbr_mem_close);
    if (!f) { if (m->owned) free(m->buf); free(m); } return f;
}
FILE* open_memstream(char** out, size_t* n) {
    struct jbr_mem* m = calloc(1, sizeof(*m)); if (!m) return NULL;
    m->buf = calloc(1, 64); m->size = 64; m->outp = out; m->outn = n; *out = m->buf; *n = 0;
    FILE* f = funopen(m, NULL, jbr_mem_write, jbr_mem_seek, jbr_mem_close); if (!f) { free(m->buf); free(m); } return f;
}

/* files and directories */
static int jbr_mkstemps(char* t, int suffix) {
    size_t len = strlen(t); if (len < (size_t) suffix + 6 || memcmp(t + len - suffix - 6, "XXXXXX", 6)) { errno = EINVAL; return -1; }
    char* x = t + len - suffix - 6; static const char cs[] = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    for (int tries = 0; tries < 100; tries++) {
        unsigned r[6]; for (int i = 0; i < 6; i++) r[i] = (unsigned) rand() ^ (unsigned) getpid() * 2654435761u ^ (unsigned) tries * 40503u;
        for (int i = 0; i < 6; i++) x[i] = cs[r[i] % 62];
        int fd = open(t, O_RDWR | O_CREAT | O_EXCL, 0600); if (fd >= 0 || errno != EEXIST) return fd;
    }
    errno = EEXIST; return -1;
}
int mkstemps(char* t, int suffix) { return jbr_mkstemps(t, suffix); }
int mkostemp(char* t, int flags) { int fd = mkstemp(t); if (fd >= 0 && (flags & O_CLOEXEC)) fcntl(fd, F_SETFD, FD_CLOEXEC); return fd; }
int mkostemp64(char* t, int flags) { return mkostemp(t, flags); }
int mkostemps(char* t, int suffix, int flags) { int fd = jbr_mkstemps(t, suffix); if (fd >= 0 && (flags & O_CLOEXEC)) fcntl(fd, F_SETFD, FD_CLOEXEC); return fd; }
int mkostemps64(char* t, int suffix, int flags) { return mkostemps(t, suffix, flags); }
int mkstemps64(char* t, int suffix) { return jbr_mkstemps(t, suffix); }
int readdir64_r(DIR* d, struct dirent* e, struct dirent** r) { return readdir_r(d, e, r); }
int scandir64(const char* p, struct dirent*** l, int (*f)(const struct dirent*), int (*c)(const struct dirent**, const struct dirent**)) { return scandir(p, l, f, c); }
int alphasort64(const struct dirent** a, const struct dirent** b) { return alphasort(a, b); }
int execvpe(const char* file, char* const argv[], char* const envp[]) {
    extern char** environ; char** saved = environ; environ = (char**) envp; execvp(file, argv); environ = saved; return -1;
}
int fexecve(int fd, char* const argv[], char* const envp[]) { char p[64]; snprintf(p, sizeof(p), "/proc/self/fd/%d", fd); return execve(p, argv, envp); }

/* memory */
int mallopt(int p, int v) { (void) p; (void) v; return 1; }
int malloc_info(int o, FILE* f) { (void) o; fputs("<malloc version=\"jbr-1\"/>\n", f); return 0; }
void malloc_disable(void) {}
void malloc_enable(void) {}
int malloc_iterate(uintptr_t b, size_t s, void (*cb)(uintptr_t, size_t, void*), void* a) { (void) b; (void) s; (void) cb; (void) a; return 0; }
int android_mallopt(int opcode, void* arg, size_t sz) { (void) opcode; (void) arg; (void) sz; return 0; }

/* error(3) */
unsigned error_message_count; int error_one_per_line; void (*error_print_progname)(void);
void error(int status, int errnum, const char* fmt, ...) {
    va_list ap; fflush(stdout);
    if (error_print_progname) error_print_progname(); else fprintf(stderr, "%s: ", getprogname());
    va_start(ap, fmt); vfprintf(stderr, fmt, ap); va_end(ap);
    if (errnum) fprintf(stderr, ": %s", strerror(errnum)); fputc('\n', stderr); error_message_count++; if (status) exit(status);
}
void error_at_line(int status, int errnum, const char* file, unsigned line, const char* fmt, ...) {
    va_list ap; fflush(stdout); fprintf(stderr, "%s:%s:%u: ", getprogname(), file, line);
    va_start(ap, fmt); vfprintf(stderr, fmt, ap); va_end(ap);
    if (errnum) fprintf(stderr, ": %s", strerror(errnum)); fputc('\n', stderr); error_message_count++; if (status) exit(status);
}

/* byte order / inet */
#undef htonl
#undef htons
#undef ntohl
#undef ntohs
uint32_t htonl(uint32_t x) { return __builtin_bswap32(x); }
uint32_t ntohl(uint32_t x) { return __builtin_bswap32(x); }
uint16_t htons(uint16_t x) { return (uint16_t) ((x >> 8) | (x << 8)); }
uint16_t ntohs(uint16_t x) { return (uint16_t) ((x >> 8) | (x << 8)); }
const struct in6_addr jbr_in6addr_any __asm__("in6addr_any") = IN6ADDR_ANY_INIT;
const struct in6_addr jbr_in6addr_loopback __asm__("in6addr_loopback") = IN6ADDR_LOOPBACK_INIT;
in_addr_t inet_lnaof(struct in_addr in) { uint32_t a = ntohl(in.s_addr); return a < 0x80000000u ? a & 0xffffff : a < 0xc0000000u ? a & 0xffff : a & 0xff; }
in_addr_t inet_netof(struct in_addr in) { uint32_t a = ntohl(in.s_addr); return a < 0x80000000u ? a >> 24 : a < 0xc0000000u ? a >> 16 : a >> 8; }
struct in_addr inet_makeaddr(in_addr_t net, in_addr_t host) {
    struct in_addr r; uint32_t a = net < 128 ? (net << 24) | (host & 0xffffff) : net < 65536 ? (net << 16) | (host & 0xffff) : (net << 8) | (host & 0xff);
    r.s_addr = htonl(a); return r;
}
in_addr_t inet_network(const char* s) { struct in_addr a; if (!inet_aton(s, &a)) return (in_addr_t) -1; return ntohl(a.s_addr); }

/* search.h */
void insque(void* e, void* p) { struct q { struct q *n, *p; }* el = e, *pr = p; if (!pr) { el->n = el->p = NULL; return; } el->n = pr->n; el->p = pr; if (pr->n) pr->n->p = el; pr->n = el; }
void remque(void* e) { struct q { struct q *n, *p; }* el = e; if (el->n) el->n->p = el->p; if (el->p) el->p->n = el->n; }
void* lfind(const void* key, const void* base, size_t* n, size_t w, int (*cmp)(const void*, const void*)) { const char* b = base; for (size_t i = 0; i < *n; i++) if (!cmp(key, b + i * w)) return (void*) (b + i * w); return NULL; }
void* lsearch(const void* key, void* base, size_t* n, size_t w, int (*cmp)(const void*, const void*)) { void* r = lfind(key, base, n, w, cmp); if (r) return r; r = memcpy((char*) base + *n * w, key, w); (*n)++; return r; }
typedef struct entry { char* key; void* data; } ENTRY;
typedef enum { FIND, ENTER } ACTION;
struct jbr_h { ENTRY* tab; size_t size, used; };
static struct jbr_h jbr_gh;
static size_t jbr_hash(const char* k) { size_t h = 5381; while (*k) h = h * 33 + (unsigned char) *k++; return h; }
int hcreate_r(size_t n, struct jbr_h* h) { h->size = n < 16 ? 16 : n * 2; h->used = 0; h->tab = calloc(h->size, sizeof(ENTRY)); return h->tab ? 1 : 0; }
void hdestroy_r(struct jbr_h* h) { free(h->tab); h->tab = NULL; h->size = h->used = 0; }
int hsearch_r(ENTRY item, ACTION a, ENTRY** ret, struct jbr_h* h) {
    if (!h->tab) { errno = ESRCH; return 0; }
    size_t i = jbr_hash(item.key) % h->size;
    for (size_t k = 0; k < h->size; k++, i = (i + 1) % h->size) {
        if (!h->tab[i].key) { if (a == FIND) { *ret = NULL; errno = ESRCH; return 0; } if (h->used + 1 >= h->size) { errno = ENOMEM; return 0; } h->tab[i] = item; h->used++; *ret = &h->tab[i]; return 1; }
        if (!strcmp(h->tab[i].key, item.key)) { *ret = &h->tab[i]; return 1; }
    }
    errno = ENOMEM; return 0;
}
int hcreate(size_t n) { return hcreate_r(n, &jbr_gh); }
void hdestroy(void) { hdestroy_r(&jbr_gh); }
ENTRY* hsearch(ENTRY item, ACTION a) { ENTRY* r = NULL; return hsearch_r(item, a, &r, &jbr_gh) ? r : NULL; }
int getsubopt(char** op, char* const* toks, char** vp) {
    char* s = *op; *vp = NULL; if (!*s) return -1;
    char* end = strchr(s, ','); if (end) *end++ = 0; else end = s + strlen(s); *op = end;
    char* eq = strchr(s, '='); if (eq) { *eq++ = 0; *vp = eq; }
    for (int i = 0; toks[i]; i++) if (!strcmp(s, toks[i])) return i;
    if (eq) *--eq = '='; *vp = s; return -1;
}

/* NLS catalogs: not supported (callers fall back to the default message) */
typedef void* jbr_nl_catd;
jbr_nl_catd catopen(const char* n, int f) { (void) n; (void) f; errno = ENOENT; return (jbr_nl_catd) -1; }
char* catgets(jbr_nl_catd c, int s, int m, const char* d) { (void) c; (void) s; (void) m; return (char*) d; }
int catclose(jbr_nl_catd c) { (void) c; return 0; }

/* Android-specific */
int android_get_device_api_level(void) { return 17; }   /* matches Build.VERSION.SDK_INT (no early SDK_INT spoof, docs/04) */
unsigned android_get_application_target_sdk_version(void) { return 17; }
void* dlvsym(void* h, const char* s, const char* v) { (void) v; extern void* dlsym(void*, const char*); return dlsym(h, s); }
uint64_t android_fdsan_create_owner_tag(int type, uint64_t v) { return ((uint64_t) type << 56) | v; }
uint64_t android_fdsan_get_owner_tag(int fd) { (void) fd; return 0; }
const char* android_fdsan_get_tag_type(uint64_t t) { (void) t; return "unknown"; }
uint64_t android_fdsan_get_tag_value(uint64_t t) { return t & 0x00ffffffffffffffULL; }
void android_fdsan_exchange_owner_tag(int fd, uint64_t o, uint64_t n) { (void) fd; (void) o; (void) n; }
int android_fdsan_close_with_tag(int fd, uint64_t t) { (void) t; return close(fd); }
int android_fdsan_get_error_level(void) { return 0; }
int android_fdsan_set_error_level(int l) { (void) l; return 0; }
void* android_fdsan_get_fd_table(void) { return NULL; }
