#!/usr/bin/env python3
"""compose-boot.py KERNEL_BOOTIMG RAMDISK_BOOTIMG OUT: Android boot.img (header v0, page 2048) with the KERNEL of the first image and the RAMDISK of the second.
Why: our device build's boot.img carries the stock Samsung kernel; the phone runs a self-built KSM kernel (artifacts/device/backup/mmcblk0p10.img = donor). init .rc files live in the ramdisk,
so changing them needs a boot flash (Heimdall --KERNEL). Verifies kernel/ramdisk bounds, keeps the header fields (addresses, cmdline) of the kernel donor."""
import struct, sys, hashlib
def parse(p):
    b = open(p, "rb").read()
    m, ks, ka, rs, ra, ss, sa, ta, pg = struct.unpack("<8sIIIIIIII", b[:40])
    assert m == b"ANDROID!" and pg == 2048 and ss == 0, (p, m, pg, ss)
    k = b[pg:pg + ks]; ro = pg + ((ks + pg - 1) // pg) * pg; r = b[ro:ro + rs]
    return b, k, r
hb, k, _ = parse(sys.argv[1]); _, _, r = parse(sys.argv[2])
hdr = bytearray(hb[:2048])
struct.pack_into("<I", hdr, 16, len(r))                       # ramdisk size
hdr[576:608] = hashlib.sha1(k + r).digest() + b"\0" * 12      # id
pad = lambda x: x + b"\0" * ((-len(x)) % 2048)
open(sys.argv[3], "wb").write(bytes(hdr) + pad(k) + pad(r))
print("kernel", len(k), "ramdisk", len(r), "->", sys.argv[3])
