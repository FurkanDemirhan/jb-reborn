package com.jbr.selftest.tests;

import android.net.LinkAddress;
import android.net.RouteInfo;
import android.os.Parcel;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

/** LinkAddress, RouteInfo and the java.net basics they build on. */
public class NetTypesTests {

    private interface Thrower {
        void run() throws Throwable;
    }

    private static void expectThrows(String msg, Class<? extends Throwable> type, Thrower t) {
        try {
            t.run();
        } catch (Throwable e) {
            if (type.isInstance(e)) {
                return;
            }
            fail(msg + ": wrong exception " + e.getClass().getName());
            return;
        }
        fail(msg + ": no exception thrown");
    }

    private static InetAddress v4(String s) throws Exception {
        return InetAddress.getByName(s);
    }

    private static InetAddress v6(String s) throws Exception {
        return InetAddress.getByName(s);
    }

    // ------------------------------------------------------------ LinkAddress

    public void testLinkAddressAddress() throws Exception {
        assertEquals("LinkAddress.getAddress", v4("192.168.0.1"),
                new LinkAddress(v4("192.168.0.1"), 24).getAddress());
    }

    public void testLinkAddressPrefixLength() throws Exception {
        assertEquals("LinkAddress.getNetworkPrefixLength", 24,
                new LinkAddress(v4("192.168.0.1"), 24).getNetworkPrefixLength());
    }

    public void testLinkAddressToString() throws Exception {
        assertEquals("LinkAddress.toString", "192.168.0.1/24",
                new LinkAddress(v4("192.168.0.1"), 24).toString());
    }

    public void testLinkAddressToStringV6() throws Exception {
        assertTrue("LinkAddress.toString of a v6 address contains /64",
                new LinkAddress(v6("2001:db8::1"), 64).toString().endsWith("/64"));
    }

    public void testLinkAddressFlagsIsZero() throws Exception {
        assertEquals("LinkAddress.getFlags", 0, new LinkAddress(v4("192.168.0.1"), 24).getFlags());
    }

    public void testLinkAddressScopeGlobalIsZero() throws Exception {
        assertEquals("LinkAddress.getScope of a global v4 address", 0,
                new LinkAddress(v4("192.168.0.1"), 24).getScope());
    }

    public void testLinkAddressScopeGlobalV6IsZero() throws Exception {
        assertEquals("LinkAddress.getScope of a global v6 address", 0,
                new LinkAddress(v6("2001:db8::1"), 64).getScope());
    }

    public void testLinkAddressEquals() throws Exception {
        assertTrue("two equal LinkAddresses",
                new LinkAddress(v4("10.0.0.1"), 8).equals(new LinkAddress(v4("10.0.0.1"), 8)));
    }

    public void testLinkAddressNotEqualsDifferentPrefix() throws Exception {
        assertFalse("different prefix lengths are not equal",
                new LinkAddress(v4("10.0.0.1"), 8).equals(new LinkAddress(v4("10.0.0.1"), 16)));
    }

    public void testLinkAddressNotEqualsDifferentAddress() throws Exception {
        assertFalse("different addresses are not equal",
                new LinkAddress(v4("10.0.0.1"), 8).equals(new LinkAddress(v4("10.0.0.2"), 8)));
    }

    public void testLinkAddressHashCode() throws Exception {
        assertEquals("hashCode of equal LinkAddresses",
                new LinkAddress(v4("10.0.0.1"), 8).hashCode(),
                new LinkAddress(v4("10.0.0.1"), 8).hashCode());
    }

    public void testLinkAddressNullAddressThrows() {
        expectThrows("LinkAddress(null, 0)", IllegalArgumentException.class, new Thrower() {
            public void run() {
                new LinkAddress(null, 0);
            }
        });
    }

    public void testLinkAddressNegativePrefixThrows() throws Exception {
        expectThrows("LinkAddress(v4, -1)", IllegalArgumentException.class, new Thrower() {
            public void run() throws Throwable {
                new LinkAddress(v4("10.0.0.1"), -1);
            }
        });
    }

    public void testLinkAddressV4Prefix33Throws() throws Exception {
        expectThrows("LinkAddress(v4, 33)", IllegalArgumentException.class, new Thrower() {
            public void run() throws Throwable {
                new LinkAddress(v4("10.0.0.1"), 33);
            }
        });
    }

    public void testLinkAddressV6Prefix129Throws() throws Exception {
        expectThrows("LinkAddress(v6, 129)", IllegalArgumentException.class, new Thrower() {
            public void run() throws Throwable {
                new LinkAddress(v6("2001:db8::1"), 129);
            }
        });
    }

