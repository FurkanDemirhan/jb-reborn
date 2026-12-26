/* Proof of the kernel's translation granule; runs as /init of a one-file initramfs (scripts/a64/page16/prove.sh). */
#include <fcntl.h>
#include <stdio.h>
#include <string.h>
#include <errno.h>
#include <sys/auxv.h>
#include <sys/mman.h>
#include <sys/reboot.h>
#include <sys/utsname.h>
#include <unistd.h>
int main(void) {
  setvbuf(stdout, 0, _IONBF, 0);
  struct utsname u; uname(&u);
  char* p = mmap(0, 65536, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
  int rc = mprotect(p + 4096, 4096, PROT_READ);
  printf("PAGESIZE kernel %s AT_PAGESZ=%lu sysconf=%ld mprotect(base+4096)=%s\n", u.release, getauxval(AT_PAGESZ),
         sysconf(_SC_PAGESIZE), rc ? strerror(errno) : "ok");
  if (getpid() == 1) reboot(RB_POWER_OFF);
  return 0;
}
