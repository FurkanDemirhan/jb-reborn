package com.jbr.selftest.tests;

import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.SimpleTimeZone;
import java.util.TimeZone;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self tests for java.util.TimeZone.
 */
public class TimeZoneTests {

    private static Date date(int year, int month, int day) {
        GregorianCalendar cal = new GregorianCalendar(TimeZone.getTimeZone("GMT"));
        cal.clear();
        cal.set(year, month, day);
        return cal.getTime();
    }

    public void testGmtId() {
        assertEquals("GMT id", "GMT", TimeZone.getTimeZone("GMT").getID());
    }

    public void testGmtRawOffset() {
        assertEquals("GMT offset", 0, TimeZone.getTimeZone("GMT").getRawOffset());
    }

    public void testUtcId() {
        assertEquals("UTC id", "UTC", TimeZone.getTimeZone("UTC").getID());
    }

    public void testUnknownIdFallsBackToGmt() {
        assertEquals("unknown id falls back to GMT", "GMT", TimeZone.getTimeZone("Nowhere/Else").getID());
    }

    public void testNullId() {
        assertThrows("null id rejected", NullPointerException.class,
                new Block() { public void run() { TimeZone.getTimeZone((String) null); } });
    }

    public void testLosAngelesRawOffset() {
        assertEquals("PST is UTC-8", -8 * 3600000, TimeZone.getTimeZone("America/Los_Angeles").getRawOffset());
    }

    public void testTokyoRawOffset() {
        assertEquals("JST is UTC+9", 9 * 3600000, TimeZone.getTimeZone("Asia/Tokyo").getRawOffset());
    }

    public void testLondonRawOffset() {
        assertEquals("London is UTC", 0, TimeZone.getTimeZone("Europe/London").getRawOffset());
    }

    public void testLosAngelesDaylightInJuly() {
        TimeZone tz = TimeZone.getTimeZone("America/Los_Angeles");
        assertTrue("DST in July", tz.inDaylightTime(date(2010, Calendar.JULY, 1)));
    }

    public void testLosAngelesNoDaylightInJanuary() {
        TimeZone tz = TimeZone.getTimeZone("America/Los_Angeles");
        assertFalse("no DST in January", tz.inDaylightTime(date(2010, Calendar.JANUARY, 1)));
    }

    public void testGetOffsetIncludesDst() {
        TimeZone tz = TimeZone.getTimeZone("America/Los_Angeles");
        assertEquals("July offset is -7h", -7 * 3600000, tz.getOffset(date(2010, Calendar.JULY, 1).getTime()));
        assertEquals("January offset is -8h", -8 * 3600000,
                tz.getOffset(date(2010, Calendar.JANUARY, 1).getTime()));
    }

    public void testUseDaylightTimeLosAngeles() {
        assertTrue("Los Angeles uses DST", TimeZone.getTimeZone("America/Los_Angeles").useDaylightTime());
    }

    public void testUseDaylightTimeTokyo() {
        assertFalse("Tokyo does not use DST", TimeZone.getTimeZone("Asia/Tokyo").useDaylightTime());
    }

    public void testDstSavingsLosAngeles() {
        assertEquals("1 hour DST savings", 3600000, TimeZone.getTimeZone("America/Los_Angeles").getDSTSavings());
    }

    public void testObservesDaylightTimeLosAngeles() {
        assertTrue("Los Angeles observes DST", TimeZone.getTimeZone("America/Los_Angeles").observesDaylightTime());
    }

    public void testObservesDaylightTimeTokyo() {
        assertFalse("Tokyo does not observe DST", TimeZone.getTimeZone("Asia/Tokyo").observesDaylightTime());
    }

    public void testCustomGmtPlus() {
        assertEquals("GMT+05:00 offset", 5 * 3600000, TimeZone.getTimeZone("GMT+05:00").getRawOffset());
    }

    public void testCustomGmtMinus() {
        assertEquals("GMT-08:00 offset", -8 * 3600000, TimeZone.getTimeZone("GMT-08:00").getRawOffset());
    }

    public void testCustomGmtShortHour() {
        TimeZone tz = TimeZone.getTimeZone("GMT+5");
        assertEquals("GMT+5 offset", 5 * 3600000, tz.getRawOffset());
        assertEquals("normalized id", "GMT+05:00", tz.getID());
    }

    public void testCustomGmtWithMinutes() {
        assertEquals("GMT+05:30 offset", 5 * 3600000 + 30 * 60000,
                TimeZone.getTimeZone("GMT+05:30").getRawOffset());
    }

    public void testCustomGmtWithoutSeparator() {
        assertEquals("GMT+0530 offset", 5 * 3600000 + 30 * 60000,
                TimeZone.getTimeZone("GMT+0530").getRawOffset());
    }

    public void testInvalidCustomHourFallsBackToGmt() {
        assertEquals("hour out of range falls back", "GMT", TimeZone.getTimeZone("GMT+25").getID());
    }

    public void testInvalidCustomMinuteFallsBackToGmt() {
        assertEquals("minute out of range falls back", "GMT", TimeZone.getTimeZone("GMT+05:70").getID());
    }

    public void testGetTimeZoneFromZoneId() {
        ZoneId zone = ZoneId.of("America/Los_Angeles");
        assertEquals("ZoneId lookup", -8 * 3600000, TimeZone.getTimeZone(zone).getRawOffset());
    }

