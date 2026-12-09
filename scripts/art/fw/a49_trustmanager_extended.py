#!/usr/bin/env python3
"""A49 (aosp-art): the platform TrustManagerImpl (jbr-legacy-net) extends javax.net.ssl.X509ExtendedTrustManager (A30). Apps built for API 24+ cast the default trust manager to it
(ChatGPT: ClassCastException TrustManagerImpl -> X509ExtendedTrustManager). The socket/engine variants delegate to the 2-argument checks (no endpoint-identification pass). Run after a30. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/libcore/jbr-legacy-net/src/main/java/org/apache/harmony/xnet/provider/jsse/TrustManagerImpl.java"
s = open(p, encoding="utf-8").read()
if "jbr [A49]" in s:
    print("already")
else:
    old = "public final class TrustManagerImpl implements X509TrustManager {"
    assert old in s
    s = s.replace(old, "public final class TrustManagerImpl extends javax.net.ssl.X509ExtendedTrustManager {   // jbr [A49]", 1)
    i = s.rindex("}")
    s = s[:i] + '''
    // jbr [A49]: API 24 X509ExtendedTrustManager variants: same checks as the plain ones
    public void checkClientTrusted(X509Certificate[] chain, String authType, java.net.Socket socket) throws CertificateException { checkClientTrusted(chain, authType); }
    public void checkServerTrusted(X509Certificate[] chain, String authType, java.net.Socket socket) throws CertificateException { checkServerTrusted(chain, authType); }
    public void checkClientTrusted(X509Certificate[] chain, String authType, javax.net.ssl.SSLEngine engine) throws CertificateException { checkClientTrusted(chain, authType); }
    public void checkServerTrusted(X509Certificate[] chain, String authType, javax.net.ssl.SSLEngine engine) throws CertificateException { checkServerTrusted(chain, authType); }
''' + s[i:]
    open(p, "w", encoding="utf-8").write(s); print("patched")
