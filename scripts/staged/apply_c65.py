#!/usr/bin/env python3
"""C65: HW video decode on the GT-I8200 (Marvell CODA7542 / OMX.MARVELL.VIDEO.*), hardware priority (user, 2026-12-06).
The Marvell OMX components lack the Android native-buffer extensions, so AOSP 4.2 OMXNodeInstance rejected them
("OMX_GetExtensionIndex failed") and every video fell back to OMX.google.* software decoders. The stock Samsung
libstagefright_omx.so cannot be dropped in (mediaserver SIGBUS: its OMX object layout differs from our libmediaplayerservice).
Port of the stock "mrvl method", read from the stock I8200QJVUAOI1 binary (artifacts/scratch/omxdis, disassembly):
  - enableGraphicBuffers: extension missing -> log + OK (stock).
  - getGraphicBufferUsage: extension missing -> *usage |= 0x80000433 (stock bits: SW read/write often, HW_2D, Marvell private) + OK.
  - useGraphicBuffer: neither useAndroidNativeBuffer(2) -> lock the gralloc buffer for its address, OMX_UseBuffer with the size
    from the Marvell gralloc handle (int data[4]); for OMX.MARVELL.VIDEO.* components store the physical address (data[8])
    in the header word at byte 80 (Marvell's OMX_BUFFERHEADERTYPE appends nPhyAddr; the component allocates the header).
  - useBuffer: if the port has bBuffersContiguous, import the IMemory heap fd into ION and ask ION_PXA_PHYS for the
    physical address -> header byte 80 = phys + (pBuffer + nOffset - heap base). Failure -> error, as stock.
All under MRVL_HARDWARE (BoardConfig COMMON_GLOBAL_CFLAGS); other targets build the unchanged AOSP code.
Apply when no build runs; commit on jbr-dev in frameworks/av."""
import os
A = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
def patch(rel, pairs, tag="jbr [C65]"):
    p = A + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:70], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)

NOEXT_ENABLE = """    if (err != OMX_ErrorNone) {
        ALOGE("OMX_GetExtensionIndex failed");

        return StatusFromOMXError(err);
    }

    OMX_VERSIONTYPE ver;
    ver.s.nVersionMajor = 1;
    ver.s.nVersionMinor = 0;
    ver.s.nRevision = 0;
    ver.s.nStep = 0;
    EnableAndroidNativeBuffersParams params"""
NOEXT_USAGE = """    if (err != OMX_ErrorNone) {
        ALOGE("OMX_GetExtensionIndex failed");

        return StatusFromOMXError(err);
    }

    OMX_VERSIONTYPE ver;
    ver.s.nVersionMajor = 1;
    ver.s.nVersionMinor = 0;
    ver.s.nRevision = 0;
    ver.s.nStep = 0;
    GetAndroidNativeBufferUsageParams params"""
NOEXT_USE = """    if (err != OMX_ErrorNone) {
        ALOGE("OMX_GetExtensionIndex failed");

        return StatusFromOMXError(err);
    }

    BufferMeta *bufferMeta = new BufferMeta(graphicBuffer);"""
USEBUF_OK = """    CHECK_EQ(header->pAppPrivate, buffer_meta);

    *buffer = header;

    addActiveBuffer(portIndex, *buffer);

    return OK;
}

status_t OMXNodeInstance::useGraphicBuffer2_l("""

