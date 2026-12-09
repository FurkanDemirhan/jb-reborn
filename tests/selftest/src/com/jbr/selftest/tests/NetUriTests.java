package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.net.IDN;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.net.URLEncoder;

public class NetUriTests {

    public void testUriComponents() throws Exception {
        URI uri = new URI("http://example.com:8080/a/b?q=1#frag");
        assertEquals("uri scheme", "http", uri.getScheme());
        assertEquals("uri host", "example.com", uri.getHost());
        assertEquals("uri port", 8080, uri.getPort());
        assertEquals("uri path", "/a/b", uri.getPath());
        assertEquals("uri query", "q=1", uri.getQuery());
        assertEquals("uri fragment", "frag", uri.getFragment());
        assertEquals("uri authority", "example.com:8080", uri.getAuthority());
    }

    public void testUriUserInfo() throws Exception {
        URI uri = new URI("http://user:pass@example.com/path");
        assertEquals("uri userInfo", "user:pass", uri.getUserInfo());
        assertEquals("uri host with userInfo", "example.com", uri.getHost());
    }

    public void testUriDefaultPort() throws Exception {
        URI uri = new URI("http://example.com/");
        assertEquals("uri default port", -1, uri.getPort());
    }

    public void testUriOpaque() throws Exception {
        URI uri = new URI("mailto:user@example.com");
        assertTrue("uri opaque", uri.isOpaque());
        assertNull("opaque host", uri.getHost());
        assertEquals("opaque scheme specific part", "user@example.com", uri.getSchemeSpecificPart());
    }

    public void testUriAbsolute() throws Exception {
        assertTrue("uri absolute", new URI("http://example.com").isAbsolute());
        assertFalse("relative uri not absolute", new URI("a/b").isAbsolute());
    }

    public void testUriEscapedPath() throws Exception {
        URI uri = new URI("http://example.com/a%20b?q=a%20b");
        assertEquals("raw path", "/a%20b", uri.getRawPath());
        assertEquals("decoded path", "/a b", uri.getPath());
        assertEquals("raw query", "q=a%20b", uri.getRawQuery());
        assertEquals("decoded query", "q=a b", uri.getQuery());
    }

    public void testUriNormalize() throws Exception {
        URI uri = new URI("http://example.com/a/../b/./c");
        assertEquals("normalized path", "/b/c", uri.normalize().getPath());
    }

    public void testUriResolve() throws Exception {
        URI base = new URI("http://example.com/a/b");
        URI resolved = base.resolve("c");
        assertEquals("resolved", "http://example.com/a/c", resolved.toString());
    }

    public void testUriResolveAbsolute() throws Exception {
        URI base = new URI("http://example.com/a/b");
        URI resolved = base.resolve("http://other.example/x");
        assertEquals("resolved absolute host", "other.example", resolved.getHost());
    }

    public void testUriRelativize() throws Exception {
        URI base = new URI("http://example.com/a/");
        URI other = new URI("http://example.com/a/b");
        assertEquals("relativized", "b", base.relativize(other).toString());
    }

    public void testUriToUrlAndBack() throws Exception {
        URI uri = new URI("http://example.com/path?q=1");
        URL url = uri.toURL();
        assertEquals("url from uri", uri, url.toURI());
    }

    public void testUriEqualsAndHashCode() throws Exception {
        URI a = new URI("http://example.com/a");
        URI b = new URI("http://example.com/a");
        assertTrue("uri equals", a.equals(b));
        assertEquals("uri hashCode", a.hashCode(), b.hashCode());
    }

    public void testUriCreateWithSpaceThrows() {
        assertThrows("uri space", IllegalArgumentException.class, new Block() {
            public void run() {
                URI.create("http://example.com/a b");
            }
        });
    }

    public void testUriSyntaxException() {
        assertThrows("uri syntax", URISyntaxException.class, new Block() {
            public void run() throws Throwable {
                new URI("http://exa mple.com");
            }
        });
    }

    public void testUrlComponents() throws Exception {
        URL url = new URL("http://example.com:8080/path?q=1#frag");
        assertEquals("url protocol", "http", url.getProtocol());
        assertEquals("url host", "example.com", url.getHost());
        assertEquals("url port", 8080, url.getPort());
        assertEquals("url default port", 80, url.getDefaultPort());
        assertEquals("url path", "/path", url.getPath());
        assertEquals("url query", "q=1", url.getQuery());
        assertEquals("url ref", "frag", url.getRef());
        assertEquals("url file", "/path?q=1", url.getFile());
    }

    public void testUrlNoPort() throws Exception {
        URL url = new URL("http://example.com/");
        assertEquals("url port -1", -1, url.getPort());
        assertEquals("url authority", "example.com", url.getAuthority());
    }

    public void testUrlRelativeConstructor() throws Exception {
        URL base = new URL("http://example.com/a/b");
        URL child = new URL(base, "c");
        assertEquals("relative url", "http://example.com/a/c", child.toString());
    }

    public void testUrlMalformed() {
        assertThrows("malformed url", MalformedURLException.class, new Block() {
            public void run() throws Throwable {
                new URL("not a url");
            }
        });
    }

    public void testUrlEncoderSpace() throws Exception {
        assertEquals("encoder space", "a+b", URLEncoder.encode("a b", "UTF-8"));
    }

    public void testUrlEncoderSpecials() throws Exception {
        assertEquals("encoder specials", "a%26b%3Dc", URLEncoder.encode("a&b=c", "UTF-8"));
    }

    public void testUrlEncoderUtf8() throws Exception {
        assertEquals("encoder umlaut", "%C3%BC", URLEncoder.encode("\u00fc", "UTF-8"));
    }

    public void testUrlEncoderEmpty() throws Exception {
        assertEquals("encoder empty", "", URLEncoder.encode("", "UTF-8"));
    }

    public void testUrlDecoderPlus() throws Exception {
        assertEquals("decoder plus", "a b", URLDecoder.decode("a+b", "UTF-8"));
    }

    public void testUrlDecoderPercent20() throws Exception {
        assertEquals("decoder percent20", "a b", URLDecoder.decode("a%20b", "UTF-8"));
    }

    public void testUrlDecoderUtf8() throws Exception {
        assertEquals("decoder umlaut", "\u00fc", URLDecoder.decode("%C3%BC", "UTF-8"));
    }

    public void testUrlEncoderDecoderRoundTrip() throws Exception {
        String text = "a b&c=\u00fc";
        assertEquals("url codec round trip", text, URLDecoder.decode(URLEncoder.encode(text, "UTF-8"), "UTF-8"));
    }

    public void testUrlEncoderUnsupportedEncoding() {
        assertThrows("encoder unsupported", java.io.UnsupportedEncodingException.class, new Block() {
            public void run() throws Throwable {
                URLEncoder.encode("x", "no-such-encoding");
            }
        });
    }

    public void testIdnAscii() {
        assertEquals("idn ascii toASCII", "example.com", IDN.toASCII("example.com"));
        assertEquals("idn ascii toUnicode", "example.com", IDN.toUnicode("example.com"));
    }

    public void testIdnUnicodeToAsciiIsAscii() {
        String ascii = IDN.toASCII("b\u00fccher.example");
        assertTrue("idn punycode prefix", ascii.contains("xn--"));
        for (int i = 0; i < ascii.length(); i++) {
            assertTrue("idn output ascii", ascii.charAt(i) < 128);
        }
    }

    public void testIdnRoundTrip() {
        String input = "b\u00fccher.example";
        assertEquals("idn round trip", input, IDN.toUnicode(IDN.toASCII(input)));
    }
}
