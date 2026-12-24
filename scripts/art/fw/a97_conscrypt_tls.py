#!/usr/bin/env python3
"""A97 (aosp-art): TLS by Android 10's Conscrypt + BoringSSL for apps (TLS 1.3, ALPN, SNI in SSLEngine), beside the 4.2 stack.

Only SSLContext (and with it the socket, server socket and engine factories) moves. Trust managers, key managers, the CA store and
every other JCA algorithm stay where they are. Kill switch: persist.sys.jbr.tls=legacy (+ reboot).

Sources: ref/android-10/external/conscrypt/repackaged (mechanically changed below) and overlay/jbr-conscrypt (hand written).
Native: scripts/art/run-conscrypt-build.sh first. Run after a49. Idempotent.
"""
import os
import re
import shutil

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
T = os.environ.get("JBR_ART", R + "/aosp-art")
OVERLAY = os.environ.get("JBR_OVERLAY", R + "/overlay/jbr-conscrypt")
REF = R + "/ref/android-10/external/conscrypt/repackaged/common/src/main/java"
PKG = "com/android/org/conscrypt"
DEST = T + "/libcore/jbr-conscrypt/src/main/java/" + PKG
LEGACY = T + "/libcore/jbr-legacy-net/src/main/java/"

# the closure of the TLS classes and of what libjavacrypto_jbr looks up by name (no trust managers, no Conscrypt JCA provider)
FILES = """
AbstractConscryptEngine AbstractConscryptSocket AbstractSessionContext ActiveSession AddressUtils AllocatedBuffer ApplicationProtocolSelector
ApplicationProtocolSelectorAdapter ArrayUtils BufferAllocator ByteArray ClientSessionContext ConscryptEngine ConscryptEngineSocket
ConscryptFileDescriptorSocket ConscryptServerSocket ConscryptSession CryptoUpcalls DefaultSSLContextImpl DuckTypedPSKKeyManager EmptyArray
ExperimentalApi ExternalSession GCMParameters HandshakeListener Internal Java7ExtendedSSLSession Java8EngineSocket Java8EngineWrapper
Java8ExtendedSSLSession Java8FileDescriptorSocket NativeCrypto NativeRef NativeSsl NativeSslSession OpenSSLBIOInputStream OpenSSLContextImpl
OpenSSLECGroupContext OpenSSLECPointContext OpenSSLECPrivateKey OpenSSLECPublicKey OpenSSLKey OpenSSLKeyHolder OpenSSLRSAPrivateCrtKey
OpenSSLRSAPrivateKey OpenSSLRSAPublicKey OpenSSLServerSocketFactoryImpl OpenSSLSocketFactoryImpl OpenSSLX509CRL OpenSSLX509CRLEntry
OpenSSLX509CertPath OpenSSLX509Certificate OpenSSLX509CertificateFactory PSKKeyManager PeerInfoProvider Preconditions SSLClientSessionCache
SSLNullSession SSLParametersImpl SSLServerSessionCache SSLUtils ServerSessionContext SessionSnapshot X509PublicKey
""".split()


def read(p):
    with open(p, encoding="utf-8") as f:
        return f.read()


def write(p, s):
    with open(p, "w", encoding="utf-8") as f:
        f.write(s)


def sub(s, old, new, count=1):
    assert s.count(old) >= 1, "missing: " + old
    return s.replace(old, new, count)


def edit(path, marker, fn):
    s = read(path)
    if marker in s:
        print("already " + path)
        return
    write(path, fn(s))
    print("patched " + path)


# methods that Android 10 makes public on OpenSSLSocketImpl (our root declares them, apps and the framework call them)
PUBLIC = ("getHostname|setHostname|getHostnameOrIP|setSoWriteTimeout|getSoWriteTimeout|setHandshakeTimeout|setUseSessionTickets|"
          "setChannelIdEnabled|getChannelId|setChannelIdPrivateKey|getNpnSelectedProtocol|setNpnProtocols|getAlpnSelectedProtocol|"
          "setAlpnProtocols|setApplicationProtocols|getApplicationProtocols")


