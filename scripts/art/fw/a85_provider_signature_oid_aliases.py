#!/usr/bin/env python3
"""A85 (aosp-art/libcore jbr-legacy-net): register every signature OID also as "OID.<oid>" like Android 10's OpenSSLProvider (Signature.getInstance("OID.1.2.840.113549.1.1.13"), AlgorithmId.getName fallbacks;
adb.captain's bundled X509 code, corpus triage-art60).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libcore/jbr-legacy-net/src/main/java/org/apache/harmony/xnet/provider/jsse/OpenSSLProvider.java"
s = open(p, encoding="utf-8").read()
if "jbr [A85]" in s: print("already"); raise SystemExit
anchor = "        // jbr [compat]: OpenSSL-style names used by some SSH/crypto libraries\n"
assert s.count(anchor) == 1
code = ('        // jbr [A85]: Android 10 registers each signature OID also with the "OID." prefix\n'
        '        for (String[] o : new String[][] {{"1.2.840.113549.1.1.4", "MD5WithRSA"}, {"1.2.840.113549.1.1.5", "SHA1WithRSA"}, {"1.3.14.3.2.29", "SHA1WithRSA"},\n'
        '                {"1.2.840.113549.1.1.11", "SHA256WithRSA"}, {"1.2.840.113549.1.1.12", "SHA384WithRSA"}, {"1.2.840.113549.1.1.13", "SHA512WithRSA"}}) {\n'
        '            put("Alg.Alias.Signature.OID." + o[0], o[1]);\n        }\n\n')
open(p, "w", encoding="utf-8").write(s.replace(anchor, code + anchor, 1)); print("patched")
