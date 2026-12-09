/* jbr [ART R2]: statvfs() for the 4.2.2 bionic via statfs() */
#ifndef JBR_SYS_STATVFS_H
#define JBR_SYS_STATVFS_H
#include <sys/types.h>
#include <sys/vfs.h>
#ifdef __cplusplus
extern "C" {
#endif
struct statvfs { unsigned long f_bsize, f_frsize; unsigned long long f_blocks, f_bfree, f_bavail, f_files, f_ffree, f_favail; unsigned long f_fsid, f_flag, f_namemax; };
static inline int statvfs(const char* p, struct statvfs* s) {
    struct statfs f; int r = statfs(p, &f); if (r) return r;
    s->f_bsize = f.f_bsize; s->f_frsize = f.f_bsize; s->f_blocks = f.f_blocks; s->f_bfree = f.f_bfree; s->f_bavail = f.f_bavail;
    s->f_files = f.f_files; s->f_ffree = f.f_ffree; s->f_favail = f.f_ffree; s->f_fsid = 0; s->f_flag = 0; s->f_namemax = f.f_namelen; return 0; }
static inline int fstatvfs(int fd, struct statvfs* s) {
    struct statfs f; int r = fstatfs(fd, &f); if (r) return r;
    s->f_bsize = f.f_bsize; s->f_frsize = f.f_bsize; s->f_blocks = f.f_blocks; s->f_bfree = f.f_bfree; s->f_bavail = f.f_bavail;
    s->f_files = f.f_files; s->f_ffree = f.f_ffree; s->f_favail = f.f_ffree; s->f_fsid = 0; s->f_flag = 0; s->f_namemax = f.f_namelen; return 0; }
#ifdef __cplusplus
}
#endif
#endif