patch("frameworks/av/media/libstagefright/omx/OMXNodeInstance.cpp", [
("""#include <media/stagefright/MediaErrors.h>
""",
"""#include <media/stagefright/MediaErrors.h>

#ifdef MRVL_HARDWARE
// jbr [C65]: Marvell PXA986 OMX buffer path ("mrvl method"), ported from the stock Samsung libstagefright_omx.so.
#include <fcntl.h>
#include <string.h>
#include <sys/ioctl.h>
#include <ui/GraphicBuffer.h>
#include <hardware/gralloc.h>
#define JBR_MRVL_USAGE      0x80000433u   // stock: usage when getAndroidNativeBufferUsage is missing
#define JBR_ION_IOC_IMPORT  0xc0084905    // kernel 3.4 ion.h _IOWR('I', 5, struct ion_fd_data)
#define JBR_ION_IOC_CUSTOM  0xc0084906    // _IOWR('I', 6, struct ion_custom_data)
#define JBR_ION_PXA_PHYS    1             // pxa_ion.h
#define JBR_MRVL_GRALLOC_MAGIC 0x03141592 // Marvell gralloc private handle: 2 fds, 32 ints, magic in data[2]
struct jbr_ion_fd_data { void *handle; int fd; };
struct jbr_ion_custom_data { unsigned int cmd; unsigned long arg; };
struct jbr_ion_pxa_region { void *handle; unsigned long addr; size_t len; };

// Marvell's OMX_BUFFERHEADERTYPE appends nPhyAddr after the AOSP fields (byte 80); the component allocates the header.
static inline void jbrSetPhyAddr(OMX_BUFFERHEADERTYPE *header, OMX_U32 phys) {
    *(OMX_U32 *)((uint8_t *)header + 80) = phys;
}

static void jbrComponentName(OMX_HANDLETYPE handle, char name[128]) {
    OMX_VERSIONTYPE compVer, specVer;
    OMX_UUIDTYPE uuid;
    if (OMX_GetComponentVersion(handle, name, &compVer, &specVer, &uuid) != OMX_ErrorNone) name[0] = 0;
    name[127] = 0;
}

// Physical address of an ION-backed heap (stock: ION_IOC_IMPORT + ION_PXA_PHYS); 0 on failure.
static unsigned long jbrIonPhys(int heapFd) {
    int ion = open("/dev/ion", O_RDWR);
    if (ion < 0) {
        ALOGE("failed to open /dev/ion, ret:%d", ion);
        return 0;
    }
    jbr_ion_fd_data imp = { NULL, heapFd };
    unsigned long phys = 0;
    if (ioctl(ion, JBR_ION_IOC_IMPORT, &imp) < 0) {
        ALOGE("ION_IOC_IMPORT(fd %d) failed", heapFd);
    } else {
        jbr_ion_pxa_region region;
        memset(&region, 0, sizeof(region));
        region.handle = imp.handle;
        jbr_ion_custom_data custom = { JBR_ION_PXA_PHYS, (unsigned long)&region };
        if (ioctl(ion, JBR_ION_IOC_CUSTOM, &custom) < 0) {
            ALOGE("failed to get physical address from ION");
        } else {
            phys = region.addr;
        }
    }
    close(ion);   // also drops the imported handle
    return phys;
}
#endif
"""),
(NOEXT_ENABLE, NOEXT_ENABLE.replace("""        ALOGE("OMX_GetExtensionIndex failed");
""", """#ifdef MRVL_HARDWARE
        // jbr [C65]: Marvell components have no native-buffer extension; buffers go through useGraphicBuffer's mrvl path
        ALOGI("OMX_GetExtensionIndex OMX.google.android.index.enableAndroidNativeBuffers failed, turn to mrvl method");
        return OK;
#endif
        ALOGE("OMX_GetExtensionIndex failed");
""")),
(NOEXT_USAGE, NOEXT_USAGE.replace("""        ALOGE("OMX_GetExtensionIndex failed");
""", """#ifdef MRVL_HARDWARE
        ALOGI("OMX_GetExtensionIndex OMX.google.android.index.getAndroidNativeBufferUsage failed, turn to mrvl method");
        *usage |= JBR_MRVL_USAGE;   // jbr [C65]
        return OK;
#endif
        ALOGE("OMX_GetExtensionIndex failed");
""")),
(USEBUF_OK, """    CHECK_EQ(header->pAppPrivate, buffer_meta);

#ifdef MRVL_HARDWARE
    {   // jbr [C65]: contiguous (DMA) ports need the physical address of the buffer
        OMX_PARAM_PORTDEFINITIONTYPE def;
        memset(&def, 0, sizeof(def));
        def.nSize = sizeof(def);
        def.nVersion.s.nVersionMajor = 1;
        def.nPortIndex = portIndex;
        OMX_ERRORTYPE perr = OMX_GetParameter(mHandle, OMX_IndexParamPortDefinition, &def);
        if (perr != OMX_ErrorNone) {
            ALOGE("%s::%d:Error getting OMX_IndexParamPortDefinition", __FUNCTION__, __LINE__);
            OMX_FreeBuffer(mHandle, portIndex, header);
            delete buffer_meta;
            *buffer = 0;
            return StatusFromOMXError(perr);
        }
        if (def.bBuffersContiguous == OMX_TRUE) {
            sp<IMemoryHeap> heap = params->getMemory(NULL, NULL);
            unsigned long phys = heap != NULL ? jbrIonPhys(heap->getHeapID()) : 0;
            if (phys == 0) {
                // stock returns the error too (OMXCodec then tries the next, software decoder); we also release the buffer
                OMX_FreeBuffer(mHandle, portIndex, header);
                delete buffer_meta;
                *buffer = 0;
                return UNKNOWN_ERROR;
            }
            jbrSetPhyAddr(header, phys + ((uint8_t *)header->pBuffer + header->nOffset - (uint8_t *)heap->getBase()));
            char name[128];
            jbrComponentName(mHandle, name);
            ALOGD("[%s] useBuffer(port %lu) from ion: nPhyAddr = %p", name, portIndex,
                    (void *)*(OMX_U32 *)((uint8_t *)header + 80));
        }
    }
#endif

    *buffer = header;

    addActiveBuffer(portIndex, *buffer);

    return OK;
}

status_t OMXNodeInstance::useGraphicBuffer2_l("""),
(NOEXT_USE, """    if (err != OMX_ErrorNone) {
#ifdef MRVL_HARDWARE
        return jbrMrvlUseGraphicBuffer_l(portIndex, graphicBuffer, buffer);   // jbr [C65]
#endif
        ALOGE("OMX_GetExtensionIndex failed");

        return StatusFromOMXError(err);
    }

    BufferMeta *bufferMeta = new BufferMeta(graphicBuffer);"""),
("""status_t OMXNodeInstance::useGraphicBuffer(
        OMX_U32 portIndex, const sp<GraphicBuffer>& graphicBuffer,
        OMX::buffer_id *buffer) {""",
"""#ifdef MRVL_HARDWARE
// jbr [C65]: stock "mrvl method" for components without useAndroidNativeBuffer: plain OMX_UseBuffer on the gralloc
// buffer's CPU address, physical address from the Marvell gralloc handle for OMX.MARVELL.VIDEO.* components.
status_t OMXNodeInstance::jbrMrvlUseGraphicBuffer_l(
        OMX_U32 portIndex, const sp<GraphicBuffer>& graphicBuffer,
        OMX::buffer_id *buffer) {
    const native_handle_t *h = graphicBuffer->handle;
    if (h == NULL || h->version != (int)sizeof(native_handle_t) || h->numFds != 2 || h->numInts != 32
            || h->data[2] != JBR_MRVL_GRALLOC_MAGIC) {
        // stock logs and carries on; we refuse, since size/phys below would be read from a foreign handle
        ALOGE("handle:%p, version:0x%x, numInts:%d, numFds:%d, magic:0x%x", h,
                h ? h->version : 0, h ? h->numInts : 0, h ? h->numFds : 0, (h && h->numInts > 0) ? h->data[2] : 0);
        *buffer = 0;
        return UNKNOWN_ERROR;
    }
    OMX_U32 size = h->data[4];
    OMX_U32 phys = h->data[8];

    void *vaddr = NULL;
    status_t lerr = graphicBuffer->lock(GRALLOC_USAGE_SW_READ_OFTEN | GRALLOC_USAGE_SW_WRITE_OFTEN, &vaddr);
    if (lerr != OK || vaddr == NULL) {
        ALOGE("GraphicBuffer lock failed (%d)", lerr);
        *buffer = 0;
        return UNKNOWN_ERROR;
    }

    BufferMeta *bufferMeta = new BufferMeta(graphicBuffer);
    OMX_BUFFERHEADERTYPE *header;
    OMX_ERRORTYPE err = OMX_UseBuffer(
            mHandle, &header, portIndex, bufferMeta, size, static_cast<OMX_U8 *>(vaddr));
    graphicBuffer->unlock();

    if (err != OMX_ErrorNone) {
        ALOGE("OMX_UseBuffer failed with error %d (0x%08x)", err, err);
        delete bufferMeta;
        *buffer = 0;
        return UNKNOWN_ERROR;
    }

    CHECK_EQ(header->pAppPrivate, bufferMeta);

    char name[128];
    jbrComponentName(mHandle, name);
    if (!strncmp(name, "OMX.MARVELL.VIDEO.", 18)) {
        jbrSetPhyAddr(header, phys);
    }

    *buffer = header;

    addActiveBuffer(portIndex, *buffer);

    return OK;
}
#endif

status_t OMXNodeInstance::useGraphicBuffer(
        OMX_U32 portIndex, const sp<GraphicBuffer>& graphicBuffer,
        OMX::buffer_id *buffer) {"""),
])

patch("frameworks/av/media/libstagefright/include/OMXNodeInstance.h", [(
"""    status_t useGraphicBuffer2_l(""",
"""#ifdef MRVL_HARDWARE
    status_t jbrMrvlUseGraphicBuffer_l(   // jbr [C65]
            OMX_U32 portIndex, const sp<GraphicBuffer> &graphicBuffer,
            OMX::buffer_id *buffer);
#endif
    status_t useGraphicBuffer2_l(""")])
