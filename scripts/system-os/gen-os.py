#!/usr/bin/env python3
"""C85: make android.system.* (API 21) real on 4.2.2 by delegating to libcore.io (Libcore.os). Generates into overlay/jbr-compat-src/android/system/:
Os.java (selected methods delegate, the rest keep the generated stub behaviour), OsConstants.java (runtime values from libcore.io.OsConstants),
ErrnoException.java, StructStat.java, StructTimespec.java (hand-written).  The input is the generated stub in aosp-4.2.2 (or the overlay copy if present).
Why: the scrcpy server's Os.write() returned 0 forever (stub) -> 100% CPU loop; any app using android.system.Os got no-ops."""
import os, re
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRC = R + "/aosp-4.2.2/frameworks/base/core/java/android/system/"
OV = R + "/overlay/jbr-compat-src/android/system/"
os.makedirs(OV, exist_ok=True)
def src(name):
    p = OV + name
    return open(p if os.path.exists(p) else SRC + name).read()

E = "libcore.io.Libcore.os"
def void(call, fn): return "try { %s; } catch (libcore.io.ErrnoException e) { throw jbrE(\"%s\", e); }" % (call, fn)
def ret(call, fn): return "try { return %s; } catch (libcore.io.ErrnoException e) { throw jbrE(\"%s\", e); }" % (call, fn)
def plain(call): return "return %s;" % call
def plainv(call): return "%s;" % call
T = {   # name/arity -> body
 "close/1": void(E + ".close(p0)", "close"), "fsync/1": void(E + ".fsync(p0)", "fsync"), "fdatasync/1": void(E + ".fdatasync(p0)", "fdatasync"),
 "ftruncate/2": void(E + ".ftruncate(p0, p1)", "ftruncate"), "chmod/2": void(E + ".chmod(p0, p1)", "chmod"),
 "chown/3": void(E + ".chown(p0, p1, p2)", "chown"), "fchmod/2": void(E + ".fchmod(p0, p1)", "fchmod"), "fchown/3": void(E + ".fchown(p0, p1, p2)", "fchown"),
 "lchown/3": void(E + ".lchown(p0, p1, p2)", "lchown"), "mkdir/2": void(E + ".mkdir(p0, p1)", "mkdir"), "rename/2": void(E + ".rename(p0, p1)", "rename"),
 "symlink/2": void(E + ".symlink(p0, p1)", "symlink"), "remove/1": void(E + ".remove(p0)", "remove"), "kill/2": void(E + ".kill(p0, p1)", "kill"),
 "listen/2": void(E + ".listen(p0, p1)", "listen"), "shutdown/2": void(E + ".shutdown(p0, p1)", "shutdown"),
 "bind/3": void(E + ".bind(p0, p1, p2)", "bind"), "connect/3": void(E + ".connect(p0, p1, p2)", "connect"),
 "msync/3": void(E + ".msync(p0, p1, p2)", "msync"), "munmap/2": void(E + ".munmap(p0, p1)", "munmap"), "mlock/2": void(E + ".mlock(p0, p1)", "mlock"),
 "munlock/2": void(E + ".munlock(p0, p1)", "munlock"), "mincore/3": void(E + ".mincore(p0, p1, p2)", "mincore"),
 "socketpair/5": void(E + ".socketpair(p0, p1, p2, p3, p4)", "socketpair"),
 "read/2": ret("jbrAdv(p1, " + E + ".read(p0, p1))", "read"), "read/4": ret(E + ".read(p0, p1, p2, p3)", "read"),
 "write/2": ret("jbrAdv(p1, " + E + ".write(p0, p1))", "write"), "write/4": ret(E + ".write(p0, p1, p2, p3)", "write"),
 "pread/3": ret("jbrAdv(p1, " + E + ".pread(p0, p1, p2))", "pread"), "pread/5": ret(E + ".pread(p0, p1, p2, p3, p4)", "pread"),
 "pwrite/3": ret("jbrAdv(p1, " + E + ".pwrite(p0, p1, p2))", "pwrite"), "pwrite/5": ret(E + ".pwrite(p0, p1, p2, p3, p4)", "pwrite"),
 "lseek/3": ret(E + ".lseek(p0, p1, p2)", "lseek"), "open/3": ret(E + ".open(p0, p1, p2)", "open"),
 "dup/1": ret(E + ".dup(p0)", "dup"), "dup2/2": ret(E + ".dup2(p0, p1)", "dup2"), "access/2": ret(E + ".access(p0, p1)", "access"),
 "pipe/0": ret(E + ".pipe()", "pipe"), "socket/3": ret(E + ".socket(p0, p1, p2)", "socket"), "setsid/0": ret(E + ".setsid()", "setsid"),
 "mmap/6": ret(E + ".mmap(p0, p1, p2, p3, p4, p5)", "mmap"),
 "accept/2": ret(E + ".accept(p0, p1)", "accept"), "getsockname/1": ret(E + ".getsockname(p0)", "getsockname"),
 "stat/1": ret("jbrStat(" + E + ".stat(p0))", "stat"), "lstat/1": ret("jbrStat(" + E + ".lstat(p0))", "lstat"), "fstat/1": ret("jbrStat(" + E + ".fstat(p0))", "fstat"),
 "isatty/1": plain(E + ".isatty(p0)"), "getenv/1": plain(E + ".getenv(p0)"), "environ/0": plain(E + ".environ()"),
 "getpid/0": plain(E + ".getpid()"), "getppid/0": plain(E + ".getppid()"), "getuid/0": plain(E + ".getuid()"), "geteuid/0": plain(E + ".geteuid()"),
 "getgid/0": plain(E + ".getgid()"), "getegid/0": plain(E + ".getegid()"), "gettid/0": plain("android.os.Process.myTid()"),
 "umask/1": plain(E + ".umask(p0)"), "strerror/1": plain(E + ".strerror(p0)"), "sysconf/1": plain(E + ".sysconf(p0)"),
 "gai_strerror/1": plain(E + ".gai_strerror(p0)"), "if_indextoname/1": plain(E + ".if_indextoname(p0)"), "inet_pton/2": plain(E + ".inet_pton(p0, p1)"),
}
s = src("Os.java")
done, left = set(), []
out = []
rx = re.compile(r"^(\s*public static (?:\S+(?:\[\])?) (\w+)\(([^)]*)\)(?: throws [^{]*?)? )\{.*\}\s*$")
for line in s.split("\n"):
    m = rx.match(line)
    if m:
        name, params = m.group(2), m.group(3)
        arity = 0 if not params.strip() else len(re.split(r",(?![^<]*>)", params))
        key = "%s/%d" % (name, arity)
        if key in T:
            out.append("%s{ %s }   // jbr [C85]" % (m.group(1), T[key])); done.add(key); continue
        left.append(key)
    out.append(line)
