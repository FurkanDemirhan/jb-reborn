package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.NoSuchAlgorithmException;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Collections;
import java.util.List;
import javax.net.ssl.ExtendedSSLSession;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SNIServerName;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLEngineResult;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManagerFactory;

/** sTLS (A97): TLS 1.2/1.3, ALPN and SNI through sockets and engines on loopback, and the two refusals that matter. */
public class ConscryptTests {
    private static final String HOST = "tls.jbr.test", WRONG = "wrong.jbr.test";

    // test fixture only: a throwaway CA (its key was discarded) and a server certificate for tls.jbr.test, valid 30 years
    private static final String CA = "MIIDCTCCAfGgAwIBAgIJANLr3BbeiOoYMA0GCSqGSIb3DQEBCwUAMBoxGDAWBgNVBAMMD0pCUiBzZWxmdGVzdCBDQTAgFw0yNjEy" +
            "MjQxMTUyNTVaGA8yMDU2MTIxNjExNTI1NVowGjEYMBYGA1UEAwwPSkJSIHNlbGZ0ZXN0IENBMIIBIjANBgkqhkiG9w0BAQEFAAOC" +
            "AQ8AMIIBCgKCAQEApVQjcejthWbSLM2jNGjVBl9Gou5tkRO6SIdkW0R6kJJQALew6q/1gnQoAAvHMqe7EUIbuRblcLgpSarYOruo" +
            "KkfWZvJhIwBVaLpwDTPXUtLQwaEyqM9fg4SXXn7iE8xA4JLerdRwa9Gm7bbVnzb5aPScOct5zL8zvPF1sO5ev+34AMnCBLqleic2" +
            "vsqB0bq5EovnZTQTcwNvwkI2G6bS+T4FksykiRX9eVKMBR7E5hUj0KoXwbtPYxDJyTWNyMqMAP00R0hLrxmvbN/CrV6BjswpN4mX" +
            "m1KGUiqWswO3JU0VW2a7PVOnOZxPKAwnBGDXzRdfM3YQYgmFcEgXc6C5tQIDAQABo1AwTjAdBgNVHQ4EFgQUkgi1veamaMMLZs4f" +
            "LIsiJBoZN18wHwYDVR0jBBgwFoAUkgi1veamaMMLZs4fLIsiJBoZN18wDAYDVR0TBAUwAwEB/zANBgkqhkiG9w0BAQsFAAOCAQEA" +
            "L6yxl76MWai9XK5J2e6s47R9MCbLh1cUT8JsPU8CBWPzWHQuEvgiScW4pNcOBVT3kHLtmo9xnjAC6+T7JE6zDnrn93Fxe/whUdJS" +
            "EbyQsaFlvEyg+Rswpy3e2xZO6YhMvGiI9cMELLnVu+XZzWqvBceDr6M9ey47lexuiZG5l7P0RhRSsVr4qSFm9d0rX7O/tumf8hNR" +
            "EAuM34UXo502/UyGd/b8Fwphn3IEBFdMrMX+PPjQDcmQ8SKJlg68d9G4/zjIm1lG61mmhpPoiSTGay6cSeE1I1R5Kts5ge/aKIM5" +
            "vdGNJvkmi4RkH1S+KYkbNkCljjhPUk4ArY3VV00tbA==";
    private static final String LEAF = "MIIC/jCCAeagAwIBAgIJAIXjZEKNWxlFMA0GCSqGSIb3DQEBCwUAMBoxGDAWBgNVBAMMD0pCUiBzZWxmdGVzdCBDQTAgFw0yNjEy" +
            "MjQxMTUyNTVaGA8yMDU2MTIxNjExNTI1NVowFzEVMBMGA1UEAwwMdGxzLmpici50ZXN0MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A" +
            "MIIBCgKCAQEAv8BpQw/CSLakJJWzUI9HHszBVxJx5/Czlz3umK2Bk993WUg/I441ZsNLWgNGLNOYEIRIGLfIAuisQGpfDnHoAWCI" +
            "LYRYNQ3Oi4qQsdG9qwP04jGglg8ja8e4P1RK3QoecsEVZIBuPDPTFJKXUZUvw5NZteVs1+OCEqLA1fJYdWa54T60qkr/Vt6Bm/RK" +
            "S1VZb4ImxHt0sWjwpfN+eKqgxKu/VKNwck15Ww5+JM4kez+Qay7hkniHbMMVOwjzcpljquRSivNiq4qgKkLkehPjCp0glzk1tB23" +
            "oZOooKz6xdvZUDilmDMesjZzmYevr14v9YmRLd8va4rro7FsIQNOdwIDAQABo0gwRjAJBgNVHRMEAjAAMAsGA1UdDwQEAwIFoDAT" +
            "BgNVHSUEDDAKBggrBgEFBQcDATAXBgNVHREEEDAOggx0bHMuamJyLnRlc3QwDQYJKoZIhvcNAQELBQADggEBAFBiYP3ETqpivWH1" +
            "XwbRd7S9ygYnp9+Dm/T/5j3cgD/bHrxGewpouQDHDij7uike4Heb0pXKAoms5CcQyEcddY+kDJRxjPbXMT3ao0fmEbEK3Y1SLSj8" +
            "peY7XkEdyN6pzLJfzVCmDTkKMfpQmwNNHv6GfZj2KaHMDP9qzodiq3Wf6j1xeBqb8qChU+TvggXzjtLZqVSNVtveFN4pYL0GVJJP" +
            "dsf1Fn0umyr+r2QwBNGQUTTukY7TD0KUxdYrx5kkpJ2cn0M8BqkvkpyxCTSgQ7xgv14E8j45PSoMbPAC7OBoU2+etzem4ISe40aR" +
            "wmCIq9RjR3BwNGcv924GEvnV59Q=";
    private static final String LEAF_KEY = "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC/wGlDD8JItqQklbNQj0cezMFXEnHn8LOXPe6YrYGT33dZSD8j" +
            "jjVmw0taA0Ys05gQhEgYt8gC6KxAal8OcegBYIgthFg1Dc6LipCx0b2rA/TiMaCWDyNrx7g/VErdCh5ywRVkgG48M9MUkpdRlS/D" +
            "k1m15WzX44ISosDV8lh1ZrnhPrSqSv9W3oGb9EpLVVlvgibEe3SxaPCl8354qqDEq79Uo3ByTXlbDn4kziR7P5BrLuGSeIdswxU7" +
            "CPNymWOq5FKK82KriqAqQuR6E+MKnSCXOTW0Hbehk6igrPrF29lQOKWYMx6yNnOZh6+vXi/1iZEt3y9riuujsWwhA053AgMBAAEC" +
            "ggEABPNWxGB3x6DPhBJJWt8YGvd2VmUng7F3MYRr0I1KNyMh1bBD0Qsu3cRVAbHr8eRUnLiNk/XKuCiBqfgVFC5kqwRu/53XGSeO" +
            "GZQuQCkGGJA1llFpr/YcGABEBX6LoEFOn+/UOZAHSI6d+H4AYh7T6Ny5CDUwJjK9fPWuvNdQ6Vb+LMtNIgATnuVT2/zrIIYAlygO" +
            "qD/OPmkKmIYZFdvX2hQADkP8bAEhfC706CxWufYmcUJz8dhvO3J7VFmZD0FeLH2VF/roHfdUhE5B8iU34TDfKKwan03OIdbEvb67" +
            "xhghfW1vGQE7T6GDpFA5rhJBgLP+2H6eVxgmd3lsYosOIQKBgQDejFMatAWumKT0ZaFmZA7uT4B/CHSfi64TEjGw5RrNLSdsTSPm" +
            "ljZc6GlpAYo3HXBGtG1j0Th289MpP25s8NOep7s+/NloEF0KjPXVMgrm5T1F1O/KcyM9/hvzFaLh6VZtzIQZKkMZHB+aWoWd6AC9" +
            "9e40LZ4OjMbdTOQy42+84wKBgQDckwhcCNlYKTOwHWSTMYs+KjJm7n2uFEmKbYY/90eMfh7u1Ay/uVvg8HW2QLtRe1T56qrqpVqH" +
            "twN5K+Ee43KkDOFsSIDZMCQheJG2QYEdEUoDrdJNFVbahkgc9GyD21NATzcxR8KVflyOh6b82r28mH78sywfZo8q1x7yb+SQXQKB" +
            "gHikKzzTkCz41JskKN1/qlRnxqmWpNoEd2YhO8zANco6Cx/7pVWP4oJ0/weMbSe5jq7VimNM/MYHIVY/65Wk66MbHDdmDFkMXdOl" +
            "XHKpQR2v8YpUh3UA+37UrMQW24iJ3G+DKa0Wqu8Gvt8G6V4TcauIkQu6Gu+aQweecipf/qevAoGBAIhfY5C7a91FBA8D7TXQMN3L" +
            "awQWuZ+SLXGni5Qqx5LGO0u/0O4MpRCquqxm0ylqjjxB6VBP0WwNK9mT1oipaSyiRhETto4RZJVJHRXI5BHbqZ4irt43rk5HLXix" +
            "ahIP3SXqlB4k1tpkmMcKeaTlfN+IjSKhiEsVtrhu7lRH99GFAoGAOOGEVPtozU0QmxxCAk6Irblo96owjftvakGmYl2uQ2xEGORH" +
            "Y2DgN4JQC6ryN+1DY1BFY7B73xorrKz8tCGSG+xt9MzkVJdV8lF4T/TwI1cLWAwLGZLm9ymkEMmi91mXZPCURVl96h8e66+ntzyA" +
            "96Qf4tjM0e/HdXkIYU8dAU0=";

