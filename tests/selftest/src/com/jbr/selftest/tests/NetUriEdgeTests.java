package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.RouteInfo;
import android.net.Uri;
import android.os.Parcel;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collection;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;

/**
 * Edge-case tests for the value classes of android.net: Uri, NetworkCapabilities,
 * NetworkRequest, LinkProperties, LinkAddress, RouteInfo, Network and the plain
 * java.net InetAddress/NetworkInterface basics. Core cases live in SmokeTests.
 */
public class NetUriEdgeTests {

    private static InetAddress ip(String literal) throws UnknownHostException {
        return InetAddress.getByName(literal);
    }

    private static LinkAddress addr(String address, int prefix) throws UnknownHostException {
        return new LinkAddress(ip(address), prefix);
    }

    // ---------------------------------------------------------------- Uri parse

    public void testUriParseSimpleHierarchical() {
        Uri u = Uri.parse("http://example.com/path");
        assertEquals("scheme", "http", u.getScheme());
        assertEquals("authority", "example.com", u.getAuthority());
        assertEquals("host", "example.com", u.getHost());
        assertEquals("path", "/path", u.getPath());
    }

    public void testUriParseAuthorityAndPort() {
        Uri u = Uri.parse("http://example.com:8080/x");
        assertEquals("authority", "example.com:8080", u.getAuthority());
        assertEquals("host", "example.com", u.getHost());
        assertEquals("port", 8080, u.getPort());
    }

    public void testUriParsePortAbsentIsMinusOne() {
        assertEquals("port", -1, Uri.parse("http://example.com/x").getPort());
    }

    public void testUriParseUserInfo() {
        Uri u = Uri.parse("http://user:pass@example.com/p");
        assertEquals("userInfo", "user:pass", u.getUserInfo());
        assertEquals("host", "example.com", u.getHost());
        assertEquals("authority", "user:pass@example.com", u.getAuthority());
    }

    public void testUriParseNoUserInfo() {
        assertNull("userInfo", Uri.parse("http://example.com/p").getUserInfo());
    }

    public void testUriParseQueryAndFragment() {
        Uri u = Uri.parse("http://example.com/p?x=1&y=2#frag");
        assertEquals("query", "x=1&y=2", u.getQuery());
        assertEquals("encodedQuery", "x=1&y=2", u.getEncodedQuery());
        assertEquals("fragment", "frag", u.getFragment());
        assertEquals("encodedFragment", "frag", u.getEncodedFragment());
    }

    public void testUriParseQueryAbsentIsNull() {
        assertNull("query", Uri.parse("http://example.com/p").getQuery());
    }

    public void testUriParseFragmentAbsentIsNull() {
        assertNull("fragment", Uri.parse("http://example.com/p").getFragment());
    }

    public void testUriParseEncodedPathIsDecodedByGetPath() {
        Uri u = Uri.parse("http://example.com/b%20c");
        assertEquals("encodedPath", "/b%20c", u.getEncodedPath());
        assertEquals("path", "/b c", u.getPath());
    }

    public void testUriParseEncodedSlashStaysInOneSegment() {
        Uri u = Uri.parse("http://example.com/b%2Fc");
        assertEquals("encodedPath", "/b%2Fc", u.getEncodedPath());
        assertEquals("segments", 1, u.getPathSegments().size());
        assertEquals("segment", "b/c", u.getPathSegments().get(0));
    }

    public void testUriParseFileSingleSlashHasNoAuthority() {
        Uri u = Uri.parse("file:/tmp/x");
        assertEquals("scheme", "file", u.getScheme());
        assertNull("authority", u.getAuthority());
        assertEquals("path", "/tmp/x", u.getPath());
    }

    public void testUriParseRelative() {
        Uri u = Uri.parse("a/b/c");
        assertNull("scheme", u.getScheme());
        assertEquals("segments", 3, u.getPathSegments().size());
        assertEquals("first", "a", u.getPathSegments().get(0));
    }

    public void testUriParseProtocolRelative() {
        Uri u = Uri.parse("//example.com/path");
        assertNull("scheme", u.getScheme());
        assertEquals("authority", "example.com", u.getAuthority());
        assertEquals("path", "/path", u.getPath());
        assertTrue("relative", u.isRelative());
        assertFalse("absolute", u.isAbsolute());
    }

    public void testUriParseOpaque() {
        Uri u = Uri.parse("mailto:foo@bar");
        assertTrue("opaque", u.isOpaque());
        assertFalse("hierarchical", u.isHierarchical());
        assertEquals("scheme", "mailto", u.getScheme());
        assertEquals("ssp", "foo@bar", u.getSchemeSpecificPart());
        assertNull("authority", u.getAuthority());
    }

    public void testUriParseOpaqueFragment() {
        Uri u = Uri.parse("mailto:foo@bar#frag");
        assertEquals("ssp", "foo@bar", u.getSchemeSpecificPart());
        assertEquals("fragment", "frag", u.getFragment());
    }

    public void testUriParseEmptyIsEmpty() {
        Uri u = Uri.parse("");
        assertEquals("toString", "", u.toString());
        assertTrue("equals EMPTY", Uri.EMPTY.equals(u));
    }

    public void testUriEmptyToString() {
        assertEquals("toString", "", Uri.EMPTY.toString());
    }

