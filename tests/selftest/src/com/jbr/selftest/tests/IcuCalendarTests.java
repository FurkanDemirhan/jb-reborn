package com.jbr.selftest.tests;

import android.icu.util.Calendar;
import android.icu.util.GregorianCalendar;
import android.icu.util.TimeZone;
import android.icu.util.ULocale;

import java.util.Date;
import java.util.Locale;

import static com.jbr.selftest.JbrCheck.*;

/** android.icu.util.Calendar/GregorianCalendar/TimeZone over java.util: field arithmetic, clone, compareTo, zones. */
public class IcuCalendarTests {

    private static Calendar gmt(int year, int month, int day) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT"));
        c.clear();
        c.set(year, month, day);
        return c;
    }

    // ---- constants ----

    public void testFieldConstants() {
        assertEquals("Calendar.JANUARY", 0, Calendar.JANUARY);
        assertEquals("Calendar.DECEMBER", 11, Calendar.DECEMBER);
        assertEquals("Calendar.UNDECIMBER", 12, Calendar.UNDECIMBER);
        assertEquals("Calendar.DAY_OF_MONTH == DATE", Calendar.DATE, Calendar.DAY_OF_MONTH);
        assertEquals("Calendar.SUNDAY", 1, Calendar.SUNDAY);
        assertEquals("Calendar.MONDAY", 2, Calendar.MONDAY);
        assertEquals("Calendar.AM", 0, Calendar.AM);
        assertEquals("Calendar.PM", 1, Calendar.PM);
    }

    // ---- fields ----

    public void testGetFields() {
        Calendar c = gmt(2015, Calendar.JUNE, 15);
        assertEquals("Calendar.get(YEAR)", 2015, c.get(Calendar.YEAR));
        assertEquals("Calendar.get(MONTH)", Calendar.JUNE, c.get(Calendar.MONTH));
        assertEquals("Calendar.get(DATE)", 15, c.get(Calendar.DATE));
    }

    public void testDayOfWeek() {
        // 2015-06-15 is a Monday
        assertEquals("Calendar.get(DAY_OF_WEEK)", Calendar.MONDAY, gmt(2015, Calendar.JUNE, 15).get(Calendar.DAY_OF_WEEK));
    }

    public void testGetActualMaximumJune() {
        assertEquals("Calendar.getActualMaximum(DAY_OF_MONTH) June", 30,
                gmt(2015, Calendar.JUNE, 15).getActualMaximum(Calendar.DAY_OF_MONTH));
    }

    public void testGetActualMaximumFebruary2015() {
        assertEquals("Calendar.getActualMaximum(DAY_OF_MONTH) Feb 2015", 28,
                gmt(2015, Calendar.FEBRUARY, 15).getActualMaximum(Calendar.DAY_OF_MONTH));
    }

    public void testGetActualMaximumFebruary2016() {
        assertEquals("Calendar.getActualMaximum(DAY_OF_MONTH) Feb 2016", 29,
                gmt(2016, Calendar.FEBRUARY, 15).getActualMaximum(Calendar.DAY_OF_MONTH));
    }

    public void testGetActualMinimum() {
        assertEquals("Calendar.getActualMinimum(DAY_OF_MONTH)", 1,
                gmt(2015, Calendar.JUNE, 15).getActualMinimum(Calendar.DAY_OF_MONTH));
    }

    public void testGetMaximumMonth() {
        assertEquals("Calendar.getMaximum(MONTH)", 11, gmt(2015, Calendar.JUNE, 15).getMaximum(Calendar.MONTH));
    }

    public void testGetMinimumMonth() {
        assertEquals("Calendar.getMinimum(MONTH)", 0, gmt(2015, Calendar.JUNE, 15).getMinimum(Calendar.MONTH));
    }

    public void testGetLeastMaximum() {
        assertEquals("Calendar.getLeastMaximum(DAY_OF_MONTH)", 28,
                gmt(2015, Calendar.JUNE, 15).getLeastMaximum(Calendar.DAY_OF_MONTH));
    }

    public void testGetGreatestMinimum() {
        assertEquals("Calendar.getGreatestMinimum(DAY_OF_MONTH)", 1,
                gmt(2015, Calendar.JUNE, 15).getGreatestMinimum(Calendar.DAY_OF_MONTH));
    }

    // ---- arithmetic ----

    public void testAddDayAcrossMonthEnd() {
        Calendar c = gmt(2015, Calendar.JUNE, 30);
        c.add(Calendar.DATE, 1);
        assertEquals("Calendar.add(DATE,1) month", Calendar.JULY, c.get(Calendar.MONTH));
        assertEquals("Calendar.add(DATE,1) date", 1, c.get(Calendar.DATE));
    }

    public void testAddMonthOverflow() {
        Calendar c = gmt(2015, Calendar.JANUARY, 31);
        c.add(Calendar.MONTH, 1);
        assertEquals("Calendar.add(MONTH,1) month", Calendar.FEBRUARY, c.get(Calendar.MONTH));
        assertEquals("Calendar.add(MONTH,1) date", 28, c.get(Calendar.DATE));
    }

    public void testRollMonthKeepsYear() {
        Calendar c = gmt(2015, Calendar.DECEMBER, 15);
        c.roll(Calendar.MONTH, 1);
        assertEquals("Calendar.roll(MONTH,1) month", Calendar.JANUARY, c.get(Calendar.MONTH));
        assertEquals("Calendar.roll(MONTH,1) year", 2015, c.get(Calendar.YEAR));
    }

    public void testRollBoolean() {
        Calendar c = gmt(2015, Calendar.JUNE, 15);
        c.roll(Calendar.DATE, true);
        assertEquals("Calendar.roll(DATE,true)", 16, c.get(Calendar.DATE));
    }

    // ---- state ----

    public void testCloneIndependent() {
        Calendar a = gmt(2015, Calendar.JUNE, 15);
        Calendar copy = (Calendar) a.clone();
        copy.set(Calendar.YEAR, 2020);
        assertEquals("Calendar.clone original year", 2015, a.get(Calendar.YEAR));
        assertEquals("Calendar.clone copy year", 2020, copy.get(Calendar.YEAR));
    }

    public void testCompareTo() {
        Calendar a = gmt(2015, Calendar.JUNE, 15);
        Calendar b = gmt(2015, Calendar.JUNE, 16);
        assertTrue("Calendar.compareTo earlier", a.compareTo(b) < 0);
        assertTrue("Calendar.compareTo later", b.compareTo(a) > 0);
        assertEquals("Calendar.compareTo equal", 0, gmt(2015, Calendar.JUNE, 15).compareTo(a));
    }

    public void testBeforeAfter() {
        Calendar a = gmt(2015, Calendar.JUNE, 15);
        Calendar b = gmt(2015, Calendar.JUNE, 16);
        assertTrue("Calendar.before", a.before(b));
        assertFalse("Calendar.before reversed", b.before(a));
        assertTrue("Calendar.after", b.after(a));
        assertFalse("Calendar.before non-calendar", a.before("x"));
    }

    public void testEqualsAndHashCode() {
        Calendar a = gmt(2015, Calendar.JUNE, 15);
        Calendar b = gmt(2015, Calendar.JUNE, 15);
        assertTrue("Calendar.equals", a.equals(b));
        assertEquals("Calendar.hashCode", a.hashCode(), b.hashCode());
        assertFalse("Calendar not equals other day", a.equals(gmt(2015, Calendar.JUNE, 16)));
    }

    public void testClearAndIsSet() {
        Calendar c = gmt(2015, Calendar.JUNE, 15);
        assertTrue("Calendar.isSet(YEAR)", c.isSet(Calendar.YEAR));
        c.clear();
        assertFalse("Calendar.clear isSet(YEAR)", c.isSet(Calendar.YEAR));
    }

    public void testClearField() {
        Calendar c = gmt(2015, Calendar.JUNE, 15);
        c.clear(Calendar.YEAR);
        assertFalse("Calendar.clear(YEAR)", c.isSet(Calendar.YEAR));
        assertTrue("Calendar.clear(YEAR) keeps MONTH", c.isSet(Calendar.MONTH));
    }

    public void testSetTimeGetTime() {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT"));
        c.setTime(new Date(0L));
        assertEquals("Calendar.setTime epoch year", 1970, c.get(Calendar.YEAR));
        assertEquals("Calendar.setTime epoch month", Calendar.JANUARY, c.get(Calendar.MONTH));
        assertEquals("Calendar.setTime epoch day", 1, c.get(Calendar.DATE));
        assertEquals("Calendar.getTime round trip", 0L, c.getTime().getTime());
    }

    public void testTimeInMillisRoundTrip() {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(1234567890000L);
        assertEquals("Calendar.getTimeInMillis round trip", 1234567890000L, c.getTimeInMillis());
    }

    public void testGetType() {
        assertEquals("Calendar.getType", "gregorian", Calendar.getInstance().getType());
    }

    public void testFirstDayOfWeek() {
        Calendar c = Calendar.getInstance();
        c.setFirstDayOfWeek(Calendar.MONDAY);
        assertEquals("Calendar.getFirstDayOfWeek", Calendar.MONDAY, c.getFirstDayOfWeek());
    }

    public void testMinimalDaysInFirstWeek() {
        Calendar c = Calendar.getInstance();
        c.setMinimalDaysInFirstWeek(4);
        assertEquals("Calendar.getMinimalDaysInFirstWeek", 4, c.getMinimalDaysInFirstWeek());
    }

    public void testLenient() {
        Calendar c = Calendar.getInstance();
        assertTrue("Calendar.isLenient default", c.isLenient());
        c.setLenient(false);
        assertFalse("Calendar.setLenient(false)", c.isLenient());
    }

    public void testGetDayOfWeekType() {
        Calendar c = gmt(2015, Calendar.JUNE, 15);
        assertEquals("Calendar.getDayOfWeekType(SATURDAY)", Calendar.WEEKEND, c.getDayOfWeekType(Calendar.SATURDAY));
        assertEquals("Calendar.getDayOfWeekType(MONDAY)", Calendar.WEEKDAY, c.getDayOfWeekType(Calendar.MONDAY));
    }

    public void testFieldDifferenceMonth() {
        Calendar c = gmt(2015, Calendar.JANUARY, 1);
        Date when = gmt(2015, Calendar.MARCH, 1).getTime();
        assertEquals("Calendar.fieldDifference(MONTH)", 2, c.fieldDifference(when, Calendar.MONTH));
    }

    public void testFieldDifferenceMonthNegative() {
        Calendar c = gmt(2015, Calendar.MARCH, 1);
        Date when = gmt(2015, Calendar.JANUARY, 1).getTime();
        assertEquals("Calendar.fieldDifference(MONTH) negative", -2, c.fieldDifference(when, Calendar.MONTH));
    }

    public void testGetTimeZone() {
        assertEquals("Calendar.getTimeZone id", "GMT", gmt(2015, Calendar.JUNE, 15).getTimeZone().getID());
    }

    public void testSetTimeZone() {
        Calendar c = Calendar.getInstance();
        c.setTimeZone(TimeZone.getTimeZone("America/New_York"));
        assertEquals("Calendar.setTimeZone", "America/New_York", c.getTimeZone().getID());
    }

    public void testGetDisplayName() {
        assertTrue("Calendar.getDisplayName non-empty",
                gmt(2015, Calendar.JUNE, 15).getDisplayName(Locale.US).length() > 0);
    }

    public void testToString() {
        assertTrue("Calendar.toString contains time=",
                gmt(2015, Calendar.JUNE, 15).toString().indexOf("time=") >= 0);
    }

    public void testGetInstanceVariants() {
        assertNotNull("Calendar.getInstance()", Calendar.getInstance());
        assertNotNull("Calendar.getInstance(Locale)", Calendar.getInstance(Locale.US));
        assertNotNull("Calendar.getInstance(ULocale)", Calendar.getInstance(new ULocale("en_US")));
    }

    public void testGetInstanceTimeZoneLocale() {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT"), Locale.US);
        c.setTimeInMillis(0L);
        assertEquals("Calendar.getInstance(zone,locale) hour", 0, c.get(Calendar.HOUR_OF_DAY));
    }

    // ---- GregorianCalendar ----

    public void testIsLeapYear() {
        GregorianCalendar c = new GregorianCalendar(2016, Calendar.JANUARY, 1);
        assertTrue("GregorianCalendar.isLeapYear(2016)", c.isLeapYear(2016));
        assertFalse("GregorianCalendar.isLeapYear(2015)", c.isLeapYear(2015));
    }

    public void testGregorianChange() {
        GregorianCalendar c = new GregorianCalendar();
        c.setGregorianChange(new Date(0L));
        assertEquals("GregorianCalendar.getGregorianChange", 0L, c.getGregorianChange().getTime());
    }

    public void testConstructorWithTime() {
        GregorianCalendar c = new GregorianCalendar(2015, Calendar.JUNE, 15, 10, 30);
        assertEquals("GregorianCalendar hour", 10, c.get(Calendar.HOUR_OF_DAY));
        assertEquals("GregorianCalendar minute", 30, c.get(Calendar.MINUTE));
        GregorianCalendar s = new GregorianCalendar(2015, Calendar.JUNE, 15, 10, 30, 45);
        assertEquals("GregorianCalendar second", 45, s.get(Calendar.SECOND));
    }

    public void testConstructorWithTimeZone() {
        GregorianCalendar c = new GregorianCalendar(TimeZone.getTimeZone("GMT"));
        c.clear();
        c.set(2015, Calendar.JUNE, 15, 23, 0);
        assertEquals("GregorianCalendar(TimeZone) hour", 23, c.get(Calendar.HOUR_OF_DAY));
    }

    public void testBCADConstants() {
        assertEquals("GregorianCalendar.BC", 0, GregorianCalendar.BC);
        assertEquals("GregorianCalendar.AD", 1, GregorianCalendar.AD);
    }

    // ---- TimeZone ----

    public void testTimeZoneGmt() {
        assertEquals("TimeZone GMT_ZONE id", "GMT", TimeZone.GMT_ZONE.getID());
        assertEquals("TimeZone GMT raw offset", 0, TimeZone.GMT_ZONE.getRawOffset());
        assertEquals("TimeZone GMT offset", 0, TimeZone.GMT_ZONE.getOffset(0L));
    }

    public void testTimeZoneNewYorkRawOffset() {
        assertEquals("TimeZone New York raw offset", -18000000,
                TimeZone.getTimeZone("America/New_York").getRawOffset());
    }

    public void testTimeZoneNewYorkWinterOffset() {
        // 2015-01-15T12:00:00Z, EST
        assertEquals("TimeZone New York winter offset", -18000000,
                TimeZone.getTimeZone("America/New_York").getOffset(1421280000000L));
    }

    public void testTimeZoneNewYorkSummerOffset() {
        // 2015-07-01T00:00:00Z, EDT
        assertEquals("TimeZone New York summer offset", -14400000,
                TimeZone.getTimeZone("America/New_York").getOffset(1435708800000L));
    }

    public void testTimeZoneDaylight() {
        TimeZone ny = TimeZone.getTimeZone("America/New_York");
        assertTrue("TimeZone.inDaylightTime summer", ny.inDaylightTime(new Date(1435708800000L)));
        assertFalse("TimeZone.inDaylightTime winter", ny.inDaylightTime(new Date(1421280000000L)));
    }

    public void testTimeZoneUnknownIdFallsBackToGmt() {
        assertEquals("TimeZone unknown id is GMT", "GMT", TimeZone.getTimeZone("Nonsense/Zone").getID());
    }

    public void testTimeZoneDefault() {
        assertNotNull("TimeZone.getDefault()", TimeZone.getDefault());
    }

    public void testTimeZoneDisplayName() {
        assertTrue("TimeZone.getDisplayName non-empty",
                TimeZone.getTimeZone("GMT").getDisplayName().length() > 0);
    }

    public void testTimeZoneClone() {
        TimeZone tz = TimeZone.getTimeZone("America/New_York");
        TimeZone copy = (TimeZone) tz.clone();
        assertEquals("TimeZone.clone id", tz.getID(), copy.getID());
        assertEquals("TimeZone.clone raw offset", tz.getRawOffset(), copy.getRawOffset());
    }

    public void testTimeZoneUnknownZoneConstant() {
        assertNotNull("TimeZone.UNKNOWN_ZONE", TimeZone.UNKNOWN_ZONE);
    }
}
