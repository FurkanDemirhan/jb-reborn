package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.List;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SNIServerName;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/** A96: the TLS socket names its host by itself, as since Android 7 (F-Droid could not reach microg.org). */
public class SniTests {
    private static final int BY_HOST = 0, BY_CONNECT = 1, BY_PARAMETERS = 2, DISABLED = 3;

    /** The first bytes the client sends, as text. */
    private static String clientHello(String host, int mode) throws Exception {
        final ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        final StringBuffer hello = new StringBuffer();
        Thread reader = new Thread() {
            public void run() {
                try {
                    Socket s = server.accept();
                    byte[] b = new byte[4096];
                    int n = s.getInputStream().read(b);
                    if (n > 0) hello.append(new String(b, 0, n, "ISO-8859-1"));
                    s.close();
                } catch (IOException e) {
                    hello.append(e);
                }
            }
        };
        reader.start();
        SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
        SSLSocket client = null;
        try {
            if (mode == BY_CONNECT) {
                client = (SSLSocket) factory.createSocket();
                client.connect(new InetSocketAddress(
                        InetAddress.getByAddress(host, new byte[] { 127, 0, 0, 1 }), server.getLocalPort()));
            } else {
                Socket plain = new Socket("127.0.0.1", server.getLocalPort());
                client = (SSLSocket) factory.createSocket(plain, host, server.getLocalPort(), true);
            }
            client.setSoTimeout(5000);
            if (mode >= BY_PARAMETERS) {
                SSLParameters p = client.getSSLParameters();
                p.setServerNames(mode == DISABLED ? Collections.<SNIServerName>emptyList()
                        : Collections.<SNIServerName>singletonList(new SNIHostName("other.example.org")));
                client.setSSLParameters(p);
            }
            client.startHandshake();
            fail("handshake without a server");
        } catch (IOException expected) {
        } finally {
            if (client != null) client.close();
            server.close();
            reader.join(5000);
        }
        assertTrue("got a client hello", hello.length() > 40 && hello.charAt(0) == 22);
        return hello.toString();
    }

    public void testHostOfWrappedSocket() throws Exception {
        assertTrue("name sent", clientHello("sni.example.org", BY_HOST).contains("sni.example.org"));
    }

    public void testHostFromConnect() throws Exception {
        assertTrue("name sent", clientHello("sni.example.org", BY_CONNECT).contains("sni.example.org"));
    }

    public void testAddressesAndShortNamesAreNotSent() throws Exception {
        assertFalse("address", clientHello("127.0.0.1", BY_HOST).contains("127.0.0.1"));
        assertFalse("no dot", clientHello("intranethost", BY_HOST).contains("intranethost"));
    }

    public void testParametersWin() throws Exception {
        String hello = clientHello("sni.example.org", BY_PARAMETERS);
        assertTrue("name from the parameters", hello.contains("other.example.org"));
        assertFalse("not the host", hello.contains("sni.example.org"));
        assertFalse("switched off", clientHello("sni.example.org", DISABLED).contains("example.org"));
    }

    public void testParametersReadBack() throws Exception {
        ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        Socket plain = new Socket("127.0.0.1", server.getLocalPort());
        SSLSocket s = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault())
                .createSocket(plain, "sni.example.org", server.getLocalPort(), true);
        try {
            SSLParameters p = s.getSSLParameters();
            List<SNIServerName> names = p.getServerNames();
            assertEquals("one name", 1, names.size());
            assertEquals("host", "sni.example.org", ((SNIHostName) names.get(0)).getAsciiName());
            p.setEndpointIdentificationAlgorithm("HTTPS");
            s.setSSLParameters(p);
            assertEquals("algorithm kept", "HTTPS", s.getSSLParameters().getEndpointIdentificationAlgorithm());
        } finally {
            s.close();
            server.close();
        }
    }
}
