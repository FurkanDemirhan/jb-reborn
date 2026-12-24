#!/bin/sh
# Test of the "sideload-host" service added to minadbd: the function is cut out of the patched services.c, built
# natively in the container and driven by a script that does what `adb sideload` does. usage: overlay/recovery/test-sideload.sh
R=$(cd "$(dirname "$0")/../.." && pwd)
exec docker run --rm --platform linux/amd64 --cpus 1 -v "$R/aosp-4.2.2:/src:ro" -v "$R/overlay/recovery:/ov:ro" jbr-builder bash -c '
set -e; mkdir -p /tmp/t/bootable; cd /tmp/t; cp -r /src/bootable/recovery bootable/; patch -p1 -s < /ov/bootable-recovery.patch
{ cat <<C
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <fcntl.h>
#define ADB_SIDELOAD_FILENAME "/tmp/t/update.zip"
#define adb_close close
static int adb_creat(const char *p, int m) { return creat(p, m); }
static int readx(int fd, void *p, size_t n) { while (n) { ssize_t r = read(fd, p, n); if (r <= 0) return -1; p = (char *)p + r; n -= r; } return 0; }
static int writex(int fd, const void *p, size_t n) { while (n) { ssize_t r = write(fd, p, n); if (r <= 0) return -1; p = (const char *)p + r; n -= r; } return 0; }
C
sed -n "/^static void sideload_host_service/,/^}/p" bootable/recovery/minadbd/services.c
echo "int main(int c, char **v) { sideload_host_service(3, strdup(v[1])); return 1; }"; } > s.c
gcc -std=gnu99 -Wall -o s s.c
python3 - <<PY
import os, socket, subprocess
for size in (1, 65536, 200001):
    data = os.urandom(size)
    a, b = socket.socketpair()
    p = subprocess.Popen(["/tmp/t/s", "%d:65536" % size], pass_fds=[3], preexec_fn=lambda: os.dup2(b.fileno(), 3), stderr=subprocess.DEVNULL)
    b.close()
    while True:
        req = b""
        while len(req) < 8:
            req += a.recv(8 - len(req)) or b"EOF_____"
        if req in (b"DONEDONE", b"FAILFAIL", b"EOF_____"):
            break
        n = int(req)
        a.sendall(data[n * 65536:(n + 1) * 65536])
    assert req == b"DONEDONE" and p.wait() == 0 and open("/tmp/t/update.zip", "rb").read() == data, (size, req)
    print("PASS: sideload-host", size, "bytes")
PY'
