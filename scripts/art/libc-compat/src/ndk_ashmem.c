/* jbr [libandroid API 26]: ASharedMemory_* on top of the kernel's /dev/ashmem (present on 3.4 Android kernels). */
#include <fcntl.h>
#include <string.h>
#include <sys/ioctl.h>
#include <unistd.h>
#include <errno.h>
#define ASHMEM_NAME_LEN 256
#define __ASHMEMIOC 0x77
#define ASHMEM_SET_NAME _IOW(__ASHMEMIOC, 1, char[ASHMEM_NAME_LEN])
#define ASHMEM_SET_SIZE _IOW(__ASHMEMIOC, 3, unsigned long)
#define ASHMEM_GET_SIZE _IO(__ASHMEMIOC, 4)
#define ASHMEM_SET_PROT_MASK _IOW(__ASHMEMIOC, 5, unsigned long)
int ASharedMemory_create(const char* name, unsigned long size) {
    int fd = open("/dev/ashmem", O_RDWR | O_CLOEXEC); if (fd < 0) return -1;
    char buf[ASHMEM_NAME_LEN]; memset(buf, 0, sizeof(buf)); if (name) strncpy(buf, name, sizeof(buf) - 1);
    if (ioctl(fd, ASHMEM_SET_NAME, buf) < 0 || ioctl(fd, ASHMEM_SET_SIZE, size) < 0) { int e = errno; close(fd); errno = e; return -1; }
    return fd;
}
unsigned long ASharedMemory_getSize(int fd) { return ioctl(fd, ASHMEM_GET_SIZE, NULL); }
int ASharedMemory_setProt(int fd, int prot) { return ioctl(fd, ASHMEM_SET_PROT_MASK, prot); }
