package com.jbr.selftest.tests;

import java.lang.reflect.Method;

import static com.jbr.selftest.JbrCheck.*;

/** Private DNS (API 28) and headset battery (API 28): the pure rules. */
public class NetpTests {
    private static Object dns(String name, Class<?> type, Object... args) throws Exception {
        Class<?>[] types = new Class<?>[args.length];
        for (int i = 0; i < types.length; i++) types[i] = type;
        Method m = Class.forName("com.android.internal.net.JbrPrivateDns").getMethod(name, types);
        return m.invoke(null, args);
    }

    private static int battery(String at) throws Exception {
        Method m = Class.forName("android.bluetooth.BluetoothDevice").getMethod("jbrBatteryFromAt", String.class);
        return (Integer) m.invoke(null, at);
    }

    public void testPrivateDnsServerNames() throws Exception {
        assertTrue("name", (Boolean) dns("isValidHost", String.class, "dns.google"));
        for (String bad : new String[] { "", "localhost", "1.1.1.1", "a..b", "-a.example", "a.example.",
                "dns google.com", "https://dns.google" }) {
            assertFalse(bad, (Boolean) dns("isValidHost", String.class, bad));
        }
    }

    public void testPrivateDnsIsOffUnlessAskedAndNeverFallsBack() throws Exception {
        assertEquals("unset", "", dns("hostToUse", String.class, null, null));
        assertEquals("off", "", dns("hostToUse", String.class, "off", "dns.google"));
        assertEquals("on", "dns.google", dns("hostToUse", String.class, "hostname", "dns.google"));
        assertEquals("bad name fails lookups", "invalid.invalid", dns("hostToUse", String.class, "hostname", "a b"));
        byte[] query = new byte[] { 7, 9, 1, 0, 0, 1, 0, 0, 0, 0, 0, 0 };
        byte[] reply = (byte[]) dns("servfail", byte[].class, (Object) query);
        assertEquals("same id", 7, reply[0]);
        assertEquals("response bit", 0x81, reply[2] & 0xff);
        assertEquals("SERVFAIL", 2, reply[3] & 0x0f);
    }

    public void testHeadsetBatteryReports() throws Exception {
        assertEquals("apple lowest", 10, battery("+IPHONEACCEV=1,1,0"));
        assertEquals("apple with dock state", 100, battery("+IPHONEACCEV=2,2,1,1,9"));
        assertEquals("hf indicator", 55, battery("+BIEV=2,55"));
        for (String bad : new String[] { "+IPHONEACCEV=1,1,10", "+IPHONEACCEV=2,1,5", "+IPHONEACCEV=-1",
                "+IPHONEACCEV=2147483647,1,5", "+IPHONEACCEV=1,2,1", "+BIEV=1,50", "+BIEV=2,101", "+BIEV=2,-1",
                "+BIEV=2,", "+XAPL=0000-0000-0100,10", "+BIEV", "" }) {
            assertEquals(bad, -1, battery(bad));
        }
    }
}
