#!/usr/bin/env python3
"""bootimg.py BOOT.img [OUT_DIR]: inspect/unpack an Android boot.img (header v0-v2; MediaTek 512-byte section headers are stripped) and print the BoardConfig.mk lines
that reproduce it. Writes OUT_DIR/{kernel,ramdisk.gz,second,dtb,cmdline.txt,boardconfig.txt}; unpack the ramdisk with:  mkdir r; cd r; gzip -dc ../ramdisk.gz | cpio -id
(the ramdisk holds the stock init*.rc, fstab and ueventd: they are the best documentation of a device you have no sources for).
Also detects: Rockchip/other wrappers (prints a hint), a gzip/LZ4/LZO/XZ kernel, and the Linux version string inside the kernel."""
import struct, sys, os, gzip, re
def al(n, p): return (n + p - 1) // p * p
def strip_mtk(b):
    return b[512:] if b[:4] == b"\x88\x16\x88\x58" else b
def main():
    if len(sys.argv) < 2: sys.exit(__doc__)
    b = open(sys.argv[1], "rb").read(); out = sys.argv[2] if len(sys.argv) > 2 else os.path.splitext(sys.argv[1])[0] + "-unpacked"
    off = b.find(b"ANDROID!")
    if off < 0: sys.exit("no ANDROID! magic: not an Android boot image (Rockchip: use rkImageMaker/unpack resource.img; Qualcomm/Samsung may wrap it, try binwalk; Intel: osip)")
    b = b[off:]
    ks, ka, rs, ra, ss, sa, ta, pg, hv_or_dt, osv = struct.unpack("<IIIIIIIIII", b[8:48])
    name = b[48:64].split(b"\0")[0].decode("latin1"); cmd = (b[64:576].split(b"\0")[0] + b[608:1632].split(b"\0")[0]).decode("latin1")
    hv = hv_or_dt if hv_or_dt < 8 else 0
    os.makedirs(out, exist_ok=True); o = pg
    def sec(n, nm):
        nonlocal o
        d = b[o:o + n]; o += al(n, pg)
        if n: open(os.path.join(out, nm), "wb").write(strip_mtk(d) if nm in ("kernel", "ramdisk.gz") else d)
        return strip_mtk(d)
    k = sec(ks, "kernel"); r = sec(rs, "ramdisk.gz"); s = sec(ss, "second")
    dts = 0
    if hv >= 1: ds = struct.unpack("<I", b[1648:1652])[0] if hv >= 2 else 0
    else: ds = hv_or_dt  # header v0 field 'dt_size' sits where os_version is on newer headers; Samsung/QCOM put the size here
    if hv >= 2 and ds: sec(ds, "dtb")
    open(os.path.join(out, "cmdline.txt"), "w").write(cmd + "\n")
    ver = re.search(rb"Linux version [^\n\0]{10,160}", k or b"")
    if not ver and k[:2] == b"\x1f\x8b":
        try: ver = re.search(rb"Linux version [^\n\0]{10,160}", gzip.decompress(k))
        except Exception: pass
    if not ver:   # zImage = decompressor stub + gzip payload
        import zlib
        for m in re.finditer(rb"\x1f\x8b\x08", k[:65536]):
            try:
                d = zlib.decompressobj(31).decompress(k[m.start():m.start() + 6000000])
                ver = re.search(rb"Linux version [^\n\0]{10,160}", d)
                if ver: break
            except Exception: pass
    kc = "gzip" if k[:2] == b"\x1f\x8b" else "xz" if k[:6] == b"\xfd7zXZ\x00" else "lz4" if k[:4] in (b"\x02!L\x18", b"\x04\"M\x18") else "raw/zImage" if b"\x18\x28\x6f\x01" in k[:80] or k[36:40] == b"\x18\x28\x6f\x01" else "unknown"
    rc = "gzip" if r[:2] == b"\x1f\x8b" else "lz4" if r[:4] in (b"\x02!L\x18", b"\x04\"M\x18") else "xz" if r[:6] == b"\xfd7zXZ\x00" else "unknown"
    base = ka - 0x8000
    lines = ["BOARD_KERNEL_CMDLINE := %s" % cmd, "BOARD_KERNEL_BASE := 0x%08x" % base, "BOARD_KERNEL_PAGESIZE := %d" % pg,
             "BOARD_MKBOOTIMG_ARGS := --ramdisk_offset 0x%08x --tags_offset 0x%08x%s" % (ra - base, ta - base, (" --second_offset 0x%08x" % (sa - base)) if ss else "")]
    open(os.path.join(out, "boardconfig.txt"), "w").write("\n".join(lines) + "\n")
    print("boot image: header v%d page %d name '%s'" % (hv, pg, name))
    print("kernel  %9d B @0x%08x (%s)   %s" % (ks, ka, kc, ver.group(0).decode("latin1") if ver else "no version string (compressed kernel: gzip -dc)"))
    print("ramdisk %9d B @0x%08x (%s)    second %d B  tags @0x%08x" % (rs, ra, rc, ss, ta))
    print("cmdline: " + cmd); print("\n# put into BoardConfig.mk:"); print("\n".join(lines)); print("\nunpacked to", out)
main()
