#!/usr/bin/env python3
"""C43 (device findings 2026-12-04, verified by the device-orchestrator against stock libbinder.so / libwebcore.so):
(1) MemoryHeapBase ION support (Marvell camera still capture: camera.mrvl.so does `new(60)` + MemoryHeapBase(ion_fd, size, 0, 0);
    AOSP mmap()s /dev/ion directly -> fails -> mediaserver SIGSEGV). Under MRVL_HARDWARE: `int mIonFd` after mOffset (+32 ->
    sizeof 60 like stock), mapion() = ION_IOC_ALLOC (carveout heap, 4K align) + ION_IOC_SHARE + mmap of the shared fd, dispose()
    frees the ION handle (IMPORT + FREE). The fd constructor uses mapion only when the fd is /dev/ion (readlink), the device
    constructor when device == "/dev/ion"; every other caller keeps mapfd(). ION structs/ioctls local (3.4 Marvell ABI: alloc 20 B
    0xc0144900, share/import 8 B 0xc0084904/0xc0084905, free 4 B 0xc0044901).
(2) WebKit tiles: Vivante GC1000 corrupts the GpuUpload path (FBO + glCopyTexSubImage2D from a SW-locked SurfaceTexture) in
    256x256 shear; stock Samsung forces CpuUpload. Under MRVL_HARDWARE: default CpuUpload and setTextureUploadType() ignores GpuUpload.
Other targets (QEMU) unchanged. Apply when no build uses the tree; commit on jbr-dev in frameworks/native and external/webkit."""
import os
T = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
def edit(rel, old, new, marker):
    p = T + rel; s = open(p).read()
    if marker in s: print("already:", rel); return
    assert old in s, (rel, old[:70]); open(p, "w").write(s.replace(old, new, 1)); print("patched:", rel)
M = "jbr [device C43]"
H = "frameworks/native/include/binder/MemoryHeapBase.h"
edit(H, "    status_t mapfd(int fd, size_t size, uint32_t offset = 0);\n",
        "    status_t mapfd(int fd, size_t size, uint32_t offset = 0);\n#ifdef MRVL_HARDWARE\n    status_t mapion(int fd, size_t size, uint32_t offset = 0);   // " + M + "\n#endif\n", M)
