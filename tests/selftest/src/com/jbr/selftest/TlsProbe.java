package com.jbr.selftest;

import java.io.InputStream;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;

/** What a real server sees of our HttpsURLConnection. usage: app_process /system/bin com.jbr.selftest.TlsProbe https://host/... */
public class TlsProbe {
    public static void main(String[] args) {
        for (String a : args) {
            try {
                HttpsURLConnection c = (HttpsURLConnection) new URL(a).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(15000);
                int code = c.getResponseCode();
                byte[] b = new byte[4000];
                int n = 0, r;
                InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
                while (in != null && n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
                String s = new String(b, 0, n, "UTF-8");
                int i = s.indexOf("tls_version");
                System.out.println(a + " " + code + " " + c.getCipherSuite() + (i < 0 ? "" : " " + s.substring(i, Math.min(n, i + 24))));
            } catch (Throwable t) {
                System.out.println(a + " " + t);
            }
        }
        System.exit(0);
    }
}
