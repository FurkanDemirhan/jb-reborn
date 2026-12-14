#!/usr/bin/env python3
"""A84 (aosp-art/libcore): Signature.getInstance("SHA512withRSA").getAlgorithm() must return the REQUESTED name (Android 10 Signature.getInstance(Instance, algorithm) sets sig.algorithm = algorithm when the
provider's impl is itself a Signature); ours kept the provider's internal constant ("RSA-SHA512" of OpenSSLSignature), adb.captain's bundled X509 code threw "unknown algorithm" (corpus triage-art60).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libcore/luni/src/main/java/java/security/Signature.java"
s = open(p, encoding="utf-8").read()
if "jbr [A84]" in s: print("already"); raise SystemExit
old1 = "    final String algorithm;"
new1 = "    String algorithm;   // jbr [A84]: not final, getInstance() stores the requested name (Android 10 behaviour)"
old2 = "            if (result.provider == null) {\n                result.provider = spiAndProvider.provider;\n            }\n            return result;"
new2 = "            if (result.provider == null) {\n                result.provider = spiAndProvider.provider;\n            }\n            result.algorithm = algorithm;   // jbr [A84]\n            return result;"
assert s.count(old1) == 1 and s.count(old2) == 1
open(p, "w", encoding="utf-8").write(s.replace(old1, new1, 1).replace(old2, new2, 1)); print("patched")
