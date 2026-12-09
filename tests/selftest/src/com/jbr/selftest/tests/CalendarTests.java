package com.jbr.selftest.tests;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self tests for java.util.Calendar and java.util.GregorianCalendar.
 */
public class CalendarTests {

    private static GregorianCalendar utc() {
        GregorianCalendar cal = new GregorianCalendar(TimeZone.getTimeZone("GMT"), Locale.US);
        cal.setFirstDayOfWeek(Calendar.SUNDAY);
        cal.setMinimalDaysInFirstWeek(1);
        cal.clear();
        return cal;
    }

    public void testCalendarTypeOfGregorianCalendar() {
        assertEquals("calendar type", "gregory", new GregorianCalendar().getCalendarType());
    }

    public void testAvailableCalendarTypesContainsGregory() {
        assertTrue("gregory is available", Calendar.getAvailableCalendarTypes().contains("gregory"));
    }

    public void testAvailableCalendarTypesIsUnmodifiable() {
        assertThrows("available types unmodifiable", UnsupportedOperationException.class,
                new Block() { public void run() { Calendar.getAvailableCalendarTypes().add("foo"); } });
    }

    public void testGetInstanceIsGregorian() {
        assertTrue("default instance is GregorianCalendar",
                Calendar.getInstance() instanceof GregorianCalendar);
    }

    public void testGetInstanceWithTimeZone() {
        assertEquals("instance uses given zone", "GMT",
                Calendar.getInstance(TimeZone.getTimeZone("GMT")).getTimeZone().getID());
    }

    public void testGetInstanceWithLocale() {
        assertNotNull("instance with locale", Calendar.getInstance(Locale.US));
    }

    public void testGetInstanceWithTimeZoneAndLocale() {
        assertNotNull("instance with zone and locale",
                Calendar.getInstance(TimeZone.getTimeZone("GMT"), Locale.US));
    }

    public void testEpoch() {
        GregorianCalendar cal = utc();
        cal.set(1970, Calendar.JANUARY, 1);
        assertEquals("1970-01-01 GMT is epoch", 0L, cal.getTimeInMillis());
    }

