#!/usr/bin/env python3
"""C28 (staged during ac3w): Conscrypt class names for the 4.2 TLS stack (OkHttp 3.13+/4 platform detection, SNI).
Apply only when no build runs. Copies overlay/jbr-libcore-src into libcore/luni/src/main/java (NEW files -> needs a fresh make parse)."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRC = R + "/overlay/jbr-libcore-src"; LJ = R + "/aosp-4.2.2/libcore/luni/src/main/java/"
for dp, dn, fn in os.walk(SRC):
    for f in fn:
        rel = os.path.relpath(os.path.join(dp, f), SRC); os.makedirs(os.path.dirname(LJ + rel), exist_ok=True)
        shutil.copy(os.path.join(dp, f), LJ + rel); print("copied", rel)
p = LJ + "org/apache/harmony/xnet/provider/jsse/OpenSSLSocketImpl.java"; s = open(p).read()
old = "public class OpenSSLSocketImpl\n        extends javax.net.ssl.SSLSocket\n"
new = "public class OpenSSLSocketImpl\n        extends com.android.org.conscrypt.OpenSSLSocketImpl   // jbr [compat]: 4.4 name, see that class\n"
if new not in s:
    assert old in s; s = s.replace(old, new, 1)
    i = s.rstrip().rfind("}")
    s = s[:i] + '''
    /**
     * jbr [compat, Android 4.4 API]: ALPN needs OpenSSL 1.0.2; 4.2 ships 1.0.1, so the offer is accepted and ignored and no
     * protocol is ever selected (clients such as OkHttp then speak HTTP/1.1).
     */
    public byte[] getAlpnSelectedProtocol() {
        return null;
    }

    /** jbr [compat, Android 4.4 API]: see getAlpnSelectedProtocol(). */
    public void setAlpnProtocols(byte[] alpnProtocols) {
        if (alpnProtocols != null && alpnProtocols.length == 0) {
            throw new IllegalArgumentException("alpnProtocols.length == 0");
        }
    }
}
'''
    open(p, "w").write(s); print("patched harmony OpenSSLSocketImpl")
print("C28 applied")
