#!/usr/bin/env python3
"""Prototype of an install-time converter: rewrite an arm64 library so that a 16 KB kernel can map it. Virtual addresses
(and so all code, relocations and symbols) stay; only the file layout and the program headers change:
file offset = virtual address, PT_LOADs that share a 16 KB page become one (permissions = union), PT_GNU_RELRO is cut to
pages that hold nothing else, section headers are dropped.
usage: convert-elf.py IN.so OUT.so   |   convert-elf.py --corpus   (converts every library in corpus/apks that needs it
and checks the result). Code that has 4096 compiled in (own allocator, mprotect, mmap offsets) is NOT fixed by this."""
import glob, os, struct, sys, zipfile

P = 16384
PH = "<IIQQQQQQ"   # type flags offset vaddr paddr filesz memsz align
LOAD, RELRO, GNU_STACK = 1, 0x6474e552, 0x6474e551
down = lambda v: v // P * P
up = lambda v: -(-v // P) * P


def headers(b):
    off, = struct.unpack_from("<Q", b, 32)
    size, n = struct.unpack_from("<HH", b, 54)
    return off, size, [list(struct.unpack_from(PH, b, off + i * size)) for i in range(n)]


def problem(b):
    """why a 16 KB kernel with the plain linker cannot take this library, or None"""
    ph = headers(b)[2]
    load = sorted((p for p in ph if p[0] == LOAD), key=lambda p: p[3])
    if any((p[3] - p[2]) % P for p in load):
        return "offsets"
    if any(down(b_[3]) < up(a[3] + a[6]) and a[1] != b_[1] for a, b_ in zip(load, load[1:])):
        return "shared page"
    for r in ph:
        if r[0] == RELRO:
            end = r[3] + r[6]
            if end % P and any(p[1] & 2 and p[3] + p[6] > end and p[3] < up(end) for p in load):
                return "relro tail"
    return None


def convert(b):
    off, size, ph = headers(b)
    load = sorted((p for p in ph if p[0] == LOAD), key=lambda p: p[3])
    base = down(load[0][3])
    assert (load[0][3] - load[0][2]) % P == 0 and load[0][2] == 0, "headers would move"
    groups = []
    for p in load:
        if groups and down(p[3]) < up(max(q[3] + q[6] for q in groups[-1])):
            groups[-1].append(p)
        else:
            groups.append([p])
    image = bytearray(max(p[3] + p[5] for p in load) - base)
    for p in load:
        image[p[3] - base:p[3] - base + p[5]] = b[p[2]:p[2] + p[5]]
    merged = []
    for g in groups:
        v = g[0][3]
        flags = 0
        for q in g:
            flags |= q[1]
        merged.append([LOAD, flags, v - base, v, v, max(q[3] + q[5] for q in g) - v, max(q[3] + q[6] for q in g) - v, P])
    out, loads = [], iter(merged)
    for p in ph:
        if p[0] == LOAD:
            p = next(loads, [0] * 8)
        elif p[0] == RELRO:
            start, end = p[3], p[3] + p[6]
            if any(q[3] < start and q[3] + q[6] > down(start) for q in load):
                start = up(start)
            if any(q[3] + q[6] > end and q[3] < up(end) for q in load):
                end = down(end)
            p = [RELRO, p[1], start - base, start, start, end - start, end - start, p[7]] if end > start else [0] * 8
        elif p[0] != GNU_STACK and p[3]:
            p = p[:2] + [p[3] - base] + p[3:]
        out.append(p)
    for i, p in enumerate(out):
        struct.pack_into(PH, image, off + i * size, *p)
    struct.pack_into("<Q", image, 40, 0)          # e_shoff
    struct.pack_into("<HH", image, 60, 0, 0)      # e_shnum, e_shstrndx
    return bytes(image)


def corpus():
    root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
    why, apps, failed, wx, before, after = {}, set(), [], 0, 0, 0
    for apk in sorted(glob.glob(root + "/corpus/apks/*.apk")):
        z = zipfile.ZipFile(apk)
        for n in z.namelist():
            if not (n.startswith("lib/arm64-v8a/") and n.endswith(".so")):
                continue
            b = z.read(n)
            if b[:5] != b"\x7fELF\x02" or not problem(b):
                continue
            why[problem(b)] = why.get(problem(b), 0) + 1
            apps.add(os.path.basename(apk))
            try:
                c = convert(b)
                assert problem(c) is None, problem(c)
                before, after = before + len(b), after + len(c)
                wx += any(p[0] == LOAD and p[1] & 3 == 3 for p in headers(c)[2])
            except Exception as e:
                failed.append("%s %s: %r" % (os.path.basename(apk), n, e))
    print("need conversion:", why, "apps:", len(apps), "| failed:", len(failed), "| with a writable+executable segment:", wx,
          "| size %d -> %d bytes" % (before, after))
    print("\n".join(failed[:20]))
    return 1 if failed else 0


if __name__ == "__main__":
    if sys.argv[1] == "--corpus":
        sys.exit(corpus())
    data = open(sys.argv[1], "rb").read()
    open(sys.argv[2], "wb").write(convert(data) if problem(data) else data)
