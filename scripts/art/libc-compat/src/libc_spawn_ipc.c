/* jbr [libc compat, API 28 / SysV IPC]: posix_spawn (fork+exec; object = one pointer, like Android 10) and the SysV IPC system calls (ARM EABI numbers, present in the 3.4 kernel if CONFIG_SYSVIPC). */
#define _GNU_SOURCE
#include <errno.h>
#include <fcntl.h>
#include <sched.h>
#include <signal.h>
#include <stdarg.h>
#include <stdlib.h>
#include <string.h>
#include <sys/types.h>
#include <sys/wait.h>
#include <unistd.h>

enum { JA_CLOSE, JA_DUP2, JA_OPEN };
struct jbr_act { int kind, fd, fd2, oflag; mode_t mode; char* path; struct jbr_act* next; };
struct jbr_fa { struct jbr_act *head, *tail; };
struct jbr_sa { short flags; pid_t pgroup; sigset_t sigmask, sigdefault; int policy; struct sched_param param; };

int posix_spawn_file_actions_init(struct jbr_fa** a) { *a = calloc(1, sizeof(struct jbr_fa)); return *a ? 0 : ENOMEM; }
int posix_spawn_file_actions_destroy(struct jbr_fa** a) { if (!*a) return 0; for (struct jbr_act* x = (*a)->head; x;) { struct jbr_act* n = x->next; free(x->path); free(x); x = n; } free(*a); *a = NULL; return 0; }
static int jbr_add(struct jbr_fa** a, struct jbr_act* x) { if (!x) return ENOMEM; if (!*a) return EINVAL; if ((*a)->tail) (*a)->tail->next = x; else (*a)->head = x; (*a)->tail = x; return 0; }
int posix_spawn_file_actions_addclose(struct jbr_fa** a, int fd) { struct jbr_act* x = calloc(1, sizeof(*x)); if (x) { x->kind = JA_CLOSE; x->fd = fd; } return jbr_add(a, x); }
int posix_spawn_file_actions_adddup2(struct jbr_fa** a, int fd, int nfd) { struct jbr_act* x = calloc(1, sizeof(*x)); if (x) { x->kind = JA_DUP2; x->fd = fd; x->fd2 = nfd; } return jbr_add(a, x); }
int posix_spawn_file_actions_addopen(struct jbr_fa** a, int fd, const char* p, int of, mode_t m) { struct jbr_act* x = calloc(1, sizeof(*x)); if (x) { x->kind = JA_OPEN; x->fd = fd; x->path = strdup(p); x->oflag = of; x->mode = m; } return jbr_add(a, x); }

int posix_spawnattr_init(struct jbr_sa** a) { *a = calloc(1, sizeof(struct jbr_sa)); return *a ? 0 : ENOMEM; }
int posix_spawnattr_destroy(struct jbr_sa** a) { free(*a); *a = NULL; return 0; }
int posix_spawnattr_setflags(struct jbr_sa** a, short f) { (*a)->flags = f; return 0; }
int posix_spawnattr_getflags(const struct jbr_sa** a, short* f) { *f = (*a)->flags; return 0; }
int posix_spawnattr_setpgroup(struct jbr_sa** a, pid_t p) { (*a)->pgroup = p; return 0; }
int posix_spawnattr_getpgroup(const struct jbr_sa** a, pid_t* p) { *p = (*a)->pgroup; return 0; }
int posix_spawnattr_setsigmask(struct jbr_sa** a, const sigset_t* s) { (*a)->sigmask = *s; return 0; }
int posix_spawnattr_getsigmask(const struct jbr_sa** a, sigset_t* s) { *s = (*a)->sigmask; return 0; }
int posix_spawnattr_setsigdefault(struct jbr_sa** a, const sigset_t* s) { (*a)->sigdefault = *s; return 0; }
int posix_spawnattr_getsigdefault(const struct jbr_sa** a, sigset_t* s) { *s = (*a)->sigdefault; return 0; }
int posix_spawnattr_setsigmask64(struct jbr_sa** a, const sigset_t* s) { return posix_spawnattr_setsigmask(a, s); }
int posix_spawnattr_getsigmask64(const struct jbr_sa** a, sigset_t* s) { return posix_spawnattr_getsigmask(a, s); }
int posix_spawnattr_setsigdefault64(struct jbr_sa** a, const sigset_t* s) { return posix_spawnattr_setsigdefault(a, s); }
int posix_spawnattr_getsigdefault64(const struct jbr_sa** a, sigset_t* s) { return posix_spawnattr_getsigdefault(a, s); }
int posix_spawnattr_setschedpolicy(struct jbr_sa** a, int p) { (*a)->policy = p; return 0; }
int posix_spawnattr_getschedpolicy(const struct jbr_sa** a, int* p) { *p = (*a)->policy; return 0; }
int posix_spawnattr_setschedparam(struct jbr_sa** a, const struct sched_param* p) { (*a)->param = *p; return 0; }
int posix_spawnattr_getschedparam(const struct jbr_sa** a, struct sched_param* p) { *p = (*a)->param; return 0; }