    private static byte[] b64(String s) {
        return java.util.Base64.getDecoder().decode(s);
    }

    private static Certificate cert(String s) throws Exception {
        return CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(b64(s)));
    }

    private static SSLContext context(String protocol) {
        try {
            return SSLContext.getInstance(protocol);
        } catch (NoSuchAlgorithmException e) {
            skip("no " + protocol + " (persist.sys.jbr.tls=legacy?)");
            return null;
        }
    }

    private static SSLContext serverContext;

    /** One server context for all tests, so that sessions really are resumed. */
    private static synchronized SSLContext server() throws Exception {
        if (serverContext != null) return serverContext;
        context("TLSv1.3");
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
        ks.load(null, null);
        char[] pw = "selftest".toCharArray();
        ks.setKeyEntry("k", KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(b64(LEAF_KEY))), pw,
                new Certificate[] { cert(LEAF), cert(CA) });
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, pw);
        SSLContext c = context("TLS");
        c.init(kmf.getKeyManagers(), null, null);
        serverContext = c;
        return c;
    }

    /** A client that trusts the test CA only, through the platform's own trust manager. */
    private static SSLContext client() throws Exception {
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
        ks.load(null, null);
        ks.setCertificateEntry("ca", cert(CA));
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ks);
        SSLContext c = context("TLS");
        c.init(null, tmf.getTrustManagers(), null);
        return c;
    }

    // Java 9 / API 29 members, by name: the tests compile with --release 8
    private static void alpn(SSLParameters p, String... protocols) throws Exception {
        SSLParameters.class.getMethod("setApplicationProtocols", String[].class).invoke(p, (Object) protocols);
    }

    private static Object selected(Class<?> type, Object o) throws Exception {
        return type.getMethod("getApplicationProtocol").invoke(o);
    }

    private static String sni(SSLSession s) {
        List<SNIServerName> names = ((ExtendedSSLSession) s).getRequestedServerNames();
        return names.isEmpty() ? null : ((SNIHostName) names.get(0)).getAsciiName();
    }

    /** One connection over 127.0.0.1: returns "protocol alpn sni" after a byte went there and back. */
    private static String viaSocket(SSLContext client, String host, final String version, boolean identify, ServerSocket listener)
            throws Exception {
        final SSLContext server = server();
        final ServerSocket ss = listener;
        final Object[] seen = new Object[2];
        Thread t = new Thread() {
            public void run() {
                try {
                    Socket plain = ss.accept();
                    SSLSocket s = (SSLSocket) server.getSocketFactory().createSocket(plain, "127.0.0.1", plain.getPort(), true);
                    try {
                        s.setUseClientMode(false);
                        s.setSoTimeout(10000);
                        SSLParameters p = s.getSSLParameters();
                        alpn(p, "h2", "http/1.1");
                        s.setSSLParameters(p);
                        s.startHandshake();
                        seen[0] = sni(s.getSession());
                        int b = s.getInputStream().read();
                        s.getOutputStream().write(b + 1);
                        s.getInputStream().read();
                    } finally {
                        s.close();
                    }
                } catch (Exception e) {
                    seen[1] = e;
                }
            }
        };
        t.start();
        try {
            Socket plain = new Socket("127.0.0.1", ss.getLocalPort());
            SSLSocket s = (SSLSocket) client.getSocketFactory().createSocket(plain, host, ss.getLocalPort(), true);
            try {
                s.setSoTimeout(10000);
                s.setEnabledProtocols(new String[] { version });
                SSLParameters p = s.getSSLParameters();
                alpn(p, "h2");
                if (identify) p.setEndpointIdentificationAlgorithm("HTTPS");
                s.setSSLParameters(p);
                s.startHandshake();
                s.getOutputStream().write(41);
                assertEquals("echo", 42, s.getInputStream().read());
                Object protocol = selected(SSLSocket.class, s);
                t.join(100);
                return s.getSession().getProtocol() + " " + protocol + " " + seen[0];
            } finally {
                s.close();
            }
        } finally {
            t.join(15000);
        }
    }

    private static ServerSocket listener() throws IOException {
        return new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
    }

    private static void refused(SSLContext client, String host, String version, boolean identify, ServerSocket ss) throws Exception {
        try {
            viaSocket(client, host, version, identify, ss);
            fail(version + " handshake with " + host + " was accepted");
        } catch (SSLException expected) {
        }
    }

    public void testSocketTls12() throws Exception {
        ServerSocket ss = listener();
        try {
            assertEquals("TLSv1.2 h2 " + HOST, viaSocket(client(), HOST, "TLSv1.2", true, ss));
        } finally {
            ss.close();
        }
    }

    public void testSocketTls13() throws Exception {
        ServerSocket ss = listener();
        try {
            assertEquals("TLSv1.3 h2 " + HOST, viaSocket(client(), HOST, "TLSv1.3", true, ss));
        } finally {
            ss.close();
        }
    }

    public void testWrongHostRefused() throws Exception {
        ServerSocket ss = listener();
        try {
            refused(client(), WRONG, "TLSv1.3", true, ss);
            refused(client(), WRONG, "TLSv1.2", true, ss);
        } finally {
            ss.close();
        }
    }

    /** A session made without the host name check must not be resumed by a socket that asks for the check. */
    public void testNoResumptionPastHostCheck() throws Exception {
        ServerSocket ss = listener();
        try {
            for (String version : new String[] { "TLSv1.2", "TLSv1.3" }) {
                SSLContext client = client();
                viaSocket(client, WRONG, version, false, ss);
                refused(client, WRONG, version, true, ss);
            }
        } finally {
            ss.close();
        }
    }

    /** The second connection resumes the cached session, after the host name was checked against it. */
    public void testResumptionWithHostCheck() throws Exception {
        ServerSocket ss = listener();
        try {
            for (String version : new String[] { "TLSv1.2", "TLSv1.3" }) {
                SSLContext client = client();
                for (int i = 0; i < 2; i++) {
                    assertEquals(version + " h2 " + HOST, viaSocket(client, HOST, version, true, ss));
                }
            }
        } finally {
            ss.close();
        }
    }

    public void testUntrustedRefused() throws Exception {
        context("TLSv1.3");
        ServerSocket ss = listener();
        try {
            refused(SSLContext.getDefault(), HOST, "TLSv1.3", false, ss);
            refused(SSLContext.getDefault(), HOST, "TLSv1.2", false, ss);
        } finally {
            ss.close();
        }
    }

    // ---- engines ----

    private static void tasks(SSLEngine e) {
        Runnable r;
        while ((r = e.getDelegatedTask()) != null) r.run();
    }

    /** Runs the handshake and one message each way; returns "protocol alpn sni". */
    private static String viaEngines(String host, String version, boolean identify) throws Exception {
        SSLEngine c = client().createSSLEngine(host, 443);
        SSLEngine s = server().createSSLEngine();
        c.setUseClientMode(true);
        s.setUseClientMode(false);
        c.setEnabledProtocols(new String[] { version });
        SSLParameters p = c.getSSLParameters();
        alpn(p, "h2");
        if (identify) p.setEndpointIdentificationAlgorithm("HTTPS");
        c.setSSLParameters(p);
        p = s.getSSLParameters();
        alpn(p, "h2", "http/1.1");
        s.setSSLParameters(p);

        ByteBuffer c2s = ByteBuffer.allocate(65536), s2c = ByteBuffer.allocate(65536);
        ByteBuffer cOut = ByteBuffer.wrap("ping".getBytes("US-ASCII")), sOut = ByteBuffer.wrap("pong".getBytes("US-ASCII"));
        ByteBuffer cIn = ByteBuffer.allocate(65536), sIn = ByteBuffer.allocate(65536);
        c.beginHandshake();
        s.beginHandshake();
        for (int i = 0; i < 40 && (sIn.position() < 4 || cIn.position() < 4); i++) {
            c.wrap(cOut, c2s);
            tasks(c);
            s.wrap(sOut, s2c);
            tasks(s);
            c2s.flip();
            SSLEngineResult r = s.unwrap(c2s, sIn);
            while (r.getStatus() == SSLEngineResult.Status.OK && c2s.hasRemaining() && r.bytesConsumed() > 0) {
                tasks(s);
                r = s.unwrap(c2s, sIn);
            }
            tasks(s);
            c2s.compact();
            s2c.flip();
            r = c.unwrap(s2c, cIn);
            while (r.getStatus() == SSLEngineResult.Status.OK && s2c.hasRemaining() && r.bytesConsumed() > 0) {
                tasks(c);
                r = c.unwrap(s2c, cIn);
            }
            tasks(c);
            s2c.compact();
        }
        assertEquals("server got", "ping", new String(sIn.array(), 0, sIn.position(), "US-ASCII"));
        assertEquals("client got", "pong", new String(cIn.array(), 0, cIn.position(), "US-ASCII"));
        String result = c.getSession().getProtocol() + " " + selected(SSLEngine.class, c) + " " + sni(s.getSession());
        c.closeOutbound();
        s.closeOutbound();
        return result;
    }

    public void testEngineTls12() throws Exception {
        assertEquals("TLSv1.2 h2 " + HOST, viaEngines(HOST, "TLSv1.2", true));
    }

    public void testEngineTls13() throws Exception {
        assertEquals("TLSv1.3 h2 " + HOST, viaEngines(HOST, "TLSv1.3", true));
    }

    public void testEngineWrongHostRefused() throws Exception {
        context("TLSv1.3");
        for (String version : new String[] { "TLSv1.2", "TLSv1.3" }) {
            try {
                viaEngines(WRONG, version, true);
                fail(version + " engine accepted the wrong name");
            } catch (SSLException expected) {
            }
        }
    }

    public void testDefaults() throws Exception {
        context("TLSv1.3");
        SSLSocket s = (SSLSocket) javax.net.ssl.SSLSocketFactory.getDefault().createSocket();
        try {
            List<String> enabled = java.util.Arrays.asList(s.getEnabledProtocols());
            assertTrue("1.0-1.3 on: " + enabled, enabled.containsAll(java.util.Arrays.asList("TLSv1", "TLSv1.1", "TLSv1.2", "TLSv1.3")));
            assertTrue("4.4 name, which OkHttp looks for", Class.forName("com.android.org.conscrypt.OpenSSLSocketImpl").isInstance(s));
            // by reflection, as apps do
            Class<?> name = Class.forName("com.android.org.conscrypt.OpenSSLSocketImpl");
            name.getMethod("setHostname", String.class).invoke(s, HOST);
            name.getMethod("setUseSessionTickets", boolean.class).invoke(s, true);
        } finally {
            s.close();
        }
    }
}
