/* segv-tracer: run a program under ptrace and, on the first SIGSEGV/SIGBUS/SIGILL/SIGABRT of ANY thread, print the registers, the fault address and /proc/PID/maps
   of the dying process (ART's own handler and debuggerd print nothing on this ROM).  Pure syscalls, no libc:  arm-linux-androideabi-gcc -static -nostdlib -o segv-tracer segv-tracer.c
   Usage on the device:  segv-tracer /system/bin/app_process -Xbootclasspath... args (exec'd with the current environment)  -> report on stdout. */
typedef unsigned long u32;
void *memset(void *d, int c, unsigned long n) { char *p = d; while (n--) *p++ = c; return d; }
void *memcpy(void *d, const void *s, unsigned long n) { char *p = d; const char *q = s; while (n--) *p++ = *q++; return d; }

static long sc(long n, long a, long b, long c, long d) {
    register long r7 __asm__("r7") = n; register long r0 __asm__("r0") = a; register long r1 __asm__("r1") = b; register long r2 __asm__("r2") = c; register long r3 __asm__("r3") = d;
    __asm__ volatile("svc 0" : "+r"(r0) : "r"(r7), "r"(r1), "r"(r2), "r"(r3) : "memory"); return r0;
}
#define SYS_exit 1
#define SYS_fork 2
#define SYS_read 3
#define SYS_write 4
#define SYS_open 5
#define SYS_close 6
#define SYS_waitpid 7
#define SYS_execve 11
#define SYS_wait4 114
#define SYS_ptrace 26
#define SYS_getpid 20
#define SYS_clone 120
static void out(const char *s) { int n = 0; while (s[n]) n++; sc(SYS_write, 1, (long)s, n, 0); }
static void hex(u32 v) { char b[11] = "0x00000000"; for (int i = 0; i < 8; i++) b[9 - i] = "0123456789abcdef"[(v >> (4 * i)) & 15]; sc(SYS_write, 1, (long)b, 10, 0); }
static void reg(const char *n, u32 v) { out(n); out("="); hex(v); out(" "); }
struct regs { u32 r[18]; };   /* r0-r15, cpsr, orig_r0 */
int main(int argc, char **argv, char **envp) {
    out("[segv-tracer] start\n");
    long pid = sc(SYS_fork, 0, 0, 0, 0);
    if (pid == 0) { long t = (argv[1][0] == '-' && argv[1][1] == 'n') ? 0 : sc(SYS_ptrace, 0 /*TRACEME*/, 0, 0, 0); if (t == 0 && argv[1][0] == '-' && argv[1][1] == 'n') { argv++; } out("[segv-tracer] traceme "); hex(t); out("\n"); { out("[segv-tracer] exec "); out(argv[1]); out(" argc="); hex(argc); out(" env0="); out(envp[0] ? envp[0] : "(null)"); out("\n"); long e = sc(SYS_execve, (long)argv[1], (long)(argv + 1), (long)envp, 0); sc(SYS_exit, -e, 0, 0, 0); } }
    int st; long first = 1;
    /* PTRACE_SETOPTIONS: TRACECLONE (0x8) so that every thread is traced */
    { long w0 = sc(SYS_wait4, pid, (long)&st, 0x40000000 /*__WALL*/, 0); out("[segv-tracer] first wait "); hex(w0); out(" status "); hex(st); out("\n"); }
    sc(SYS_ptrace, 0x4200 /*SETOPTIONS*/, pid, 0, 0x8);
    sc(SYS_ptrace, 7 /*CONT*/, pid, 0, 0);
    for (;;) {
        long w = sc(SYS_wait4, -1, (long)&st, 0x40000000, 0);
        if (w < 0) { out("[segv-tracer] wait4 error "); hex(-w); out("\n"); break; }
        if ((st & 0x7f) == 0) { if (w == pid) { out("[segv-tracer] exit status "); hex((st >> 8) & 255); out("\n"); break; } continue; }
        if ((st & 0xff) != 0x7f) { if (w == pid) { out("[segv-tracer] killed by signal "); hex(st & 0x7f); out("\n"); break; } continue; }
        int sig = (st >> 8) & 255; int ev = st >> 16;
        if (ev) { sc(SYS_ptrace, 7, w, 0, 0); continue; }                   /* clone event: new thread auto-attached */
        if (sig == 19 /*SIGSTOP of a new thread*/) { sc(SYS_ptrace, 7, w, 0, 0); continue; }
        if ((sig == 11 || sig == 7 || sig == 4 || sig == 6) && first) {
            struct regs rg; long sig_info[32];
            sc(SYS_ptrace, 12 /*GETREGS*/, w, 0, (long)&rg);
            sc(SYS_ptrace, 0x4202 /*GETSIGINFO*/, w, 0, (long)sig_info);
            out("[segv-tracer] signal "); hex(sig); out(" tid "); hex(w); out(" si_code "); hex(sig_info[2]); out(" fault_addr "); hex(sig_info[3]); out("\n");
            for (int i = 0; i < 13; i++) { char n[4] = {'r', 0, 0, 0}; if (i < 10) { n[1] = '0' + i; } else { n[1] = '1'; n[2] = '0' + (i - 10); } reg(n, rg.r[i]); }
            reg("sp", rg.r[13]); reg("lr", rg.r[14]); reg("pc", rg.r[15]); reg("cpsr", rg.r[16]); out("\n");
            /* 16 words at pc-8.. and 24 words of stack */
            out("code@pc-8:"); for (int i = -2; i < 6; i++) { long v = sc(SYS_ptrace, 3 /*PEEKTEXT*/, w, rg.r[15] + i * 4, (long)&sig_info[20]); out(" "); hex(sig_info[20]); out("/"); hex(v); } out("\n");
            out("stack:"); for (int i = 0; i < 24; i++) { sc(SYS_ptrace, 3, w, rg.r[13] + i * 4, (long)&sig_info[20]); out(" "); hex(sig_info[20]); } out("\n");
            char path[40]; { const char *a = "/proc/"; int k = 0; while (*a) path[k++] = *a++; char d[12]; int nd = 0; u32 p = (u32)pid; do { d[nd++] = '0' + p % 10; p /= 10; } while (p); while (nd) path[k++] = d[--nd]; a = "/maps"; while (*a) path[k++] = *a++; path[k] = 0; }
            int fd = sc(SYS_open, (long)path, 0, 0, 0); out("path "); out(path); out(" fd "); hex(fd); out("\n"); char buf[4096]; long n; out("maps:\n");
            static char big[131072]; long tot = 0;
            while (fd >= 0 && (n = sc(SYS_read, fd, (long)(big + tot), sizeof big - tot - 1, 0)) > 0) tot += n;
            for (long a = 0; a < tot;) { long b = a; while (b < tot && big[b] != '\n') b++; int xp = 0; for (long k = a; k + 6 < b; k++) if (big[k] == ' ' && big[k+1] == 'r' && big[k+2] == '-' && big[k+3] == 'x' && big[k+4] == 'p') xp = 1; if (xp) sc(SYS_write, 1, (long)(big + a), b - a + 1, 0); a = b + 1; }
            out("[segv-tracer] summary "); reg("pc", rg.r[15]); reg("lr", rg.r[14]); reg("sp", rg.r[13]); reg("fault", sig_info[3]); reg("r0", rg.r[0]); reg("r1", rg.r[1]); reg("r2", rg.r[2]); reg("r4", rg.r[4]); out("\n");
            first = 0;
            sc(SYS_ptrace, 7, w, 0, 0); /* deliver nothing; the fault repeats and kills it */ continue;
        }
        sc(SYS_ptrace, 7, w, 0, (sig == 11 || sig == 7 || sig == 4 || sig == 6) ? sig : (sig == 5 ? 0 : sig));
    }
    return 0;
}

int main(int, char **, char **);
void c_start(long *sp) { int argc = (int)sp[0]; char **argv = (char **)(sp + 1); char **envp = argv + argc + 1; sc(1, main(argc, argv, envp), 0, 0, 0); }
__asm__(".global _start\n_start:\n mov r0, sp\n bl c_start\n");