def port(name, s):
    s = re.sub(r"@libcore\.api\.\w+\s*", "", s)
    s = re.sub(r"@dalvik\.annotation\.\s*compat\.UnsupportedAppUsage(\([^)]*\))?\s*", "", s)
    s = s.replace("/* GENERATED SOURCE. DO NOT MODIFY. */",
                  "/* jbr [sTLS]: from ref/android-10 external/conscrypt, changed by scripts/art/fw/a97_conscrypt_tls.py */")
    if name in ("AbstractConscryptSocket", "ConscryptFileDescriptorSocket", "ConscryptEngineSocket"):
        # Android 10's OpenSSLSocketImpl sat between these; here that name is the ROM's root class, above them
        s = s.replace("extends OpenSSLSocketImpl", "extends AbstractConscryptSocket")
        s = re.sub(r"(?m)^(    )((?:(?:abstract|final) )*)([\w\[\]]+ (?:%s)\()" % PUBLIC, r"\1public \2\3", s)
    if name == "AbstractConscryptSocket":
        s = sub(s, "abstract class AbstractConscryptSocket extends SSLSocket {", "abstract class AbstractConscryptSocket extends OpenSSLSocketImpl {")
        s = sub(s, "public abstract byte[] getAlpnSelectedProtocol();",
                "public byte[] getAlpnSelectedProtocol() {\n        return SSLUtils.toProtocolBytes(getApplicationProtocol());\n    }")
        s = sub(s, "public abstract void setAlpnProtocols(String[] alpnProtocols);",
                "public void setAlpnProtocols(String[] alpnProtocols) {\n"
                "        setApplicationProtocols(alpnProtocols == null ? EmptyArray.STRING : alpnProtocols);\n    }")
        s = sub(s, "public abstract void setAlpnProtocols(byte[] alpnProtocols);",
                "public void setAlpnProtocols(byte[] protocols) {\n"
                "        setApplicationProtocols(SSLUtils.decodeProtocols(protocols == null ? EmptyArray.BYTE : protocols));\n    }")
    if name == "CryptoUpcalls":
        # Conscrypt is no JCA provider here: whatever Signature/Cipher picks cannot recurse into it
        s = s.replace("Conscrypt.isConscrypt(", "isOwnProvider(")
        i = s.rindex("}")
        s = s[:i] + "\n    private static boolean isOwnProvider(Provider p) {\n        return false;\n    }\n" + s[i:]
    if name == "OpenSSLX509Certificate":
        s = sub(s, "sigProvider instanceof OpenSSLProvider", "sigProvider == null /* not a JCA provider here */")
    if name == "Java7ExtendedSSLSession":   # this core's ExtendedSSLSession has the Java 8 member too
        i = s.rindex("}")
        s = s[:i] + ("\n    @Override\n    public java.util.List<javax.net.ssl.SNIServerName> getRequestedServerNames() {\n"
                     "        return java.util.Collections.emptyList();\n    }\n") + s[i:]
    if name == "ClientSessionContext":
        # a resumed handshake checks no certificate: do not resume what this socket's host name check would refuse
        old = "        String protocol = session.getProtocol();\n"
        s = sub(s, old, "        try {   // an unhappy or unusual verifier means: full handshake\n"
                "            if (!Platform.isEndpointAllowed(sslParameters.getEndpointIdentificationAlgorithm(), hostName,\n"
                "                    session.toSSLSession())) {\n                return null;\n            }\n"
                "        } catch (RuntimeException e) {\n            return null;\n        }\n\n" + old)
    if name == "NativeSslSession":   # ... which needs the certificates of the cached session
        old = ("public Certificate[] getPeerCertificates() throws SSLPeerUnverifiedException {\n"
               "                    throw new UnsupportedOperationException();")
        s = sub(s, old, "public Certificate[] getPeerCertificates() throws SSLPeerUnverifiedException {\n"
                "                    return peerCertificates.clone();")
    return s


def sources():
    shutil.rmtree(DEST, ignore_errors=True)
    os.makedirs(DEST)
    for f in FILES:
        src = "%s/%s/%s.java" % (REF, PKG, f)
        os.makedirs(os.path.dirname("%s/%s.java" % (DEST, f)), exist_ok=True)
        write("%s/%s.java" % (DEST, f), port(f, read(src)))
    for f in sorted(os.listdir(OVERLAY + "/" + PKG)):
        shutil.copy(OVERLAY + "/" + PKG + "/" + f, DEST + "/" + f)
    print("jbr-conscrypt: %d imported files" % len(FILES))


