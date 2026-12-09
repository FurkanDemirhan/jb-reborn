/* jbr ART A2 probe: do the kernel/bionic features ART 5.1+ relies on work on this phone (Linux 3.4.5, bionic 4.2.2)?
 * Build as a tiny executable (Android.mk next to it), run as root: adb shell /system/bin/jbr-art-probe. Each line prints PASS/FAIL/INFO. */
#define _GNU_SOURCE
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <errno.h>
#include <unistd.h>
#include <fcntl.h>
#include <signal.h>
#include <setjmp.h>
#include <pthread.h>
#include <time.h>
#include <sched.h>
#include <sys/mman.h>
#include <sys/syscall.h>
#include <sys/resource.h>
#include <sys/ioctl.h>
#include <sys/prctl.h>
#ifndef SYS_futex
#define SYS_futex 240            /* __NR_futex on ARM (bionic 4.2 headers lack the SYS_ alias) */
#endif
#define FUTEX_WAIT 0
#define FUTEX_WAKE 1
#define FUTEX_WAIT_BITSET 9
#define FUTEX_PRIVATE_FLAG 128
#define FUTEX_WAIT_PRIVATE (FUTEX_WAIT | FUTEX_PRIVATE_FLAG)
#define FUTEX_WAKE_PRIVATE (FUTEX_WAKE | FUTEX_PRIVATE_FLAG)
#define FUTEX_BITSET_MATCH_ANY 0xffffffff

#define PASS(n) printf("PASS %s\n", n)
#define FAIL(n, ...) do { printf("FAIL %s: ", n); printf(__VA_ARGS__); printf("\n"); } while (0)

static sigjmp_buf jb;
static void segv(int sig, siginfo_t *si, void *uc) { siglongjmp(jb, 1); }

static void *waker(void *p) { usleep(100000); *(volatile int *)p = 1; syscall(SYS_futex, p, FUTEX_WAKE_PRIVATE, 1, 0, 0, 0); return 0; }