    public void testLinkAddressV4Prefix32IsAllowed() throws Exception {
        assertEquals("LinkAddress(v4, 32)", 32,
                new LinkAddress(v4("10.0.0.1"), 32).getNetworkPrefixLength());
    }

    public void testLinkAddressV6Prefix128IsAllowed() throws Exception {
        assertEquals("LinkAddress(v6, 128)", 128,
                new LinkAddress(v6("2001:db8::1"), 128).getNetworkPrefixLength());
    }

    public void testLinkAddressDescribeContents() throws Exception {
        assertEquals("LinkAddress.describeContents", 0,
                new LinkAddress(v4("10.0.0.1"), 8).describeContents());
    }

    public void testLinkAddressParcelRoundTrip() throws Exception {
        LinkAddress original = new LinkAddress(v4("10.1.2.3"), 20);
        Parcel parcel = Parcel.obtain();
        LinkAddress copy;
        try {
            original.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            copy = LinkAddress.CREATOR.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
        assertEquals("LinkAddress survives a parcel round trip", original, copy);
    }

    public void testLinkAddressCreatorNewArray() {
        assertEquals("LinkAddress.CREATOR.newArray(3).length", 3, LinkAddress.CREATOR.newArray(3).length);
    }

    // --------------------------------------------------------------- RouteInfo

    public void testRouteInfoDestination() throws Exception {
        RouteInfo r = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        assertEquals("RouteInfo.getDestination address", v4("192.168.1.0"), r.getDestination().getAddress());
    }

    public void testRouteInfoDestinationPrefix() throws Exception {
        RouteInfo r = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        assertEquals("RouteInfo.getDestination prefix", 24, r.getDestination().getNetworkPrefixLength());
    }

    public void testRouteInfoGateway() throws Exception {
        RouteInfo r = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        assertEquals("RouteInfo.getGateway", v4("192.168.1.1"), r.getGateway());
    }

    public void testRouteInfoHasGateway() throws Exception {
        RouteInfo r = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        assertTrue("RouteInfo.hasGateway", r.hasGateway());
    }

    public void testRouteInfoNotDefault() throws Exception {
        RouteInfo r = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        assertFalse("a /24 route is not a default route", r.isDefaultRoute());
    }

    public void testRouteInfoNotHost() throws Exception {
        RouteInfo r = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        assertFalse("a /24 route is not a host route", r.isHostRoute());
    }

    public void testRouteInfoHostRoutePrefix() throws Exception {
        assertEquals("makeHostRoute prefix", 32, RouteInfo.makeHostRoute(v4("10.1.2.3")).getDestination()
                .getNetworkPrefixLength());
    }

    public void testRouteInfoHostRouteIsHost() throws Exception {
        assertTrue("makeHostRoute is a host route", RouteInfo.makeHostRoute(v4("10.1.2.3")).isHostRoute());
    }

    public void testRouteInfoHostRouteIsNotDefault() throws Exception {
        assertFalse("makeHostRoute is not a default route", RouteInfo.makeHostRoute(v4("10.1.2.3")).isDefaultRoute());
    }

    public void testRouteInfoHostRouteHasNoGateway() throws Exception {
        assertFalse("makeHostRoute without a gateway", RouteInfo.makeHostRoute(v4("10.1.2.3")).hasGateway());
    }

    public void testRouteInfoHostRouteV6Prefix() throws Exception {
        assertEquals("makeHostRoute v6 prefix", 128, RouteInfo.makeHostRoute(v6("2001:db8::1"))
                .getDestination().getNetworkPrefixLength());
    }

    public void testRouteInfoMakeHostRouteNull() {
        assertNull("makeHostRoute(null)", RouteInfo.makeHostRoute(null));
    }

    public void testRouteInfoHostRouteWithGateway() throws Exception {
        RouteInfo r = RouteInfo.makeHostRoute(v4("10.1.2.3"), v4("10.1.2.1"));
        assertTrue("makeHostRoute with a gateway has one", r.hasGateway());
        assertEquals("makeHostRoute gateway", v4("10.1.2.1"), r.getGateway());
    }

    public void testRouteInfoDefaultRoute() throws Exception {
        RouteInfo r = new RouteInfo(null, v4("10.0.0.1"));
        assertTrue("new RouteInfo(null, gw) is a default route", r.isDefaultRoute());
    }

    public void testRouteInfoDefaultRouteDestination() throws Exception {
        RouteInfo r = new RouteInfo(null, v4("10.0.0.1"));
        assertEquals("default route destination address", v4("0.0.0.0"), r.getDestination().getAddress());
        assertEquals("default route prefix", 0, r.getDestination().getNetworkPrefixLength());
    }

    public void testRouteInfoDefaultRouteHasGateway() throws Exception {
        assertTrue("default route with a gateway", new RouteInfo(null, v4("10.0.0.1")).hasGateway());
    }

    public void testRouteInfoInvalidArguments() {
        expectThrows("new RouteInfo(null, null)", RuntimeException.class, new Thrower() {
            public void run() {
                new RouteInfo(null, null);
            }
        });
    }

    public void testRouteInfoEquals() throws Exception {
        RouteInfo a = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        RouteInfo b = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        assertTrue("two equal routes", a.equals(b));
    }

    public void testRouteInfoNotEqualsDifferentGateway() throws Exception {
        RouteInfo a = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        RouteInfo b = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.2"));
        assertFalse("routes with different gateways differ", a.equals(b));
    }

    public void testRouteInfoHashCode() throws Exception {
        RouteInfo a = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        RouteInfo b = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        assertEquals("hashCode of equal routes", a.hashCode(), b.hashCode());
    }

    public void testRouteInfoToStringContainsDestination() throws Exception {
        String s = RouteInfo.makeHostRoute(v4("10.1.2.3")).toString();
        assertNotNull("RouteInfo.toString", s);
        assertTrue("toString contains the destination", s.indexOf("10.1.2.3") >= 0);
        assertTrue("toString contains the prefix", s.indexOf("/32") >= 0);
    }

    public void testRouteInfoParcelRoundTrip() throws Exception {
        RouteInfo original = new RouteInfo(new LinkAddress(v4("192.168.1.0"), 24), v4("192.168.1.1"));
        Parcel parcel = Parcel.obtain();
        RouteInfo copy;
        try {
            original.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            copy = RouteInfo.CREATOR.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
        assertEquals("RouteInfo survives a parcel round trip", original, copy);
    }

    public void testRouteInfoSelectBestRouteLongestPrefix() throws Exception {
        List<RouteInfo> routes = new ArrayList<RouteInfo>();
        RouteInfo def = new RouteInfo(null, v4("10.0.0.1"));
        RouteInfo lan = new RouteInfo(new LinkAddress(v4("192.168.0.0"), 24), v4("192.168.0.1"));
        routes.add(def);
        routes.add(lan);
        assertSame("selectBestRoute picks the longest prefix", lan, RouteInfo.selectBestRoute(routes, v4("192.168.0.7")));
    }

    public void testRouteInfoSelectBestRouteDefaultForForeignAddress() throws Exception {
        List<RouteInfo> routes = new ArrayList<RouteInfo>();
        RouteInfo def = new RouteInfo(null, v4("10.0.0.1"));
        RouteInfo lan = new RouteInfo(new LinkAddress(v4("192.168.0.0"), 24), v4("192.168.0.1"));
        routes.add(lan);
        routes.add(def);
        assertSame("selectBestRoute falls back to the default route", def,
                RouteInfo.selectBestRoute(routes, v4("8.8.8.8")));
    }

    public void testRouteInfoSelectBestRouteNullRoutes() throws Exception {
        assertNull("selectBestRoute(null, addr)", RouteInfo.selectBestRoute(null, v4("10.0.0.1")));
    }

    public void testRouteInfoSelectBestRouteNullAddress() throws Exception {
        List<RouteInfo> routes = new ArrayList<RouteInfo>();
        routes.add(new RouteInfo(null, v4("10.0.0.1")));
        assertNull("selectBestRoute(routes, null)", RouteInfo.selectBestRoute(routes, null));
    }

    public void testRouteInfoSelectBestRouteOtherFamily() throws Exception {
        List<RouteInfo> routes = new ArrayList<RouteInfo>();
        routes.add(new RouteInfo(null, v6("2001:db8::1")));
        assertNull("a v6 default route does not match a v4 address",
                RouteInfo.selectBestRoute(routes, v4("10.0.0.1")));
    }

    // -------------------------------------------------------------- InetAddress

    public void testInetAddressV4Type() throws Exception {
        assertTrue("192.168.0.1 is an Inet4Address", v4("192.168.0.1") instanceof Inet4Address);
    }

    public void testInetAddressV6Type() throws Exception {
        assertTrue("::1 is an Inet6Address", v6("::1") instanceof Inet6Address);
    }

    public void testInetAddressHostAddress() throws Exception {
        assertEquals("InetAddress.getHostAddress", "192.168.0.1", v4("192.168.0.1").getHostAddress());
    }

    public void testInetAddressRawBytes() throws Exception {
        assertEquals("InetAddress.getAddress().length", 4, v4("192.168.0.1").getAddress().length);
    }

    public void testInetAddressRawBytesV6() throws Exception {
        assertEquals("v6 InetAddress.getAddress().length", 16, v6("2001:db8::1").getAddress().length);
    }

    public void testInetAddressLoopbackV4() throws Exception {
        assertTrue("127.0.0.1 is a loopback address", v4("127.0.0.1").isLoopbackAddress());
    }

    public void testInetAddressLoopbackV6() throws Exception {
        assertTrue("::1 is a loopback address", v6("::1").isLoopbackAddress());
    }

    public void testInetAddressNotLoopback() throws Exception {
        assertFalse("192.168.0.1 is not a loopback address", v4("192.168.0.1").isLoopbackAddress());
    }

    public void testInetAddressAnyAddress() throws Exception {
        assertTrue("0.0.0.0 is the any-local address", v4("0.0.0.0").isAnyLocalAddress());
    }

    public void testInetAddressLinkLocalV6() throws Exception {
        assertTrue("fe80::1 is link local", v6("fe80::1").isLinkLocalAddress());
    }

    public void testInetAddressNotLinkLocal() throws Exception {
        assertFalse("2001:db8::1 is not link local", v6("2001:db8::1").isLinkLocalAddress());
    }

    public void testInetAddressSiteLocal10() throws Exception {
        assertTrue("10.0.0.1 is site local", v4("10.0.0.1").isSiteLocalAddress());
    }

    public void testInetAddressSiteLocal192() throws Exception {
        assertTrue("192.168.1.1 is site local", v4("192.168.1.1").isSiteLocalAddress());
    }

    public void testInetAddressNotSiteLocal() throws Exception {
        assertFalse("8.8.8.8 is not site local", v4("8.8.8.8").isSiteLocalAddress());
    }

    public void testInetAddressMulticast() throws Exception {
        assertTrue("224.0.0.1 is multicast", v4("224.0.0.1").isMulticastAddress());
    }

    public void testInetAddressNotMulticast() throws Exception {
        assertFalse("192.168.0.1 is not multicast", v4("192.168.0.1").isMulticastAddress());
    }

    public void testInetAddressEquals() throws Exception {
        assertTrue("two lookups of the same literal are equal", v4("10.0.0.1").equals(v4("10.0.0.1")));
    }

    public void testInetAddressHashCode() throws Exception {
        assertEquals("hashCode of equal addresses", v4("10.0.0.1").hashCode(), v4("10.0.0.1").hashCode());
    }

    public void testInetAddressGetByAddress() throws Exception {
        byte[] raw = new byte[] { 10, 0, 0, 1 };
        assertEquals("getByAddress equals getByName", v4("10.0.0.1"), InetAddress.getByAddress(raw));
    }

    public void testInetAddressGetByAddressV6Type() throws Exception {
        byte[] raw = new byte[16];
        raw[15] = 1;
        assertTrue("16 bytes give an Inet6Address", InetAddress.getByAddress(raw) instanceof Inet6Address);
    }

    public void testInetAddressGetByAddressHostName() throws Exception {
        assertEquals("getByAddress(host, addr).getHostName()", "myhost",
                InetAddress.getByAddress("myhost", new byte[] { 1, 2, 3, 4 }).getHostName());
    }

    public void testInetAddressToString() throws Exception {
        assertNotNull("InetAddress.toString", v4("10.0.0.1").toString());
    }

    // --------------------------------------------------------- NetworkInterface

    public void testNetworkInterfacesNotEmpty() throws Exception {
        Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
        assertNotNull("getNetworkInterfaces()", e);
        assertTrue("at least one network interface exists", e.hasMoreElements());
    }

    public void testNetworkInterfaceNameNotNull() throws Exception {
        Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
        NetworkInterface ni = e.nextElement();
        assertNotNull("NetworkInterface.getName()", ni.getName());
    }

    public void testNetworkInterfaceLookupByName() throws Exception {
        Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
        NetworkInterface ni = e.nextElement();
        assertEquals("getByName(name) equals the enumerated interface", ni,
                NetworkInterface.getByName(ni.getName()));
    }

    public void testNetworkInterfaceUnknownNameIsNull() throws Exception {
        assertNull("getByName of an unknown interface", NetworkInterface.getByName("jbr-no-such-iface0"));
    }

    public void testNetworkInterfaceDisplayName() throws Exception {
        Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
        assertNotNull("NetworkInterface.getDisplayName()", e.nextElement().getDisplayName());
    }
}
