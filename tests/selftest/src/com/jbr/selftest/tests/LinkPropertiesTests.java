package com.jbr.selftest.tests;

import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.RouteInfo;
import android.os.Parcel;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** Android 10 behaviour of LinkProperties (interface, addresses, dns, domains, mtu, routes). */
public class LinkPropertiesTests {

    private static InetAddress v4(String s) throws Exception {
        return InetAddress.getByName(s);
    }

    private static LinkProperties props() {
        return new LinkProperties();
    }

    // ------------------------------------------------------------- empty state

    public void testDefaultInterfaceNameIsNull() {
        assertNull("getInterfaceName of a fresh LinkProperties", props().getInterfaceName());
    }

    public void testDefaultDnsIsEmpty() {
        assertEquals("getDnsServers of a fresh LinkProperties", 0, props().getDnsServers().size());
    }

    public void testDefaultDomainsIsNull() {
        assertNull("getDomains of a fresh LinkProperties", props().getDomains());
    }

    public void testDefaultMtuIsZero() {
        assertEquals("getMtu of a fresh LinkProperties", 0, props().getMtu());
    }

    public void testDefaultLinkAddressesIsEmpty() {
        assertEquals("getLinkAddresses of a fresh LinkProperties", 0, props().getLinkAddresses().size());
    }

    public void testDefaultRoutesIsEmpty() {
        assertEquals("getRoutes of a fresh LinkProperties", 0, props().getRoutes().size());
    }

    public void testDefaultAddressesIsEmpty() {
        assertEquals("getAddresses of a fresh LinkProperties", 0, props().getAddresses().size());
    }

    public void testDefaultHttpProxyIsNull() {
        assertNull("getHttpProxy of a fresh LinkProperties", props().getHttpProxy());
    }

    public void testDescribeContents() {
        assertEquals("LinkProperties.describeContents", 0, props().describeContents());
    }

    // ------------------------------------------------------------ simple state

    public void testSetInterfaceName() {
        LinkProperties lp = props();
        lp.setInterfaceName("wlan0");
        assertEquals("setInterfaceName/getInterfaceName", "wlan0", lp.getInterfaceName());
    }

    public void testAddDns() throws Exception {
        LinkProperties lp = props();
        lp.addDns(v4("8.8.8.8"));
        assertEquals("getDnsServers after addDns", 1, lp.getDnsServers().size());
        assertEquals("the added dns server", v4("8.8.8.8"), lp.getDnsServers().get(0));
    }

    public void testAddDnsNullIgnored() {
        LinkProperties lp = props();
        lp.addDns(null);
        assertEquals("addDns(null) adds nothing", 0, lp.getDnsServers().size());
    }

    public void testAddDnsKeepsOrder() throws Exception {
        LinkProperties lp = props();
        lp.addDns(v4("1.1.1.1"));
        lp.addDns(v4("8.8.8.8"));
        assertEquals("first dns server", v4("1.1.1.1"), lp.getDnsServers().get(0));
        assertEquals("second dns server", v4("8.8.8.8"), lp.getDnsServers().get(1));
    }

    public void testGetDnsesReflectsAddDns() throws Exception {
        LinkProperties lp = props();
        lp.addDns(v4("8.8.8.8"));
        assertEquals("getDnses after addDns", 1, lp.getDnses().size());
    }

    public void testSetDnsServersReplaces() throws Exception {
        LinkProperties lp = props();
        lp.addDns(v4("8.8.8.8"));
        List<InetAddress> servers = new ArrayList<InetAddress>();
        servers.add(v4("1.1.1.1"));
        lp.setDnsServers(servers);
        assertEquals("setDnsServers replaces", 1, lp.getDnsServers().size());
        assertEquals("the new dns server", v4("1.1.1.1"), lp.getDnsServers().get(0));
    }

    public void testSetDnsServersNullClears() throws Exception {
        LinkProperties lp = props();
        lp.addDns(v4("8.8.8.8"));
        lp.setDnsServers(null);
        assertEquals("setDnsServers(null) clears", 0, lp.getDnsServers().size());
    }

