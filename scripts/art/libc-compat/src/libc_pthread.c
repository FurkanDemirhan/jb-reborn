/* jbr [libc compat, API 21-29]: pthread additions of Android 5-10 (barriers, spin locks, timed mutex/rwlock waits, thread names). Object sizes fit the A10 headers (pthread_barrier_t 32 bytes, pthread_spinlock_t 8 bytes). */
#define _GNU_SOURCE
#include <errno.h>
#include <fcntl.h>
#include <pthread.h>
#include <stdio.h>
#include <string.h>
#include <time.h>
#include <unistd.h>
#include <sys/syscall.h>

typedef struct { pthread_mutex_t m; pthread_cond_t c; unsigned count, waiting, phase; } jbr_barrier;   /* 4+4+4*3 ... must stay <= 32 bytes */
typedef struct { int pshared; } jbr_barrierattr;

int pthread_barrierattr_init(void* a) { ((jbr_barrierattr*) a)->pshared = 0; return 0; }
int pthread_barrierattr_destroy(void* a) { (void) a; return 0; }
int pthread_barrierattr_getpshared(const void* a, int* p) { *p = ((const jbr_barrierattr*) a)->pshared; return 0; }
int pthread_barrierattr_setpshared(void* a, int p) { ((jbr_barrierattr*) a)->pshared = p; return 0; }
int pthread_barrier_init(void* b, const void* a, unsigned count) {
    (void) a; if (count == 0) return EINVAL;
    jbr_barrier* x = b; pthread_mutex_init(&x->m, NULL); pthread_cond_init(&x->c, NULL); x->count = count; x->waiting = 0; x->phase = 0; return 0;
}
int pthread_barrier_destroy(void* b) { jbr_barrier* x = b; pthread_cond_destroy(&x->c); pthread_mutex_destroy(&x->m); return 0; }
int pthread_barrier_wait(void* b) {
    jbr_barrier* x = b; pthread_mutex_lock(&x->m); unsigned ph = x->phase;
    if (++x->waiting == x->count) { x->waiting = 0; x->phase++; pthread_cond_broadcast(&x->c); pthread_mutex_unlock(&x->m); return -1; /* PTHREAD_BARRIER_SERIAL_THREAD */ }
    while (ph == x->phase) pthread_cond_wait(&x->c, &x->m);
    pthread_mutex_unlock(&x->m); return 0;
}

int pthread_spin_init(volatile int* l, int ps) { (void) ps; *l = 0; return 0; }
int pthread_spin_destroy(volatile int* l) { (void) l; return 0; }
int pthread_spin_lock(volatile int* l) { while (__sync_lock_test_and_set(l, 1)) { while (*l) __asm__ __volatile__("yield"); } return 0; }
int pthread_spin_trylock(volatile int* l) { return __sync_lock_test_and_set(l, 1) ? EBUSY : 0; }
int pthread_spin_unlock(volatile int* l) { __sync_lock_release(l); return 0; }

static int jbr_timed(int (*try_)(void*), void* o, const struct timespec* abs, clockid_t clk) {
    for (;;) {
        int r = try_(o); if (r != EBUSY) return r;
        struct timespec now; clock_gettime(clk, &now);
        if (now.tv_sec > abs->tv_sec || (now.tv_sec == abs->tv_sec && now.tv_nsec >= abs->tv_nsec)) return ETIMEDOUT;
        struct timespec nap = { 0, 1000000 }; nanosleep(&nap, NULL);
    }
}
static int jbr_try_mutex(void* o) { return pthread_mutex_trylock(o); }
static int jbr_try_rd(void* o) { return pthread_rwlock_tryrdlock(o); }
static int jbr_try_wr(void* o) { return pthread_rwlock_trywrlock(o); }
int jbr_mutex_timedlock(pthread_mutex_t* m, const struct timespec* abs) __asm__("pthread_mutex_timedlock");
int jbr_mutex_timedlock(pthread_mutex_t* m, const struct timespec* abs) { return jbr_timed(jbr_try_mutex, m, abs, CLOCK_REALTIME); }
int pthread_mutex_timedlock_monotonic_np(pthread_mutex_t* m, const struct timespec* abs) { return jbr_timed(jbr_try_mutex, m, abs, CLOCK_MONOTONIC); }
int pthread_rwlock_timedrdlock_monotonic_np(pthread_rwlock_t* l, const struct timespec* abs) { return jbr_timed(jbr_try_rd, l, abs, CLOCK_MONOTONIC); }
int pthread_rwlock_timedwrlock_monotonic_np(pthread_rwlock_t* l, const struct timespec* abs) { return jbr_timed(jbr_try_wr, l, abs, CLOCK_MONOTONIC); }
int sem_timedwait_monotonic_np(void* s, const struct timespec* abs) {
    extern int sem_trywait(void*);
    for (;;) { if (sem_trywait(s) == 0) return 0; if (errno != EAGAIN) return -1; struct timespec now; clock_gettime(CLOCK_MONOTONIC, &now);
        if (now.tv_sec > abs->tv_sec || (now.tv_sec == abs->tv_sec && now.tv_nsec >= abs->tv_nsec)) { errno = ETIMEDOUT; return -1; } struct timespec nap = { 0, 1000000 }; nanosleep(&nap, NULL); }
}

int pthread_getname_np(pthread_t t, char* buf, size_t len) {
    if (!pthread_equal(t, pthread_self())) { if (len) buf[0] = 0; return 0; }
    char p[64]; snprintf(p, sizeof(p), "/proc/self/task/%d/comm", (int) syscall(224 /* gettid */));
    int fd = open(p, O_RDONLY); if (fd < 0) return errno; ssize_t n = read(fd, buf, len ? len - 1 : 0); close(fd);
    if (n < 0) return errno; if (len) { if (n > 0 && buf[n - 1] == '\n') n--; buf[n] = 0; } return 0;
}
pid_t pthread_gettid_np(pthread_t t) { return pthread_equal(t, pthread_self()) ? (pid_t) syscall(224) : 0; }
int pthread_setschedprio(pthread_t t, int prio) { struct sched_param sp; int pol; sp.sched_priority = prio; (void) pol; return pthread_setschedparam(t, SCHED_OTHER, &sp); }
int pthread_attr_setinheritsched(pthread_attr_t* a, int i) { (void) a; (void) i; return 0; }
int pthread_attr_getinheritsched(const pthread_attr_t* a, int* i) { (void) a; *i = 1; return 0; }   /* PTHREAD_INHERIT_SCHED */
int pthread_mutexattr_setprotocol(pthread_mutexattr_t* a, int p) { (void) a; return p == 0 ? 0 : ENOTSUP; }
int pthread_mutexattr_getprotocol(const pthread_mutexattr_t* a, int* p) { (void) a; *p = 0; return 0; }
int pthread_rwlockattr_setkind_np(pthread_rwlockattr_t* a, int k) { (void) a; (void) k; return 0; }
int pthread_rwlockattr_getkind_np(const pthread_rwlockattr_t* a, int* k) { (void) a; *k = 0; return 0; }
int clock_getcpuclockid(pid_t pid, clockid_t* c) { *c = (clockid_t) ((~(unsigned) pid) << 3) | 2; return 0; }
