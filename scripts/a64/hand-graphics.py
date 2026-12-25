#!/usr/bin/env python3
"""The places of the android.graphics slice a type change cannot do (A64.java reports them as sinks).
usage: hand-graphics.py COPY"""
import sys

p = sys.argv[1] + "/frameworks/base/graphics/java/android/graphics/Typeface.java"
s = open(p).read()
for old, new in (  # the style cache is keyed by the native pointer
        ("import android.util.SparseArray;", "import android.util.LongSparseArray;\nimport android.util.SparseArray;"),
        ("SparseArray<SparseArray<Typeface>> sTypefaceCache", "LongSparseArray<SparseArray<Typeface>> sTypefaceCache"),
        ("new SparseArray<SparseArray<Typeface>>(3)", "new LongSparseArray<SparseArray<Typeface>>(3)")):
    assert s.count(old) == 1, old
    s = s.replace(old, new)
open(p, "w").write(s)