    public void testSetDomains() {
        LinkProperties lp = props();
        lp.setDomains("example.com");
        assertEquals("setDomains/getDomains", "example.com", lp.getDomains());
    }

    public void testSetMtu() {
        LinkProperties lp = props();
        lp.setMtu(1500);
        assertEquals("setMtu/getMtu", 1500, lp.getMtu());
    }

    public void testAddLinkAddress() throws Exception {
        LinkProperties lp = props();
        LinkAddress la = new LinkAddress(v4("10.0.0.5"), 24);
        lp.addLinkAddress(la);
        assertEquals("getLinkAddresses after addLinkAddress", 1, lp.getLinkAddresses().size());
        assertTrue("the added link address is present", lp.getLinkAddresses().contains(la));
    }

    public void testAddLinkAddressNullIgnored() {
        LinkProperties lp = props();
        lp.addLinkAddress(null);
        assertEquals("addLinkAddress(null) adds nothing", 0, lp.getLinkAddresses().size());
    }

    public void testGetAddressesFromLinkAddresses() throws Exception {
        LinkProperties lp = props();
        lp.addLinkAddress(new LinkAddress(v4("10.0.0.5"), 24));
        Collection<InetAddress> addresses = lp.getAddresses();
        assertEquals("getAddresses size", 1, addresses.size());
        assertTrue("getAddresses contains the link address address", addresses.contains(v4("10.0.0.5")));
    }

    public void testSetLinkAddressesReplaces() throws Exception {
        LinkProperties lp = props();
        lp.addLinkAddress(new LinkAddress(v4("10.0.0.5"), 24));
        List<LinkAddress> addresses = new ArrayList<LinkAddress>();
        addresses.add(new LinkAddress(v4("192.168.1.5"), 24));
        lp.setLinkAddresses(addresses);
        assertEquals("setLinkAddresses replaces", 1, lp.getLinkAddresses().size());
        assertTrue("the new link address is present",
                lp.getLinkAddresses().contains(new LinkAddress(v4("192.168.1.5"), 24)));
    }

    public void testAddRoute() throws Exception {
        LinkProperties lp = props();
        RouteInfo r = new RouteInfo(new LinkAddress(v4("10.0.0.0"), 24), v4("10.0.0.1"));
        lp.addRoute(r);
        assertEquals("getRoutes after addRoute", 1, lp.getRoutes().size());
        assertTrue("the added route is present", lp.getRoutes().contains(r));
    }

    public void testAddRouteNullIgnored() {
        LinkProperties lp = props();
        lp.addRoute(null);
        assertEquals("addRoute(null) adds nothing", 0, lp.getRoutes().size());
    }

    // ------------------------------------------------------------------ clear

    public void testClearResetsInterfaceName() {
        LinkProperties lp = props();
        lp.setInterfaceName("wlan0");
        lp.clear();
        assertNull("clear() resets the interface name", lp.getInterfaceName());
    }

    public void testClearResetsDns() throws Exception {
        LinkProperties lp = props();
        lp.addDns(v4("8.8.8.8"));
        lp.clear();
        assertEquals("clear() resets the dns servers", 0, lp.getDnsServers().size());
    }

    public void testClearResetsDomains() {
        LinkProperties lp = props();
        lp.setDomains("example.com");
        lp.clear();
        assertNull("clear() resets the domains", lp.getDomains());
    }

    public void testClearResetsMtu() {
        LinkProperties lp = props();
        lp.setMtu(1500);
        lp.clear();
        assertEquals("clear() resets the mtu", 0, lp.getMtu());
    }

    public void testClearResetsRoutes() throws Exception {
        LinkProperties lp = props();
        lp.addRoute(new RouteInfo(new LinkAddress(v4("10.0.0.0"), 24), v4("10.0.0.1")));
        lp.clear();
        assertEquals("clear() resets the routes", 0, lp.getRoutes().size());
    }

    // --------------------------------------------------------- copy constructor

