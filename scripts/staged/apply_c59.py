#!/usr/bin/env python3
"""C59: libcore CharsetDecoderICU/CharsetEncoderICU subtracted arrayOffset() twice when advancing an array-backed output buffer
(getArray already returns arrayOffset+position and native returns the count). Any CharBuffer/ByteBuffer slice with a non-zero
array offset got a wrong (negative) position -> F-Droid IndexV2 parse (kotlinx-serialization CharsetReader):
"IllegalArgumentException: Bad position (limit 113): -16158". Same fix as Android 10. Apply when no build runs; commit on jbr-dev in libcore."""
import os
B = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/libcore/luni/src/main/java/java/nio/charset/"
for f in ("CharsetDecoderICU.java", "CharsetEncoderICU.java"):
    p = B + f; s = open(p).read()
    if "jbr [C59]" in s: print("already:", f); continue
    old = "            out.position(out.position() + data[OUTPUT_OFFSET] - out.arrayOffset());"
    assert s.count(old) == 1, f
    s = s.replace(old, "            out.position(out.position() + data[OUTPUT_OFFSET]);   // jbr [C59]: data[] is a count (Android 10)")
    open(p, "w").write(s); print("patched:", f)
