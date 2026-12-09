#!/usr/bin/env python3
"""A65 (aosp-art/libcore): URLEncoder.encode(String, String) must translate an unknown/illegal charset name to UnsupportedEncodingException (Android 10 / OpenJDK), the ART-era file let the
unchecked UnsupportedCharsetException escape (self-test NetUriTests, verified against ref/android-10 by the fix-verifier role).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libcore/luni/src/main/java/java/net/URLEncoder.java"
s = open(p, encoding="utf-8").read()
old = "        return ENCODER.encode(s, Charset.forName(charsetName));"
new = ("        Charset cs;\n        try {   // jbr [C72]: Android/OpenJDK translate unknown or illegal charset names to UnsupportedEncodingException\n"
       "            cs = Charset.forName(charsetName);\n        } catch (RuntimeException e) {\n            throw new UnsupportedEncodingException(charsetName);\n        }\n        return ENCODER.encode(s, cs);")
if "jbr [C72]" in s: print("already")
else:
    assert old in s; open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched")
