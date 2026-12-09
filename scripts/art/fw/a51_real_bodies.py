#!/usr/bin/env python3
"""A51: replace generated default-behaviour stubs that silently return null/0/no-op although a real implementation is easy
(java.util.Random streams, Logger Supplier overloads, Atomic*.updateAndGet, Pattern.splitAsStream, BitSet.stream, ...).
Edits the stub lines in aosp-art/libcore/luni/src/main/java AND records each body in scripts/api-stubgen.impl so a regenerate keeps it.
Idempotent.  usage: a51_real_bodies.py [tree=aosp-art]"""
import os, re, sys
R = os.path.abspath(os.path.join(os.path.dirname(__file__), "../../.."))
TREE = os.path.join(R, sys.argv[1] if len(sys.argv) > 1 else "aosp-art")
SRC = TREE + "/libcore/luni/src/main/java/"
IMPL = R + "/scripts/api-stubgen.impl"

# (class file, exact stub signature up to the closing ')', impl key, body)
T = []
def add(path, sig, key, body): T.append((path, sig, key, body))

RAND = "java/util/Random.java"
CH = "java.util.Spliterator.IMMUTABLE | java.util.Spliterator.NONNULL"
def spl(kind, abst, cons, ss, nxt):
    return "return java.util.stream.StreamSupport.%s(new java.util.Spliterators.%s(Long.MAX_VALUE, %s) { public boolean tryAdvance(java.util.function.%s c) { %s return true; } }, false);" % (ss, abst, CH, cons, nxt)
for kind, cls, abst, cons, ss, nxt in (("ints", "IntStream", "AbstractIntSpliterator", "IntConsumer", "intStream", "c.accept(nextInt());"),
                                       ("longs", "LongStream", "AbstractLongSpliterator", "LongConsumer", "longStream", "c.accept(nextLong());"),
                                       ("doubles", "DoubleStream", "AbstractDoubleSpliterator", "DoubleConsumer", "doubleStream", "c.accept(nextDouble());")):
    base = "java.util.stream." + cls
    add(RAND, "public %s %s()" % (base, kind), "java.util.Random#%s()" % kind, spl(kind, abst, cons, ss, nxt))
    add(RAND, "public %s %s(long p0)" % (base, kind), "java.util.Random#%s(long)" % kind,
        'if (p0 < 0L) throw new IllegalArgumentException("size must be non-negative"); return %s().limit(p0);' % kind)
add(RAND, "public java.util.stream.IntStream ints(int p0, int p1)", "java.util.Random#ints(int,int)",
    'if (p0 >= p1) throw new IllegalArgumentException("bound must be greater than origin"); final int lo = p0, hi = p1; ' + spl("ints", "AbstractIntSpliterator", "IntConsumer", "intStream", "int n = hi - lo, r; if (n > 0) r = nextInt(n) + lo; else { do { r = nextInt(); } while (r < lo || r >= hi); } c.accept(r);"))
add(RAND, "public java.util.stream.IntStream ints(long p0, int p1, int p2)", "java.util.Random#ints(long,int,int)",
    'if (p0 < 0L) throw new IllegalArgumentException("size must be non-negative"); return ints(p1, p2).limit(p0);')
add(RAND, "public java.util.stream.LongStream longs(long p0, long p1)", "java.util.Random#longs(long,long)",
    'if (p0 >= p1) throw new IllegalArgumentException("bound must be greater than origin"); final long lo = p0, hi = p1; ' + spl("longs", "AbstractLongSpliterator", "LongConsumer", "longStream", "long n = hi - lo, r = nextLong(); if (n > 0) { long m = n - 1; if ((n & m) == 0L) r = (r & m) + lo; else { long u = r >>> 1; while (u + m - (r = u % n) < 0L) u = nextLong() >>> 1; r += lo; } } else { while (r < lo || r >= hi) r = nextLong(); } c.accept(r);"))
add(RAND, "public java.util.stream.LongStream longs(long p0, long p1, long p2)", "java.util.Random#longs(long,long,long)",
    'if (p0 < 0L) throw new IllegalArgumentException("size must be non-negative"); return longs(p1, p2).limit(p0);')
