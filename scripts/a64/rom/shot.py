#!/usr/bin/env python3
"""Picture of the running arm64 VM's framebuffer (640x480 RGB565, two pages) as PNG. usage: shot.py OUT.png [ADB_PORT]"""
import struct, subprocess, sys, tempfile, zlib

W, H = 640, 480
serial = "127.0.0.1:%s" % (sys.argv[2] if len(sys.argv) > 2 else 6555)     # only ever our own VM
subprocess.run(["adb", "connect", serial], stdout=subprocess.DEVNULL, check=True)


def adb(*args):
    return subprocess.run(["adb", "-s", serial] + list(args), stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, check=True, timeout=60).stdout


# the page on screen: yoffset of fb0 (sysfs "pan" is "x,y"). This adbd has no exec-out: dd to a file, then pull.
y = int(adb("shell", "/sbin/busybox cat /sys/class/graphics/fb0/pan").decode().strip().split(",")[1])
adb("shell", "/sbin/busybox dd if=/dev/graphics/fb0 of=/data/local/tmp/fb.raw bs=%d skip=%d count=%d 2>&1; echo ok" % (W * 2, y, H))
with tempfile.TemporaryDirectory() as d:
    adb("pull", "/data/local/tmp/fb.raw", d + "/fb.raw")
    raw = open(d + "/fb.raw", "rb").read()
assert len(raw) == W * H * 2, len(raw)
rows = bytearray()
for r in range(H):
    rows.append(0)
    for v in struct.unpack_from("<%dH" % W, raw, r * W * 2):
        rows += bytes(((v >> 11) * 255 // 31, (v >> 5 & 63) * 255 // 63, (v & 31) * 255 // 31))
chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
with open(sys.argv[1], "wb") as f:
    f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 2, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(bytes(rows))) + chunk(b"IEND", b""))