    public void testUriParseNullThrows() {
        assertThrows("Uri.parse(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                Uri.parse(null);
            }
        });
    }

    public void testUriParseDoesNotNormalizeDotSegments() {
        assertEquals("path", "/b/../c", Uri.parse("http://a/b/../c").getPath());
    }

    public void testUriToStringPreservesCase() {
        assertEquals("toString", "HTTP://A/B", Uri.parse("HTTP://A/B").toString());
    }

    public void testUriHostNullForRelative() {
        assertNull("host", Uri.parse("a/b").getHost());
    }

    // ---------------------------------------------------------------- Uri identity

    public void testUriEqualsSame() {
        assertTrue("equal", Uri.parse("http://a/b?c=d#e").equals(Uri.parse("http://a/b?c=d#e")));
    }

    public void testUriEqualsSelf() {
        Uri u = Uri.parse("http://a/b");
        assertTrue("equals self", u.equals(u));
    }

    public void testUriEqualsDifferentFragment() {
        assertFalse("different fragment", Uri.parse("http://a/b#x").equals(Uri.parse("http://a/b#y")));
    }

    public void testUriEqualsSchemeIsCaseSensitive() {
        assertFalse("scheme case", Uri.parse("HTTP://a/b").equals(Uri.parse("http://a/b")));
    }

    public void testUriEqualsTrailingSlashMatters() {
        assertFalse("trailing slash", Uri.parse("http://a/b/").equals(Uri.parse("http://a/b")));
    }

    public void testUriEqualsNonUri() {
        assertFalse("non Uri", Uri.parse("a").equals("a"));
    }

    public void testUriHashCodeConsistentWithEquals() {
        assertEquals("hashCode", Uri.parse("http://a/b").hashCode(), Uri.parse("http://a/b").hashCode());
    }

    public void testUriCompareToOrdersByString() {
        assertTrue("a < b", Uri.parse("a").compareTo(Uri.parse("b")) < 0);
        assertTrue("b > a", Uri.parse("b").compareTo(Uri.parse("a")) > 0);
    }

    public void testUriIsAbsoluteForScheme() {
        assertTrue("absolute", Uri.parse("http://a").isAbsolute());
        assertFalse("relative", Uri.parse("http://a").isRelative());
    }

    public void testUriIsHierarchicalForHttp() {
        assertTrue("hierarchical", Uri.parse("http://a/b").isHierarchical());
    }

    public void testUriIsHierarchicalWithoutScheme() {
        assertTrue("hierarchical", Uri.parse("a/b").isHierarchical());
    }

    // ---------------------------------------------------------------- Uri parts

    public void testUriSchemeSpecificPartHierarchical() {
        assertEquals("ssp", "//a/b?c", Uri.parse("http://a/b?c").getSchemeSpecificPart());
    }

    public void testUriSchemeSpecificPartExcludesFragment() {
        assertEquals("ssp", "//a/b?c", Uri.parse("http://a/b?c#f").getSchemeSpecificPart());
    }

    public void testUriEncodedSchemeSpecificPart() {
        assertEquals("encodedSsp", "//a/b%20c", Uri.parse("http://a/b%20c").getEncodedSchemeSpecificPart());
    }

    public void testUriEncodedAuthority() {
        assertEquals("encodedAuthority", "a:80", Uri.parse("http://a:80/b").getEncodedAuthority());
    }

    public void testUriEncodedUserInfo() {
        assertEquals("encodedUserInfo", "u%20x", Uri.parse("http://u%20x@a/b").getEncodedUserInfo());
    }

    public void testUriEncodedFragmentDecoded() {
        Uri u = Uri.parse("http://a/b#f%20g");
        assertEquals("encodedFragment", "f%20g", u.getEncodedFragment());
        assertEquals("fragment", "f g", u.getFragment());
    }

    // ---------------------------------------------------------------- Uri path segments

    public void testUriPathSegmentsAbsolute() {
        List<String> segments = Uri.parse("http://a/b/c").getPathSegments();
        assertEquals("count", 2, segments.size());
        assertEquals("0", "b", segments.get(0));
        assertEquals("1", "c", segments.get(1));
    }

    public void testUriPathSegmentsRelative() {
        List<String> segments = Uri.parse("a/b/c").getPathSegments();
        assertEquals("count", 3, segments.size());
        assertEquals("0", "a", segments.get(0));
    }

    public void testUriPathSegmentsEmptyForAuthorityOnly() {
        assertTrue("empty", Uri.parse("http://a").getPathSegments().isEmpty());
    }

    public void testUriLastPathSegment() {
        assertEquals("last", "b", Uri.parse("http://a/b").getLastPathSegment());
    }

    public void testUriLastPathSegmentSingle() {
        assertEquals("last", "a", Uri.parse("a").getLastPathSegment());
    }

    public void testUriContentLastPathSegment() {
        assertEquals("last", "1", Uri.parse("content://media/external/images/media/1").getLastPathSegment());
    }

    // ---------------------------------------------------------------- Uri query parameters

    public void testUriQueryParameterFirstValue() {
        assertEquals("first", "1", Uri.parse("http://x/?a=1&a=2").getQueryParameter("a"));
    }

    public void testUriQueryParameterMissing() {
        assertNull("missing", Uri.parse("http://x/?a=1").getQueryParameter("b"));
    }

    public void testUriQueryParameterNoQuery() {
        assertNull("no query", Uri.parse("http://x/").getQueryParameter("a"));
    }

    public void testUriQueryParametersAllValues() {
        List<String> values = Uri.parse("http://x/?a=1&a=2").getQueryParameters("a");
        assertEquals("count", 2, values.size());
        assertEquals("0", "1", values.get(0));
        assertEquals("1", "2", values.get(1));
    }

    public void testUriQueryParametersMissingIsEmpty() {
        assertTrue("empty", Uri.parse("http://x/?a=1").getQueryParameters("b").isEmpty());
    }

    public void testUriQueryParameterNames() {
        Set<String> names = Uri.parse("http://x/?b=2&a=1").getQueryParameterNames();
        assertEquals("count", 2, names.size());
        assertTrue("has b", names.contains("b"));
        assertTrue("has a", names.contains("a"));
    }

    public void testUriQueryParameterNamesEmpty() {
        assertTrue("empty", Uri.parse("http://x/").getQueryParameterNames().isEmpty());
    }

    public void testUriQueryParameterValueIsDecoded() {
        assertEquals("decoded", "b c", Uri.parse("http://x/?a=b%20c").getQueryParameter("a"));
    }

    public void testUriQueryParameterEmptyValue() {
        assertEquals("empty value", "", Uri.parse("http://x/?a=").getQueryParameter("a"));
    }

    public void testUriBooleanQueryParameterTrue() {
        assertTrue("true", Uri.parse("http://x/?a=true").getBooleanQueryParameter("a", false));
    }

    public void testUriBooleanQueryParameterOne() {
        assertTrue("1", Uri.parse("http://x/?a=1").getBooleanQueryParameter("a", false));
    }

    public void testUriBooleanQueryParameterCaseInsensitive() {
        assertTrue("TRUE", Uri.parse("http://x/?a=TRUE").getBooleanQueryParameter("a", false));
    }

    public void testUriBooleanQueryParameterFalse() {
        assertFalse("false", Uri.parse("http://x/?a=false").getBooleanQueryParameter("a", true));
    }

    public void testUriBooleanQueryParameterZero() {
        assertFalse("0", Uri.parse("http://x/?a=0").getBooleanQueryParameter("a", true));
    }

    public void testUriBooleanQueryParameterDefault() {
        assertTrue("default", Uri.parse("http://x/").getBooleanQueryParameter("a", true));
    }

    // ---------------------------------------------------------------- Uri encode/decode

    public void testUriEncodeSpace() {
        assertEquals("space", "a%20b", Uri.encode("a b"));
    }

    public void testUriEncodeSlashIsEncodedByDefault() {
        assertEquals("slash", "a%2Fb", Uri.encode("a/b"));
    }

    public void testUriEncodeAllowedSlash() {
        assertEquals("allowed", "a/b", Uri.encode("a/b", "/"));
    }

    public void testUriEncodeNull() {
        assertNull("encode null", Uri.encode(null));
    }

    public void testUriEncodeEmpty() {
        assertEquals("encode empty", "", Uri.encode(""));
    }

    public void testUriDecodePercent() {
        assertEquals("decode", "A ", Uri.decode("%41%20"));
    }

    public void testUriDecodeSlash() {
        assertEquals("decode slash", "/", Uri.decode("%2F"));
    }

    public void testUriDecodeNull() {
        assertNull("decode null", Uri.decode(null));
    }

    public void testUriDecodeEmpty() {
        assertEquals("decode empty", "", Uri.decode(""));
    }

    public void testUriEncodeDecodeRoundTrip() {
        String raw = "a b/c?d=e&f";
        assertEquals("round trip", raw, Uri.decode(Uri.encode(raw)));
    }

    // ---------------------------------------------------------------- Uri.Builder

    public void testUriBuilderSchemeAuthorityPath() {
        assertEquals("built", "http://a/b", new Uri.Builder().scheme("http").authority("a").path("/b").build().toString());
    }

    public void testUriBuilderAuthorityOnly() {
        assertEquals("built", "http://a", new Uri.Builder().scheme("http").authority("a").build().toString());
    }

    public void testUriBuilderProtocolRelative() {
        assertEquals("built", "//a/b", new Uri.Builder().authority("a").path("/b").build().toString());
    }

    public void testUriBuilderPathIsEncoded() {
        assertEquals("built", "http://a/c%20d", new Uri.Builder().scheme("http").authority("a").path("/c d").build().toString());
    }

    public void testUriBuilderEncodedPathIsKept() {
        assertEquals("built", "http://a/c%20d", new Uri.Builder().scheme("http").authority("a").encodedPath("/c%20d").build().toString());
    }

    public void testUriBuilderAppendPathEncodesSlash() {
        assertEquals("built", "http://a/a%2Fb", new Uri.Builder().scheme("http").authority("a").appendPath("a/b").build().toString());
    }

    public void testUriBuilderAppendEncodedPathKeepsSlash() {
        Uri u = new Uri.Builder().scheme("http").authority("a").appendEncodedPath("a/b").build();
        assertEquals("segments", 2, u.getPathSegments().size());
    }

    public void testUriBuilderAppendQueryParameter() {
        assertEquals("built", "http://a/b?x=1", Uri.parse("http://a/b").buildUpon().appendQueryParameter("x", "1").build().toString());
    }

    public void testUriBuilderAppendQueryParameterUsesAmpersand() {
        assertEquals("built", "http://a/b?q=1&x=1", Uri.parse("http://a/b?q=1").buildUpon().appendQueryParameter("x", "1").build().toString());
    }

    public void testUriBuilderQueryParameterRoundTrip() {
        Uri u = new Uri.Builder().scheme("http").authority("a").appendQueryParameter("k", "a b").build();
        assertEquals("value", "a b", u.getQueryParameter("k"));
    }

    public void testUriBuilderQueryGoesBeforeFragment() {
        assertEquals("built", "http://a/b?x=1#f", Uri.parse("http://a/b#f").buildUpon().appendQueryParameter("x", "1").build().toString());
    }

    public void testUriBuilderFragmentIsEncoded() {
        assertEquals("built", "http://a#f%20g", Uri.parse("http://a").buildUpon().fragment("f g").build().toString());
    }

    public void testUriBuilderAuthorityWithPort() {
        assertEquals("built", "http://c%3A80/b", Uri.parse("http://a/b").buildUpon().authority("c:80").build().toString());
    }

    public void testUriBuilderEncodedAuthority() {
        assertEquals("built", "http://c:80/b", Uri.parse("http://a/b").buildUpon().encodedAuthority("c:80").build().toString());
    }

    public void testUriBuilderPathReplaces() {
        assertEquals("built", "http://a/c", Uri.parse("http://a/b").buildUpon().path("/c").build().toString());
    }

    public void testUriBuilderFromUriRoundTrip() {
        Uri u = Uri.parse("http://a/b?q=1#f");
        assertTrue("round trip", u.equals(u.buildUpon().build()));
    }

    public void testUriBuilderOpaquePart() {
        Uri u = new Uri.Builder().scheme("mailto").opaquePart("a@b").build();
        assertTrue("opaque", u.isOpaque());
        assertEquals("toString", "mailto:a%40b", u.toString());
    }

    public void testUriBuilderOpaquePartWithFragment() {
        Uri u = new Uri.Builder().scheme("http").opaquePart("x").fragment("f").build();
        assertEquals("toString", "http:x#f", u.toString());
    }

    // ---------------------------------------------------------------- Uri helpers

    public void testUriWithAppendedPath() {
        assertEquals("appended", "content://a/b/c", Uri.withAppendedPath(Uri.parse("content://a/b"), "c").toString());
    }

    public void testUriWithAppendedPathTrailingSlash() {
        assertEquals("appended", "content://a/b/c", Uri.withAppendedPath(Uri.parse("content://a/b/"), "c").toString());
    }

    public void testUriWithAppendedPathEncodes() {
        assertEquals("appended", "content://a/a b", Uri.withAppendedPath(Uri.parse("content://a"), "a b").toString());
    }



    public void testUriNormalizeScheme() {
        assertEquals("scheme", "http", Uri.parse("HTTP://a/B").normalizeScheme().getScheme());
    }

    public void testUriNormalizeSchemePreservesRest() {
        assertEquals("toString", "http://A/B", Uri.parse("HTTP://A/B").normalizeScheme().toString());
    }

    public void testUriNormalizeSchemeNoScheme() {
        assertNull("scheme", Uri.parse("//a/b").normalizeScheme().getScheme());
    }

    public void testUriNormalizeSchemeAlreadyLower() {
        assertEquals("toString", "http://a", Uri.parse("http://a").normalizeScheme().toString());
    }

    public void testUriFromPartsIsOpaque() {
        Uri u = Uri.fromParts("http", "host", "frag");
        assertTrue("opaque", u.isOpaque());
        assertEquals("toString", "http:host#frag", u.toString());
    }

    public void testUriFromPartsNoFragment() {
        Uri u = Uri.fromParts("mailto", "a@b", null);
        assertEquals("toString", "mailto:a%40b", u.toString());
        assertNull("fragment", u.getFragment());
    }

    public void testUriFromPartsNullSchemeThrows() {
        assertThrows("fromParts null scheme", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                Uri.fromParts(null, "x", null);
            }
        });
    }

    public void testUriFromPartsNullSspThrows() {
        assertThrows("fromParts null ssp", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                Uri.fromParts("http", null, null);
            }
        });
    }

    // ---------------------------------------------------------------- NetworkCapabilities

    public void testNetworkCapabilitiesCoreConstantValues() {
        assertEquals("MMS", 0, NetworkCapabilities.NET_CAPABILITY_MMS);
        assertEquals("NOT_METERED", 11, NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
        assertEquals("INTERNET", 12, NetworkCapabilities.NET_CAPABILITY_INTERNET);
        assertEquals("VALIDATED", 16, NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    public void testNetworkCapabilitiesTransportConstantValues() {
        assertEquals("CELLULAR", 0, NetworkCapabilities.TRANSPORT_CELLULAR);
        assertEquals("WIFI", 1, NetworkCapabilities.TRANSPORT_WIFI);
        assertEquals("BLUETOOTH", 2, NetworkCapabilities.TRANSPORT_BLUETOOTH);
        assertEquals("ETHERNET", 3, NetworkCapabilities.TRANSPORT_ETHERNET);
        assertEquals("VPN", 4, NetworkCapabilities.TRANSPORT_VPN);
    }

    public void testNetworkCapabilitiesSignalStrengthUnspecified() {
        assertEquals("unspecified", Integer.MIN_VALUE, NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED);
    }

    public void testNetworkCapabilitiesHasTransport() throws Exception {
        NetworkCapabilities nc = new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, false);
        assertTrue("wifi", nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
        assertFalse("cellular", nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
    }

    public void testNetworkCapabilitiesHasTransportInvalid() throws Exception {
        NetworkCapabilities nc = new NetworkCapabilities(NetworkCapabilities.TRANSPORT_CELLULAR, false);
        assertFalse("negative", nc.hasTransport(-1));
        assertFalse("large", nc.hasTransport(1000));
    }

    public void testNetworkCapabilitiesInternetAlwaysTrue() throws Exception {
        assertTrue("unmetered", new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, false).hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
        assertTrue("metered", new NetworkCapabilities(NetworkCapabilities.TRANSPORT_CELLULAR, true).hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testNetworkCapabilitiesNotMeteredFollowsMetered() throws Exception {
        assertTrue("unmetered", new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, false).hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED));
        assertFalse("metered", new NetworkCapabilities(NetworkCapabilities.TRANSPORT_CELLULAR, true).hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED));
    }

    public void testNetworkCapabilitiesNotVpnAndTrusted() throws Exception {
        NetworkCapabilities nc = new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, false);
        assertTrue("not vpn", nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN));
        assertTrue("trusted", nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED));
    }

    public void testNetworkCapabilitiesUnknownCapabilityFalse() throws Exception {
        NetworkCapabilities nc = new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, false);
        assertFalse("mms", nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_MMS));
        assertFalse("negative", nc.hasCapability(-1));
        assertFalse("large", nc.hasCapability(1000));
    }

    public void testNetworkCapabilitiesBandwidthPositive() throws Exception {
        NetworkCapabilities wifi = new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, false);
        assertTrue("down", wifi.getLinkDownstreamBandwidthKbps() > 0);
        assertTrue("up", wifi.getLinkUpstreamBandwidthKbps() > 0);
        NetworkCapabilities cell = new NetworkCapabilities(NetworkCapabilities.TRANSPORT_CELLULAR, true);
        assertTrue("cellular down", cell.getLinkDownstreamBandwidthKbps() > 0);
        assertTrue("cellular up", cell.getLinkUpstreamBandwidthKbps() > 0);
    }

    public void testNetworkCapabilitiesSignalStrength() throws Exception {
        assertEquals("signal", NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED,
                new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, false).getSignalStrength());
    }

    public void testNetworkCapabilitiesTransportInfoNull() throws Exception {
        assertNull("transport info", new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, false).getTransportInfo());
    }

    public void testNetworkCapabilitiesCopyConstructor() throws Exception {
        NetworkCapabilities original = new NetworkCapabilities(NetworkCapabilities.TRANSPORT_ETHERNET, true);
        NetworkCapabilities copy = new NetworkCapabilities(original);
        assertTrue("transport", copy.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
        assertFalse("metered", copy.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED));
    }

    public void testNetworkCapabilitiesToString() throws Exception {
        assertTrue("toString", new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, false).toString().contains("Transports"));
    }

    public void testNetworkCapabilitiesParcelRoundTrip() throws Exception {
        Parcel p = Parcel.obtain();
        try {
            NetworkCapabilities nc = new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, true);
            nc.writeToParcel(p, 0);
            p.setDataPosition(0);
            NetworkCapabilities copy = NetworkCapabilities.CREATOR.createFromParcel(p);
            assertTrue("transport", copy.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
            assertFalse("metered", copy.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED));
        } finally {
            p.recycle();
        }
    }

    public void testNetworkCapabilitiesParcelNewArray() throws Exception {
        assertEquals("length", 3, NetworkCapabilities.CREATOR.newArray(3).length);
    }

    public void testNetworkCapabilitiesDescribeContents() throws Exception {
        assertEquals("describeContents", 0, new NetworkCapabilities(NetworkCapabilities.TRANSPORT_WIFI, false).describeContents());
    }

    // ---------------------------------------------------------------- NetworkRequest

    public void testNetworkRequestBuilderDefaults() {
        NetworkRequest r = new NetworkRequest.Builder().build();
        assertTrue("not restricted", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED));
        assertTrue("trusted", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED));
        assertTrue("not vpn", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN));
        assertFalse("internet", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testNetworkRequestBuilderAddCapability() {
        NetworkRequest r = new NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build();
        assertTrue("internet", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testNetworkRequestBuilderRemoveCapability() {
        NetworkRequest r = new NetworkRequest.Builder().removeCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED).build();
        assertFalse("trusted", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED));
    }

    public void testNetworkRequestBuilderAddCapabilityIsIdempotent() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build();
        assertTrue("internet", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testNetworkRequestBuilderAddTransport() {
        NetworkRequest r = new NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build();
        assertTrue("wifi", r.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
        assertFalse("cellular", r.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
    }

    public void testNetworkRequestBuilderRemoveTransport() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .removeTransportType(NetworkCapabilities.TRANSPORT_WIFI).build();
        assertFalse("wifi", r.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
    }

    public void testNetworkRequestBuilderBuildIsSnapshot() {
        NetworkRequest.Builder b = new NetworkRequest.Builder();
        NetworkRequest first = b.build();
        b.addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        NetworkRequest second = b.build();
        assertFalse("first unchanged", first.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
        assertTrue("second changed", second.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testNetworkRequestHasCapabilityBounds() {
        NetworkRequest r = new NetworkRequest.Builder().build();
        assertFalse("negative", r.hasCapability(-1));
        assertFalse("63", r.hasCapability(63));
    }

    public void testNetworkRequestHasTransportBounds() {
        NetworkRequest r = new NetworkRequest.Builder().build();
        assertFalse("negative", r.hasTransport(-1));
        assertFalse("31", r.hasTransport(31));
    }

    public void testNetworkRequestBuilderSetNetworkSpecifierReturnsBuilder() {
        NetworkRequest.Builder b = new NetworkRequest.Builder();
        assertSame("same builder", b, b.setNetworkSpecifier("spec"));
    }

    public void testNetworkRequestToString() {
        assertTrue("toString", new NetworkRequest.Builder().build().toString().contains("NetworkRequest"));
    }

    public void testNetworkRequestParcelRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            NetworkRequest r = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build();
            r.writeToParcel(p, 0);
            p.setDataPosition(0);
            NetworkRequest copy = NetworkRequest.CREATOR.createFromParcel(p);
            assertTrue("capability", copy.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
            assertTrue("transport", copy.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
        } finally {
            p.recycle();
        }
    }

    public void testNetworkRequestParcelNewArray() {
        assertEquals("length", 2, NetworkRequest.CREATOR.newArray(2).length);
    }

    public void testNetworkRequestDescribeContents() {
        assertEquals("describeContents", 0, new NetworkRequest.Builder().build().describeContents());
    }

    // ---------------------------------------------------------------- LinkProperties

    public void testLinkPropertiesDefaultState() {
        LinkProperties lp = new LinkProperties();
        assertNull("iface", lp.getInterfaceName());
        assertNull("domains", lp.getDomains());
        assertEquals("mtu", 0, lp.getMtu());
        assertTrue("dns", lp.getDnsServers().isEmpty());
        assertTrue("addresses", lp.getLinkAddresses().isEmpty());
        assertTrue("routes", lp.getRoutes().isEmpty());
    }

    public void testLinkPropertiesInterfaceName() {
        LinkProperties lp = new LinkProperties();
        lp.setInterfaceName("wlan0");
        assertEquals("iface", "wlan0", lp.getInterfaceName());
    }

    public void testLinkPropertiesMtuAndDomains() {
        LinkProperties lp = new LinkProperties();
        lp.setMtu(1400);
        lp.setDomains("example.com");
        assertEquals("mtu", 1400, lp.getMtu());
        assertEquals("domains", "example.com", lp.getDomains());
    }

    public void testLinkPropertiesAddDns() throws Exception {
        LinkProperties lp = new LinkProperties();
        lp.addDns(ip("1.1.1.1"));
        assertEquals("size", 1, lp.getDnses().size());
        assertTrue("dns servers", lp.getDnsServers().contains(ip("1.1.1.1")));
    }

    public void testLinkPropertiesAddDnsNullIgnored() {
        LinkProperties lp = new LinkProperties();
        lp.addDns(null);
        assertTrue("empty", lp.getDnses().isEmpty());
    }

    public void testLinkPropertiesSetDnsServersReplaces() throws Exception {
        LinkProperties lp = new LinkProperties();
        lp.addDns(ip("1.1.1.1"));
        lp.setDnsServers(Arrays.asList(ip("2.2.2.2")));
        assertEquals("size", 1, lp.getDnsServers().size());
        assertTrue("new", lp.getDnsServers().contains(ip("2.2.2.2")));
        assertFalse("old gone", lp.getDnsServers().contains(ip("1.1.1.1")));
    }

    public void testLinkPropertiesSetDnsServersNullClears() throws Exception {
        LinkProperties lp = new LinkProperties();
        lp.addDns(ip("1.1.1.1"));
        lp.setDnsServers(null);
        assertTrue("empty", lp.getDnsServers().isEmpty());
    }

    public void testLinkPropertiesAddLinkAddress() throws Exception {
        LinkProperties lp = new LinkProperties();
        lp.addLinkAddress(addr("192.168.1.5", 24));
        assertEquals("link addresses", 1, lp.getLinkAddresses().size());
        assertTrue("addresses", lp.getAddresses().contains(ip("192.168.1.5")));
    }

    public void testLinkPropertiesAddLinkAddressNullIgnored() {
        LinkProperties lp = new LinkProperties();
        lp.addLinkAddress(null);
        assertTrue("empty", lp.getLinkAddresses().isEmpty());
    }

    public void testLinkPropertiesSetLinkAddressesReplaces() throws Exception {
        LinkProperties lp = new LinkProperties();
        lp.addLinkAddress(addr("10.0.0.1", 8));
        assertTrue("accepted", lp.setLinkAddresses(Arrays.asList(addr("192.168.0.1", 16))));
        assertEquals("size", 1, lp.getLinkAddresses().size());
        assertTrue("address", lp.getAddresses().contains(ip("192.168.0.1")));
    }

    public void testLinkPropertiesSetLinkAddressesNullClears() throws Exception {
        LinkProperties lp = new LinkProperties();
        lp.addLinkAddress(addr("10.0.0.1", 8));
        lp.setLinkAddresses(null);
        assertTrue("empty", lp.getLinkAddresses().isEmpty());
    }

    public void testLinkPropertiesAddRoute() throws Exception {
        LinkProperties lp = new LinkProperties();
        lp.addRoute(new RouteInfo(ip("10.0.0.1")));
        assertEquals("routes", 1, lp.getRoutes().size());
    }

    public void testLinkPropertiesAddRouteNullIgnored() {
        LinkProperties lp = new LinkProperties();
        lp.addRoute(null);
        assertTrue("empty", lp.getRoutes().isEmpty());
    }

    public void testLinkPropertiesClearResetsEverything() throws Exception {
        LinkProperties lp = new LinkProperties();
        lp.setInterfaceName("wlan0");
        lp.setMtu(1500);
        lp.setDomains("a");
        lp.addDns(ip("1.1.1.1"));
        lp.addLinkAddress(addr("10.0.0.1", 8));
        lp.addRoute(new RouteInfo(ip("10.0.0.1")));
        lp.clear();
        assertNull("iface", lp.getInterfaceName());
        assertEquals("mtu", 0, lp.getMtu());
        assertNull("domains", lp.getDomains());
        assertTrue("dns", lp.getDnses().isEmpty());
        assertTrue("addresses", lp.getLinkAddresses().isEmpty());
        assertTrue("routes", lp.getRoutes().isEmpty());
    }

    public void testLinkPropertiesCopyConstructor() throws Exception {
        LinkProperties source = new LinkProperties();
        source.setInterfaceName("eth0");
        source.setMtu(1300);
        source.setDomains("d");
        source.addDns(ip("1.1.1.1"));
        source.addLinkAddress(addr("10.0.0.1", 8));
        source.addRoute(new RouteInfo(ip("10.0.0.1")));
        LinkProperties copy = new LinkProperties(source);
        assertEquals("iface", "eth0", copy.getInterfaceName());
        assertEquals("mtu", 1300, copy.getMtu());
        assertEquals("domains", "d", copy.getDomains());
        assertTrue("dns", copy.getDnsServers().contains(ip("1.1.1.1")));
        assertEquals("addresses", 1, copy.getLinkAddresses().size());
        assertEquals("routes", 1, copy.getRoutes().size());
    }

    public void testLinkPropertiesEqualsSameContent() throws Exception {
        LinkProperties a = new LinkProperties();
        LinkProperties b = new LinkProperties();
        a.setInterfaceName("wlan0");
        b.setInterfaceName("wlan0");
        a.addDns(ip("1.1.1.1"));
        b.addDns(ip("1.1.1.1"));
        assertTrue("equal", a.equals(b));
        assertEquals("hashCode", a.hashCode(), b.hashCode());
    }

    public void testLinkPropertiesEqualsDifferentInterface() {
        LinkProperties a = new LinkProperties();
        LinkProperties b = new LinkProperties();
        a.setInterfaceName("wlan0");
        b.setInterfaceName("eth0");
        assertFalse("different iface", a.equals(b));
    }

    public void testLinkPropertiesEqualsDifferentDns() throws Exception {
        LinkProperties a = new LinkProperties();
        LinkProperties b = new LinkProperties();
        a.addDns(ip("1.1.1.1"));
        b.addDns(ip("2.2.2.2"));
        assertFalse("different dns", a.equals(b));
    }

    public void testLinkPropertiesEqualsDifferentRoute() throws Exception {
        LinkProperties a = new LinkProperties();
        LinkProperties b = new LinkProperties();
        a.addRoute(new RouteInfo(ip("10.0.0.1")));
        b.addRoute(new RouteInfo(ip("10.0.0.2")));
        assertFalse("different route", a.equals(b));
    }

    public void testLinkPropertiesEqualsNonLinkProperties() {
        assertFalse("non LinkProperties", new LinkProperties().equals("x"));
    }

    public void testLinkPropertiesIsIdenticalDnsesOrderIndependent() throws Exception {
        LinkProperties a = new LinkProperties();
        LinkProperties b = new LinkProperties();
        a.addDns(ip("1.1.1.1"));
        a.addDns(ip("2.2.2.2"));
        b.addDns(ip("2.2.2.2"));
        b.addDns(ip("1.1.1.1"));
        assertTrue("identical", a.isIdenticalDnses(b));
    }

    public void testLinkPropertiesIsIdenticalAddresses() throws Exception {
        LinkProperties a = new LinkProperties();
        LinkProperties b = new LinkProperties();
        a.addLinkAddress(addr("10.0.0.1", 8));
        b.addLinkAddress(addr("10.0.0.1", 8));
        assertTrue("identical", a.isIdenticalAddresses(b));
    }

    public void testLinkPropertiesIsIdenticalRoutes() throws Exception {
        LinkProperties a = new LinkProperties();
        LinkProperties b = new LinkProperties();
        a.addRoute(new RouteInfo(ip("10.0.0.1")));
        b.addRoute(new RouteInfo(ip("10.0.0.1")));
        assertTrue("identical", a.isIdenticalRoutes(b));
    }

    public void testLinkPropertiesIsIdenticalInterfaceNameNulls() {
        assertTrue("both null", new LinkProperties().isIdenticalInterfaceName(new LinkProperties()));
    }

    public void testLinkPropertiesCompareDnsesAdded() throws Exception {
        LinkProperties source = new LinkProperties();
        source.addDns(ip("1.1.1.1"));
        LinkProperties target = new LinkProperties();
        target.addDns(ip("1.1.1.1"));
        target.addDns(ip("2.2.2.2"));
        LinkProperties.CompareResult<InetAddress> result = source.compareDnses(target);
        assertTrue("removed", result.removed.isEmpty());
        assertEquals("added", 1, result.added.size());
        assertTrue("added value", result.added.contains(ip("2.2.2.2")));
    }

    public void testLinkPropertiesCompareDnsesRemoved() throws Exception {
        LinkProperties source = new LinkProperties();
        source.addDns(ip("1.1.1.1"));
        source.addDns(ip("2.2.2.2"));
        LinkProperties target = new LinkProperties();
        target.addDns(ip("2.2.2.2"));
        LinkProperties.CompareResult<InetAddress> result = source.compareDnses(target);
        assertEquals("removed", 1, result.removed.size());
        assertTrue("removed value", result.removed.contains(ip("1.1.1.1")));
        assertTrue("added", result.added.isEmpty());
    }

    public void testLinkPropertiesCompareAddressesAdded() throws Exception {
        LinkProperties source = new LinkProperties();
        LinkProperties target = new LinkProperties();
        target.addLinkAddress(addr("10.0.0.1", 8));
        LinkProperties.CompareResult<LinkAddress> result = source.compareAddresses(target);
        assertEquals("added", 1, result.added.size());
        assertTrue("removed", result.removed.isEmpty());
    }

    public void testLinkPropertiesCompareRoutesRemoved() throws Exception {
        LinkProperties source = new LinkProperties();
        source.addRoute(new RouteInfo(ip("10.0.0.1")));
        LinkProperties target = new LinkProperties();
        LinkProperties.CompareResult<RouteInfo> result = source.compareRoutes(target);
        assertEquals("removed", 1, result.removed.size());
        assertTrue("added", result.added.isEmpty());
    }

    public void testLinkPropertiesCompareDnsesNullTarget() throws Exception {
        LinkProperties source = new LinkProperties();
        source.addDns(ip("1.1.1.1"));
        LinkProperties.CompareResult<InetAddress> result = source.compareDnses(null);
        assertEquals("removed", 1, result.removed.size());
        assertTrue("added", result.added.isEmpty());
    }

    public void testLinkPropertiesLinkAddressesUnmodifiable() throws Exception {
        assertThrows("getLinkAddresses unmodifiable", UnsupportedOperationException.class, new Block() {
            public void run() throws Throwable {
                new LinkProperties().getLinkAddresses().add(addr("1.1.1.1", 24));
            }
        });
    }

    public void testLinkPropertiesDnsServersUnmodifiable() throws Exception {
        assertThrows("getDnsServers unmodifiable", UnsupportedOperationException.class, new Block() {
            public void run() throws Throwable {
                new LinkProperties().getDnsServers().add(ip("1.1.1.1"));
            }
        });
    }

    public void testLinkPropertiesRoutesUnmodifiable() throws Exception {
        assertThrows("getRoutes unmodifiable", UnsupportedOperationException.class, new Block() {
            public void run() throws Throwable {
                new LinkProperties().getRoutes().add(new RouteInfo(ip("1.1.1.1")));
            }
        });
    }

    public void testLinkPropertiesAddressesUnmodifiable() throws Exception {
        assertThrows("getAddresses unmodifiable", UnsupportedOperationException.class, new Block() {
            public void run() throws Throwable {
                new LinkProperties().getAddresses().add(ip("1.1.1.1"));
            }
        });
    }

    public void testLinkPropertiesParcelRoundTrip() throws Exception {
        Parcel p = Parcel.obtain();
        try {
            LinkProperties lp = new LinkProperties();
            lp.setInterfaceName("test0");
            lp.addLinkAddress(addr("10.0.0.1", 8));
            lp.addDns(ip("1.1.1.1"));
            lp.addRoute(new RouteInfo(ip("10.0.0.1")));
            lp.writeToParcel(p, 0);
            p.setDataPosition(0);
            LinkProperties copy = LinkProperties.CREATOR.createFromParcel(p);
            assertEquals("iface", "test0", copy.getInterfaceName());
            assertTrue("dns", copy.getDnsServers().contains(ip("1.1.1.1")));
            assertTrue("equal", lp.equals(copy));
        } finally {
            p.recycle();
        }
    }

    public void testLinkPropertiesToString() throws Exception {
        LinkProperties lp = new LinkProperties();
        lp.setInterfaceName("wlan0");
        lp.addDns(ip("1.1.1.1"));
        String s = lp.toString();
        assertTrue("iface in toString", s.contains("wlan0"));
        assertTrue("dns in toString", s.contains("DnsAddresses"));
    }

    public void testLinkPropertiesDescribeContents() {
        assertEquals("describeContents", 0, new LinkProperties().describeContents());
    }

    public void testLinkPropertiesParcelNewArray() {
        assertEquals("length", 4, LinkProperties.CREATOR.newArray(4).length);
    }

    // ---------------------------------------------------------------- LinkAddress

    public void testLinkAddressBasic() throws Exception {
        LinkAddress la = addr("192.168.1.5", 24);
        assertEquals("address", ip("192.168.1.5"), la.getAddress());
        assertEquals("prefix", 24, la.getNetworkPrefixLength());
    }

    public void testLinkAddressPrefixZeroV4() throws Exception {
        assertEquals("prefix", 0, addr("10.0.0.1", 0).getNetworkPrefixLength());
    }

    public void testLinkAddressPrefixMaxV4() throws Exception {
        assertEquals("prefix", 32, addr("10.0.0.1", 32).getNetworkPrefixLength());
    }

    public void testLinkAddressPrefixMaxV6() throws Exception {
        assertEquals("prefix", 128, addr("fe80::1", 128).getNetworkPrefixLength());
    }

    public void testLinkAddressNullAddressThrows() {
        assertThrows("null address", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new LinkAddress((InetAddress) null, 24);
            }
        });
    }

    public void testLinkAddressNegativePrefixThrows() throws Exception {
        assertThrows("negative prefix", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new LinkAddress(ip("10.0.0.1"), -1);
            }
        });
    }

    public void testLinkAddressV4PrefixTooLongThrows() throws Exception {
        assertThrows("v4 prefix 33", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new LinkAddress(ip("10.0.0.1"), 33);
            }
        });
    }

    public void testLinkAddressV6PrefixTooLongThrows() throws Exception {
        assertThrows("v6 prefix 129", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new LinkAddress(ip("fe80::1"), 129);
            }
        });
    }

    public void testLinkAddressGetFlagsZero() throws Exception {
        assertEquals("flags", 0, addr("10.0.0.1", 8).getFlags());
    }

    public void testLinkAddressScopeLoopbackV4() throws Exception {
        assertEquals("scope", 254, addr("127.0.0.1", 8).getScope());
    }

    public void testLinkAddressScopeLoopbackV6() throws Exception {
        assertEquals("scope", 254, addr("::1", 128).getScope());
    }

    public void testLinkAddressScopeLinkLocalV4() throws Exception {
        assertEquals("scope", 253, addr("169.254.1.1", 16).getScope());
    }

    public void testLinkAddressScopeLinkLocalV6() throws Exception {
        assertEquals("scope", 253, addr("fe80::1", 64).getScope());
    }

    public void testLinkAddressScopeGlobal() throws Exception {
        assertEquals("scope", 0, addr("192.168.1.5", 24).getScope());
    }

    public void testLinkAddressToString() throws Exception {
        assertEquals("toString", "192.168.1.5/24", addr("192.168.1.5", 24).toString());
    }

    public void testLinkAddressEquals() throws Exception {
        assertTrue("equal", addr("10.0.0.1", 8).equals(addr("10.0.0.1", 8)));
    }

    public void testLinkAddressEqualsDifferentPrefix() throws Exception {
        assertFalse("different prefix", addr("10.0.0.1", 8).equals(addr("10.0.0.1", 16)));
    }

    public void testLinkAddressEqualsNonLinkAddress() throws Exception {
        assertFalse("non LinkAddress", addr("10.0.0.1", 8).equals("10.0.0.1/8"));
    }

    public void testLinkAddressHashCode() throws Exception {
        assertEquals("hashCode", addr("10.0.0.1", 8).hashCode(), addr("10.0.0.1", 8).hashCode());
    }

    public void testLinkAddressParcelRoundTrip() throws Exception {
        Parcel p = Parcel.obtain();
        try {
            LinkAddress la = addr("192.168.1.5", 24);
            la.writeToParcel(p, 0);
            p.setDataPosition(0);
            LinkAddress copy = LinkAddress.CREATOR.createFromParcel(p);
            assertEquals("address", la.getAddress(), copy.getAddress());
            assertEquals("prefix", 24, copy.getNetworkPrefixLength());
        } finally {
            p.recycle();
        }
    }

    public void testLinkAddressParcelNewArray() {
        assertEquals("length", 2, LinkAddress.CREATOR.newArray(2).length);
    }

    public void testLinkAddressDescribeContents() throws Exception {
        assertEquals("describeContents", 0, addr("10.0.0.1", 8).describeContents());
    }

    public void testLinkAddressFromInterfaceAddress() throws Exception {
        NetworkInterface lo = NetworkInterface.getByInetAddress(ip("127.0.0.1"));
        if (lo == null) {
            skip("no loopback interface");
            return;
        }
        List<InterfaceAddress> addresses = lo.getInterfaceAddresses();
        if (addresses.isEmpty()) {
            skip("loopback has no InterfaceAddress");
            return;
        }
        InterfaceAddress ia = addresses.get(0);
        LinkAddress la = new LinkAddress(ia);
        assertEquals("address", ia.getAddress(), la.getAddress());
        assertEquals("prefix", (int) ia.getNetworkPrefixLength(), la.getNetworkPrefixLength());
    }

    // ---------------------------------------------------------------- RouteInfo

    public void testRouteInfoDestinationIsMasked() throws Exception {
        RouteInfo r = new RouteInfo(addr("192.168.1.5", 24), ip("192.168.1.1"));
        assertEquals("network part", ip("192.168.1.0"), r.getDestination().getAddress());
        assertEquals("prefix", 24, r.getDestination().getNetworkPrefixLength());
        assertEquals("gateway", ip("192.168.1.1"), r.getGateway());
    }

    public void testRouteInfoHasGateway() throws Exception {
        assertTrue("gateway", new RouteInfo(addr("10.0.0.0", 8), ip("10.0.0.1")).hasGateway());
    }

    public void testRouteInfoNoGatewayWhenNull() throws Exception {
        RouteInfo r = new RouteInfo(addr("10.0.0.0", 8), null);
        assertFalse("no gateway", r.hasGateway());
        assertTrue("host route", r.isHostRoute());
    }

    public void testRouteInfoGatewayOnlyIsDefault() throws Exception {
        RouteInfo r = new RouteInfo(ip("10.0.0.1"));
        assertTrue("default", r.isDefaultRoute());
        assertEquals("prefix", 0, r.getDestination().getNetworkPrefixLength());
        assertTrue("gateway", r.hasGateway());
    }


    public void testRouteInfoNullDestinationAndGatewayThrows() {
        assertThrows("no destination, no gateway", RuntimeException.class, new Block() {
            public void run() throws Throwable {
                new RouteInfo((LinkAddress) null, (InetAddress) null);
            }
        });
    }

    public void testRouteInfoMakeHostRouteNull() {
        assertNull("null host", RouteInfo.makeHostRoute(null));
    }

    public void testRouteInfoMakeHostRouteV4() throws Exception {
        RouteInfo r = RouteInfo.makeHostRoute(ip("10.1.2.3"));
        assertEquals("prefix", 32, r.getDestination().getNetworkPrefixLength());
        assertTrue("host route", r.isHostRoute());
        assertFalse("no gateway", r.hasGateway());
        assertFalse("not default", r.isDefaultRoute());
    }

    public void testRouteInfoMakeHostRouteV6() throws Exception {
        RouteInfo r = RouteInfo.makeHostRoute(ip("fe80::1"));
        assertEquals("prefix", 128, r.getDestination().getNetworkPrefixLength());
    }

    public void testRouteInfoMakeHostRouteWithGateway() throws Exception {
        RouteInfo r = RouteInfo.makeHostRoute(ip("10.1.2.3"), ip("10.1.2.1"));
        assertTrue("gateway", r.hasGateway());
    }

    public void testRouteInfoEqualsSame() throws Exception {
        assertTrue("equal", new RouteInfo(addr("10.0.0.5", 8), ip("10.0.0.1"))
                .equals(new RouteInfo(addr("10.0.0.6", 8), ip("10.0.0.1"))));
    }

    public void testRouteInfoEqualsDifferentGateway() throws Exception {
        assertFalse("different gateway", new RouteInfo(addr("10.0.0.5", 8), ip("10.0.0.1"))
                .equals(new RouteInfo(addr("10.0.0.5", 8), ip("10.0.0.2"))));
    }

    public void testRouteInfoEqualsDifferentPrefix() throws Exception {
        assertFalse("different prefix", new RouteInfo(addr("10.0.0.5", 8), ip("10.0.0.1"))
                .equals(new RouteInfo(addr("10.0.0.5", 16), ip("10.0.0.1"))));
    }

    public void testRouteInfoEqualsNonRouteInfo() throws Exception {
        assertFalse("non RouteInfo", new RouteInfo(ip("10.0.0.1")).equals("10.0.0.1"));
    }

    public void testRouteInfoHashCode() throws Exception {
        assertEquals("hashCode", new RouteInfo(addr("10.0.0.5", 8), ip("10.0.0.1")).hashCode(),
                new RouteInfo(addr("10.0.0.5", 8), ip("10.0.0.1")).hashCode());
    }

    public void testRouteInfoToString() throws Exception {
        assertEquals("toString", "192.168.1.0/24 -> 192.168.1.1",
                new RouteInfo(addr("192.168.1.5", 24), ip("192.168.1.1")).toString());
    }

    public void testRouteInfoGetInterfaceNull() throws Exception {
        assertNull("interface", new RouteInfo(ip("10.0.0.1")).getInterface());
    }

    public void testRouteInfoParcelRoundTrip() throws Exception {
        Parcel p = Parcel.obtain();
        try {
            RouteInfo r = new RouteInfo(addr("192.168.1.5", 24), ip("192.168.1.1"));
            r.writeToParcel(p, 0);
            p.setDataPosition(0);
            RouteInfo copy = RouteInfo.CREATOR.createFromParcel(p);
            assertEquals("destination", r.getDestination(), copy.getDestination());
            assertEquals("gateway", r.getGateway(), copy.getGateway());
            assertTrue("equal", r.equals(copy));
        } finally {
            p.recycle();
        }
    }

    public void testRouteInfoSelectBestRouteLongestPrefix() throws Exception {
        RouteInfo fallback = new RouteInfo(ip("192.168.0.1"));
        RouteInfo ten = new RouteInfo(addr("10.0.0.0", 8), ip("10.0.0.1"));
        RouteInfo best = RouteInfo.selectBestRoute(Arrays.asList(fallback, ten), ip("10.1.2.3"));
        assertSame("best route", ten, best);
    }

    public void testRouteInfoSelectBestRouteFallback() throws Exception {
        RouteInfo fallback = new RouteInfo(ip("192.168.0.1"));
        RouteInfo ten = new RouteInfo(addr("10.0.0.0", 8), ip("10.0.0.1"));
        RouteInfo best = RouteInfo.selectBestRoute(Arrays.asList(fallback, ten), ip("8.8.8.8"));
        assertSame("fallback", fallback, best);
    }

    public void testRouteInfoSelectBestRouteNoMatch() throws Exception {
        RouteInfo ten = new RouteInfo(addr("10.0.0.0", 8), ip("10.0.0.1"));
        assertNull("no match", RouteInfo.selectBestRoute(Arrays.asList(ten), ip("192.168.1.1")));
    }

    public void testRouteInfoSelectBestRouteFamilyMismatch() throws Exception {
        RouteInfo v6 = new RouteInfo(ip("::1"));
        assertNull("family mismatch", RouteInfo.selectBestRoute(Arrays.asList(v6), ip("10.0.0.1")));
    }

    public void testRouteInfoSelectBestRouteNullArguments() throws Exception {
        assertNull("null routes", RouteInfo.selectBestRoute(null, ip("10.0.0.1")));
        assertNull("null dest", RouteInfo.selectBestRoute(Arrays.asList(new RouteInfo(ip("10.0.0.1"))), null));
    }

    public void testRouteInfoDescribeContents() throws Exception {
        assertEquals("describeContents", 0, new RouteInfo(ip("10.0.0.1")).describeContents());
    }

    public void testRouteInfoParcelNewArray() {
        assertEquals("length", 2, RouteInfo.CREATOR.newArray(2).length);
    }

    // ---------------------------------------------------------------- Network

    public void testNetworkNetId() {
        assertEquals("netId", 7, new Network(7).netId);
    }

    public void testNetworkHandleRoundTrip() {
        Network n = new Network(5);
        assertEquals("handle", 5, n.getNetworkHandle());
        assertTrue("round trip", n.equals(Network.fromNetworkHandle(n.getNetworkHandle())));
    }

    public void testNetworkEquals() {
        assertTrue("equal", new Network(5).equals(new Network(5)));
        assertFalse("different", new Network(5).equals(new Network(6)));
    }

    public void testNetworkEqualsNonNetwork() {
        assertFalse("non Network", new Network(5).equals("5"));
    }

    public void testNetworkHashCode() {
        assertEquals("hashCode", new Network(5).hashCode(), new Network(5).hashCode());
    }

    public void testNetworkToString() {
        assertEquals("toString", "5", new Network(5).toString());
    }

    public void testNetworkParcelRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            Network n = new Network(9);
            n.writeToParcel(p, 0);
            p.setDataPosition(0);
            assertEquals("netId", 9, Network.CREATOR.createFromParcel(p).netId);
        } finally {
            p.recycle();
        }
    }

    public void testNetworkParcelNewArray() {
        assertEquals("length", 3, Network.CREATOR.newArray(3).length);
    }

    public void testNetworkSocketFactoryNotNull() {
        assertNotNull("socket factory", new Network(1).getSocketFactory());
    }

    public void testNetworkGetByNameLiteral() throws Exception {
        assertTrue("loopback", new Network(1).getByName("127.0.0.1").isLoopbackAddress());
    }

    public void testNetworkOpenConnectionDoesNotConnect() throws Exception {
        URL url = new URL("http://127.0.0.1/");
        assertNotNull("connection", new Network(1).openConnection(url));
    }

    public void testNetworkDescribeContents() {
        assertEquals("describeContents", 0, new Network(1).describeContents());
    }

    // ---------------------------------------------------------------- InetAddress

    public void testInetAddressLoopbackV4() throws Exception {
        InetAddress a = ip("127.0.0.1");
        assertTrue("Inet4Address", a instanceof Inet4Address);
        assertTrue("loopback", a.isLoopbackAddress());
        assertEquals("host address", "127.0.0.1", a.getHostAddress());
    }

    public void testInetAddressLoopbackV6() throws Exception {
        InetAddress a = ip("::1");
        assertTrue("Inet6Address", a instanceof Inet6Address);
        assertTrue("loopback", a.isLoopbackAddress());
    }

    public void testInetAddressByAddressV4() throws Exception {
        InetAddress a = InetAddress.getByAddress(new byte[] {10, 0, 0, 1});
        assertEquals("host address", "10.0.0.1", a.getHostAddress());
    }

    public void testInetAddressByAddressV6() throws Exception {
        byte[] bytes = new byte[16];
        bytes[0] = (byte) 0xfe;
        bytes[1] = (byte) 0x80;
        bytes[15] = 1;
        InetAddress a = InetAddress.getByAddress(bytes);
        assertTrue("Inet6Address", a instanceof Inet6Address);
        assertTrue("link local", a.isLinkLocalAddress());
    }

    public void testInetAddressByAddressInvalidLengthThrows() {
        assertThrows("3 bytes", UnknownHostException.class, new Block() {
            public void run() throws Throwable {
                InetAddress.getByAddress(new byte[] {1, 2, 3});
            }
        });
    }



    public void testInetAddressLinkLocalV4() throws Exception {
        assertTrue("link local", ip("169.254.1.1").isLinkLocalAddress());
    }

    public void testInetAddressLinkLocalV6() throws Exception {
        assertTrue("link local", ip("fe80::1").isLinkLocalAddress());
    }

    public void testInetAddressSiteLocal() throws Exception {
        assertTrue("site local", ip("192.168.1.1").isSiteLocalAddress());
    }

    public void testInetAddressMulticast() throws Exception {
        assertTrue("multicast", ip("224.0.0.1").isMulticastAddress());
    }

    public void testInetAddressNotLoopback() throws Exception {
        assertFalse("not loopback", ip("8.8.8.8").isLoopbackAddress());
    }

    public void testInetAddressEquals() throws Exception {
        assertTrue("equal", ip("10.0.0.1").equals(InetAddress.getByAddress(new byte[] {10, 0, 0, 1})));
        assertEquals("hashCode", ip("10.0.0.1").hashCode(), InetAddress.getByAddress(new byte[] {10, 0, 0, 1}).hashCode());
    }

    public void testInetAddressNotEqualsDifferentFamily() throws Exception {
        assertFalse("v4 vs v6", ip("10.0.0.1").equals(ip("::1")));
    }

    public void testInetAddressRawBytesRoundTrip() throws Exception {
        InetAddress a = ip("192.168.1.1");
        assertEquals("length", 4, a.getAddress().length);
        assertEquals("round trip", a, InetAddress.getByAddress(a.getAddress()));
    }

    // ---------------------------------------------------------------- NetworkInterface

    public void testNetworkInterfaceEnumeration() throws Exception {
        Enumeration<NetworkInterface> e;
        try {
            e = NetworkInterface.getNetworkInterfaces();
        } catch (SocketException ex) {
            skip("no network interfaces");
            return;
        }
        assertNotNull("enumeration", e);
        int count = 0;
        while (e.hasMoreElements()) {
            NetworkInterface ni = e.nextElement();
            assertNotNull("name", ni.getName());
            assertTrue("name not empty", ni.getName().length() > 0);
            count++;
        }
        assertTrue("at least one interface", count > 0);
    }

    public void testNetworkInterfaceGetByName() throws Exception {
        Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
        if (e == null || !e.hasMoreElements()) {
            skip("no interfaces");
            return;
        }
        NetworkInterface ni = e.nextElement();
        NetworkInterface same = NetworkInterface.getByName(ni.getName());
        assertNotNull("getByName", same);
        assertEquals("equals", ni, same);
    }

    public void testNetworkInterfaceGetByInetAddressLoopback() throws Exception {
        NetworkInterface lo = NetworkInterface.getByInetAddress(ip("127.0.0.1"));
        if (lo == null) {
            skip("no loopback interface");
            return;
        }
        assertNotNull("name", lo.getName());
        assertEquals("same", lo, NetworkInterface.getByName(lo.getName()));
    }

    public void testNetworkInterfaceGetByInetAddressUnknownIsNull() throws Exception {
        assertNull("unknown address", NetworkInterface.getByInetAddress(ip("192.0.2.1")));
    }

    public void testNetworkInterfaceInterfaceAddressesNotNull() throws Exception {
        Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
        if (e == null || !e.hasMoreElements()) {
            skip("no interfaces");
            return;
        }
        assertNotNull("addresses", e.nextElement().getInterfaceAddresses());
    }

    public void testNetworkInterfaceEqualsSelfAndOtherType() throws Exception {
        Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
        if (e == null || !e.hasMoreElements()) {
            skip("no interfaces");
            return;
        }
        NetworkInterface ni = e.nextElement();
        assertTrue("equals self", ni.equals(ni));
        assertFalse("not a String", ni.equals("lo"));
    }

    public void testNetworkInterfaceDisplayName() throws Exception {
        Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
        if (e == null || !e.hasMoreElements()) {
            skip("no interfaces");
            return;
        }
        assertNotNull("display name", e.nextElement().getDisplayName());
    }
}
