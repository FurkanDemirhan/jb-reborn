#!/bin/sh
# arm64-only source fixes for ART 5.1, applied to the copy after scripts/art/patch-art.sh. usage: patch-art-a64.sh ARTDIR
A=$1
# a64 [1]: quick compiler literals for code/method/class/string addresses are 8 bytes on 64-bit targets, filled with a host pointer (dedup tag).
# The patchers (oat/image writer) overwrite only the LOW 32 bits, while arm64 loads all 64 (ldr x): the upper half kept 0x0000007f and the first
# compiled boot method that allocates crashed (FinalizerReference.add). Every patched target lives below 4 GB: emit 0 as the upper half.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/compiler/dex/quick/codegen_util.cc"
s = open(p).read()
old = "    Push32(buf, (data >> 32) & 0xFFFFFFFF);\n"
assert s.count(old) == 1
open(p, "w").write(s.replace(old, "    Push32(buf, 0);   // jbr a64 [1]: see scripts/a64/patch-art-a64.sh\n", 1))
PY
# a64 [2]: lost wakeup in art::Mutex / ReaderWriterMutex (dex2oat hung, "Thread suspension timed out"). Unlock releases with a
# sequentially consistent CAS and then reads the waiter count relaxed. arm64 (ldaxr/stlxr, then a plain ldr) may do that read before the
# store is visible: the unlocker sees no waiter, the waiter sees the lock still held and sleeps for good. ldar (seq_cst) keeps the order.
# 32-bit ARM brackets the CAS with dmb, so the phone does not have this.
python3 - "$A" <<'PY'
import sys
for f, names, n in (("mutex.cc", ("num_contenders_.LoadRelaxed() > 0", "num_pending_readers_.LoadRelaxed() > 0", "num_pending_writers_.LoadRelaxed() > 0"), 3),
                    ("mutex-inl.h", ("num_pending_writers_.LoadRelaxed() > 0", "num_pending_readers_.LoadRelaxed() > 0"), 2)):
    p = sys.argv[1] + "/runtime/base/" + f
    s = open(p).read()
    assert sum(s.count(x) for x in names) == n, f
    for x in names: s = s.replace(x, x.replace("LoadRelaxed", "LoadSequentiallyConsistent"))
    open(p, "w").write(s)
PY