def root_class(s):
    s = sub(s, "    public abstract void setUseSessionTickets(boolean useSessionTickets);\n",
            "    // jbr [sTLS]: what SSLCertificateSocketFactory calls; both implementations (4.2 and Conscrypt) override these\n"
            "    public void setHandshakeTimeout(int handshakeTimeoutMilliseconds) throws java.net.SocketException { }\n"
            "    public void setSoWriteTimeout(int writeTimeoutMilliseconds) throws java.net.SocketException { }\n"
            "    public int getSoWriteTimeout() throws java.net.SocketException { return 0; }\n"
            "    public abstract void setUseSessionTickets(boolean useSessionTickets);\n")
    return s


SSL_NAMES = [("SSL", "TLSv13"), ("TLS", "TLSv13"), ("TLSv1", "TLSv1"), ("TLSv1.1", "TLSv11"), ("TLSv1.2", "TLSv12"), ("TLSv1.3", "TLSv13")]


def provider(s):
    a = s.index("        // SSL Contexts\n")
    b = s.index("        // Message Digests\n")
    legacy = "".join("    " + line + "\n" for line in s[a:b].strip("\n").split("\n")[1:])
    new = ("        // SSL Contexts. jbr [sTLS]: Conscrypt unless switched off (JbrTls); SSLv3, which it has not, stays with the 4.2 stack\n"
           "        if (com.android.org.conscrypt.JbrTls.isEnabled()) {\n"
           '            String conscrypt = "com.android.org.conscrypt.";\n'
           + "".join('            put("SSLContext.%s", conscrypt + "OpenSSLContextImpl$%s");\n' % n for n in SSL_NAMES)
           + '            put("SSLContext.SSLv3", OpenSSLContextImpl.class.getName());\n'
           '            put("SSLContext.Default", conscrypt + "DefaultSSLContextImpl");\n'
           "        } else {\n" + legacy + "        }\n\n")
    return s[:a] + new + s[b:]


def https(s):
    a = s.index("        if (tlsTolerant && unverifiedSocket instanceof OpenSSLSocketImpl) {")
    b = s.index("        // force handshake, which can throw", a)
    new = ('''        // jbr [sTLS]: a Conscrypt socket has no SSLv3 to fall back to and needs no tolerance mode
        if (unverifiedSocket instanceof com.android.org.conscrypt.OpenSSLSocketImpl
                && (tlsTolerant || !(unverifiedSocket instanceof OpenSSLSocketImpl))) {
            com.android.org.conscrypt.OpenSSLSocketImpl openSslSocket =
                    (com.android.org.conscrypt.OpenSSLSocketImpl) unverifiedSocket;
            openSslSocket.setUseSessionTickets(true);
            openSslSocket.setHostname(address.uriHost);
            // use SSLSocketFactory default enabled protocols
        } else if (unverifiedSocket instanceof OpenSSLSocketImpl
                || !com.android.org.conscrypt.JbrTls.isEnabled()) {
            unverifiedSocket.setEnabledProtocols(new String [] { "SSLv3" });
        }   // else: an app's own socket class over Conscrypt keeps its protocols, as on Android 10
''')
    return s[:a] + new + s[b:]


def factory(s):
    s = sub(s, "import org.apache.harmony.xnet.provider.jsse.OpenSSLSocketImpl;",
            "import com.android.org.conscrypt.OpenSSLSocketImpl;   // jbr [sTLS]: the root of both stacks' sockets")
    old = "        try {\n            OpenSSLContextImpl sslContext = new OpenSSLContextImpl();\n"
    s = sub(s, old, '''        if (com.android.org.conscrypt.JbrTls.isEnabled()) {   // jbr [sTLS]
            return makeConscryptSocketFactory(keyManagers, trustManagers);
        }
''' + old)
    old = "    private static boolean isSslCheckRelaxed() {"
    return sub(s, old, '''    // jbr [sTLS]: as Android 10; SSLSessionCache still holds the 4.2 file cache, which only moves bytes
    private SSLSocketFactory makeConscryptSocketFactory(
            KeyManager[] keyManagers, TrustManager[] trustManagers) {
        try {
            javax.net.ssl.SSLContext sslContext = javax.net.ssl.SSLContext.getInstance("TLS", "AndroidOpenSSL");
            sslContext.init(keyManagers, trustManagers, null);
            final SSLClientSessionCache cache = mSessionCache;
            if (cache != null) {
                ((com.android.org.conscrypt.ClientSessionContext) sslContext.getClientSessionContext())
                        .setPersistentCache(new com.android.org.conscrypt.SSLClientSessionCache() {
                            public byte[] getSessionData(String host, int port) {
                                return cache.getSessionData(host, port);
                            }
                            public void putSessionData(SSLSession session, byte[] sessionData) {
                                cache.putSessionData(session, sessionData);
                            }
                        });
            }
            return sslContext.getSocketFactory();
        } catch (java.security.GeneralSecurityException e) {
            Log.wtf(TAG, e);
            return (SSLSocketFactory) SSLSocketFactory.getDefault();  // Fallback
        }
    }

''' + old)