add(RAND, "public java.util.stream.DoubleStream doubles(double p0, double p1)", "java.util.Random#doubles(double,double)",
    'if (!(p0 < p1)) throw new IllegalArgumentException("bound must be greater than origin"); final double lo = p0, hi = p1; ' + spl("doubles", "AbstractDoubleSpliterator", "DoubleConsumer", "doubleStream", "double r = nextDouble() * (hi - lo) + lo; c.accept(r >= hi ? Math.nextAfter(hi, lo) : r);"))
add(RAND, "public java.util.stream.DoubleStream doubles(long p0, double p1, double p2)", "java.util.Random#doubles(long,double,double)",
    'if (p0 < 0L) throw new IllegalArgumentException("size must be non-negative"); return doubles(p1, p2).limit(p0);')

LOG = "java/util/logging/Logger.java"
for name, lvl in (("config", "CONFIG"), ("fine", "FINE"), ("finer", "FINER"), ("finest", "FINEST"), ("info", "INFO"), ("severe", "SEVERE"), ("warning", "WARNING")):
    add(LOG, "public void %s(java.util.function.Supplier<java.lang.String> p0)" % name, "java.util.logging.Logger#%s(Supplier)" % name,
        "if (isLoggable(java.util.logging.Level.%s)) log(java.util.logging.Level.%s, p0.get());" % (lvl, lvl))
add(LOG, "public void log(java.util.logging.Level p0, java.util.function.Supplier<java.lang.String> p1)", "java.util.logging.Logger#log(Level,Supplier)",
    "if (isLoggable(p0)) log(p0, p1.get());")
add(LOG, "public void log(java.util.logging.Level p0, Throwable p1, java.util.function.Supplier<java.lang.String> p2)", "java.util.logging.Logger#log(Level,Throwable,Supplier)",
    "if (isLoggable(p0)) log(p0, p2.get(), p1);")
add(LOG, "public void logp(java.util.logging.Level p0, String p1, String p2, java.util.function.Supplier<java.lang.String> p3)", "java.util.logging.Logger#logp(Level,String,String,Supplier)",
    "if (isLoggable(p0)) logp(p0, p1, p2, p3.get());")
add(LOG, "public void logp(java.util.logging.Level p0, String p1, String p2, Throwable p3, java.util.function.Supplier<java.lang.String> p4)", "java.util.logging.Logger#logp(Level,String,String,Throwable,Supplier)",
    "if (isLoggable(p0)) logp(p0, p1, p2, p4.get(), p3);")

ARR = "java/util/Arrays.java"
add(ARR, "public static <T> void parallelSetAll(T[] p0, java.util.function.IntFunction<? extends T> p1)", "java.util.Arrays#parallelSetAll(T[],IntFunction)", "setAll(p0, p1);")
add(ARR, "public static void parallelSetAll(int[] p0, java.util.function.IntUnaryOperator p1)", "java.util.Arrays#parallelSetAll(int[],IntUnaryOperator)", "setAll(p0, p1);")
add(ARR, "public static void parallelSetAll(long[] p0, java.util.function.IntToLongFunction p1)", "java.util.Arrays#parallelSetAll(long[],IntToLongFunction)", "setAll(p0, p1);")
add(ARR, "public static void parallelSetAll(double[] p0, java.util.function.IntToDoubleFunction p1)", "java.util.Arrays#parallelSetAll(double[],IntToDoubleFunction)", "setAll(p0, p1);")
add(ARR, "public static <T> java.util.Spliterator<T> spliterator(T[] p0)", "java.util.Arrays#spliterator(T[])", "return java.util.Spliterators.spliterator(p0, java.util.Spliterator.ORDERED | java.util.Spliterator.IMMUTABLE);")
add(ARR, "public static <T> java.util.Spliterator<T> spliterator(T[] p0, int p1, int p2)", "java.util.Arrays#spliterator(T[],int,int)", "return java.util.Spliterators.spliterator(p0, p1, p2, java.util.Spliterator.ORDERED | java.util.Spliterator.IMMUTABLE);")

