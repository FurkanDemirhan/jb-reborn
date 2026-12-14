package com.jbr.selftest.tests;

import android.net.Uri;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** Android 10 behaviour of Uri.Builder, Uri.encode and Uri.decode. */
public class UriBuilderTests {

    private static Uri.Builder builder() {
        return new Uri.Builder();
    }

    // ---------------------------------------------------------------- builder

    public void testBuilderScheme() {
        assertEquals("Builder.scheme", "http", builder().scheme("http").build().getScheme());
    }

    public void testBuilderAuthority() {
        Uri u = builder().scheme("http").authority("example.com").build();
        assertEquals("Builder.authority", "example.com", u.getAuthority());
        assertEquals("Builder.authority host", "example.com", u.getHost());
    }

    public void testBuilderAuthorityWithPort() {
        Uri u = builder().scheme("http").encodedAuthority("example.com:8080").build();
        assertEquals("Builder.authority port", 8080, u.getPort());
    }

    public void testBuilderEncodedAuthority() {
        Uri u = builder().scheme("http").encodedAuthority("example.com:8080").build();
        assertEquals("Builder.encodedAuthority", "example.com:8080", u.getAuthority());
    }

    public void testBuilderPath() {
        Uri u = builder().scheme("http").authority("a").path("/x/y").build();
        assertEquals("Builder.path", "/x/y", u.getPath());
    }

    public void testBuilderPathToString() {
        assertEquals("Builder path in toString", "http://a/x/y",
                builder().scheme("http").authority("a").path("/x/y").build().toString());
    }

    public void testBuilderAppendPath() {
        Uri u = builder().scheme("http").authority("a").appendPath("x").appendPath("y").build();
        assertEquals("Builder.appendPath twice", "http://a/x/y", u.toString());
    }

    public void testBuilderAppendPathAddsSeparator() {
        Uri u = builder().scheme("http").authority("a").path("/x").appendPath("y").build();
        assertEquals("appendPath after path", "/x/y", u.getPath());
    }

    public void testBuilderEncodedPath() {
        Uri u = builder().scheme("http").authority("a").encodedPath("/x%20y").build();
        assertEquals("Builder.encodedPath", "/x%20y", u.getEncodedPath());
    }

    public void testBuilderAppendEncodedPath() {
        Uri u = builder().scheme("http").authority("a").appendEncodedPath("x%20y").build();
        assertEquals("Builder.appendEncodedPath", "/x%20y", u.getEncodedPath());
    }

    public void testBuilderQuery() {
        Uri u = builder().scheme("http").authority("a").query("k=v").build();
        assertEquals("Builder.query", "k=v", u.getQuery());
    }

    public void testBuilderQueryNullClears() {
        Uri.Builder b = builder().scheme("http").authority("a").query("k=v");
        b.query(null);
        assertNull("Builder.query(null) clears", b.build().getQuery());
    }

    public void testBuilderEncodedQuery() {
        Uri u = builder().scheme("http").authority("a").encodedQuery("k=%20").build();
        assertEquals("Builder.encodedQuery", "k=%20", u.getEncodedQuery());
    }

    public void testBuilderAppendQueryParameter() {
        Uri u = builder().scheme("http").authority("a").appendQueryParameter("k", "v").build();
        assertEquals("Builder.appendQueryParameter", "k=v", u.getQuery());
    }

    public void testBuilderAppendQueryParameterTwice() {
        Uri u = builder().scheme("http").authority("a")
                .appendQueryParameter("a", "1").appendQueryParameter("b", "2").build();
        assertEquals("Builder.appendQueryParameter order", "a=1&b=2", u.getQuery());
    }

    public void testBuilderFragment() {
        Uri u = builder().scheme("http").authority("a").fragment("f").build();
        assertEquals("Builder.fragment", "f", u.getFragment());
    }

    public void testBuilderEncodedFragment() {
        Uri u = builder().scheme("http").authority("a").encodedFragment("f%20g").build();
        assertEquals("Builder.encodedFragment", "f%20g", u.getEncodedFragment());
    }

    public void testBuilderFullUri() {
        Uri u = builder().scheme("http").encodedAuthority("example.com:8080")
                .appendPath("a").appendPath("b")
                .appendQueryParameter("x", "1")
                .fragment("f").build();
        assertEquals("full built uri", "http://example.com:8080/a/b?x=1#f", u.toString());
    }

    public void testBuilderIsFluent() {
        Uri.Builder b = builder();
        assertTrue("Builder.scheme returns the same builder", b == b.scheme("http"));
        assertTrue("Builder.path returns the same builder", b == b.path("/x"));
        assertTrue("Builder.appendQueryParameter returns the same builder", b == b.appendQueryParameter("k", "v"));
    }

    public void testBuilderBuildTwiceIsIndependent() {
        Uri.Builder b = builder().scheme("http").authority("a");
        Uri first = b.build();
        b.path("/later");
        assertEquals("an already built uri is not modified", "", first.getPath());
    }

    // ------------------------------------------------------------ encode/decode

    public void testEncodeSpace() {
        assertEquals("Uri.encode(\"a b\")", "a%20b", Uri.encode("a b"));
    }

    public void testEncodeSlash() {
        assertEquals("Uri.encode(\"/\")", "%2F", Uri.encode("/"));
    }

    public void testEncodeColon() {
        assertEquals("Uri.encode(\":\")", "%3A", Uri.encode(":"));
    }

    public void testEncodeKeepsUnreserved() {
        assertEquals("Uri.encode keeps letters, digits, '-', '_' and '.'",
                "abcXYZ019-_.", Uri.encode("abcXYZ019-_."));
    }

    public void testEncodeAllowArgument() {
        assertEquals("Uri.encode(\":\", \":\")", ":", Uri.encode(":", ":"));
    }

    public void testEncodeAllowArgumentStillEncodesOthers() {
        assertEquals("Uri.encode(\"a b\", \":\")", "a%20b", Uri.encode("a b", ":"));
    }

    public void testDecodePercent20() {
        assertEquals("Uri.decode(\"a%20b\")", "a b", Uri.decode("a%20b"));
    }

    public void testDecodeLowerCaseHex() {
        assertEquals("Uri.decode(\"%2f\")", "/", Uri.decode("%2f"));
    }

    public void testDecodeUpperCaseHex() {
        assertEquals("Uri.decode(\"%2F\")", "/", Uri.decode("%2F"));
    }

    public void testDecodeKeepsPlainText() {
        assertEquals("Uri.decode does not change plain text", "abc-_.~", Uri.decode("abc-_.~"));
    }

    public void testDecodeDoesNotTurnPlusIntoSpace() {
        assertEquals("Uri.decode leaves '+' alone", "a+b", Uri.decode("a+b"));
    }

    public void testEncodeDecodeRoundTrip() {
        String raw = "a b/c:d?e&f=1";
        assertEquals("decode(encode(s))", raw, Uri.decode(Uri.encode(raw)));
    }
}