    public void testY2k() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        assertEquals("2000-01-01 GMT millis", 946684800000L, cal.getTimeInMillis());
    }

    public void testYear2010() {
        GregorianCalendar cal = utc();
        cal.set(2010, Calendar.JANUARY, 1);
        assertEquals("2010-01-01 GMT millis", 1262304000000L, cal.getTimeInMillis());
    }

    public void testClearDefaultsToEpoch() {
        assertEquals("cleared calendar is 1970-01-01", 0L, utc().getTimeInMillis());
    }

    public void testClearRestoresDefaults() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JUNE, 15);
        cal.clear();
        assertEquals("year reset", 1970, cal.get(Calendar.YEAR));
    }

    public void testSetTimeInMillisRoundTrip() {
        GregorianCalendar cal = utc();
        cal.setTimeInMillis(1234567890123L);
        assertEquals("millis round-trip", 1234567890123L, cal.getTimeInMillis());
    }

    public void testSetTimeDate() {
        GregorianCalendar cal = utc();
        cal.setTime(new Date(0L));
        assertEquals("date epoch year", 1970, cal.get(Calendar.YEAR));
    }

    public void testGetTimeReturnsDate() {
        assertEquals("getTime epoch", 0L, utc().getTime().getTime());
    }

    public void testDayOfWeek1970() {
        GregorianCalendar cal = utc();
        cal.set(1970, Calendar.JANUARY, 1);
        assertEquals("1970-01-01 was Thursday", Calendar.THURSDAY, cal.get(Calendar.DAY_OF_WEEK));
    }

    public void testDayOfWeek2000() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        assertEquals("2000-01-01 was Saturday", Calendar.SATURDAY, cal.get(Calendar.DAY_OF_WEEK));
    }

    public void testDayOfWeek2010() {
        GregorianCalendar cal = utc();
        cal.set(2010, Calendar.JANUARY, 1);
        assertEquals("2010-01-01 was Friday", Calendar.FRIDAY, cal.get(Calendar.DAY_OF_WEEK));
    }

    public void testDayOfYearLeapYear() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.DECEMBER, 31);
        assertEquals("2000 has 366 days", 366, cal.get(Calendar.DAY_OF_YEAR));
    }

    public void testDayOfYearNonLeapYear() {
        GregorianCalendar cal = utc();
        cal.set(2001, Calendar.DECEMBER, 31);
        assertEquals("2001 has 365 days", 365, cal.get(Calendar.DAY_OF_YEAR));
    }

    public void testIsLeapYear2000() {
        assertTrue("2000 is a leap year", new GregorianCalendar().isLeapYear(2000));
    }

    public void testIsLeapYear1900() {
        assertFalse("1900 is not a leap year", new GregorianCalendar().isLeapYear(1900));
    }

    public void testIsLeapYear2004() {
        assertTrue("2004 is a leap year", new GregorianCalendar().isLeapYear(2004));
    }

    public void testIsLeapYear2100() {
        assertFalse("2100 is not a leap year", new GregorianCalendar().isLeapYear(2100));
    }

    public void testIsLeapYearJulianBeforeCutover() {
        assertTrue("1500 is a leap year before the cutover", new GregorianCalendar().isLeapYear(1500));
    }

    public void testActualMaximumFebruaryLeap() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.FEBRUARY, 1);
        assertEquals("February 2000 has 29 days", 29, cal.getActualMaximum(Calendar.DATE));
    }

    public void testActualMaximumFebruaryNonLeap() {
        GregorianCalendar cal = utc();
        cal.set(2001, Calendar.FEBRUARY, 1);
        assertEquals("February 2001 has 28 days", 28, cal.getActualMaximum(Calendar.DATE));
    }

    public void testActualMaximumApril() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.APRIL, 1);
        assertEquals("April has 30 days", 30, cal.getActualMaximum(Calendar.DATE));
    }

    public void testActualMaximumDayOfYear() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JUNE, 1);
        assertEquals("2000 has 366 days", 366, cal.getActualMaximum(Calendar.DAY_OF_YEAR));
    }

    public void testMaximumDate() {
        assertEquals("maximum DATE", 31, new GregorianCalendar().getMaximum(Calendar.DATE));
    }

    public void testMaximumMonth() {
        assertEquals("maximum MONTH", Calendar.DECEMBER, new GregorianCalendar().getMaximum(Calendar.MONTH));
    }

    public void testMinimumMonth() {
        assertEquals("minimum MONTH", Calendar.JANUARY, new GregorianCalendar().getMinimum(Calendar.MONTH));
    }

    public void testMinimumDate() {
        assertEquals("minimum DATE", 1, new GregorianCalendar().getMinimum(Calendar.DATE));
    }

    public void testLeastMaximumDate() {
        assertEquals("least maximum DATE", 28, new GregorianCalendar().getLeastMaximum(Calendar.DATE));
    }

    public void testGreatestMinimumDate() {
        assertEquals("greatest minimum DATE", 1, new GregorianCalendar().getGreatestMinimum(Calendar.DATE));
    }

    public void testActualMinimumDate() {
        assertEquals("actual minimum DATE", 1, new GregorianCalendar().getActualMinimum(Calendar.DATE));
    }

    public void testAddMonthClampsDay() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 31);
        cal.add(Calendar.MONTH, 1);
        assertEquals("month advanced", Calendar.FEBRUARY, cal.get(Calendar.MONTH));
        assertEquals("day clamped to 29", 29, cal.get(Calendar.DATE));
    }

    public void testAddYearFromLeapDay() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.FEBRUARY, 29);
        cal.add(Calendar.YEAR, 1);
        assertEquals("year advanced", 2001, cal.get(Calendar.YEAR));
        assertEquals("month kept", Calendar.FEBRUARY, cal.get(Calendar.MONTH));
        assertEquals("day clamped", 28, cal.get(Calendar.DATE));
    }

    public void testAddDateAcrossMonthBoundary() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 31);
        cal.add(Calendar.DATE, 1);
        assertEquals("day", 1, cal.get(Calendar.DATE));
        assertEquals("month", Calendar.FEBRUARY, cal.get(Calendar.MONTH));
    }

    public void testAddNegativeDate() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        cal.add(Calendar.DATE, -1);
        assertEquals("year", 1999, cal.get(Calendar.YEAR));
        assertEquals("month", Calendar.DECEMBER, cal.get(Calendar.MONTH));
        assertEquals("day", 31, cal.get(Calendar.DATE));
    }

    public void testAddZeroDoesNothing() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.MARCH, 5);
        long before = cal.getTimeInMillis();
        cal.add(Calendar.MONTH, 0);
        assertEquals("no change for delta 0", before, cal.getTimeInMillis());
    }

    public void testAddHourAcrossMidnight() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1, 23, 0);
        cal.add(Calendar.HOUR_OF_DAY, 2);
        assertEquals("date rolled", 2, cal.get(Calendar.DATE));
        assertEquals("hour", 1, cal.get(Calendar.HOUR_OF_DAY));
    }

    public void testRollMonthKeepsYear() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 31);
        cal.roll(Calendar.MONTH, 1);
        assertEquals("year unchanged", 2000, cal.get(Calendar.YEAR));
        assertEquals("month", Calendar.FEBRUARY, cal.get(Calendar.MONTH));
        assertEquals("day clamped", 29, cal.get(Calendar.DATE));
    }

    public void testRollDateWrapsWithinMonth() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 31);
        cal.roll(Calendar.DATE, 1);
        assertEquals("date wrapped", 1, cal.get(Calendar.DATE));
        assertEquals("month unchanged", Calendar.JANUARY, cal.get(Calendar.MONTH));
    }

    public void testRollInvalidField() {
        final GregorianCalendar cal = utc();
        assertThrows("roll(ZONE_OFFSET) rejected", IllegalArgumentException.class,
                new Block() { public void run() { cal.roll(Calendar.ZONE_OFFSET, 1); } });
    }

    public void testAddInvalidField() {
        final GregorianCalendar cal = utc();
        assertThrows("add(ZONE_OFFSET) rejected", IllegalArgumentException.class,
                new Block() { public void run() { cal.add(Calendar.ZONE_OFFSET, 1); } });
    }

    public void testBefore() {
        GregorianCalendar a = utc();
        a.set(2000, Calendar.JANUARY, 1);
        GregorianCalendar b = utc();
        b.set(2001, Calendar.JANUARY, 1);
        assertTrue("a before b", a.before(b));
        assertFalse("b before a", b.before(a));
    }

    public void testBeforeNonCalendar() {
        assertFalse("non-calendar never before", utc().before("not a calendar"));
    }

    public void testAfter() {
        GregorianCalendar a = utc();
        a.set(2000, Calendar.JANUARY, 1);
        GregorianCalendar b = utc();
        b.set(2001, Calendar.JANUARY, 1);
        assertTrue("b after a", b.after(a));
        assertFalse("a after b", a.after(b));
    }

    public void testAfterSameTime() {
        GregorianCalendar a = utc();
        GregorianCalendar b = utc();
        assertFalse("equal times are not after", a.after(b));
    }

    public void testCompareToLess() {
        GregorianCalendar a = utc();
        a.set(2000, Calendar.JANUARY, 1);
        GregorianCalendar b = utc();
        b.set(2001, Calendar.JANUARY, 1);
        assertEquals("earlier compares -1", -1, a.compareTo(b));
    }

    public void testCompareToEqual() {
        GregorianCalendar a = utc();
        GregorianCalendar b = utc();
        assertEquals("equal compares 0", 0, a.compareTo(b));
    }

    public void testCompareToGreater() {
        GregorianCalendar a = utc();
        a.set(2001, Calendar.JANUARY, 1);
        GregorianCalendar b = utc();
        b.set(2000, Calendar.JANUARY, 1);
        assertEquals("later compares 1", 1, a.compareTo(b));
    }

    public void testCompareToNull() {
        final GregorianCalendar cal = utc();
        assertThrows("compareTo(null) rejected", NullPointerException.class,
                new Block() { public void run() { cal.compareTo(null); } });
    }

    public void testEqualsSameTime() {
        TimeZone gmt = TimeZone.getTimeZone("GMT");
        GregorianCalendar a = new GregorianCalendar(gmt, Locale.US);
        GregorianCalendar b = new GregorianCalendar(gmt, Locale.US);
        a.clear();
        b.clear();
        a.set(2000, Calendar.JANUARY, 1);
        b.set(2000, Calendar.JANUARY, 1);
        assertTrue("same time and zone are equal", a.equals(b));
        assertEquals("equal calendars share hashCode", a.hashCode(), b.hashCode());
    }

    public void testEqualsDifferentTime() {
        TimeZone gmt = TimeZone.getTimeZone("GMT");
        GregorianCalendar a = new GregorianCalendar(gmt, Locale.US);
        GregorianCalendar b = new GregorianCalendar(gmt, Locale.US);
        a.clear();
        b.clear();
        a.set(2000, Calendar.JANUARY, 1);
        b.set(2000, Calendar.JANUARY, 2);
        assertFalse("different times are not equal", a.equals(b));
    }

    public void testEqualsDifferentTimeZone() {
        GregorianCalendar a = new GregorianCalendar(TimeZone.getTimeZone("GMT"), Locale.US);
        GregorianCalendar b = new GregorianCalendar(TimeZone.getTimeZone("GMT+01:00"), Locale.US);
        a.clear();
        b.clear();
        assertFalse("different zones are not equal", a.equals(b));
    }

    public void testEqualsDifferentFirstDayOfWeek() {
        TimeZone gmt = TimeZone.getTimeZone("GMT");
        GregorianCalendar a = new GregorianCalendar(gmt, Locale.US);
        GregorianCalendar b = new GregorianCalendar(gmt, Locale.US);
        a.clear();
        b.clear();
        a.set(2000, Calendar.JANUARY, 1);
        b.set(2000, Calendar.JANUARY, 1);
        b.setFirstDayOfWeek(Calendar.MONDAY);
        assertFalse("different first day of week is not equal", a.equals(b));
    }

    public void testCloneIsIndependent() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        GregorianCalendar clone = (GregorianCalendar) cal.clone();
        clone.set(Calendar.YEAR, 1999);
        assertEquals("original year unchanged", 2000, cal.get(Calendar.YEAR));
        assertEquals("clone year changed", 1999, clone.get(Calendar.YEAR));
    }

    public void testLenientByDefault() {
        assertTrue("lenient by default", utc().isLenient());
    }

    public void testSetLenient() {
        GregorianCalendar cal = utc();
        cal.setLenient(false);
        assertFalse("lenient can be disabled", cal.isLenient());
    }

    public void testNonLenientRejectsBadMonth() {
        final GregorianCalendar cal = utc();
        cal.set(2000, 12, 1);
        cal.setLenient(false);
        assertThrows("month 12 rejected when not lenient", IllegalArgumentException.class,
                new Block() { public void run() { cal.getTimeInMillis(); } });
    }

    public void testNonLenientRejectsBadMinute() {
        final GregorianCalendar cal = utc();
        cal.set(Calendar.MINUTE, 60);
        cal.setLenient(false);
        assertThrows("minute 60 rejected when not lenient", IllegalArgumentException.class,
                new Block() { public void run() { cal.getTimeInMillis(); } });
    }

    public void testLenientNormalizesBadMonth() {
        GregorianCalendar cal = utc();
        cal.set(2000, 12, 1);
        assertEquals("month 12 becomes January", Calendar.JANUARY, cal.get(Calendar.MONTH));
        assertEquals("year advanced", 2001, cal.get(Calendar.YEAR));
    }

    public void testFirstDayOfWeekSetter() {
        GregorianCalendar cal = utc();
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        assertEquals("first day of week", Calendar.MONDAY, cal.getFirstDayOfWeek());
    }

    public void testMinimalDaysInFirstWeekSetter() {
        GregorianCalendar cal = utc();
        cal.setMinimalDaysInFirstWeek(4);
        assertEquals("minimal days in first week", 4, cal.getMinimalDaysInFirstWeek());
    }

    public void testSetTimeZoneUpdatesFields() {
        GregorianCalendar cal = utc();
        cal.setTimeInMillis(0L);
        assertEquals("hour in GMT", 0, cal.get(Calendar.HOUR_OF_DAY));
        cal.setTimeZone(TimeZone.getTimeZone("GMT+01:00"));
        assertEquals("hour shifts with the zone", 1, cal.get(Calendar.HOUR_OF_DAY));
    }

    public void testGetTimeZoneNonNull() {
        assertNotNull("default zone", new GregorianCalendar().getTimeZone());
    }

    public void testWeekOfMonthFirstDay() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        assertEquals("Jan 1 2000 is week 1 of the month", 1, cal.get(Calendar.WEEK_OF_MONTH));
    }

    public void testWeekOfMonthMidMonth() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 15);
        assertEquals("Jan 15 2000 is week 3 of the month", 3, cal.get(Calendar.WEEK_OF_MONTH));
    }

    public void testWeekOfYearFirstDay() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        assertEquals("Jan 1 2000 is week 1 of the year", 1, cal.get(Calendar.WEEK_OF_YEAR));
    }

    public void testWeekOfYearAdvancesWithSevenDays() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JUNE, 15);
        int first = cal.get(Calendar.WEEK_OF_YEAR);
        cal.add(Calendar.DATE, 7);
        assertEquals("one week later", first + 1, cal.get(Calendar.WEEK_OF_YEAR));
    }

    public void testDayOfWeekInMonthFirst() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        assertEquals("first occurrence", 1, cal.get(Calendar.DAY_OF_WEEK_IN_MONTH));
    }

    public void testDayOfWeekInMonthThird() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 15);
        assertEquals("third occurrence", 3, cal.get(Calendar.DAY_OF_WEEK_IN_MONTH));
    }

    public void testAmPmAfternoon() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1, 13, 0);
        assertEquals("PM", Calendar.PM, cal.get(Calendar.AM_PM));
        assertEquals("12h hour", 1, cal.get(Calendar.HOUR));
    }

    public void testAmPmMidnight() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1, 0, 0);
        assertEquals("AM", Calendar.AM, cal.get(Calendar.AM_PM));
        assertEquals("12h hour", 0, cal.get(Calendar.HOUR));
    }

    public void testHourAtNoon() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1, 12, 0);
        assertEquals("noon is PM", Calendar.PM, cal.get(Calendar.AM_PM));
        assertEquals("noon 12h hour", 0, cal.get(Calendar.HOUR));
    }

    public void testDisplayNameMonthLong() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        assertEquals("long January name", "January",
                cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.US));
    }

    public void testDisplayNameMonthShort() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        assertEquals("short January name", "Jan",
                cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.US));
    }

    public void testDisplayNameAllStylesTreatedAsShort() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        assertEquals("ALL_STYLES uses short names", "Jan",
                cal.getDisplayName(Calendar.MONTH, Calendar.ALL_STYLES, Locale.US));
    }

    public void testDisplayNameInvalidStyle() {
        final GregorianCalendar cal = utc();
        assertThrows("bad style rejected", IllegalArgumentException.class,
                new Block() { public void run() { cal.getDisplayName(Calendar.MONTH, 42, Locale.US); } });
    }

    public void testDisplayNameInvalidField() {
        final GregorianCalendar cal = utc();
        assertThrows("bad field rejected", IllegalArgumentException.class,
                new Block() { public void run() { cal.getDisplayName(-1, Calendar.LONG, Locale.US); } });
    }

    public void testDisplayNameUnsupportedFieldIsNull() {
        assertNull("no names for HOUR", utc().getDisplayName(Calendar.HOUR, Calendar.LONG, Locale.US));
    }

    public void testDisplayNamesMapContainsJanuary() {
        Map<String, Integer> names = utc().getDisplayNames(Calendar.MONTH, Calendar.LONG, Locale.US);
        assertNotNull("month names present", names);
        assertEquals("January maps to JANUARY", Calendar.JANUARY, names.get("January").intValue());
    }

    public void testDisplayNamesAllStyles() {
        Map<String, Integer> names = utc().getDisplayNames(Calendar.MONTH, Calendar.ALL_STYLES, Locale.US);
        assertNotNull("month names present", names);
        assertTrue("short name present", names.containsKey("Jan"));
        assertTrue("long name present", names.containsKey("January"));
    }

    public void testDisplayNamesInvalidField() {
        final GregorianCalendar cal = utc();
        assertThrows("bad field rejected", IllegalArgumentException.class,
                new Block() { public void run() { cal.getDisplayNames(-1, Calendar.LONG, Locale.US); } });
    }

    public void testFieldConstants() {
        assertEquals("DATE is DAY_OF_MONTH", Calendar.DATE, Calendar.DAY_OF_MONTH);
        assertEquals("FIELD_COUNT", 17, Calendar.FIELD_COUNT);
    }

    public void testMonthConstants() {
        assertEquals("JANUARY", 0, Calendar.JANUARY);
        assertEquals("DECEMBER", 11, Calendar.DECEMBER);
    }

    public void testDayOfWeekConstants() {
        assertEquals("SUNDAY", 1, Calendar.SUNDAY);
        assertEquals("SATURDAY", 7, Calendar.SATURDAY);
    }

    public void testGregorianChangeDate() {
        assertEquals("default cutover", -12219292800000L,
                new GregorianCalendar().getGregorianChange().getTime());
    }

    public void testSetGregorianChangeAffectsEquals() {
        GregorianCalendar a = new GregorianCalendar(TimeZone.getTimeZone("GMT"), Locale.US);
        GregorianCalendar b = new GregorianCalendar(TimeZone.getTimeZone("GMT"), Locale.US);
        a.setTimeInMillis(0L);
        b.setTimeInMillis(0L);
        b.setGregorianChange(new Date(0L));
        assertFalse("different cutover is not equal", a.equals(b));
    }

    public void testGregorianCalendarConstructorFields() {
        GregorianCalendar cal = new GregorianCalendar(2000, Calendar.FEBRUARY, 29);
        assertEquals("year", 2000, cal.get(Calendar.YEAR));
        assertEquals("month", Calendar.FEBRUARY, cal.get(Calendar.MONTH));
        assertEquals("day", 29, cal.get(Calendar.DATE));
    }

    public void testGregorianCalendarConstructorWithTime() {
        GregorianCalendar cal = new GregorianCalendar(2000, Calendar.FEBRUARY, 29, 13, 45, 30);
        assertEquals("hour", 13, cal.get(Calendar.HOUR_OF_DAY));
        assertEquals("minute", 45, cal.get(Calendar.MINUTE));
        assertEquals("second", 30, cal.get(Calendar.SECOND));
    }

    public void testEraAd() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        assertEquals("AD era", GregorianCalendar.AD, cal.get(Calendar.ERA));
    }

    public void testEraBc() {
        GregorianCalendar cal = utc();
        cal.set(Calendar.ERA, GregorianCalendar.BC);
        cal.set(Calendar.YEAR, 100);
        assertEquals("BC era", GregorianCalendar.BC, cal.get(Calendar.ERA));
        assertEquals("BC year", 100, cal.get(Calendar.YEAR));
        assertTrue("BC time is negative", cal.getTimeInMillis() < 0L);
    }

    public void testGetTimeInMillisRecomputesAfterSet() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        long before = cal.getTimeInMillis();
        cal.set(Calendar.YEAR, 2001);
        assertTrue("time advances after YEAR change", cal.getTimeInMillis() > before);
    }

    public void testInsufficientInformationUsesEpochDefaults() {
        GregorianCalendar cal = utc();
        cal.set(Calendar.YEAR, 2000);
        assertEquals("defaults to January 1", 946684800000L, cal.getTimeInMillis());
    }

    public void testToStringMentionsLenient() {
        assertTrue("toString contains lenient", utc().toString().indexOf("lenient=") >= 0);
    }

    public void testIsSetAfterGet() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        cal.get(Calendar.DATE);
        assertTrue("DATE is set after get", cal.isSet(Calendar.DATE));
    }

    public void testIsSetFalseAfterClearField() {
        GregorianCalendar cal = utc();
        cal.set(2000, Calendar.JANUARY, 1);
        cal.get(Calendar.DATE);
        cal.clear(Calendar.DATE);
        assertFalse("DATE unset after clear", cal.isSet(Calendar.DATE));
    }
}