s = "\n".join(out)
helpers = '''
    // jbr [C85]: android.system.* delegates to libcore.io (the 4.2.2 implementation); translate exceptions and structs
    private static android.system.ErrnoException jbrE(String fn, libcore.io.ErrnoException e) {
        return new android.system.ErrnoException(fn, e.errno, e);
    }
    // 5.1 Posix advances the ByteBuffer position by the bytes transferred (maybeUpdateBufferPosition); 4.2.2's does not
    private static int jbrAdv(java.nio.ByteBuffer b, int n) {
        if (n > 0) b.position(b.position() + n);
        return n;
    }
    private static android.system.StructStat jbrStat(libcore.io.StructStat s) {
        if (s == null) return null;
        return new android.system.StructStat(s.st_dev, s.st_ino, s.st_mode, s.st_nlink, s.st_uid, s.st_gid, s.st_rdev,
                s.st_size, s.st_atime, s.st_mtime, s.st_ctime, s.st_blksize, s.st_blocks);
    }
'''
i = s.rstrip().rfind("}")
s = s[:i] + helpers + "}\n"
open(OV + "Os.java", "w").write(s)
print("Os.java: %d methods delegated, %d left as stubs; missing from table: %s" % (len(done), len(left), sorted(set(T) - done)))

# OsConstants: runtime values from libcore
lc = open(R + "/aosp-4.2.2/libcore/luni/src/main/java/libcore/io/OsConstants.java").read()
have = set(re.findall(r"public static final int (\w+) = placeholder\(\)", lc))
c = src("OsConstants.java")
n = 0
def sub(m):
    global n
    if m.group(1) in have:
        n += 1
        return "    public static final int %s = libcore.io.OsConstants.%s;   // jbr [C85]" % (m.group(1), m.group(1))
    return m.group(0)