edit(H, "    uint32_t    mOffset;\n};", "    uint32_t    mOffset;\n#ifdef MRVL_HARDWARE\n    int         mIonFd;   // " + M + ": stock Samsung layout (+32, sizeof 60)\n#endif\n};", "int         mIonFd;")
C = "frameworks/native/libs/binder/MemoryHeapBase.cpp"
s = open(T + C).read()
if M not in s:
    s = s.replace("#include <binder/MemoryHeapBase.h>\n", '''#include <binder/MemoryHeapBase.h>

#ifdef MRVL_HARDWARE
// ''' + M + ''': Marvell PXA986 3.4 kernel ION ABI (verified against stock libbinder.so and kernel_i8200 ion.h)
#include <stdio.h>
#include <string.h>
struct jbr_ion_allocation_data { size_t len; size_t align; unsigned int heap_mask; unsigned int flags; void* handle; };
struct jbr_ion_fd_data { void* handle; int fd; };
struct jbr_ion_handle_data { void* handle; };
#define JBR_ION_IOC_ALLOC  0xc0144900
#define JBR_ION_IOC_FREE   0xc0044901
#define JBR_ION_IOC_SHARE  0xc0084904
#define JBR_ION_IOC_IMPORT 0xc0084905
#define JBR_ION_HEAP_CARVEOUT_MASK (1 << 2)
#define JBR_ION_FLAG_CACHED 1
#define JBR_ION_FLAG_CACHED_NEEDS_SYNC 2
static bool jbr_is_ion_fd(int fd) {
    char path[32], target[64];
    snprintf(path, sizeof(path), "/proc/self/fd/%d", fd);
    ssize_t n = readlink(path, target, sizeof(target) - 1);
    if (n <= 0) return false;
    target[n] = 0;
    return strcmp(target, "/dev/ion") == 0;
}
#define JBR_ION_INIT , mIonFd(-1)
#else
#define JBR_ION_INIT
#endif
''', 1)
    # every constructor initialiser list ends with mOffset(0)
    n = s.count("mDevice(0), mNeedUnmap(false), mOffset(0)\n") + s.count("mDevice(NULL), mNeedUnmap(false), mOffset(0)\n")
    assert n == 4, n
    s = s.replace("mNeedUnmap(false), mOffset(0)\n", "mNeedUnmap(false), mOffset(0) JBR_ION_INIT\n")
    old = '''        if (mapfd(fd, size) == NO_ERROR) {
            mDevice = device;
        }'''
    new = '''#ifdef MRVL_HARDWARE
        if (strcmp(device, "/dev/ion") == 0) {   // ''' + M + '''
            if (mapion(fd, size) == NO_ERROR) mDevice = device;
            return;
        }
#endif
        if (mapfd(fd, size) == NO_ERROR) {
            mDevice = device;
        }'''
    assert old in s; s = s.replace(old, new, 1)
    old = "    mapfd(dup(fd), size, offset);\n}"
    new = '''#ifdef MRVL_HARDWARE
    if (jbr_is_ion_fd(fd)) {   // ''' + M + '''
        mapion(dup(fd), size, offset);
        return;
    }
#endif
    mapfd(dup(fd), size, offset);
}'''
    assert old in s; s = s.replace(old, new, 1)
    old = "MemoryHeapBase::~MemoryHeapBase()"
    new = '''#ifdef MRVL_HARDWARE
// ''' + M + ''': allocate from the ION carveout heap, share it as a dma-buf fd and map that (stock Samsung libbinder behaviour)
status_t MemoryHeapBase::mapion(int ion_fd, size_t size, uint32_t offset)
{
    if (size == 0) {
        close(ion_fd);
        return -EINVAL;
    }
    jbr_ion_allocation_data alloc;
    memset(&alloc, 0, sizeof(alloc));
    alloc.len = size;
    alloc.align = 4096;
    alloc.heap_mask = JBR_ION_HEAP_CARVEOUT_MASK;
    alloc.flags = (mFlags & NO_CACHING) ? 0 : (JBR_ION_FLAG_CACHED | JBR_ION_FLAG_CACHED_NEEDS_SYNC);
    if (ioctl(ion_fd, JBR_ION_IOC_ALLOC, &alloc) < 0) {
        int err = errno;
        ALOGE("ION_IOC_ALLOC(size=%u) failed (%s)", uint32_t(size), strerror(err));
        close(ion_fd);
        return -err;
    }
    jbr_ion_fd_data share;
    share.handle = alloc.handle;
    share.fd = -1;
    if (ioctl(ion_fd, JBR_ION_IOC_SHARE, &share) < 0) {
        int err = errno;
        ALOGE("ION_IOC_SHARE failed (%s)", strerror(err));
        jbr_ion_handle_data h;
        h.handle = alloc.handle;
        ioctl(ion_fd, JBR_ION_IOC_FREE, &h);
        close(ion_fd);
        return -err;
    }
    if ((mFlags & DONT_MAP_LOCALLY) == 0) {
        void* base = mmap(0, size, PROT_READ|PROT_WRITE, MAP_SHARED, share.fd, offset);
        if (base == MAP_FAILED) {
            int err = errno;
            ALOGE("mmap(ion fd=%d, size=%u) failed (%s)", share.fd, uint32_t(size), strerror(err));
            jbr_ion_handle_data h;
            h.handle = alloc.handle;
            ioctl(ion_fd, JBR_ION_IOC_FREE, &h);
            close(share.fd);
            close(ion_fd);
            return -err;
        }
        mBase = base;
        mNeedUnmap = true;
    } else {
        mBase = 0;
        mNeedUnmap = false;
    }
    mIonFd = ion_fd;
    mFD = share.fd;
    mSize = size;
    mOffset = offset;
    return NO_ERROR;
}
#endif

MemoryHeapBase::~MemoryHeapBase()'''
    assert old in s; s = s.replace(old, new, 1)
    old = '''        mBase = 0;
        mSize = 0;
        close(fd);
    }
}'''
    new = '''        mBase = 0;
        mSize = 0;
#ifdef MRVL_HARDWARE
        if (mIonFd >= 0) {   // ''' + M + ''': release the ION buffer behind the shared fd
            jbr_ion_fd_data imp;
            imp.handle = 0;
            imp.fd = fd;
            if (ioctl(mIonFd, JBR_ION_IOC_IMPORT, &imp) >= 0) {
                jbr_ion_handle_data h;
                h.handle = imp.handle;
                ioctl(mIonFd, JBR_ION_IOC_FREE, &h);
            }
            close(mIonFd);
            mIonFd = -1;
        }
#endif
        close(fd);
    }
}'''
    assert old in s; s = s.replace(old, new, 1)
    open(T + C, "w").write(s); print("patched:", C)
else:
    print("already:", C)
W = "external/webkit/Source/WebCore/platform/graphics/android/rendering/"
edit(W + "TransferQueue.h", "#define DEFAULT_UPLOAD_TYPE GpuUpload\n",
     "#ifdef MRVL_HARDWARE\n// " + M + ": Vivante GC1000 corrupts the GpuUpload (FBO + glCopyTexSubImage2D) path in 256x256 tiles; stock Samsung uses CpuUpload\n#define DEFAULT_UPLOAD_TYPE CpuUpload\n#else\n#define DEFAULT_UPLOAD_TYPE GpuUpload\n#endif\n", M)
edit(W + "TransferQueue.cpp", "    android::Mutex::Autolock lock(m_transferQueueItemLocks);\n    if (m_currentUploadType == type)\n        return;\n",
     "    android::Mutex::Autolock lock(m_transferQueueItemLocks);\n#ifdef MRVL_HARDWARE\n    type = CpuUpload;   // " + M + ": never switch back to the broken Vivante GPU upload path\n#endif\n    if (m_currentUploadType == type)\n        return;\n", M)
print("C43 applied")
