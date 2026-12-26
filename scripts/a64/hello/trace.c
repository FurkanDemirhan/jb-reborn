/* trace [-t SECONDS] PROG ARGS: run PROG under ptrace (all threads). On the first SIGSEGV/BUS/ILL print registers, fault address, /proc/PID/maps
   and limits; with -t, dump every thread of a run that is still going after SECONDS. Exit: PROG's status, 139 on a crash, 124 on the timeout.
   (arm64 counterpart of scripts/art/tools/segv-tracer; a program whose SIGSEGV handler is expected to run would stop here too) */
#include <dirent.h>
#include <elf.h>
#include <errno.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ptrace.h>
#include <sys/syscall.h>
#include <sys/uio.h>
#include <sys/wait.h>
#include <unistd.h>
#include <asm/ptrace.h>
static pid_t p;
static volatile int late;
static void on_alarm(int s) { late = 1; }
static void cat(const char* fmt, int id) {
  char path[64], line[512]; snprintf(path, sizeof path, fmt, id);
  FILE* f = fopen(path, "r"); if (!f) return;
  while (fgets(line, sizeof line, f)) fputs(line, stdout);
  fclose(f);
}
static void regs(pid_t t) {
  struct user_pt_regs r; struct iovec v = { &r, sizeof r };
  if (ptrace(PTRACE_GETREGSET, t, (void*)NT_PRSTATUS, &v)) return;
  printf("tid %d pc %llx lr %llx sp %llx\n", t, r.pc, r.regs[30], r.sp);
  for (int i = 0; i < 30; i++) printf("x%d=%llx%c", i, r.regs[i], i % 6 == 5 ? '\n' : ' ');
  printf("stack words that look like code:");
  for (int i = 0, n = 0; i < 1024 && n < 40; i++) {
    errno = 0; unsigned long w = ptrace(PTRACE_PEEKDATA, t, (void*)(r.sp + 8 * i), 0);
    if (!errno && ((w >= 0x7f00000000UL && w < 0x7fc0000000UL) || (w >= 0x70800000 && w < 0x78000000))) { printf(" %lx", w); n++; }
  }
  printf("\n");
}
int main(int argc, char** argv) {
  int limit = 0, a = 1;
  if (argc > 3 && !strcmp(argv[1], "-t")) { limit = atoi(argv[2]); a = 3; }
  p = fork();
  if (p == 0) { ptrace(PTRACE_TRACEME, 0, 0, 0); execv(argv[a], argv + a); _exit(127); }
  int st;
  if (waitpid(p, &st, 0) != p) return 1;
  ptrace(PTRACE_SETOPTIONS, p, 0, (void*)(long)(PTRACE_O_TRACECLONE | PTRACE_O_TRACEEXEC));
  struct sigaction sa; memset(&sa, 0, sizeof sa); sa.sa_handler = on_alarm; sigaction(SIGALRM, &sa, 0);
  alarm(limit);
  ptrace(PTRACE_CONT, p, 0, 0);
  for (;;) {
    pid_t t = waitpid(-1, &st, __WALL);
    if (late) {
      printf("TRACE timeout after %d s\n", limit);
      cat("/proc/%d/maps", p);
      char path[64]; snprintf(path, sizeof path, "/proc/%d/task", p);
      DIR* d = opendir(path); struct dirent* e;
      while (d && (e = readdir(d))) {
        int id = atoi(e->d_name), s; if (!id) continue;
        printf("--- thread %d ", id); cat("/proc/%d/stat", id); cat("/proc/%d/syscall", id);
        syscall(__NR_tgkill, p, id, SIGSTOP);
        if (waitpid(id, &s, __WALL) != id) continue;
        regs(id);
        char line[256] = ""; snprintf(path, sizeof path, "/proc/%d/syscall", id);
        FILE* f = fopen(path, "r"); if (f) { fgets(line, sizeof line, f); fclose(f); }
        unsigned long nr = 0, word = 0;
        if (sscanf(line, "%lu %lx", &nr, &word) == 2 && nr == __NR_futex) {   /* 0 in a held-mutex wait = the wakeup was lost */
          printf("futex word at %lx is now %d\n", word, (int)ptrace(PTRACE_PEEKDATA, id, (void*)word, 0));
        }
      }
      kill(p, SIGKILL); return 124;
    }
    if (t < 0) { if (errno == EINTR) continue; return 1; }
    if (WIFEXITED(st)) { if (t == p) return WEXITSTATUS(st); continue; }
    if (WIFSIGNALED(st)) { if (t == p) { printf("TRACE killed by signal %d\n", WTERMSIG(st)); return 128 + WTERMSIG(st); } continue; }
    int sig = WSTOPSIG(st);
    if (sig == SIGSEGV || sig == SIGBUS || sig == SIGILL) {
      siginfo_t si; ptrace(PTRACE_GETSIGINFO, t, 0, &si);
      printf("TRACE signal %d code %d fault %p tid %d of %d\n", sig, si.si_code, si.si_addr, t, p);
      regs(t);
      cat("/proc/%d/maps", p); cat("/proc/%d/limits", p); cat("/proc/%d/status", t);
      kill(p, SIGKILL); return 139;
    }
    ptrace(PTRACE_CONT, t, 0, (void*)(long)(sig == SIGTRAP || sig == SIGSTOP ? 0 : sig));
  }
}
