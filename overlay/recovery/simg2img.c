/* simg2img IN|- OUT : Android sparse image (or a plain image) to a partition or file, reading IN as a stream
 * so it can sit behind a pipe (unzip -p, tar -xO) without the image ever being in RAM or on disk twice.
 * Refuses an image larger than the target partition. CRC chunks are skipped: callers check sha1.
 * Copyright (C) 2026 JB-Reborn. Licensed under the Apache License, Version 2.0. */
#define _LARGEFILE64_SOURCE
#include <errno.h>
#include <fcntl.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <unistd.h>

#ifndef O_LARGEFILE
#define O_LARGEFILE 0
#endif

static unsigned char buf[65536];

static void die(const char *what)
{
    fprintf(stderr, "simg2img: %s%s%s\n", what, errno ? ": " : "", errno ? strerror(errno) : "");
    _exit(1);
}

/* reads exactly n bytes unless the input ends first */
static size_t get(int fd, void *p, size_t n)
{
    size_t done = 0;
    while (done < n) {
        ssize_t r = read(fd, (char *)p + done, n - done);
        if (r < 0 && errno == EINTR) continue;
        if (r < 0) die("read");
        if (r == 0) break;
        done += r;
    }
    return done;
}

static void need(int fd, void *p, size_t n)
{
    errno = 0;
    if (get(fd, p, n) != n) { errno = 0; die("input is truncated"); }
}

static void put(int fd, const void *p, size_t n)
{
    while (n) {
        ssize_t w = write(fd, p, n);
        if (w < 0 && errno == EINTR) continue;
        if (w <= 0) die("write");
        p = (const char *)p + w;
        n -= w;
    }
}

static void fits(uint64_t want, int isblk, int out)
{
    off64_t size;
    if (!isblk) return;
    size = lseek64(out, 0, SEEK_END);
    if (size < 0 || lseek64(out, 0, SEEK_SET) != 0) die("cannot size the partition");
    if (want > (uint64_t)size) { errno = 0; die("image is larger than the partition"); }
}

int main(int argc, char **argv)
{
    struct { uint32_t magic; uint16_t major, minor, fhdr, chdr; uint32_t blk, blocks, chunks, crc; } h;
    struct { uint16_t type, reserved; uint32_t blocks, bytes; } c;
    struct stat st;
    int in, out, isblk;
    size_t got, n;
    uint32_t i, j;
    uint64_t pos = 0, len, total;

    if (argc != 3) { fprintf(stderr, "usage: simg2img IN|- OUT\n"); return 2; }
    in = strcmp(argv[1], "-") ? open(argv[1], O_RDONLY | O_LARGEFILE) : 0;
    if (in < 0) die(argv[1]);
    isblk = stat(argv[2], &st) == 0 && S_ISBLK(st.st_mode);
    out = open(argv[2], O_WRONLY | O_LARGEFILE | (isblk ? 0 : O_CREAT | O_TRUNC), 0600);
    if (out < 0) die(argv[2]);

    got = get(in, &h, sizeof(h));
    if (got < sizeof(h) || h.magic != 0xed26ff3a) { /* plain image */
        if (got == 0) { errno = 0; die("empty input"); }
        put(out, &h, got);
        pos = got;
        while ((n = get(in, buf, sizeof(buf))) > 0) { put(out, buf, n); pos += n; }
        if (fsync(out) || close(out)) die("flush");
        return 0;
    }
    errno = 0;
    if (h.major != 1 || h.fhdr != 28 || h.chdr != 12 || h.blk == 0 || h.blk % 4) die("unsupported sparse format");
    total = (uint64_t)h.blk * h.blocks;
    fits(total, isblk, out);

    for (i = 0; i < h.chunks; i++) {
        need(in, &c, sizeof(c));
        len = (uint64_t)c.blocks * h.blk;
        errno = 0;
        if (pos + len > total) die("corrupt image (too many blocks)");
        if (c.type == 0xcac1) { /* raw */
            if (c.bytes != 12 + len) die("corrupt image (raw chunk)");
            for (uint64_t left = len; left; left -= n) {
                n = left > sizeof(buf) ? sizeof(buf) : (size_t)left;
                need(in, buf, n);
                put(out, buf, n);
            }
        } else if (c.type == 0xcac2) { /* fill */
            uint32_t v;
            need(in, &v, 4);
            for (j = 0; j < sizeof(buf) / 4; j++) memcpy(buf + j * 4, &v, 4);
            for (uint64_t left = len; left; left -= n) {
                n = left > sizeof(buf) ? sizeof(buf) : (size_t)left;
                put(out, buf, n);
            }
        } else if (c.type == 0xcac3) { /* don't care */
            if (lseek64(out, len, SEEK_CUR) < 0) die("seek");
        } else if (c.type == 0xcac4) { /* crc32 */
            need(in, buf, 4);
            len = 0;
        } else {
            die("unknown chunk type");
        }
        pos += len;
    }
    errno = 0;
    if (pos != total) die("input is truncated");
    if (!isblk && ftruncate64(out, total)) die("ftruncate");
    if (fsync(out) || close(out)) die("flush");
    /* drain the producer so that unzip/tar do not die of SIGPIPE */
    while (get(in, buf, sizeof(buf)) > 0) {}
    return 0;
}
