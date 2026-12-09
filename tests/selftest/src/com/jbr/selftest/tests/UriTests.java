package com.jbr.selftest.tests;

import android.net.Uri;

import java.util.List;
import java.util.Set;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

/**
 * Android 10 behaviour of android.net.Uri: parsing, inspection, query parameters,
 * path segments, equality. Building/encoding lives in UriBuilderTests.
 */
public class UriTests {

    private static final String FULL = "http://example.com:8080/a/b?x=1&y=2#frag";

    private static Uri p(String s) {
        return Uri.parse(s);
    }

    // ---------------------------------------------------------------- parsing

    public void testParseScheme() {
        assertEquals("Uri.getScheme", "http", p(FULL).getScheme());
    }

    public void testParseHost() {
        assertEquals("Uri.getHost", "example.com", p(FULL).getHost());
    }

    public void testParsePort() {
        assertEquals("Uri.getPort", 8080, p(FULL).getPort());
    }

    public void testParseAuthority() {
        assertEquals("Uri.getAuthority", "example.com:8080", p(FULL).getAuthority());
    }

    public void testParsePath() {
        assertEquals("Uri.getPath", "/a/b", p(FULL).getPath());
    }

    public void testParseQuery() {
        assertEquals("Uri.getQuery", "x=1&y=2", p(FULL).getQuery());
    }

    public void testParseFragment() {
        assertEquals("Uri.getFragment", "frag", p(FULL).getFragment());
    }

    public void testParseToStringRoundTrip() {
        assertEquals("Uri.toString of a parsed uri", FULL, p(FULL).toString());
    }

    public void testParseNoPortIsMinusOne() {
        assertEquals("Uri.getPort without a port", -1, p("http://example.com/").getPort());
    }

    public void testParseNoQueryIsNull() {
        assertNull("Uri.getQuery without a query", p("http://example.com/a").getQuery());
    }

    public void testParseNoFragmentIsNull() {
        assertNull("Uri.getFragment without a fragment", p("http://example.com/a").getFragment());
    }

    public void testParseAuthorityWithoutPort() {
        assertEquals("Uri.getAuthority without a port", "example.com", p("http://example.com/a").getAuthority());
    }

    public void testParseSchemeSpecificPart() {
        assertEquals("Uri.getSchemeSpecificPart of a hierarchical uri",
                "//example.com/a?q=1", p("http://example.com/a?q=1").getSchemeSpecificPart());
    }

    public void testParseUserInfo() {
        assertEquals("Uri.getUserInfo", "user:pass", p("http://user:pass@example.com/x").getUserInfo());
    }

    public void testParseHostWithUserInfo() {
        assertEquals("Uri.getHost with user info", "example.com", p("http://user:pass@example.com/x").getHost());
    }

    public void testParseAuthorityWithUserInfo() {
        assertEquals("Uri.getAuthority with user info", "user:pass@example.com",
                p("http://user:pass@example.com/x").getAuthority());
    }

    public void testParseNetworkPathReference() {
        Uri u = p("//example.com/x");
        assertNull("scheme of a network-path reference", u.getScheme());
        assertEquals("authority of a network-path reference", "example.com", u.getAuthority());
        assertEquals("host of a network-path reference", "example.com", u.getHost());
        assertEquals("path of a network-path reference", "/x", u.getPath());
    }

    public void testParseRelativePath() {
        Uri u = p("a/b");
        assertNull("scheme of a relative uri", u.getScheme());
        assertNull("authority of a relative uri", u.getAuthority());
        assertEquals("path of a relative uri", "a/b", u.getPath());
    }

    public void testParseFragmentOnly() {
        assertEquals("fragment of '#frag'", "frag", p("#frag").getFragment());
    }

    public void testEmptyUriToString() {
        assertEquals("toString of the empty uri", "", p("").toString());
    }

