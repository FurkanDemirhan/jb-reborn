#!/usr/bin/env python3
"""A75 (aosp-art/libcore): PriorityQueue.spliterator() = array spliterator over the heap array (estimateSize() shrinks while traversing, as OpenJDK PriorityQueueSpliterator; the generic
Collection spliterator kept the initial size; self-test StreamsUtilTests).  libcore compiles against compile-only stubs (no java.util.function), so use Spliterators.spliterator(Object[],..).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libcore/luni/src/main/java/java/util/PriorityQueue.java"
s = open(p, encoding="utf-8").read()
old = "    public java.util.Spliterator<E> spliterator() { return java.util.Spliterators.spliterator(this, java.util.Spliterator.SIZED | java.util.Spliterator.SUBSIZED | java.util.Spliterator.NONNULL); }   // jbr-real"
new = "    public java.util.Spliterator<E> spliterator() { return java.util.Spliterators.spliterator(elements == null ? new Object[0] : elements, 0, size, java.util.Spliterator.SIZED | java.util.Spliterator.SUBSIZED | java.util.Spliterator.NONNULL); }   // jbr [A75]"
if "jbr [A75]" in s: print("already")
else:
    assert s.count(old) == 1; open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched")