    public void testGetTimeZoneFromShortZoneIdZ() {
        assertEquals("Z maps to UTC", 0, TimeZone.getTimeZone(ZoneId.of("Z")).getRawOffset());
    }

    public void testGetTimeZoneFromOffsetZoneId() {
        assertEquals("+05:30 maps to GMT+05:30", 5 * 3600000 + 30 * 60000,
                TimeZone.getTimeZone(ZoneId.of("+05:30")).getRawOffset());
    }

    public void testAvailableIdsNonEmpty() {
        String[] ids = TimeZone.getAvailableIDs();
        assertNotNull("ids not null", ids);
        assertTrue("ids non-empty", ids.length > 0);
        for (String id : ids) {
            assertNotNull("id not null", id);
        }
    }

    public void testAvailableIdsForZeroOffsetNonEmpty() {
        assertTrue("some zone has zero raw offset", TimeZone.getAvailableIDs(0).length > 0);
    }

    public void testAvailableIdsForZeroOffsetHaveZeroRawOffset() {
        for (String id : TimeZone.getAvailableIDs(0)) {
            assertEquals("raw offset of " + id, 0, TimeZone.getTimeZone(id).getRawOffset());
        }
    }

    public void testDefaultNonNull() {
        assertNotNull("default zone", TimeZone.getDefault());
    }

    public void testSetDefaultRoundTrip() {
        TimeZone saved = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));
            assertEquals("default set", "Asia/Tokyo", TimeZone.getDefault().getID());
        } finally {
            TimeZone.setDefault(saved);
        }
    }

    public void testSetDefaultReturnsClone() {
        TimeZone saved = TimeZone.getDefault();
        try {
            TimeZone tokyo = TimeZone.getTimeZone("Asia/Tokyo");
            TimeZone.setDefault(tokyo);
            tokyo.setID("changed");
            assertEquals("default is a clone", "Asia/Tokyo", TimeZone.getDefault().getID());
        } finally {
            TimeZone.setDefault(saved);
        }
    }

    public void testSetIdNull() {
        final TimeZone tz = TimeZone.getTimeZone("GMT");
        assertThrows("null id rejected", NullPointerException.class,
                new Block() { public void run() { tz.setID(null); } });
    }

    public void testSetId() {
        TimeZone tz = TimeZone.getTimeZone("GMT");
        tz.setID("MyZone");
        assertEquals("id updated", "MyZone", tz.getID());
    }

    public void testClone() {
        TimeZone tz = TimeZone.getTimeZone("Asia/Tokyo");
        TimeZone clone = (TimeZone) tz.clone();
        assertFalse("clone is a different object", tz == clone);
        assertEquals("clone keeps id", tz.getID(), clone.getID());
        assertEquals("clone keeps offset", tz.getRawOffset(), clone.getRawOffset());
    }

    public void testHasSameRulesSameOffset() {
        TimeZone a = new SimpleTimeZone(3600000, "A");
        TimeZone b = new SimpleTimeZone(3600000, "B");
        assertTrue("same raw offset has same rules", a.hasSameRules(b));
    }

    public void testHasSameRulesDifferentOffset() {
        assertFalse("different raw offset", new SimpleTimeZone(0, "A")
                .hasSameRules(new SimpleTimeZone(1000, "B")));
    }

    public void testHasSameRulesNull() {
        assertFalse("null has no rules", TimeZone.getTimeZone("GMT").hasSameRules(null));
    }

    public void testDisplayNameInvalidStyle() {
        final TimeZone tz = TimeZone.getTimeZone("GMT");
        assertThrows("bad style rejected", IllegalArgumentException.class,
                new Block() { public void run() { tz.getDisplayName(false, 42, Locale.US); } });
    }

    public void testDisplayNameNonEmpty() {
        TimeZone tz = TimeZone.getTimeZone("America/Los_Angeles");
        assertFalse("display name not empty",
                tz.getDisplayName(false, TimeZone.LONG, Locale.US).isEmpty());
    }

    public void testCreateGmtOffsetStringZero() {
        assertEquals("GMT+00:00", "GMT+00:00", gmtStr(true, true, 0));
    }

    public void testCreateGmtOffsetStringPositiveNoGmt() {
        assertEquals("+0100", "+0100", gmtStr(false, false, 3600000));
    }

    public void testCreateGmtOffsetStringNegative() {
        assertEquals("GMT-08:00", "GMT-08:00", gmtStr(true, true, -8 * 3600000));
    }

    public void testCreateGmtOffsetStringMinutes() {
        assertEquals("GMT+05:30", "GMT+05:30",
                gmtStr(true, true, 5 * 3600000 + 30 * 60000));
    }

    public void testOffsetAtEpochForGmt() {
        assertEquals("GMT offset at epoch", 0, TimeZone.getTimeZone("GMT").getOffset(0L));
    }

    public void testObservesDaylightTimeGmt() {
        assertFalse("GMT has no daylight time", TimeZone.getTimeZone("GMT").observesDaylightTime());
    }

    public void testSetRawOffset() {
        TimeZone tz = new SimpleTimeZone(0, "X");
        tz.setRawOffset(3600000);
        assertEquals("raw offset updated", 3600000, tz.getRawOffset());
    }

    private static String gmtStr(boolean includeGmt, boolean includeMinuteSeparator, int offsetMillis) {
        try {
            return (String) TimeZone.class.getMethod("createGmtOffsetString", boolean.class, boolean.class, int.class)
                    .invoke(null, includeGmt, includeMinuteSeparator, offsetMillis);
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