add("java/util/PriorityQueue.java", "public java.util.Spliterator<E> spliterator()", "java.util.PriorityQueue#spliterator()",
    "return java.util.Spliterators.spliterator(this, java.util.Spliterator.SIZED | java.util.Spliterator.SUBSIZED | java.util.Spliterator.NONNULL);")
add("java/util/BitSet.java", "public java.util.stream.IntStream stream()", "java.util.BitSet#stream()",
    "final java.util.BitSet self = this; return java.util.stream.StreamSupport.intStream(new java.util.Spliterators.AbstractIntSpliterator(Long.MAX_VALUE, java.util.Spliterator.ORDERED | java.util.Spliterator.DISTINCT | java.util.Spliterator.NONNULL) { int from = 0; public boolean tryAdvance(java.util.function.IntConsumer c) { int i = self.nextSetBit(from); if (i < 0) { from = Integer.MAX_VALUE; return false; } from = i + 1; if (from < 0) from = Integer.MAX_VALUE; c.accept(i); return true; } }, false);")
add("java/util/regex/Pattern.java", "public java.util.stream.Stream<java.lang.String> splitAsStream(CharSequence p0)", "java.util.regex.Pattern#splitAsStream(CharSequence)",
    "return java.util.Arrays.stream(split(p0));")
add("java/io/BufferedReader.java", "public java.util.stream.Stream<java.lang.String> lines()", "java.io.BufferedReader#lines()",
    "final java.io.BufferedReader self = this; java.util.Iterator<String> it = new java.util.Iterator<String>() { String next; boolean done; public boolean hasNext() { if (next != null) return true; if (done) return false; try { next = self.readLine(); } catch (java.io.IOException e) { throw new RuntimeException(e); } if (next == null) done = true; return next != null; } public String next() { if (!hasNext()) throw new java.util.NoSuchElementException(); String s = next; next = null; return s; } public void remove() { throw new UnsupportedOperationException(); } }; return java.util.stream.StreamSupport.stream(java.util.Spliterators.spliteratorUnknownSize(it, java.util.Spliterator.ORDERED | java.util.Spliterator.NONNULL), false);")
add("java/util/zip/ZipFile.java", "public java.util.stream.Stream<? extends java.util.zip.ZipEntry> stream()", "java.util.zip.ZipFile#stream()",
    "return java.util.Arrays.stream(java.util.Collections.list(entries()).toArray(new java.util.zip.ZipEntry[0]));")
add("java/util/TimeZone.java", "public static java.util.TimeZone getTimeZone(java.time.ZoneId p0)", "java.util.TimeZone#getTimeZone(ZoneId)",
    'String id = p0.getId(); if (id.equals("Z")) id = "UTC"; else if (id.startsWith("UTC+") || id.startsWith("UTC-") || id.startsWith("GMT+") || id.startsWith("GMT-")) id = "GMT" + id.substring(3); else if (id.startsWith("+") || id.startsWith("-")) id = "GMT" + id; return getTimeZone(id);')
for cls in ("CRC32", "Adler32"):
    add("java/util/zip/%s.java" % cls, "public void update(java.nio.ByteBuffer p0)", "java.util.zip.%s#update(ByteBuffer)" % cls,
        "if (p0.hasArray()) { update(p0.array(), p0.arrayOffset() + p0.position(), p0.remaining()); p0.position(p0.limit()); } else { byte[] b = new byte[p0.remaining()]; p0.get(b); update(b, 0, b.length); }")
add("java/lang/Process.java", "public boolean waitFor(long p0, java.util.concurrent.TimeUnit p1) throws java.lang.InterruptedException", "java.lang.Process#waitFor(long,TimeUnit)",
    "long deadline = System.nanoTime() + p1.toNanos(p0); do { try { exitValue(); return true; } catch (IllegalThreadStateException e) { if (p0 <= 0) return false; } Thread.sleep(Math.min(100L, Math.max(1L, p1.toMillis(p0) / 10))); } while (System.nanoTime() < deadline); try { exitValue(); return true; } catch (IllegalThreadStateException e) { return false; }")
