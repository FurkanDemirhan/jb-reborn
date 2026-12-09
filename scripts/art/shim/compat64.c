/* jbr [ART R3]: the five libc functions ART needs that the 4.2.2 bionic lacks (see artifacts/art/bionic-gap.txt). open_memstream comes from 5.1 libcutils. */
#include <fcntl.h>
#include <stdio.h>
#include <stdarg.h>
#include <sys/resource.h>
int open64(const char* p, int flags, ...) { int mode = 0; if (flags & O_CREAT) { va_list ap; va_start(ap, flags); mode = va_arg(ap, int); va_end(ap); } return open(p, flags, mode); }
FILE* fopen64(const char* p, const char* m) { return fopen(p, m); }
int getrlimit64(int r, struct rlimit* l) { return getrlimit(r, l); }
int setrlimit64(int r, const struct rlimit* l) { return setrlimit(r, l); }
#include <locale.h>
#include <limits.h>
static struct lconv jbr_c_lconv = { ".", "", "", "", "", "", "", "", "", "", CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX, CHAR_MAX };
struct lconv* jbr_localeconv(void) { return &jbr_c_lconv; }
void* __dso_handle = 0;   /* no atexit registration across dlclose in this private build */
