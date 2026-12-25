/* trace PROG ARGS: run PROG under ptrace; on the first SIGSEGV/BUS/ILL/ABRT print pc, lr, fault address and the executable mappings.
   (arm64 counterpart of scripts/art/tools/segv-tracer, main thread only; SIGSEGV that ART handles itself would stop it too: use -Xno-sig-chain cases only) */
#include <elf.h>
#include <signal.h>
#include <stdio.h>
#include <string.h>
#include <sys/ptrace.h>
#include <sys/uio.h>
#include <sys/wait.h>
#include <unistd.h>
#include <asm/ptrace.h>
int main(int argc, char** argv) {
  pid_t p = fork();
  if (p == 0) { ptrace(PTRACE_TRACEME, 0, 0, 0); execv(argv[1], argv + 1); _exit(127); }
  int st;
  while (waitpid(p, &st, 0) == p && WIFSTOPPED(st)) {
    int sig = WSTOPSIG(st);
    if (sig == SIGSEGV || sig == SIGBUS || sig == SIGILL || sig == SIGABRT) {
      struct user_pt_regs r; struct iovec v = { &r, sizeof r }; siginfo_t si;
      ptrace(PTRACE_GETREGSET, p, (void*)NT_PRSTATUS, &v); ptrace(PTRACE_GETSIGINFO, p, 0, &si);
      printf("signal %d fault %p pc %llx lr %llx sp %llx\n", sig, si.si_addr, r.pc, r.regs[30], r.sp);
      for (int i = 0; i < 31; i++) printf("x%d=%llx%c", i, r.regs[i], i % 6 == 5 ? '\n' : ' ');
      printf("\nstack words pointing into the boot oat (0x70000000..0x74000000):");
      for (int i = 0; i < 128; i++) { long w = ptrace(PTRACE_PEEKDATA, p, (void*)(r.sp + 8 * i), 0); if (w >= 0x70800000 && w < 0x74000000) printf(" sp+%d:%lx", 8 * i, w); }
      printf("\n");
      char path[64], line[512]; snprintf(path, sizeof path, "/proc/%d/maps", p);
      for (FILE* f = fopen(path, "r"); f && fgets(line, sizeof line, f); ) if (strstr(line, "r-xp")) fputs(line, stdout);
      return 1;
    }
    ptrace(PTRACE_CONT, p, 0, (void*)(long)(sig == SIGTRAP ? 0 : sig));
  }
  printf("exit status %d\n", WEXITSTATUS(st));
  return 0;
}
