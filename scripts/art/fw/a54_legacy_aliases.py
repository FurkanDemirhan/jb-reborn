#!/usr/bin/env python3
"""A54 (aosp-art/libcore/jbr-legacy-net): provider aliases that Android 5+ apps use: KeyManagerFactory/TrustManagerFactory "PKIX" (okhttp-tls, kotatsu)
and OpenSSL-style Signature names RSA-SHA1/256/384/512 (sshj, adb.captain).  The same lines are committed in the 4.2.2 libcore (C60).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
D = T + "/libcore/jbr-legacy-net/src/main/java/org/apache/harmony/xnet/provider/jsse/"
p = D + "JSSEProvider.java"; s = open(p).read()
if "Alias.KeyManagerFactory.PKIX" not in s:
    a = '        put("TrustManagerFactory.X509", TrustManagerFactoryImpl.class.getName());\n'
    assert a in s
    s = s.replace(a, a + '        // jbr [compat API 21]: Android 5+ names the default algorithm PKIX\n        put("Alg.Alias.KeyManagerFactory.PKIX", "X509");\n        put("Alg.Alias.TrustManagerFactory.PKIX", "X509");\n', 1)
    open(p, "w").write(s); print("JSSEProvider patched")
p = D + "OpenSSLProvider.java"; s = open(p).read()
if "RSA-SHA512" not in s:
    a = '        put("Signature.SHA1withDSA"'
    assert a in s
    s = s.replace(a, '        // jbr [compat]: OpenSSL-style names used by some SSH/crypto libraries\n        put("Alg.Alias.Signature.RSA-SHA1", "SHA1WithRSA");\n        put("Alg.Alias.Signature.RSA-SHA256", "SHA256WithRSA");\n        put("Alg.Alias.Signature.RSA-SHA384", "SHA384WithRSA");\n        put("Alg.Alias.Signature.RSA-SHA512", "SHA512WithRSA");\n\n' + a, 1)
    open(p, "w").write(s); print("OpenSSLProvider patched")
