#!/usr/bin/env python3
"""Self-check: can every ELF file of an initramfs be mapped and protected on 16 KB pages? usage: check-elf.py initrd.gz
Per file: LOAD segments congruent modulo 16 KB, and the RELRO end (the linker rounds it up to a page) either on a 16 KB
boundary or with no other writable data below the next one. Exit 1 if a file fails."""
import gzip, struct, sys
P = 16384


def bad(b):
    off, = struct.unpack_from("<Q", b, 32)
    size, n = struct.unpack_from("<HH", b, 54)
    ph = [struct.unpack_from("<IIQQQQQQ", b, off + i * size) for i in range(n)]   # type flags off vaddr paddr filesz memsz align
    load = [p for p in ph if p[0] == 1]
    if any((p[3] - p[2]) % P for p in load):
        return "segment not congruent modulo 16 KB (align %#x)" % min(p[7] for p in load)
    for r in ph:
        if r[0] == 0x6474e552:
            end = r[3] + r[6]
            up = -(-end // P) * P
            if end % P and any(p[1] & 2 and p[3] + p[6] > end and p[3] < up for p in load):
                return "writable data on the last RELRO page (RELRO ends at %#x)" % end
    return None


data = gzip.open(sys.argv[1]).read()
i, seen, fails = 0, 0, []
while data[i:i + 6] == b"070701":
    h = [int(data[i + 6 + 8 * k:i + 14 + 8 * k], 16) for k in range(13)]
    mode, size, namelen = h[1], h[6], h[11]
    name = data[i + 110:i + 110 + namelen - 1].decode()
    start = (i + 110 + namelen + 3) & ~3
    body = data[start:start + size]
    i = (start + size + 3) & ~3
    if name == "TRAILER!!!":
        break
    # 64-bit AArch64 ELF only (ART's oat files in the image would be made on the target)
    if mode & 0o170000 == 0o100000 and body[:5] == b"\x7fELF\x02" and body[18:20] == b"\xb7\x00" and body[16] in (2, 3):
        seen += 1
        why = bad(body)
        if why:
            fails.append("%s: %s" % (name, why))
print("\n".join(fails))
print("check-elf: %d ELF files, %d cannot live on 16 KB pages" % (seen, len(fails)))
sys.exit(1 if fails or not seen else 0)
