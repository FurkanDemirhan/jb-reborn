package com.jbr.selftest.tests;

import android.net.NetworkCapabilities;
import android.os.Parcel;

import java.lang.reflect.Constructor;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.skip;

/**
 * Android 10 behaviour of NetworkCapabilities. There is no public constructor in
 * API 29, so instances are made through the hidden (int, boolean) constructor by
 * reflection; tests skip when that constructor is not reachable.
 */
public class NetworkCapabilitiesTests {

    private static NetworkCapabilities nc(int transport, boolean metered) {
        try {
            Constructor<NetworkCapabilities> c =
                    NetworkCapabilities.class.getConstructor(int.class, boolean.class);
            return c.newInstance(transport, metered);
        } catch (Throwable t) {
            return null;
        }
    }

    // --------------------------------------------------------------- constants

    public void testTransportConstants() {
        assertEquals("TRANSPORT_CELLULAR", 0, NetworkCapabilities.TRANSPORT_CELLULAR);
        assertEquals("TRANSPORT_WIFI", 1, NetworkCapabilities.TRANSPORT_WIFI);
        assertEquals("TRANSPORT_BLUETOOTH", 2, NetworkCapabilities.TRANSPORT_BLUETOOTH);
        assertEquals("TRANSPORT_ETHERNET", 3, NetworkCapabilities.TRANSPORT_ETHERNET);
        assertEquals("TRANSPORT_VPN", 4, NetworkCapabilities.TRANSPORT_VPN);
    }

    public void testCapabilityConstants() {
        assertEquals("NET_CAPABILITY_INTERNET", 12, NetworkCapabilities.NET_CAPABILITY_INTERNET);
        assertEquals("NET_CAPABILITY_NOT_RESTRICTED", 13, NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED);
        assertEquals("NET_CAPABILITY_TRUSTED", 14, NetworkCapabilities.NET_CAPABILITY_TRUSTED);
        assertEquals("NET_CAPABILITY_NOT_VPN", 15, NetworkCapabilities.NET_CAPABILITY_NOT_VPN);
        assertEquals("NET_CAPABILITY_VALIDATED", 16, NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    public void testNotMeteredConstant() {
        assertEquals("NET_CAPABILITY_NOT_METERED", 11, NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
    }

    public void testSignalStrengthUnspecified() {
        assertEquals("SIGNAL_STRENGTH_UNSPECIFIED", Integer.MIN_VALUE,
                NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED);
    }

    // ---------------------------------------------------------------- transports

    public void testHasTransport() {
        NetworkCapabilities c = nc(NetworkCapabilities.TRANSPORT_WIFI, false);
        if (c == null) {
            skip("hidden NetworkCapabilities(int, boolean) constructor not reachable");
            return;
        }
        assertTrue("hasTransport(wifi) on a wifi network", c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
    }

    public void testHasTransportExcludesOthers() {
        NetworkCapabilities c = nc(NetworkCapabilities.TRANSPORT_WIFI, false);
        if (c == null) {
            skip("hidden NetworkCapabilities(int, boolean) constructor not reachable");
            return;
        }
        assertFalse("hasTransport(cellular) on a wifi network",
                c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
    }

    // -------------------------------------------------------------- capabilities

    public void testUnmeteredHasNotMetered() {
        NetworkCapabilities c = nc(NetworkCapabilities.TRANSPORT_WIFI, false);
        if (c == null) {
            skip("hidden NetworkCapabilities(int, boolean) constructor not reachable");
            return;
        }
        assertTrue("an unmetered network has NET_CAPABILITY_NOT_METERED",
                c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED));
    }

    public void testMeteredHasNoNotMetered() {
        NetworkCapabilities c = nc(NetworkCapabilities.TRANSPORT_CELLULAR, true);
        if (c == null) {
            skip("hidden NetworkCapabilities(int, boolean) constructor not reachable");
            return;
        }
        assertFalse("a metered network has no NET_CAPABILITY_NOT_METERED",
                c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED));
    }

    public void testMmsCapabilityAbsent() {
        NetworkCapabilities c = nc(NetworkCapabilities.TRANSPORT_WIFI, false);
        if (c == null) {
            skip("hidden NetworkCapabilities(int, boolean) constructor not reachable");
            return;
        }
        assertFalse("MMS is not a general network capability",
                c.hasCapability(NetworkCapabilities.NET_CAPABILITY_MMS));
    }

    public void testSignalStrengthUnspecifiedValue() {
        NetworkCapabilities c = nc(NetworkCapabilities.TRANSPORT_WIFI, false);
        if (c == null) {
            skip("hidden NetworkCapabilities(int, boolean) constructor not reachable");
            return;
        }
        assertEquals("getSignalStrength without a measurement",
                NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED, c.getSignalStrength());
    }

    public void testUpstreamNotAboveDownstream() {
        NetworkCapabilities c = nc(NetworkCapabilities.TRANSPORT_WIFI, false);
        if (c == null) {
            skip("hidden NetworkCapabilities(int, boolean) constructor not reachable");
            return;
        }
        assertTrue("upstream bandwidth <= downstream bandwidth",
                c.getLinkUpstreamBandwidthKbps() <= c.getLinkDownstreamBandwidthKbps());
    }

    // ------------------------------------------------------------------ parcel

    public void testDescribeContents() {
        NetworkCapabilities c = nc(NetworkCapabilities.TRANSPORT_WIFI, false);
        if (c == null) {
            skip("hidden NetworkCapabilities(int, boolean) constructor not reachable");
            return;
        }
        assertEquals("NetworkCapabilities.describeContents", 0, c.describeContents());
    }

    public void testParcelRoundTripTransport() {
        NetworkCapabilities original = nc(NetworkCapabilities.TRANSPORT_ETHERNET, false);
        if (original == null) {
            skip("hidden NetworkCapabilities(int, boolean) constructor not reachable");
            return;
        }
        Parcel parcel = Parcel.obtain();
        NetworkCapabilities copy;
        try {
            original.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            copy = NetworkCapabilities.CREATOR.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
        assertTrue("the transport survives the parcel",
                copy.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }

    public void testParcelRoundTripMetered() {
        NetworkCapabilities original = nc(NetworkCapabilities.TRANSPORT_CELLULAR, true);
        if (original == null) {
            skip("hidden NetworkCapabilities(int, boolean) constructor not reachable");
            return;
        }
        Parcel parcel = Parcel.obtain();
        NetworkCapabilities copy;
        try {
            original.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            copy = NetworkCapabilities.CREATOR.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
        assertFalse("the metered flag survives the parcel",
                copy.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED));
    }

    public void testCreatorNewArray() {
        assertEquals("NetworkCapabilities.CREATOR.newArray(2).length", 2,
                NetworkCapabilities.CREATOR.newArray(2).length);
    }
}