    public void testEmptyUriEqualsUriEmpty() {
        assertTrue("Uri.parse(\"\").equals(Uri.EMPTY)", p("").equals(Uri.EMPTY));
    }

    public void testEmptyUriHasNoScheme() {
        assertNull("scheme of the empty uri", p("").getScheme());
    }

    public void testDecodedPath() {
        assertEquals("Uri.getPath decodes", "/b c", p("http://a/b%20c").getPath());
    }

    public void testEncodedPath() {
        assertEquals("Uri.getEncodedPath keeps the encoding", "/b%20c", p("http://a/b%20c").getEncodedPath());
    }

    // ------------------------------------------------------------ opaque uris

    public void testOpaqueScheme() {
        assertEquals("scheme of mailto:", "mailto", p("mailto:foo@example.com").getScheme());
    }

    public void testOpaqueSchemeSpecificPart() {
        assertEquals("ssp of mailto:", "foo@example.com", p("mailto:foo@example.com").getSchemeSpecificPart());
    }

    public void testOpaqueIsOpaque() {
        assertTrue("mailto: is opaque", p("mailto:foo@example.com").isOpaque());
    }

    public void testHierarchicalIsNotOpaque() {
        assertFalse("http://a/b is not opaque", p("http://a/b").isOpaque());
    }

    public void testOpaqueAuthorityIsNull() {
        assertNull("authority of an opaque uri", p("mailto:foo@example.com").getAuthority());
    }

    public void testOpaquePathIsNull() {
        assertNull("path of an opaque uri", p("mailto:foo@example.com").getPath());
    }

    public void testOpaqueHostIsNull() {
        assertNull("host of an opaque uri", p("mailto:foo@example.com").getHost());
    }

    // --------------------------------------------------------- path segments

    public void testPathSegmentsSize() {
        assertEquals("getPathSegments().size()", 2, p("content://media/external/images").getPathSegments().size());
    }

    public void testPathSegmentsFirst() {
        assertEquals("getPathSegments().get(0)", "external", p("content://media/external/images").getPathSegments().get(0));
    }

    public void testPathSegmentsLast() {
        List<String> segments = p("content://media/external/images").getPathSegments();
        assertEquals("last path segment", "images", segments.get(segments.size() - 1));
    }

    public void testLastPathSegment() {
        assertEquals("getLastPathSegment", "images", p("content://media/external/images").getLastPathSegment());
    }

    public void testLastPathSegmentSimple() {
        assertEquals("getLastPathSegment of /a/b", "b", p("http://example.com/a/b").getLastPathSegment());
    }

    // ------------------------------------------------------- query parameters

    public void testQueryParameterFirst() {
        assertEquals("getQueryParameter(x)", "1", p(FULL).getQueryParameter("x"));
    }

    public void testQueryParameterSecond() {
        assertEquals("getQueryParameter(y)", "2", p(FULL).getQueryParameter("y"));
    }

    public void testQueryParameterMissingKey() {
        assertNull("getQueryParameter(zz) is null when absent", p(FULL).getQueryParameter("zz"));
    }

    public void testQueryParameterWithoutQuery() {
        assertNull("getQueryParameter without a query", p("http://a/b").getQueryParameter("x"));
    }

    public void testQueryParameterNames() {
        Set<String> names = p(FULL).getQueryParameterNames();
        assertEquals("getQueryParameterNames().size()", 2, names.size());
        assertTrue("names contains x", names.contains("x"));
        assertTrue("names contains y", names.contains("y"));
    }

    public void testQueryParameterNamesWithoutQuery() {
        assertEquals("getQueryParameterNames without a query",
                0, p("http://a/b").getQueryParameterNames().size());
    }

    public void testQueryParametersList() {
        List<String> values = p(FULL).getQueryParameters("x");
        assertEquals("getQueryParameters(x).size()", 1, values.size());
        assertEquals("getQueryParameters(x).get(0)", "1", values.get(0));
    }

