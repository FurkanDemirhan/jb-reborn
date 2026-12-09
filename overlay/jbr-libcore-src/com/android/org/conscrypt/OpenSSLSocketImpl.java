/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.android.org.conscrypt;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * jbr [compat, Android 4.4 name]: libraries find the platform TLS socket by its Conscrypt name (OkHttp 3.13+ AndroidPlatform,
 * OkHttp 4 StandardAndroidSocketAdapter) and drive SNI / session tickets / ALPN through these methods by reflection. On 4.2
 * the implementation is org.apache.harmony.xnet.provider.jsse.OpenSSLSocketImpl, which now EXTENDS this class, so every
 * platform SSL socket is an instance of it. Without it OkHttp 3.13+ fails ("No platform found on Android") and OkHttp 4
 * sends no SNI at all.
 * @hide
 */
public abstract class OpenSSLSocketImpl extends javax.net.ssl.SSLSocket {
    protected OpenSSLSocketImpl() { super(); }
    protected OpenSSLSocketImpl(String host, int port) throws IOException, UnknownHostException { super(host, port); }
    protected OpenSSLSocketImpl(InetAddress address, int port) throws IOException { super(address, port); }
    protected OpenSSLSocketImpl(String host, int port, InetAddress clientAddress, int clientPort)
            throws IOException, UnknownHostException { super(host, port, clientAddress, clientPort); }
    protected OpenSSLSocketImpl(InetAddress address, int port, InetAddress clientAddress, int clientPort)
            throws IOException { super(address, port, clientAddress, clientPort); }

    public abstract void setUseSessionTickets(boolean useSessionTickets);
    public abstract void setHostname(String hostname);
    public abstract byte[] getNpnSelectedProtocol();
    public abstract void setNpnProtocols(byte[] npnProtocols);
    public abstract byte[] getAlpnSelectedProtocol();
    public abstract void setAlpnProtocols(byte[] alpnProtocols);
}
