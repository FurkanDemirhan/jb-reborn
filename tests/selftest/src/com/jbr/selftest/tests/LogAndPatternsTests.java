package com.jbr.selftest.tests;

import android.util.Log;
import android.util.Patterns;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

public class LogAndPatternsTests {

    // ---------- android.util.Log ----------

    public void testLogLevelConstants() {
        assertEquals("VERBOSE", 2, Log.VERBOSE);
        assertEquals("DEBUG", 3, Log.DEBUG);
        assertEquals("INFO", 4, Log.INFO);
        assertEquals("WARN", 5, Log.WARN);
        assertEquals("ERROR", 6, Log.ERROR);
        assertEquals("ASSERT", 7, Log.ASSERT);
    }

    public void testLogLevelsOrdered() {
        assertTrue("VERBOSE < DEBUG", Log.VERBOSE < Log.DEBUG);
        assertTrue("DEBUG < INFO", Log.DEBUG < Log.INFO);
        assertTrue("INFO < WARN", Log.INFO < Log.WARN);
        assertTrue("WARN < ERROR", Log.WARN < Log.ERROR);
        assertTrue("ERROR < ASSERT", Log.ERROR < Log.ASSERT);
    }

    public void testGetStackTraceStringNull() {
        assertEquals("null throwable", "", Log.getStackTraceString(null));
    }

    public void testGetStackTraceString() {
        String s = Log.getStackTraceString(new RuntimeException("boom"));
        assertTrue("contains exception name, was " + s, s.indexOf("RuntimeException") >= 0);
        assertTrue("contains message, was " + s, s.indexOf("boom") >= 0);
    }

    public void testLogCallsDoNotThrow() {
        Log.v("jbrtest", "verbose");
        Log.d("jbrtest", "debug");
        Log.i("jbrtest", "info");
        Log.w("jbrtest", "warn");
        Log.e("jbrtest", "error");
    }

    // ---------- android.util.Patterns ----------

    public void testEmailPattern() {
        assertTrue("user@example.com is an email",
                Patterns.EMAIL_ADDRESS.matcher("user@example.com").matches());
        assertFalse("missing @ is not an email",
                Patterns.EMAIL_ADDRESS.matcher("user.example.com").matches());
    }

    public void testDomainNamePattern() {
        assertTrue("example.com is a domain",
                Patterns.DOMAIN_NAME.matcher("example.com").matches());
        assertFalse("spaces are not a domain",
                Patterns.DOMAIN_NAME.matcher("not a domain").matches());
    }

    public void testIpAddressPattern() {
        assertTrue("192.168.1.1 is an ip",
                Patterns.IP_ADDRESS.matcher("192.168.1.1").matches());
        assertFalse("letters are not an ip",
                Patterns.IP_ADDRESS.matcher("hello").matches());
    }

    public void testWebUrlPattern() {
        assertTrue("http://example.com is a url",
                Patterns.WEB_URL.matcher("http://example.com").matches());
        assertFalse("sentence is not a url",
                Patterns.WEB_URL.matcher("not a url at all!").matches());
    }

    public void testPhonePatternExists() {
        assertNotNull("PHONE pattern", Patterns.PHONE);
        assertFalse("letters are not a phone number",
                Patterns.PHONE.matcher("abc").matches());
    }
}
