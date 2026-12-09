#!/usr/bin/env python3
"""A30 (aosp-art): javax.net.ssl.X509ExtendedTrustManager (API 24, abstract class) for apps built against newer SDKs (ChatGPT: NoClassDefFoundError). Lives in jbr-legacy-net (boot jar).
Run after a05 (which re-exports the legacy-net sources). Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
d = T + "/libcore/jbr-legacy-net/src/main/java/javax/net/ssl/"
os.makedirs(d, exist_ok=True)
open(d + "X509ExtendedTrustManager.java", "w").write('''package javax.net.ssl;

import java.net.Socket;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;

/** jbr [A30]: API 24 class; the default implementations behave like the plain X509TrustManager. */
public abstract class X509ExtendedTrustManager implements X509TrustManager {
    public X509ExtendedTrustManager() {
    }

    public abstract void checkClientTrusted(X509Certificate[] chain, String authType, Socket socket)
            throws CertificateException;

    public abstract void checkServerTrusted(X509Certificate[] chain, String authType, Socket socket)
            throws CertificateException;

    public abstract void checkClientTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
            throws CertificateException;

    public abstract void checkServerTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
            throws CertificateException;
}
''')
print("written")