    public void testCopyConstructorInterfaceName() throws Exception {
        LinkProperties src = props();
        src.setInterfaceName("eth0");
        src.addDns(v4("8.8.8.8"));
        LinkProperties copy = new LinkProperties(src);
        assertEquals("copy has the same interface name", "eth0", copy.getInterfaceName());
        assertEquals("copy has the same dns servers", 1, copy.getDnsServers().size());
    }

    public void testCopyConstructorDomains() {
        LinkProperties src = props();
        src.setDomains("example.com");
        assertEquals("copy has the same domains", "example.com", new LinkProperties(src).getDomains());
    }

    public void testCopyConstructorMtu() {
        LinkProperties src = props();
        src.setMtu(1400);
        assertEquals("copy has the same mtu", 1400, new LinkProperties(src).getMtu());
    }

    public void testCopyConstructorIsIndependent() throws Exception {
        LinkProperties src = props();
        src.addDns(v4("8.8.8.8"));
        LinkProperties copy = new LinkProperties(src);
        src.addDns(v4("1.1.1.1"));
        assertEquals("the copy is not affected by later changes to the source", 1, copy.getDnsServers().size());
    }

    public void testCopyOfEmptyEqualsEmpty() {
        assertTrue("a copy of an empty LinkProperties equals a new one",
                new LinkProperties(new LinkProperties()).equals(new LinkProperties()));
    }

    // ---------------------------------------------------------------- equality

    public void testEqualsSameInstance() {
        LinkProperties lp = props();
        assertTrue("a LinkProperties equals itself", lp.equals(lp));
    }

    public void testEqualsDifferentInterfaceName() {
        LinkProperties a = props();
        LinkProperties b = props();
        a.setInterfaceName("wlan0");
        b.setInterfaceName("eth0");
        assertFalse("different interface names are not equal", a.equals(b));
    }

    public void testEqualsDifferentDns() throws Exception {
        LinkProperties a = props();
        LinkProperties b = props();
        a.addDns(v4("8.8.8.8"));
        assertFalse("different dns sets are not equal", a.equals(b));
    }

    public void testEqualsIsOrderIndependentForDns() throws Exception {
        LinkProperties a = props();
        a.addDns(v4("1.1.1.1"));
        a.addDns(v4("8.8.8.8"));
        LinkProperties b = props();
        b.addDns(v4("8.8.8.8"));
        b.addDns(v4("1.1.1.1"));
        assertTrue("dns order does not matter for equals", a.equals(b));
    }

    public void testHashCodeOfEqualObjects() throws Exception {
        LinkProperties a = props();
        a.addDns(v4("1.1.1.1"));
        LinkProperties b = props();
        b.addDns(v4("1.1.1.1"));
        assertEquals("hashCode of equal LinkProperties", a.hashCode(), b.hashCode());
    }

    // ------------------------------------------------------- isIdentical* / compare

    public void testIsIdenticalInterfaceName() {
        LinkProperties a = props();
        LinkProperties b = props();
        a.setInterfaceName("wlan0");
        b.setInterfaceName("wlan0");
        assertTrue("isIdenticalInterfaceName", a.isIdenticalInterfaceName(b));
    }

    public void testIsIdenticalInterfaceNameDifferent() {
        LinkProperties a = props();
        LinkProperties b = props();
        a.setInterfaceName("wlan0");
        assertFalse("isIdenticalInterfaceName with different names", a.isIdenticalInterfaceName(b));
    }

    public void testIsIdenticalAddresses() throws Exception {
        LinkProperties a = props();
        a.addLinkAddress(new LinkAddress(v4("10.0.0.5"), 24));
        LinkProperties b = props();
        b.addLinkAddress(new LinkAddress(v4("10.0.0.5"), 24));
        assertTrue("isIdenticalAddresses", a.isIdenticalAddresses(b));
    }

    public void testIsIdenticalDnses() throws Exception {
        LinkProperties a = props();
        a.addDns(v4("8.8.8.8"));
        LinkProperties b = props();
        b.addDns(v4("8.8.8.8"));
        assertTrue("isIdenticalDnses", a.isIdenticalDnses(b));
    }

