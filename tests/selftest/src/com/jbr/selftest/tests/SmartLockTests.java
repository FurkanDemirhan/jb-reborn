package com.jbr.selftest.tests;

import com.android.internal.widget.JbrTrust;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC202]: Smart Lock fails closed: timeout, lock now, admin, lockout, link security, stored state. */
public class SmartLockTests {
    private static final long T = 10 * JbrTrust.TIMEOUT_MS;

    public void testTrustNeedsEverything() {
        assertTrue("all given", JbrTrust.isTrusted(T + 1, T, true, false, 0));
        assertFalse("no device", JbrTrust.isTrusted(T + 1, T, false, false, 0));
        assertFalse("admin", JbrTrust.isTrusted(T + 1, T, true, true, 0));
        assertFalse("failed attempts", JbrTrust.isTrusted(T + 1, T, true, false, 5));
        assertFalse("after boot or lock now", JbrTrust.isTrusted(T, -1, true, false, 0));
        assertFalse("unlock in the future", JbrTrust.isTrusted(T, T + 1, true, false, 0));
    }

    public void testTrustEndsAfterFourHours() {
        assertEquals("timeout", 4 * 3600 * 1000L, JbrTrust.TIMEOUT_MS);
        assertTrue("just before", JbrTrust.isTrusted(T + JbrTrust.TIMEOUT_MS - 1, T, true, false, 0));
        assertFalse("at the limit", JbrTrust.isTrusted(T + JbrTrust.TIMEOUT_MS, T, true, false, 0));
    }

    public void testPublishedState() {
        String state = JbrTrust.encodeState(0, T);
        assertTrue("trusted", JbrTrust.isStateTrusted(state, 0, T + 1));
        assertFalse("other user", JbrTrust.isStateTrusted(state, 10, T + 1));
        assertFalse("expired", JbrTrust.isStateTrusted(state, 0, T + JbrTrust.TIMEOUT_MS));
        for (String bad : new String[] { null, "", "0", ":5", "0:x", "0:" + Long.MAX_VALUE }) {
            assertFalse("bad " + bad, JbrTrust.isStateTrusted(bad, 0, T));
        }
    }

    public void testLinkAndDeviceList() {
        assertTrue("secure", JbrTrust.isSecureLink(7));
        for (int flags = 0; flags < 7; flags++) assertFalse("flags " + flags, JbrTrust.isSecureLink(flags));
        assertEquals("[00:11:22:AA:BB:CC]", JbrTrust.parseDevices(
                "00:11:22:AA:BB:CC\nname\n00:11:22:aa:bb:cc\n00:11:22:AA:BB:CC\n\n").toString());
        assertTrue("nothing", JbrTrust.parseDevices(null).isEmpty());
    }
}
