#!/usr/bin/env python3
"""C66: fix the C65 camera-recording regression (device agent, 2026-12-06 01:43).
CODA7542ENCODER's input port reports bBuffersContiguous, but OMXCodec gives it ashmem (MemoryDealer) buffers, not ION;
C65 then failed ION_IOC_IMPORT and returned an error -> "init failed", no recording. Before C65 the encoder worked with
plain OMX_UseBuffer, so a non-ION heap now keeps the buffer without a physical address (pre-C65 behaviour); ION heaps
still get nPhyAddr. Apply on top of C65; commit on jbr-dev in frameworks/av."""
import os
A = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
def patch(rel, pairs, tag="jbr [C66]"):
    p = A + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:70], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)
patch("frameworks/av/media/libstagefright/omx/OMXNodeInstance.cpp", [
("""    if (ioctl(ion, JBR_ION_IOC_IMPORT, &imp) < 0) {
        ALOGE("ION_IOC_IMPORT(fd %d) failed", heapFd);""",
"""    if (ioctl(ion, JBR_ION_IOC_IMPORT, &imp) < 0) {
        ALOGV("ION_IOC_IMPORT(fd %d) failed: not an ION heap", heapFd);   // jbr [C66]: ashmem heaps are normal""",
),
("""            if (phys == 0) {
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
        }""",
"""            // jbr [C66]: a non-ION (ashmem) heap keeps the buffer without nPhyAddr, as before C65 (CODA7542ENCODER input)
            if (phys != 0) {
                jbrSetPhyAddr(header, phys + ((uint8_t *)header->pBuffer + header->nOffset - (uint8_t *)heap->getBase()));
                char name[128];
                jbrComponentName(mHandle, name);
                ALOGD("[%s] useBuffer(port %lu) from ion: nPhyAddr = %p", name, portIndex,
                        (void *)*(OMX_U32 *)((uint8_t *)header + 80));
            }
        }"""),
])