    public void testIsIdenticalRoutes() throws Exception {
        LinkProperties a = props();
        a.addRoute(new RouteInfo(new LinkAddress(v4("10.0.0.0"), 24), v4("10.0.0.1")));
        LinkProperties b = props();
        b.addRoute(new RouteInfo(new LinkAddress(v4("10.0.0.0"), 24), v4("10.0.0.1")));
        assertTrue("isIdenticalRoutes", a.isIdenticalRoutes(b));
    }

    public void testCompareAddresses() throws Exception {
        LinkAddress la1 = new LinkAddress(v4("10.0.0.1"), 24);
        LinkAddress la2 = new LinkAddress(v4("10.0.0.2"), 24);
        LinkAddress la3 = new LinkAddress(v4("10.0.0.3"), 24);
        LinkProperties a = props();
        a.addLinkAddress(la1);
        a.addLinkAddress(la2);
        LinkProperties b = props();
        b.addLinkAddress(la2);
        b.addLinkAddress(la3);
        LinkProperties.CompareResult<LinkAddress> result = a.compareAddresses(b);
        assertEquals("compareAddresses removed size", 1, result.removed.size());
        assertTrue("compareAddresses removed contains la1", result.removed.contains(la1));
        assertEquals("compareAddresses added size", 1, result.added.size());
        assertTrue("compareAddresses added contains la3", result.added.contains(la3));
    }

    public void testCompareDnses() throws Exception {
        LinkProperties a = props();
        a.addDns(v4("8.8.8.8"));
        LinkProperties b = props();
        b.addDns(v4("1.1.1.1"));
        LinkProperties.CompareResult<InetAddress> result = a.compareDnses(b);
        assertEquals("compareDnses removed size", 1, result.removed.size());
        assertEquals("compareDnses added size", 1, result.added.size());
        assertTrue("compareDnses added contains 1.1.1.1", result.added.contains(v4("1.1.1.1")));
    }

    public void testCompareRoutes() throws Exception {
        RouteInfo r1 = new RouteInfo(new LinkAddress(v4("10.0.0.0"), 24), v4("10.0.0.1"));
        RouteInfo r2 = new RouteInfo(new LinkAddress(v4("192.168.0.0"), 24), v4("192.168.0.1"));
        LinkProperties a = props();
        a.addRoute(r1);
        LinkProperties b = props();
        b.addRoute(r2);
        LinkProperties.CompareResult<RouteInfo> result = a.compareRoutes(b);
        assertEquals("compareRoutes removed size", 1, result.removed.size());
        assertEquals("compareRoutes added size", 1, result.added.size());
        assertTrue("compareRoutes added contains r2", result.added.contains(r2));
    }

    // ------------------------------------------------------------------ parcel

    public void testParcelRoundTripInterfaceAndDns() throws Exception {
        LinkProperties lp = props();
        lp.setInterfaceName("wlan0");
        lp.addDns(v4("8.8.8.8"));
        lp.addDns(v4("1.1.1.1"));
        Parcel parcel = Parcel.obtain();
        LinkProperties copy;
        try {
            lp.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            copy = LinkProperties.CREATOR.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
        assertEquals("interface name survives the parcel", "wlan0", copy.getInterfaceName());
        assertEquals("dns servers survive the parcel", 2, copy.getDnsServers().size());
        assertTrue("the dns server 8.8.8.8 survives", copy.getDnsServers().contains(v4("8.8.8.8")));
    }

    public void testParcelEmptyRoundTrip() {
        Parcel parcel = Parcel.obtain();
        LinkProperties copy;
        try {
            props().writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            copy = LinkProperties.CREATOR.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
        assertNull("empty parcel keeps the interface name null", copy.getInterfaceName());
        assertEquals("empty parcel keeps no dns", 0, copy.getDnsServers().size());
    }

    public void testCreatorNewArray() {
        assertEquals("LinkProperties.CREATOR.newArray(2).length", 2, LinkProperties.CREATOR.newArray(2).length);
    }

    // ------------------------------------------------------------------ toString

    public void testToStringContainsInterfaceName() {
        LinkProperties lp = props();
        lp.setInterfaceName("wlan0");
        assertTrue("toString contains the interface name", lp.toString().indexOf("wlan0") >= 0);
    }
}
