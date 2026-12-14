#!/usr/bin/env python3
"""List class names (dotted) of all classes*.dex in an apk/dex: dexclasses.py APK  -> stdout (one per line)"""
import sys, zipfile, struct
def classes(data):
    (str_n, str_off, type_n, type_off, cls_n, cls_off) = struct.unpack_from("<6I", data, 0x38)[0:6] if False else (None,)*6
    str_n, str_off = struct.unpack_from("<II", data, 0x38)
    type_n, type_off = struct.unpack_from("<II", data, 0x40)
    cls_n, cls_off = struct.unpack_from("<II", data, 0x60)
    def string(i):
        off = struct.unpack_from("<I", data, str_off + 4 * i)[0]
        while data[off] & 0x80: off += 1       # skip uleb128 utf16 length
        off += 1; e = data.index(b"\0", off)
        return data[off:e].decode("utf-8", "replace")
    out = []
    for c in range(cls_n):
        t = struct.unpack_from("<I", data, cls_off + 32 * c)[0]
        d = string(struct.unpack_from("<I", data, type_off + 4 * t)[0])
        out.append(d[1:-1].replace("/", ".") if d.startswith("L") else d)
    return out
p = sys.argv[1]
if p.endswith(".dex"): blobs = [open(p, "rb").read()]
else:
    z = zipfile.ZipFile(p); blobs = [z.read(n) for n in z.namelist() if n.startswith("classes") and n.endswith(".dex")]
for b in blobs:
    for c in classes(b): print(c)