    public void testQueryParametersMissingKeyIsEmpty() {
        assertEquals("getQueryParameters(zz) is empty when absent",
                0, p(FULL).getQueryParameters("zz").size());
    }

    public void testQueryParametersDuplicateKey() {
        List<String> values = p("http://a/?k=1&k=2").getQueryParameters("k");
        assertEquals("getQueryParameters(k).size()", 2, values.size());
        assertTrue("values contains 1", values.contains("1"));
        assertTrue("values contains 2", values.contains("2"));
    }

    public void testQueryParameterDecodesPercent() {
        assertEquals("getQueryParameter decodes %20", "b c", p("http://a/?k=b%20c").getQueryParameter("k"));
    }

    public void testQueryParameterEncodedAmpersand() {
        assertEquals("getQueryParameter keeps an encoded '&' in the value",
                "1&2", p("http://a/?k=1%262&z=3").getQueryParameter("k"));
    }

    public void testQueryParameterExactKeyMatch() {
        assertEquals("getQueryParameter(a) must not match 'ab'",
                "2", p("http://a/?ab=1&a=2").getQueryParameter("a"));
    }

    public void testQueryParameterSingleKey() {
        assertEquals("getQueryParameter of a one-parameter query",
                "v", p("http://a/?k=v").getQueryParameter("k"));
    }

    // ------------------------------------------------------------ normalize

    public void testNormalizeSchemeLowercases() {
        assertEquals("normalizeScheme().getScheme()", "http", p("HTTP://example.com/A").normalizeScheme().getScheme());
    }

    public void testNormalizeSchemeKeepsPath() {
        assertEquals("normalizeScheme keeps the path", "/A", p("HTTP://example.com/A").normalizeScheme().getPath());
    }

    public void testNormalizeSchemeKeepsHost() {
        assertEquals("normalizeScheme keeps the host", "example.com", p("HTTP://example.com/A").normalizeScheme().getHost());
    }

    public void testNormalizeSchemeWithoutScheme() {
        assertNull("normalizeScheme without a scheme", p("//example.com/a").normalizeScheme().getScheme());
    }

    // -------------------------------------------------------------- equality

    public void testEqualsSameUri() {
        assertTrue("two equal uris", p("http://a/b?c=1").equals(p("http://a/b?c=1")));
    }

    public void testEqualsDifferentPath() {
        assertFalse("different paths are not equal", p("http://a/b").equals(p("http://a/c")));
    }

    public void testEqualsDifferentQuery() {
        assertFalse("different queries are not equal", p("http://a/?c=1").equals(p("http://a/?c=2")));
    }

    public void testHashCodeEqualsForEqualUris() {
        assertEquals("hashCode of equal uris", p("http://a/b?c=1").hashCode(), p("http://a/b?c=1").hashCode());
    }

    public void testEqualsSelf() {
        Uri u = p("content://a/b");
        assertTrue("a uri equals itself", u.equals(u));
    }

    // ------------------------------------------------------ withAppendedPath

    public void testWithAppendedPathToAuthority() {
        assertEquals("withAppendedPath(content://a, b)",
                "content://a/b", Uri.withAppendedPath(p("content://a"), "b").toString());
    }

    public void testWithAppendedPathNested() {
        assertEquals("withAppendedPath(content://a/b, c)",
                "content://a/b/c", Uri.withAppendedPath(p("content://a/b"), "c").toString());
    }

    public void testWithAppendedPathKeepsScheme() {
        assertEquals("withAppendedPath keeps the scheme", "http",
                Uri.withAppendedPath(p("http://a"), "b").getScheme());
    }

    // ------------------------------------------------------------- buildUpon

    public void testBuildUponRoundTrip() {
        Uri u = p(FULL);
        assertEquals("buildUpon().build() round trip", u, u.buildUpon().build());
    }

    public void testBuildUponToString() {
        assertEquals("buildUpon().build().toString()", FULL, p(FULL).buildUpon().build().toString());
    }
}
