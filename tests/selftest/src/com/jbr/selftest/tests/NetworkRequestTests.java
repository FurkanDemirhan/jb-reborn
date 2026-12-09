package com.jbr.selftest.tests;

import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Parcel;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** Android 10 behaviour of NetworkRequest and NetworkRequest.Builder. */
public class NetworkRequestTests {

    private static NetworkRequest built() {
        return new NetworkRequest.Builder().build();
    }

    // ------------------------------------------------------------ default caps

    public void testDefaultHasNotRestricted() {
        assertTrue("a default request is not restricted",
                built().hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED));
    }

    public void testDefaultHasTrusted() {
        assertTrue("a default request is trusted",
                built().hasCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED));
    }

    public void testDefaultHasNotVpn() {
        assertTrue("a default request is not a VPN",
                built().hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN));
    }

    public void testDefaultHasNoInternet() {
        assertFalse("a default request does not require INTERNET",
                built().hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testDefaultHasNoTransport() {
        assertFalse("a default request has no wifi transport",
                built().hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
    }

    // ------------------------------------------------------------- capabilities

    public void testAddCapability() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build();
        assertTrue("INTERNET after addCapability",
                r.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testAddCapabilityTwice() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build();
        assertTrue("adding the same capability twice keeps it",
                r.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testRemoveCapability() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build();
        assertFalse("INTERNET after removeCapability",
                r.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testRemoveDefaultCapability() {
        NetworkRequest r = new NetworkRequest.Builder()
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED).build();
        assertFalse("TRUSTED after removeCapability",
                r.hasCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED));
    }

    public void testRemoveCapabilityKeepsOthers() {
        NetworkRequest r = new NetworkRequest.Builder()
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED).build();
        assertTrue("NOT_VPN survives removing TRUSTED",
                r.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN));
    }

    public void testHasCapabilityNegativeIsFalse() {
        assertFalse("hasCapability(-1)", built().hasCapability(-1));
    }

    public void testHasCapabilityHugeIsFalse() {
        assertFalse("hasCapability(1000)", built().hasCapability(1000));
    }

    // --------------------------------------------------------------- transports

    public void testAddTransport() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build();
        assertTrue("TRANSPORT_WIFI after addTransportType",
                r.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
    }

    public void testAddTransportExcludesOthers() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build();
        assertFalse("TRANSPORT_CELLULAR is not set",
                r.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
    }

    public void testAddTwoTransports() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET).build();
        assertTrue("wifi transport", r.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
        assertTrue("ethernet transport", r.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }

    public void testRemoveTransport() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .removeTransportType(NetworkCapabilities.TRANSPORT_WIFI).build();
        assertFalse("TRANSPORT_WIFI after removeTransportType",
                r.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
    }

    public void testHasTransportNegativeIsFalse() {
        assertFalse("hasTransport(-1)", built().hasTransport(-1));
    }

    // ------------------------------------------------------------------ builder

    public void testBuilderIsFluent() {
        NetworkRequest.Builder b = new NetworkRequest.Builder();
        assertSame("addCapability returns the builder", b,
                b.addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
        assertSame("addTransportType returns the builder", b,
                b.addTransportType(NetworkCapabilities.TRANSPORT_WIFI));
        assertSame("removeCapability returns the builder", b,
                b.removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
        assertSame("removeTransportType returns the builder", b,
                b.removeTransportType(NetworkCapabilities.TRANSPORT_WIFI));
    }

    public void testSetNetworkSpecifierReturnsBuilder() {
        NetworkRequest.Builder b = new NetworkRequest.Builder();
        assertSame("setNetworkSpecifier returns the builder", b, b.setNetworkSpecifier("spec"));
    }

    public void testBuiltRequestIsSnapshot() {
        NetworkRequest.Builder b = new NetworkRequest.Builder();
        NetworkRequest r = b.build();
        b.addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        assertFalse("changing the builder afterwards does not change the request",
                r.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testBuildTwiceGivesIndependentRequests() {
        NetworkRequest.Builder b = new NetworkRequest.Builder();
        NetworkRequest first = b.build();
        b.addTransportType(NetworkCapabilities.TRANSPORT_WIFI);
        NetworkRequest second = b.build();
        assertFalse("the first request has no transport", first.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
        assertTrue("the second request has the transport", second.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
    }

    // ------------------------------------------------------------------ parcel

    public void testDescribeContents() {
        assertEquals("NetworkRequest.describeContents", 0, built().describeContents());
    }

    public void testParcelRoundTripTransport() {
        NetworkRequest original = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build();
        Parcel parcel = Parcel.obtain();
        NetworkRequest copy;
        try {
            original.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            copy = NetworkRequest.CREATOR.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
        assertTrue("the transport survives the parcel",
                copy.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
    }

    public void testParcelRoundTripCapability() {
        NetworkRequest original = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build();
        Parcel parcel = Parcel.obtain();
        NetworkRequest copy;
        try {
            original.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            copy = NetworkRequest.CREATOR.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
        assertTrue("the capability survives the parcel",
                copy.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    public void testCreatorNewArray() {
        assertEquals("NetworkRequest.CREATOR.newArray(4).length", 4, NetworkRequest.CREATOR.newArray(4).length);
    }

    public void testToStringNotNull() {
        assertNotNull("NetworkRequest.toString", built().toString());
    }
}
