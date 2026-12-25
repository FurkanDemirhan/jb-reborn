/* jbr [libc compat, API 21-29]: system call wrappers that the 4.2.2 libc lacks (ARM EABI numbers; the 3.4 kernel of the S3 mini VE has them all except getrandom). */
#define _GNU_SOURCE
#include <errno.h>
#include <fcntl.h>
#include <poll.h>
#include <signal.h>
#include <stdarg.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <sys/resource.h>
#include <sys/socket.h>
#include <sys/stat.h>
#include <sys/statfs.h>
#include <sys/time.h>
#include <sys/types.h>
#include <sys/uio.h>
#include <sys/wait.h>
#include <time.h>
#include <unistd.h>
#include <pthread.h>
#include <stdio.h>
#include <sys/mman.h>
#include <termios.h>
#include <sys/ioctl.h>

extern long syscall(long, ...);
typedef long long jbr_off64_t;
#define LO(x) ((unsigned) (x))
#define HI(x) ((unsigned) ((unsigned long long) (x) >> 32))
#define SYSRET(r) do { long _r = (long) (r); return _r; } while (0)
static long jbr_ret(long r) { return r; }   /* 4.2.2 syscall() already maps -errno to errno / -1 */

int accept4(int fd, struct sockaddr* a, socklen_t* l, int flags) { return syscall(366, fd, a, l, flags); }
int dup3(int o, int n, int flags) { return syscall(358, o, n, flags); }
/* the kernel reads sigsetsize (8) bytes: widen bionic's 32-bit sigset_t into a 64-bit local first (the caller's object is only 4 bytes) */
static const void* jbr_ss64(unsigned long long* out, const sigset_t* in) { if (!in) return 0; *out = 0; memcpy(out, in, sizeof(sigset_t)); return out; }
int epoll_pwait(int fd, void* ev, int max, int timeout, const sigset_t* ss) { unsigned long long m; return syscall(346, fd, ev, max, timeout, jbr_ss64(&m, ss), 8); }
int ppoll(struct pollfd* f, nfds_t n, const struct timespec* t, const sigset_t* ss) { unsigned long long m; return syscall(336, f, n, t, jbr_ss64(&m, ss), 8); }
int pselect64(int n, void* r, void* w, void* e, const struct timespec* t, const void* sm) { return syscall(335, n, r, w, e, t, sm); }
ssize_t preadv(int fd, const struct iovec* v, int c, off_t off) { return syscall(361, fd, v, c, LO(off), (unsigned) ((long long) off >> 32)); }
ssize_t pwritev(int fd, const struct iovec* v, int c, off_t off) { return syscall(362, fd, v, c, LO(off), (unsigned) ((long long) off >> 32)); }
ssize_t preadv64(int fd, const struct iovec* v, int c, jbr_off64_t off) { return syscall(361, fd, v, c, LO(off), HI(off)); }
ssize_t pwritev64(int fd, const struct iovec* v, int c, jbr_off64_t off) { return syscall(362, fd, v, c, LO(off), HI(off)); }
int recvmmsg(int fd, void* msgs, unsigned vlen, unsigned flags, struct timespec* t) { return syscall(365, fd, msgs, vlen, flags, t); }
int sendmmsg(int fd, void* msgs, unsigned vlen, unsigned flags) { return syscall(374, fd, msgs, vlen, flags); }
int setns(int fd, int nstype) { return syscall(375, fd, nstype); }
int syncfs(int fd) { return syscall(373, fd); }
int sync_file_range(int fd, jbr_off64_t off, jbr_off64_t n, unsigned flags) { return syscall(341, fd, flags, LO(off), HI(off), LO(n), HI(n)); }
int signalfd(int fd, const sigset_t* m, int flags) { return syscall(355, fd, m, 8, flags); }
int signalfd64(int fd, const sigset_t* m, int flags) { return signalfd(fd, m, flags); }
int fallocate(int fd, int mode, off_t off, off_t len) { return syscall(352, fd, mode, LO(off), (unsigned) ((long long) off >> 32), LO(len), (unsigned) ((long long) len >> 32)); }
int fallocate64(int fd, int mode, jbr_off64_t off, jbr_off64_t len) { return syscall(352, fd, mode, LO(off), HI(off), LO(len), HI(len)); }
int posix_fallocate(int fd, off_t off, off_t len) { int r = fallocate(fd, 0, off, len); return r < 0 ? errno : 0; }
int posix_fallocate64(int fd, jbr_off64_t off, jbr_off64_t len) { int r = fallocate64(fd, 0, off, len); return r < 0 ? errno : 0; }
int posix_fadvise(int fd, off_t off, off_t len, int advice) { int r = syscall(270, fd, advice, LO(off), (unsigned) ((long long) off >> 32), LO(len), (unsigned) ((long long) len >> 32)); return r < 0 ? errno : 0; }
int posix_fadvise64(int fd, jbr_off64_t off, jbr_off64_t len, int advice) { int r = syscall(270, fd, advice, LO(off), HI(off), LO(len), HI(len)); return r < 0 ? errno : 0; }
int posix_madvise(void* a, size_t l, int advice) { int r = madvise(a, l, advice); return r < 0 ? errno : 0; }
int getrandom_sys(void* b, size_t n, unsigned flags) { return syscall(384, b, n, flags); }
ssize_t getrandom(void* b, size_t n, unsigned flags) {
    long r = syscall(384, b, n, flags);
    if (r >= 0 || errno != ENOSYS) return r;
    int fd = open("/dev/urandom", O_RDONLY | O_CLOEXEC); if (fd < 0) return -1;
    ssize_t g = read(fd, b, n); int e = errno; close(fd); errno = e; return g;
}
int getentropy(void* b, size_t n) { if (n > 256) { errno = EIO; return -1; } return getrandom(b, n, 0) == (ssize_t) n ? 0 : -1; }
int prlimit64(pid_t pid, int res, const struct rlimit* n, struct rlimit* o) {
    if (pid == 0 || pid == getpid()) { if (o && getrlimit(res, o) < 0) return -1; if (n) return setrlimit(res, n); return 0; }
    errno = EPERM; return -1;
}
int prlimit(pid_t pid, int res, const struct rlimit* n, struct rlimit* o) { return prlimit64(pid, res, n, o); }
int getrlimit64(int res, struct rlimit* r) { return getrlimit(res, r); }
int setrlimit64(int res, const struct rlimit* r) { return setrlimit(res, r); }
ssize_t process_vm_readv(pid_t p, const struct iovec* l, unsigned long ln, const struct iovec* r, unsigned long rn, unsigned long f) { return syscall(376, p, l, ln, r, rn, f); }
ssize_t process_vm_writev(pid_t p, const struct iovec* l, unsigned long ln, const struct iovec* r, unsigned long rn, unsigned long f) { return syscall(377, p, l, ln, r, rn, f); }
int clock_adjtime(clockid_t c, void* t) { return syscall(372, c, t); }
int adjtimex(void* t) { return syscall(124, t); }
int splice_sys(void) { return 0; }
ssize_t splice(int in, jbr_off64_t* io, int out, jbr_off64_t* oo, size_t len, unsigned flags) { return syscall(340, in, io, out, oo, len, flags); }
ssize_t tee(int in, int out, size_t len, unsigned flags) { return syscall(342, in, out, len, flags); }
ssize_t vmsplice(int fd, const struct iovec* v, unsigned long n, unsigned flags) { return syscall(343, fd, v, n, flags); }
int timerfd_gettime(int fd, void* cur) { return syscall(351, fd, cur); }
int sigqueue(pid_t pid, int sig, const union sigval v) {
    struct { int si_signo, si_errno, si_code; int pid, uid; union sigval val; int pad[26]; } si;
    memset(&si, 0, sizeof(si)); si.si_signo = sig; si.si_code = -1 /* SI_QUEUE */; si.pid = getpid(); si.uid = getuid(); si.val = v;
    return syscall(178, pid, sig, &si);
}
int sigtimedwait(const sigset_t* s, void* info, const struct timespec* t) { return syscall(177, s, info, t, 8); }
int sigwaitinfo(const sigset_t* s, void* info) { unsigned long long m; return syscall(177, jbr_ss64(&m, s), info, NULL, 8); }
int sigtimedwait64(const sigset_t* s, void* info, const struct timespec* t) { return sigtimedwait(s, info, t); }
int sigwaitinfo64(const sigset_t* s, void* info) { return sigwaitinfo(s, info); }
int sigwait64(const sigset_t* s, int* sig) { int r = sigwaitinfo(s, NULL); if (r < 0) return errno; *sig = r; return 0; }
int sigpending64(sigset_t* s) { return sigpending(s); }
int sigsuspend64(const sigset_t* s) { return sigsuspend(s); }
int sigprocmask64(int how, const sigset_t* s, sigset_t* o) { return sigprocmask(how, s, o); }
int pthread_sigmask64(int how, const sigset_t* s, sigset_t* o) { return pthread_sigmask(how, s, o); }
int sigaction64(int sig, const struct sigaction* n, struct sigaction* o) { return sigaction(sig, n, o); }
int sigaddset64(sigset_t* s, int n) { return sigaddset(s, n); }
int sigdelset64(sigset_t* s, int n) { return sigdelset(s, n); }
int sigemptyset64(sigset_t* s) { return sigemptyset(s); }
int sigfillset64(sigset_t* s) { return sigfillset(s); }
int sigismember64(const sigset_t* s, int n) { return sigismember(s, n); }
int sighold(int sig) { sigset_t s; sigemptyset(&s); sigaddset(&s, sig); return sigprocmask(SIG_BLOCK, &s, NULL); }
int sigrelse(int sig) { sigset_t s; sigemptyset(&s); sigaddset(&s, sig); return sigprocmask(SIG_UNBLOCK, &s, NULL); }
int sigignore(int sig) { return bsd_signal(sig, SIG_IGN) == SIG_ERR ? -1 : 0; }
int sigpause(int sig) { sigset_t s; sigprocmask(SIG_SETMASK, NULL, &s); sigdelset(&s, sig); return sigsuspend(&s); }
void (*sigset(int sig, void (*h)(int)))(int) { return bsd_signal(sig, h); }
void (*jbr_signal(int sig, void (*h)(int)))(int) __asm__("signal");
void (*jbr_signal(int sig, void (*h)(int)))(int) { return bsd_signal(sig, h); }
int pthread_sigqueue(pthread_t t, int sig, const union sigval v) { (void) t; return sigqueue(getpid(), sig, v); }
pid_t wait4(pid_t pid, int* st, int opt, struct rusage* ru) { return syscall(114, pid, st, opt, ru); }
int quotactl(int cmd, const char* dev, int id, char* addr) { return syscall(131, cmd, dev, id, addr); }
int swapon(const char* p, int f) { return syscall(87, p, f); }
int swapoff(const char* p) { return syscall(115, p); }
int setfsuid(uid_t u) { return syscall(215, u); }
int setfsgid(gid_t g) { return syscall(216, g); }
int truncate64(const char* p, jbr_off64_t l) { return syscall(193, p, 0, LO(l), HI(l)); }
int linkat(int od, const char* o, int nd, const char* n, int f) { return syscall(330, od, o, nd, n, f); }
int symlinkat(const char* o, int nd, const char* n) { return syscall(331, o, nd, n); }
ssize_t readlinkat(int d, const char* p, char* b, size_t n) { return syscall(332, d, p, b, n); }
int mknodat(int d, const char* p, mode_t m, dev_t dev) { return syscall(324, d, p, m, (unsigned) dev); }
int mkfifoat(int d, const char* p, mode_t m) { return mknodat(d, p, (m & ~S_IFMT) | S_IFIFO, 0); }
int jbr_mkfifo(const char* p, mode_t m) __asm__("mkfifo");
int jbr_mkfifo(const char* p, mode_t m) { return mknodat(AT_FDCWD, p, (m & ~S_IFMT) | S_IFIFO, 0); }
int fstatat64(int d, const char* p, struct stat* s, int f) { return syscall(327, d, p, s, f); }
int statfs64(const char* p, struct statfs* s) { return statfs(p, s); }
int fstatfs64(int fd, struct statfs* s) { return fstatfs(fd, s); }
int futimes(int fd, const struct timeval tv[2]) { char p[64]; snprintf(p, sizeof(p), "/proc/self/fd/%d", fd); return utimes(p, tv); }
int lutimes(const char* p, const struct timeval tv[2]) { return utimes(p, tv); }
int futimesat(int d, const char* p, const struct timeval tv[2]) { (void) d; return utimes(p, tv); }
int open64(const char* p, int flags, ...) { va_list ap; va_start(ap, flags); mode_t m = (flags & O_CREAT) ? va_arg(ap, int) /* jbr [AC213]: mode_t is 16 bit, va_arg(mode_t) traps */ : 0; va_end(ap); return open(p, flags | 0x20000 /* O_LARGEFILE */, m); }
int openat64(int d, const char* p, int flags, ...) { va_list ap; va_start(ap, flags); mode_t m = (flags & O_CREAT) ? va_arg(ap, int) /* jbr [AC213]: mode_t is 16 bit, va_arg(mode_t) traps */ : 0; va_end(ap); return openat(d, p, flags | 0x20000, m); }
int creat64(const char* p, mode_t m) { return open64(p, O_WRONLY | O_CREAT | O_TRUNC, m); }
int lockf(int fd, int cmd, off_t len) {
    struct flock fl; memset(&fl, 0, sizeof(fl)); fl.l_whence = SEEK_CUR; fl.l_start = 0; fl.l_len = len;
    switch (cmd) {
    case 0 /* F_ULOCK */: fl.l_type = F_UNLCK; return fcntl(fd, F_SETLK, &fl);
    case 1 /* F_LOCK */: fl.l_type = F_WRLCK; return fcntl(fd, F_SETLKW, &fl);
    case 2 /* F_TLOCK */: fl.l_type = F_WRLCK; return fcntl(fd, F_SETLK, &fl);
    case 3 /* F_TEST */: fl.l_type = F_WRLCK; if (fcntl(fd, F_GETLK, &fl) < 0) return -1; if (fl.l_type == F_UNLCK || fl.l_pid == getpid()) return 0; errno = EACCES; return -1;
    }
    errno = EINVAL; return -1;
}
int lockf64(int fd, int cmd, jbr_off64_t len) { return lockf(fd, cmd, (off_t) len); }
int jbr_tcgetattr(int fd, struct termios* t) __asm__("tcgetattr");
int jbr_tcgetattr(int fd, struct termios* t) { return ioctl(fd, 0x5401 /* TCGETS */, t); }
int jbr_tcsetattr(int fd, int act, const struct termios* t) __asm__("tcsetattr");
int jbr_tcsetattr(int fd, int act, const struct termios* t) { return ioctl(fd, 0x5402 + act /* TCSETS+act */, t); }
int jbr_tcdrain(int fd) __asm__("tcdrain");
int jbr_tcdrain(int fd) { return ioctl(fd, 0x5409, 1); }
int jbr_tcflow(int fd, int a) __asm__("tcflow");
int jbr_tcflow(int fd, int a) { return ioctl(fd, 0x540A, a); }
int jbr_tcflush(int fd, int q) __asm__("tcflush");
int jbr_tcflush(int fd, int q) { return ioctl(fd, 0x540B, q); }
int jbr_tcsendbreak(int fd, int d) __asm__("tcsendbreak");
int jbr_tcsendbreak(int fd, int d) { (void) d; return ioctl(fd, 0x5409, 0); }
pid_t jbr_tcgetsid(int fd) __asm__("tcgetsid");
pid_t jbr_tcgetsid(int fd) { pid_t s; return ioctl(fd, 0x5429, &s) < 0 ? -1 : s; }
speed_t jbr_cfgetispeed(const struct termios* t) __asm__("cfgetispeed");
speed_t jbr_cfgetispeed(const struct termios* t) { return t->c_cflag & 0x100f; }
speed_t jbr_cfgetospeed(const struct termios* t) __asm__("cfgetospeed");
speed_t jbr_cfgetospeed(const struct termios* t) { return t->c_cflag & 0x100f; }
int jbr_cfsetispeed(struct termios* t, speed_t s) __asm__("cfsetispeed");
int jbr_cfsetispeed(struct termios* t, speed_t s) { t->c_cflag = (t->c_cflag & ~0x100f) | (s & 0x100f); return 0; }
int jbr_cfsetospeed(struct termios* t, speed_t s) __asm__("cfsetospeed");
int jbr_cfsetospeed(struct termios* t, speed_t s) { t->c_cflag = (t->c_cflag & ~0x100f) | (s & 0x100f); return 0; }
int jbr_cfsetspeed(struct termios* t, speed_t s) __asm__("cfsetspeed");
int jbr_cfsetspeed(struct termios* t, speed_t s) { return jbr_cfsetospeed(t, s); }
void jbr_cfmakeraw(struct termios* t) __asm__("cfmakeraw");
void jbr_cfmakeraw(struct termios* t) {
    t->c_iflag &= ~(0x1 | 0x2 | 0x8 | 0x40 | 0x80 | 0x100 | 0x200 | 0x400);   /* IGNBRK BRKINT PARMRK ISTRIP INLCR IGNCR ICRNL IXON */
    t->c_oflag &= ~0x1; t->c_lflag &= ~(0x8 | 0x40 | 0x2 | 0x1 | 0x8000);        /* OPOST ; ECHO ECHONL ICANON ISIG IEXTEN */
    t->c_cflag &= ~(0x30 | 0x100); t->c_cflag |= 0x30;                           /* CSIZE PARENB CS8 */
    t->c_cc[6] = 1; t->c_cc[5] = 0;                                                /* VMIN VTIME */
}
int posix_openpt(int flags) { return open("/dev/ptmx", flags); }
int jbr_grantpt(int fd) __asm__("grantpt");
int jbr_grantpt(int fd) { (void) fd; return 0; }
