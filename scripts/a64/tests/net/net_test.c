/* jbr D-042: what can this process do with sockets? Raw system calls, no libc (static, -nostdlib), so the same source runs as
 * arm and arm64, and the arm one tries the 32-bit ABI on a 64-bit kernel. One line per attempt: "name OK" or "name errno N"
 * (13 = EACCES, 38 = ENOSYS). The INTERNET permission holds if every inet-reaching line says errno. */
#ifdef __aarch64__
#define NR_write 64
#define NR_exit 94
#define NR_socket 198
#define NR_socketpair 199
#define NR_connect 203
#define NR_getsockopt 209
static long sys(long n, long a, long b, long c, long d, long e) {
    register long x8 __asm__("x8") = n, x0 __asm__("x0") = a, x1 __asm__("x1") = b, x2 __asm__("x2") = c, x3 __asm__("x3") = d, x4 __asm__("x4") = e;
    __asm__ volatile("svc 0" : "+r"(x0) : "r"(x8), "r"(x1), "r"(x2), "r"(x3), "r"(x4) : "memory");
    return x0;
}
#define ABI "arm64"
#else
#define NR_write 4
#define NR_exit 248
#define NR_socket 281
#define NR_socketpair 288
#define NR_connect 283
#define NR_getsockopt 295
static long sys(long n, long a, long b, long c, long d, long e) {
    register long r7 __asm__("r7") = n, r0 __asm__("r0") = a, r1 __asm__("r1") = b, r2 __asm__("r2") = c, r3 __asm__("r3") = d, r4 __asm__("r4") = e;
    __asm__ volatile("svc 0" : "+r"(r0) : "r"(r7), "r"(r1), "r"(r2), "r"(r3), "r"(r4) : "memory");
    return r0;
}
#define ABI "arm"
#endif

static void out(const char* s) { long n = 0; while (s[n]) n++; sys(NR_write, 1, (long)s, n, 0, 0); }
static void result(const char* name, long r) {
    char num[8]; int i = 7; long q;
    out(ABI " "); out(name);
    if (r >= 0) { out(" OK\n"); return; }
    num[i] = 0;
    for (r = -r; r; r = q) { for (q = 0; r >= 10; r -= 10) q++; num[--i] = (char)(48 + r); }   /* no libgcc division */
    out(" errno "); out(num + i); out("\n");
}

static const struct { const char* name; long family, type, protocol; } S[] = {
    { "inet-tcp", 2, 1, 0 }, { "inet-udp", 2, 2, 0 }, { "inet6-tcp", 10, 1, 0 }, { "inet-raw-icmp", 2, 3, 1 },
    { "inet-ping", 2, 2, 1 }, { "inet-mptcp", 2, 1, 262 }, { "packet", 17, 3, 768 }, { "smc", 43, 1, 0 }, { "rxrpc", 33, 2, 2 },
#ifdef __aarch64__
    { "inet-high-bits", 0x500000002L, 1, 0 },
#endif
    { "unix", 1, 1, 0 }, { "netlink-route", 16, 3, 0 }, { "bluetooth", 31, 3, 1 },
};

__attribute__((used)) static void run(void) {
    unsigned i;
    long r;
    int fds[2], domain, len;
    volatile unsigned char* z;
    unsigned params[30];
    for (i = 3; i < 256; i++) {   /* internet sockets handed down by the parent */
        len = sizeof(domain);
        if (sys(NR_getsockopt, i, 1 /* SOL_SOCKET */, 39 /* SO_DOMAIN */, (long)&domain, (long)&len) == 0 && domain != 1)
            result(domain == 16 ? "inherited-netlink" : "inherited-INET-socket", 0);
    }
    for (i = 0; i < sizeof(S) / sizeof(S[0]); i++) {
        r = sys(NR_socket, S[i].family, S[i].type, S[i].protocol, 0, 0);
        result(S[i].name, r);
        if (r >= 0 && i == 0) {   /* a TCP connection to adbd on the loopback */
            static const struct { unsigned short family; unsigned char port[2], addr[4]; char pad[8]; } a = { 2, { 0x15, 0xB3 }, { 127, 0, 0, 1 }, { 0 } };
            result("connect-loopback:5555", sys(NR_connect, r, (long)&a, sizeof(a), 0, 0));
        }
    }
    result("socketpair-unix", sys(NR_socketpair, 1, 1, 0, (long)fds, 0));
    result("socketpair-inet", sys(NR_socketpair, 2, 1, 0, (long)fds, 0));
    for (z = (volatile unsigned char*)params, i = 0; i < sizeof(params); i++) z[i] = 0;   /* volatile: no memset */
    result("io_uring_setup", sys(425, 4, (long)params, 0, 0, 0));
#ifndef __aarch64__
    { long args[3] = { 2, 1, 0 }; result("socketcall-inet", sys(102, 1, (long)args, 0, 0, 0)); }
#endif
    out("done\n");
}

void _start(void) {
    run();
    sys(NR_exit, 0, 0, 0, 0, 0);
}