def sockets(s):
    a = s.index("    public static boolean isSupportedSocket(")
    b = s.rindex("}")
    return s[:a] + '''    // jbr [sTLS]: both stacks' sockets extend the 4.4 name
    public static boolean isSupportedSocket(javax.net.ssl.SSLSocket socket) {
        return socket instanceof com.android.org.conscrypt.OpenSSLSocketImpl;
    }

    public static void setUseSessionTickets(javax.net.ssl.SSLSocket socket, boolean useSessionTickets) {
        if (isSupportedSocket(socket)) {   // Android 10 throws otherwise; we stay lenient (D-028)
            ((com.android.org.conscrypt.OpenSSLSocketImpl) socket).setUseSessionTickets(useSessionTickets);
        }
    }
''' + s[b:]


def engines(s):
    a = s.index("    public static boolean isSupportedEngine(")
    b = s.rindex("}")
    return s[:a] + '''    // jbr [sTLS]
    public static boolean isSupportedEngine(javax.net.ssl.SSLEngine engine) {
        return com.android.org.conscrypt.JbrTls.isConscryptEngine(engine);
    }

    public static void setUseSessionTickets(javax.net.ssl.SSLEngine engine, boolean useSessionTickets) {
        com.android.org.conscrypt.JbrTls.setUseSessionTickets(engine, useSessionTickets);
    }
''' + s[b:]


def main():
    sources()
    # the presence stubs give way to the real classes of the same names
    for stub in ("SSLParametersImpl", "OpenSSLSocketFactoryImpl"):
        p = LEGACY + PKG + "/" + stub + ".java"
        if os.path.exists(p):
            os.remove(p)
            print("removed " + p)
    edit(LEGACY + PKG + "/OpenSSLSocketImpl.java", "jbr [sTLS]", root_class)
    edit(LEGACY + "org/apache/harmony/xnet/provider/jsse/OpenSSLProvider.java", "jbr [sTLS]", provider)
    edit(LEGACY + "libcore/net/http/HttpConnection.java", "jbr [sTLS]", https)
    edit(T + "/libcore/luni/src/main/java/java/security/security.properties", "jbr [sTLS]", lambda s: re.sub(
        r"(?m)^(ssl\.(?:Server)?SocketFactory\.provider=org\.apache.*OpenSSL.*)$",
        r"# jbr [sTLS]: unset, so that getDefault() follows SSLContext.getDefault()\n#\1", s))
    edit(T + "/libcore/JavaLibrary.mk", "jbr-conscrypt", lambda s: sub(
        s, "$(call all-java-files-under,jbr-legacy-net/src/main/java)",
        "$(call all-java-files-under,jbr-legacy-net/src/main/java jbr-conscrypt/src/main/java)"))
    edit(T + "/libcore/art-native.mk", "libjavacrypto_jbr", lambda s: sub(s, " libjbrnet ", " libjbrnet libjavacrypto_jbr "))
    edit(T + "/device/samsung/goldenve3g/jbr_goldenve3g.mk", "libjavacrypto_jbr",
         lambda s: re.sub(r"(?m)^([ \t]+)libjbrnet( \\)?$", r"\1libjbrnet \\\n\1libjavacrypto_jbr\2", s, count=1))
    edit(T + "/frameworks/base/core/java/android/net/SSLCertificateSocketFactory.java", "jbr [sTLS]", factory)
    edit(T + "/frameworks/base/core/java/android/net/ssl/SSLSockets.java", "jbr [sTLS]", sockets)
    edit(T + "/frameworks/base/core/java/android/net/ssl/SSLEngines.java", "jbr [sTLS]", engines)
    so = R + "/artifacts/art/arm/libjavacrypto_jbr.so"
    if os.path.exists(so) and os.path.isdir(T + "/libcore/art-prebuilt"):
        shutil.copy(so, T + "/libcore/art-prebuilt/")
        print("copied libjavacrypto_jbr.so")
    else:
        print("WARNING: no libjavacrypto_jbr.so copied (scripts/art/run-conscrypt-build.sh)")


if __name__ == "__main__":
    main()