# Provider is a Hashtable<Object,Object>: Java 8 Map defaults
PROV = "java/security/Provider.java"
add(PROV, "public Object getOrDefault(Object p0, Object p1)", "java.security.Provider#getOrDefault(Object,Object)", "Object v = get(p0); return v != null ? v : p1;")
add(PROV, "public Object putIfAbsent(Object p0, Object p1)", "java.security.Provider#putIfAbsent(Object,Object)", "synchronized (this) { Object v = get(p0); if (v == null) put(p0, p1); return v; }")
add(PROV, "public boolean replace(Object p0, Object p1, Object p2)", "java.security.Provider#replace(Object,Object,Object)", "synchronized (this) { Object v = get(p0); if (v != null && v.equals(p1)) { put(p0, p2); return true; } return false; }")
add(PROV, "public Object replace(Object p0, Object p1)", "java.security.Provider#replace(Object,Object)", "synchronized (this) { Object v = get(p0); if (v != null) put(p0, p1); return v; }")
# Atomic*: updateAndGet / getAndUpdate (the accumulate pair is added below as new methods)
AI = "java/util/concurrent/atomic/AtomicInteger.java"
add(AI, "public int getAndUpdate(java.util.function.IntUnaryOperator p0)", "java.util.concurrent.atomic.AtomicInteger#getAndUpdate(IntUnaryOperator)",
    "int prev, next; do { prev = get(); next = p0.applyAsInt(prev); } while (!compareAndSet(prev, next)); return prev;")
add(AI, "public int updateAndGet(java.util.function.IntUnaryOperator p0)", "java.util.concurrent.atomic.AtomicInteger#updateAndGet(IntUnaryOperator)",
    "int prev, next; do { prev = get(); next = p0.applyAsInt(prev); } while (!compareAndSet(prev, next)); return next;")
AIA = "java/util/concurrent/atomic/AtomicIntegerArray.java"
add(AIA, "public int getAndUpdate(int p0, java.util.function.IntUnaryOperator p1)", "java.util.concurrent.atomic.AtomicIntegerArray#getAndUpdate(int,IntUnaryOperator)",
    "int prev, next; do { prev = get(p0); next = p1.applyAsInt(prev); } while (!compareAndSet(p0, prev, next)); return prev;")
add(AIA, "public int updateAndGet(int p0, java.util.function.IntUnaryOperator p1)", "java.util.concurrent.atomic.AtomicIntegerArray#updateAndGet(int,IntUnaryOperator)",
    "int prev, next; do { prev = get(p0); next = p1.applyAsInt(prev); } while (!compareAndSet(p0, prev, next)); return next;")
AIF = "java/util/concurrent/atomic/AtomicIntegerFieldUpdater.java"
add(AIF, "public int getAndUpdate(T p0, java.util.function.IntUnaryOperator p1)", "java.util.concurrent.atomic.AtomicIntegerFieldUpdater#getAndUpdate(T,IntUnaryOperator)",
    "int prev, next; do { prev = get(p0); next = p1.applyAsInt(prev); } while (!compareAndSet(p0, prev, next)); return prev;")
add(AIF, "public int updateAndGet(T p0, java.util.function.IntUnaryOperator p1)", "java.util.concurrent.atomic.AtomicIntegerFieldUpdater#updateAndGet(T,IntUnaryOperator)",
    "int prev, next; do { prev = get(p0); next = p1.applyAsInt(prev); } while (!compareAndSet(p0, prev, next)); return next;")

done = 0; skipped = []
for path, sig, key, body in T:
    p = SRC + path
    if not os.path.exists(p): skipped.append(path); continue
    s = open(p, errors="surrogateescape").read()
    i = s.find(sig + " {")
    if i < 0:
        i = s.find(sig + " throws")
        if i < 0:
            if body[:30] in s: continue                     # already applied
            skipped.append(path + ": " + sig[:70]); continue
    j = s.index("\n", i); line = s[i:j]
    th = re.match(re.escape(sig) + r"( throws [^{]*?)? \{", line)
    new = sig + (th.group(1) or "" if th else "") + " { " + body + " }   // jbr-real"
    if line == new: continue
    s = s[:i] + new + s[j:]
    open(p, "w", errors="surrogateescape").write(s); done += 1