c = re.sub(r"^\s*public static final int (\w+) = 0;.*$", sub, c, flags=re.M)
open(OV + "OsConstants.java", "w").write(c)
print("OsConstants.java: %d constants forwarded to libcore.io.OsConstants" % n)

H = "/* jbr [C85]: hand-written (replaces the generated stub). Licensed under the Apache License, Version 2.0. */\n\npackage android.system;\n\n"
open(OV + "ErrnoException.java", "w").write(H + '''import java.io.IOException;
import java.net.SocketException;

/** @hide */
public final class ErrnoException extends Exception {
    private final String functionName;
    public final int errno;

    public ErrnoException(String functionName, int errno) {
        this.functionName = functionName;
        this.errno = errno;
    }

    public ErrnoException(String functionName, int errno, Throwable cause) {
        super(cause);
        this.functionName = functionName;
        this.errno = errno;
    }

    @Override public String getMessage() {
        String errnoName = libcore.io.OsConstants.errnoName(errno);
        if (errnoName == null) errnoName = "errno " + errno;
        return functionName + " failed: " + errnoName + " (" + libcore.io.Libcore.os.strerror(errno) + ")";
    }

    public IOException rethrowAsIOException() throws IOException {
        IOException e = new IOException(getMessage());
        e.initCause(this);
        throw e;
    }

    public SocketException rethrowAsSocketException() throws SocketException {
        throw new SocketException(getMessage(), this);
    }
}
''')
open(OV + "StructTimespec.java", "w").write(H + '''/** @hide */
public final class StructTimespec implements Comparable<StructTimespec> {
    public final long tv_sec;
    public final long tv_nsec;

    public StructTimespec(long tv_sec, long tv_nsec) {
        this.tv_sec = tv_sec;
        this.tv_nsec = tv_nsec;
    }

    public int compareTo(StructTimespec o) {
        if (tv_sec != o.tv_sec) return tv_sec < o.tv_sec ? -1 : 1;
        return tv_nsec < o.tv_nsec ? -1 : (tv_nsec == o.tv_nsec ? 0 : 1);
    }

    @Override public boolean equals(Object o) {
        return o instanceof StructTimespec && compareTo((StructTimespec) o) == 0;
    }

    @Override public int hashCode() {
        return (int) (tv_sec ^ (tv_sec >>> 32)) * 31 + (int) (tv_nsec ^ (tv_nsec >>> 32));
    }
}
''')
open(OV + "StructStat.java", "w").write(H + '''/** @hide */
public final class StructStat {
    public final long st_dev;
    public final long st_ino;
    public final int st_mode;
    public final long st_nlink;
    public final int st_uid;
    public final int st_gid;
    public final long st_rdev;
    public final long st_size;
    public final StructTimespec st_atim;
    public final StructTimespec st_mtim;
    public final StructTimespec st_ctim;
    public final long st_atime;
    public final long st_mtime;
    public final long st_ctime;
    public final long st_blksize;
    public final long st_blocks;

    public StructStat(long st_dev, long st_ino, int st_mode, long st_nlink, int st_uid, int st_gid, long st_rdev, long st_size,
            long st_atime, long st_mtime, long st_ctime, long st_blksize, long st_blocks) {
        this(st_dev, st_ino, st_mode, st_nlink, st_uid, st_gid, st_rdev, st_size, new StructTimespec(st_atime, 0),
                new StructTimespec(st_mtime, 0), new StructTimespec(st_ctime, 0), st_blksize, st_blocks);
    }

    public StructStat(long st_dev, long st_ino, int st_mode, long st_nlink, int st_uid, int st_gid, long st_rdev, long st_size,
            StructTimespec st_atim, StructTimespec st_mtim, StructTimespec st_ctim, long st_blksize, long st_blocks) {
        this.st_dev = st_dev; this.st_ino = st_ino; this.st_mode = st_mode; this.st_nlink = st_nlink; this.st_uid = st_uid;
        this.st_gid = st_gid; this.st_rdev = st_rdev; this.st_size = st_size;
        this.st_atim = st_atim; this.st_mtim = st_mtim; this.st_ctim = st_ctim;
        this.st_atime = st_atim.tv_sec; this.st_mtime = st_mtim.tv_sec; this.st_ctime = st_ctim.tv_sec;
        this.st_blksize = st_blksize; this.st_blocks = st_blocks;
    }
}
''')
print("wrote ErrnoException, StructStat, StructTimespec")
