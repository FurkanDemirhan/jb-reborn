/* jbr-su: setuid-root launcher used as /system/bin/sh inside the JB-Reborn recovery. The recovery adbd starts its shell as uid 2000 (shell); this binary is mode 4755, becomes
   root and execs busybox sh with the original arguments, so "adb shell" is a root busybox shell.   Build: arm-linux-androideabi-gcc -static -nostdlib -fno-builtin -fno-stack-protector -march=armv7-a -O1 -o jbr-su jbr-su.c */
static long sc(long n, long a, long b, long c) {
    register long r7 __asm__("r7") = n; register long r0 __asm__("r0") = a; register long r1 __asm__("r1") = b; register long r2 __asm__("r2") = c;
    __asm__ volatile("svc 0" : "+r"(r0) : "r"(r7), "r"(r1), "r"(r2) : "memory"); return r0;
}
void c_start(long *sp) {
    int argc = (int)sp[0]; char **argv = (char **)(sp + 1); char **envp = argv + argc + 1;
    sc(213, 0, 0, 0);          /* setuid32(0) */
    sc(214, 0, 0, 0);          /* setgid32(0) */
    argv[0] = "sh";
    sc(11, (long)"/sbin/busybox", (long)argv, (long)envp);   /* execve */
    sc(1, 127, 0, 0);
}
__asm__(".global _start\n_start:\n mov r0, sp\n bl c_start\n");