lines = open(IMPL).read().split("\n")
bykey = {k: b for _, _, k, b in T}
lines = [("%s\t%s" % (l.split("\t", 1)[0], bykey[l.split("\t", 1)[0]]) if "\t" in l and l.split("\t", 1)[0] in bykey else l) for l in lines]
have = set(l.split("\t", 1)[0] for l in lines if "\t" in l)
if lines and lines[-1] == "": lines.pop()
for _, _, key, body in T:
    if key not in have: lines.append("%s\t%s" % (key, body))
open(IMPL, "w").write("\n".join(lines) + "\n")
print("patched %d stubs in %s; not found/skipped: %s" % (done, SRC, skipped))

# ---- new members (the stub generator never produced these) ----
def block(kind, idx, T_, ops=("getAndUpdate", "updateAndGet", "accumulateAndGet", "getAndAccumulate")):
    """kind: Int/Long/Ref; idx: '' (plain), 'int i, ' (array) or 'T o, ' (field updater)"""
    ty = {"Int": "int", "Long": "long", "Ref": "V"}[kind]; un = {"Int": "IntUnaryOperator", "Long": "LongUnaryOperator", "Ref": "UnaryOperator<V>"}[kind]
    bi = {"Int": "IntBinaryOperator", "Long": "LongBinaryOperator", "Ref": "BinaryOperator<V>"}[kind]
    ap = {"Int": "applyAsInt", "Long": "applyAsLong", "Ref": "apply"}[kind]
    args = "".join(a.split()[-1] + ", " for a in idx.split(",") if a.strip()) if idx else ""
    cas = "compareAndSet(%sprev, next)" % args
    gt = "get(%s)" % args.rstrip(", ")
    out = []
    if "getAndUpdate" in ops:
        out.append("    public %s getAndUpdate(%sjava.util.function.%s f) { %s prev, next; do { prev = %s; next = f.%s(prev); } while (!%s); return prev; }   // jbr-real" % (ty, idx, un, ty, gt, ap, cas))
    if "updateAndGet" in ops:
        out.append("    public %s updateAndGet(%sjava.util.function.%s f) { %s prev, next; do { prev = %s; next = f.%s(prev); } while (!%s); return next; }   // jbr-real" % (ty, idx, un, ty, gt, ap, cas))
    out.append("    public %s getAndAccumulate(%s%s x, java.util.function.%s f) { %s prev, next; do { prev = %s; next = f.%s(prev, x); } while (!%s); return prev; }   // jbr-real" % (ty, idx, ty, bi, ty, gt, ap, cas))
    out.append("    public %s accumulateAndGet(%s%s x, java.util.function.%s f) { %s prev, next; do { prev = %s; next = f.%s(prev, x); } while (!%s); return next; }   // jbr-real" % (ty, idx, ty, bi, ty, gt, ap, cas))
    return "\n".join(out)

A = "java/util/concurrent/atomic/"
NEW = [(A + "AtomicInteger.java", block("Int", "", None, ops=("accumulate",))),
       (A + "AtomicLong.java", block("Long", "", None)),
       (A + "AtomicReference.java", block("Ref", "", None)),
       (A + "AtomicIntegerArray.java", block("Int", "int i, ", None, ops=("accumulate",))),
       (A + "AtomicLongArray.java", block("Long", "int i, ", None)),
       (A + "AtomicReferenceArray.java", block("Ref", "int i, ", None).replace("UnaryOperator<V>", "UnaryOperator<E>").replace("BinaryOperator<V>", "BinaryOperator<E>").replace("public V ", "public E ").replace("(int i, V x", "(int i, E x").replace(" V prev, next;", " E prev, next;")),
       (A + "AtomicIntegerFieldUpdater.java", block("Int", "T o, ", None, ops=("accumulate",))),
       (A + "AtomicLongFieldUpdater.java", block("Long", "T o, ", None)),
       (A + "AtomicReferenceFieldUpdater.java", block("Ref", "T o, ", None))]
for path, blk in NEW:
    p = SRC + path; s = open(p, errors="surrogateescape").read()
    if "accumulateAndGet(" in s: continue
    k = s.rindex("}")
    s = s[:k] + "\n" + blk + "\n" + s[k:]
    open(p, "w", errors="surrogateescape").write(s); print("added atomics to", path)