int main(void) {
    /* futex: private wait with timeout + wake + bitset */
    { int f = 0; pthread_t t; struct timespec ts = {1, 0};
      pthread_create(&t, 0, waker, &f);
      long r = syscall(SYS_futex, &f, FUTEX_WAIT_PRIVATE, 0, &ts, 0, 0);
      pthread_join(t, 0);
      if (f == 1 && (r == 0 || errno == EWOULDBLOCK)) PASS("futex WAIT_PRIVATE/WAKE_PRIVATE"); else FAIL("futex", "r=%ld errno=%d", r, errno);
      f = 0; ts.tv_sec = 0; ts.tv_nsec = 50000000;
      r = syscall(SYS_futex, &f, FUTEX_WAIT_BITSET | FUTEX_PRIVATE_FLAG, 0, &ts, 0, FUTEX_BITSET_MATCH_ANY);
      if (r == -1 && errno == ETIMEDOUT) PASS("futex WAIT_BITSET (timeout)"); else FAIL("futex bitset", "r=%ld errno=%d", r, errno); }
    /* sigaltstack + SIGSEGV on a PROT_NONE page, handler resumes elsewhere (ART's implicit null/stack checks use this) */
    { static char alt[16384]; stack_t ss = {alt, 0, sizeof alt}; struct sigaction sa;
      sigaltstack(&ss, 0); memset(&sa, 0, sizeof sa); sa.sa_sigaction = segv; sa.sa_flags = SA_SIGINFO | SA_ONSTACK; sigemptyset(&sa.sa_mask);
      sigaction(SIGSEGV, &sa, 0);
      volatile char *p = mmap(0, 4096, PROT_NONE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
      if (sigsetjmp(jb, 1) == 0) { *p = 1; FAIL("SIGSEGV", "no fault"); } else PASS("SIGSEGV on PROT_NONE + sigaltstack + siglongjmp");
      /* low address fault (null deref) */
      if (sigsetjmp(jb, 1) == 0) { *(volatile int *)16 = 1; FAIL("null deref", "no fault"); } else PASS("SIGSEGV on null+16"); }
    /* mmap / mprotect growth / madvise / mremap */
    { size_t sz = 64 << 20; char *a = mmap(0, sz, PROT_NONE, MAP_PRIVATE | MAP_ANONYMOUS | MAP_NORESERVE, -1, 0);
      if (a == MAP_FAILED) FAIL("mmap 64MB PROT_NONE", "%s", strerror(errno));
      else { int r = mprotect(a, 1 << 20, PROT_READ | PROT_WRITE); a[0] = 1; a[(1 << 20) - 1] = 2;
             int m = madvise(a, 1 << 20, MADV_DONTNEED); char z = a[0];
             void *b = mremap(a, 1 << 20, 2 << 20, MREMAP_MAYMOVE);
             if (r == 0 && m == 0 && z == 0 && b != MAP_FAILED) PASS("mmap NORESERVE + mprotect + madvise(DONTNEED) + mremap"); else FAIL("mmap family", "r=%d m=%d z=%d b=%p", r, m, z, b); } }
    /* huge reserve (ART reserves 256MB+ heaps and a card table) */
    { void *h = mmap(0, 512u << 20, PROT_NONE, MAP_PRIVATE | MAP_ANONYMOUS | MAP_NORESERVE, -1, 0);
      if (h == MAP_FAILED) FAIL("reserve 512MB", "%s", strerror(errno)); else PASS("reserve 512MB PROT_NONE"); }
    /* ashmem (ART heaps are ashmem-backed on Android) */
    { int fd = open("/dev/ashmem", O_RDWR);
      if (fd < 0) FAIL("/dev/ashmem", "%s", strerror(errno));
      else { char name[256] = "jbr-art-probe"; ioctl(fd, _IOW(0x77, 1, char[256]), name); ioctl(fd, _IOW(0x77, 3, size_t), (size_t)(8 << 20));
             void *p = mmap(0, 8 << 20, PROT_READ | PROT_WRITE, MAP_PRIVATE, fd, 0);
             if (p == MAP_FAILED) FAIL("ashmem MAP_PRIVATE", "%s", strerror(errno)); else { ((char *)p)[0] = 1; PASS("ashmem create+size+mmap MAP_PRIVATE"); } } }
    /* clocks */
    { struct timespec t; int ok = 1;
      int clk[] = {CLOCK_MONOTONIC, CLOCK_REALTIME, CLOCK_THREAD_CPUTIME_ID, CLOCK_PROCESS_CPUTIME_ID};
      for (int i = 0; i < 4; i++) if (clock_gettime(clk[i], &t)) { FAIL("clock_gettime", "clk %d: %s", clk[i], strerror(errno)); ok = 0; }
      if (ok) PASS("clock_gettime MONOTONIC/REALTIME/THREAD_CPUTIME/PROCESS_CPUTIME"); }
    /* pthread features ART uses */
    { pthread_condattr_t ca; pthread_cond_t c; pthread_mutex_t m = PTHREAD_MUTEX_INITIALIZER; struct timespec ts;
      int r1 = pthread_condattr_init(&ca);
#ifdef __ANDROID__
      int r2 = 0;   /* bionic 4.2 has no pthread_condattr_setclock: ART 5.1 falls back to CLOCK_REALTIME waits via timeouts */
#else
      int r2 = pthread_condattr_setclock(&ca, CLOCK_MONOTONIC);
#endif
      int r3 = pthread_cond_init(&c, &ca); clock_gettime(CLOCK_REALTIME, &ts); ts.tv_nsec += 20000000; if (ts.tv_nsec >= 1000000000) { ts.tv_sec++; ts.tv_nsec -= 1000000000; }
      pthread_mutex_lock(&m); int r4 = pthread_cond_timedwait(&c, &m, &ts); pthread_mutex_unlock(&m);
      if (!r1 && !r2 && !r3 && r4 == ETIMEDOUT) PASS("pthread cond timedwait"); else FAIL("pthread cond", "%d %d %d %d", r1, r2, r3, r4); }
    { pthread_attr_t at; void *sp; size_t ss; pthread_t me = pthread_self(); (void)me;
      pthread_getattr_np(me, &at); int r = pthread_attr_getstack(&at, &sp, &ss);
      if (!r && ss > 0) PASS("pthread_getattr_np + getstack"); else FAIL("pthread_getattr_np", "r=%d", r);
      if (prctl(PR_SET_NAME, (unsigned long)"jbrprobe", 0, 0, 0) == 0) PASS("prctl PR_SET_NAME"); else FAIL("prctl", "%s", strerror(errno)); }
    /* /proc/self/maps and rlimit */
    { FILE *f = fopen("/proc/self/maps", "r"); char l[256]; int n = 0; if (f) { while (fgets(l, sizeof l, f)) n++; fclose(f); }
      if (n > 5) PASS("/proc/self/maps"); else FAIL("/proc/self/maps", "n=%d", n);
      struct rlimit rl; if (getrlimit(RLIMIT_STACK, &rl) == 0) printf("INFO RLIMIT_STACK cur=%ld max=%ld\n", (long)rl.rlim_cur, (long)rl.rlim_max); }
    { cpu_set_t cs; CPU_ZERO(&cs); if (sched_getaffinity(0, sizeof cs, &cs) == 0) printf("INFO cpus=%d\n", CPU_COUNT(&cs)); }
    printf("INFO page=%ld\n", sysconf(_SC_PAGESIZE));
    return 0;
}