static int jbr_spawn(pid_t* pid, const char* path, struct jbr_fa* const* fa, const struct jbr_sa* const* at, char* const argv[], char* const envp[], int search) {
    int ep[2]; if (pipe(ep) < 0) return errno; fcntl(ep[1], F_SETFD, FD_CLOEXEC);
    pid_t c = fork();
    if (c < 0) { int e = errno; close(ep[0]); close(ep[1]); return e; }
    if (c == 0) {
        close(ep[0]); int err = 0;
        if (at && *at) {
            const struct jbr_sa* a = *at;
            if (a->flags & 2) setpgid(0, a->pgroup);
            if (a->flags & 1) { setgid(getgid()); setuid(getuid()); }
            if (a->flags & 4) for (int s = 1; s < 32; s++) if (sigismember(&a->sigdefault, s)) signal(s, SIG_DFL);
            if (a->flags & 8) sigprocmask(SIG_SETMASK, &a->sigmask, NULL);
        }
        if (fa && *fa) for (struct jbr_act* x = (*fa)->head; x && !err; x = x->next) {
            switch (x->kind) {
            case JA_CLOSE: if (close(x->fd) < 0) err = errno; break;
            case JA_DUP2: if (x->fd == x->fd2) { int fl = fcntl(x->fd, F_GETFD); if (fl >= 0) fcntl(x->fd, F_SETFD, fl & ~FD_CLOEXEC); } else if (dup2(x->fd, x->fd2) < 0) err = errno; break;
            case JA_OPEN: { int fd = open(x->path, x->oflag, x->mode); if (fd < 0) err = errno; else if (fd != x->fd) { if (dup2(fd, x->fd) < 0) err = errno; close(fd); } break; }
            }
        }
        if (!err) { extern char** environ; char** saved = environ; environ = (char**) envp; if (search) execvp(path, argv); else execv(path, argv); environ = saved; err = errno; }
        write(ep[1], &err, sizeof(err)); _exit(127);
    }
    close(ep[1]); int err = 0; ssize_t n;
    do { n = read(ep[0], &err, sizeof(err)); } while (n < 0 && errno == EINTR);
    close(ep[0]);
    if (n == (ssize_t) sizeof(err)) { int st; waitpid(c, &st, 0); return err; }
    if (pid) *pid = c; return 0;
}
int posix_spawn(pid_t* pid, const char* path, struct jbr_fa* const* fa, const struct jbr_sa* const* at, char* const argv[], char* const envp[]) { return jbr_spawn(pid, path, fa, at, argv, envp, 0); }
int posix_spawnp(pid_t* pid, const char* file, struct jbr_fa* const* fa, const struct jbr_sa* const* at, char* const argv[], char* const envp[]) { return jbr_spawn(pid, file, fa, at, argv, envp, 1); }

/* SysV IPC (ARM EABI direct system calls) */
extern long syscall(long, ...);
int semop(int id, void* ops, unsigned n) { return syscall(298, id, ops, n); }
int semget(long key, int n, int flags) { return syscall(299, key, n, flags); }
int semctl(int id, int n, int cmd, ...) { va_list ap; va_start(ap, cmd); unsigned long arg = va_arg(ap, unsigned long); va_end(ap); return syscall(300, id, n, cmd, arg); }
int semtimedop(int id, void* ops, unsigned n, const struct timespec* t) { return syscall(312, id, ops, n, t); }
int msgsnd(int id, const void* p, size_t n, int flags) { return syscall(301, id, p, n, flags); }
ssize_t msgrcv(int id, void* p, size_t n, long type, int flags) { return syscall(302, id, p, n, type, flags); }
int msgget(long key, int flags) { return syscall(303, key, flags); }
int msgctl(int id, int cmd, void* buf) { return syscall(304, id, cmd, buf); }
void* shmat(int id, const void* addr, int flags) { unsigned long raddr = 0; long r = syscall(305, id, addr, flags, &raddr); return r < 0 ? (void*) -1 : (void*) raddr; }
int shmdt(const void* addr) { return syscall(306, addr); }
int shmget(long key, size_t size, int flags) { return syscall(307, key, size, flags); }
int shmctl(int id, int cmd, void* buf) { return syscall(308, id, cmd, buf); }
