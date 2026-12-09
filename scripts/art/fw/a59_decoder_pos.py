#!/usr/bin/env python3
"""A59 (aosp-art/libcore): CharsetDecoderICU.setPosition(CharBuffer): data[OUTPUT_OFFSET] is a COUNT of written chars (native computes target - start), so the
'- out.arrayOffset()' in the aosp-art copy gave negative positions ('Bad position (limit N): -114') for CharBuffers with arrayOffset>0 (org.piepmeyer.gauguin / kotlinx
JSON, crash triage 2026-12-09).  The aosp-4.2.2 copy already had the fix (C59).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
f = T + "/libcore/luni/src/main/java/java/nio/charset/CharsetDecoderICU.java"
s = open(f, encoding="utf-8").read()
a = "out.position(out.position() + data[OUTPUT_OFFSET] - out.arrayOffset());"
if a in s: open(f, "w", encoding="utf-8").write(s.replace(a, "out.position(out.position() + data[OUTPUT_OFFSET]);   // jbr [A59]")); print("patched")
else: print("already")
