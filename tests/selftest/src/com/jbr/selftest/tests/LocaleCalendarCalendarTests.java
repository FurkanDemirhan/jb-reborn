package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.util.Calendar;
import java.util.Currency;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TimeZone;

/**
 * Tests for the public API of java.util.Calendar and closely related
 * java.util value classes used by the LocaleCalendar area.
 */
public class LocaleCalendarCalendarTests {

    private static Calendar gmtCalendar() {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT"), Locale.US);
        c.clear();
        c.setFirstDayOfWeek(Calendar.SUNDAY);
        c.setMinimalDaysInFirstWeek(1);
        return c;
    }

    private static Calendar calendarAt(int year, int month, int day) {
        Calendar c = gmtCalendar();
        c.set(year, month, day);
        return c;
    }

    public void testMonthConstants() {
        assertEquals("JANUARY", 0, Calendar.JANUARY);
        assertEquals("FEBRUARY", 1, Calendar.FEBRUARY);
        assertEquals("MARCH", 2, Calendar.MARCH);
        assertEquals("APRIL", 3, Calendar.APRIL);
        assertEquals("MAY", 4, Calendar.MAY);
        assertEquals("JUNE", 5, Calendar.JUNE);
        assertEquals("JULY", 6, Calendar.JULY);
        assertEquals("AUGUST", 7, Calendar.AUGUST);
        assertEquals("SEPTEMBER", 8, Calendar.SEPTEMBER);
        assertEquals("OCTOBER", 9, Calendar.OCTOBER);
        assertEquals("NOVEMBER", 10, Calendar.NOVEMBER);
        assertEquals("DECEMBER", 11, Calendar.DECEMBER);
        assertEquals("UNDECIMBER", 12, Calendar.UNDECIMBER);
    }

    public void testDayOfWeekConstants() {
        assertEquals("SUNDAY", 1, Calendar.SUNDAY);
        assertEquals("MONDAY", 2, Calendar.MONDAY);
        assertEquals("TUESDAY", 3, Calendar.TUESDAY);
        assertEquals("WEDNESDAY", 4, Calendar.WEDNESDAY);
        assertEquals("THURSDAY", 5, Calendar.THURSDAY);
        assertEquals("FRIDAY", 6, Calendar.FRIDAY);
        assertEquals("SATURDAY", 7, Calendar.SATURDAY);
    }

    public void testFieldConstants() {
        assertEquals("ERA", 0, Calendar.ERA);
        assertEquals("YEAR", 1, Calendar.YEAR);
        assertEquals("MONTH", 2, Calendar.MONTH);
        assertEquals("WEEK_OF_YEAR", 3, Calendar.WEEK_OF_YEAR);
        assertEquals("WEEK_OF_MONTH", 4, Calendar.WEEK_OF_MONTH);
        assertEquals("DATE", 5, Calendar.DATE);
        assertEquals("DAY_OF_MONTH", 5, Calendar.DAY_OF_MONTH);
        assertEquals("DAY_OF_YEAR", 6, Calendar.DAY_OF_YEAR);
        assertEquals("DAY_OF_WEEK", 7, Calendar.DAY_OF_WEEK);
        assertEquals("DAY_OF_WEEK_IN_MONTH", 8, Calendar.DAY_OF_WEEK_IN_MONTH);
        assertEquals("AM_PM", 9, Calendar.AM_PM);
        assertEquals("HOUR", 10, Calendar.HOUR);
        assertEquals("HOUR_OF_DAY", 11, Calendar.HOUR_OF_DAY);
        assertEquals("MINUTE", 12, Calendar.MINUTE);
        assertEquals("SECOND", 13, Calendar.SECOND);
        assertEquals("MILLISECOND", 14, Calendar.MILLISECOND);
        assertEquals("ZONE_OFFSET", 15, Calendar.ZONE_OFFSET);
        assertEquals("DST_OFFSET", 16, Calendar.DST_OFFSET);
        assertEquals("FIELD_COUNT", 17, Calendar.FIELD_COUNT);
    }

    public void testAmPmConstants() {
        assertEquals("AM", 0, Calendar.AM);
        assertEquals("PM", 1, Calendar.PM);
    }

    public void testStyleConstants() {
        assertEquals("ALL_STYLES", 0, Calendar.ALL_STYLES);
        assertEquals("SHORT", 1, Calendar.SHORT);
        assertEquals("LONG", 2, Calendar.LONG);
    }

    public void testGetInstanceReturnsCalendar() {
        Calendar c = Calendar.getInstance();
        assertNotNull("getInstance", c);
        assertNotNull("getInstance timezone", c.getTimeZone());
    }

    public void testGetInstanceWithTimeZone() {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT+02:00"));
        assertEquals("getInstance(TimeZone) id", "GMT+02:00", c.getTimeZone().getID());
    }

    public void testGetInstanceWithTimeZoneAndLocale() {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("GMT+02:00"), Locale.US);
        assertEquals("getInstance(TimeZone, Locale) id", "GMT+02:00", c.getTimeZone().getID());
    }

    public void testGetAvailableCalendarTypesContainsGregory() {
        Set<String> types = Calendar.getAvailableCalendarTypes();
        assertNotNull("getAvailableCalendarTypes", types);
        assertTrue("contains gregory", types.contains("gregory"));
    }

    public void testGetCalendarTypeForGregorian() {
        assertEquals("GregorianCalendar type", "gregory", new GregorianCalendar().getCalendarType());
        assertEquals("Calendar.getInstance type", "gregory", Calendar.getInstance().getCalendarType());
    }

    public void testClearThenGetDefaultsToEpoch() {
        Calendar c = gmtCalendar();
        assertEquals("clear YEAR", 1970, c.get(Calendar.YEAR));
        assertEquals("clear MONTH", Calendar.JANUARY, c.get(Calendar.MONTH));
        assertEquals("clear DATE", 1, c.get(Calendar.DATE));
    }

    public void testSetAndGetYear() {
        Calendar c = gmtCalendar();
        c.set(Calendar.YEAR, 2000);
        assertEquals("YEAR after set", 2000, c.get(Calendar.YEAR));
    }

    public void testSetYearMonthDay() {
        Calendar c = calendarAt(2001, Calendar.FEBRUARY, 3);
        assertEquals("YEAR", 2001, c.get(Calendar.YEAR));
        assertEquals("MONTH", Calendar.FEBRUARY, c.get(Calendar.MONTH));
        assertEquals("DATE", 3, c.get(Calendar.DATE));
    }

    public void testSetSixFields() {
        Calendar c = gmtCalendar();
        c.set(2000, Calendar.JANUARY, 2, 3, 4, 5);
        assertEquals("YEAR", 2000, c.get(Calendar.YEAR));
        assertEquals("MONTH", Calendar.JANUARY, c.get(Calendar.MONTH));
        assertEquals("DATE", 2, c.get(Calendar.DATE));
        assertEquals("HOUR_OF_DAY", 3, c.get(Calendar.HOUR_OF_DAY));
        assertEquals("MINUTE", 4, c.get(Calendar.MINUTE));
        assertEquals("SECOND", 5, c.get(Calendar.SECOND));
    }

    public void testDateAndDayOfMonthAlias() {
        Calendar c = gmtCalendar();
        c.set(Calendar.DAY_OF_MONTH, 9);
        assertEquals("DATE reads DAY_OF_MONTH", 9, c.get(Calendar.DATE));
        c.set(Calendar.DATE, 10);
        assertEquals("DAY_OF_MONTH reads DATE", 10, c.get(Calendar.DAY_OF_MONTH));
    }

    public void testClearFieldUnsets() {
        Calendar c = gmtCalendar();
        c.set(Calendar.YEAR, 2000);
        c.clear(Calendar.YEAR);
        assertFalse("YEAR unset after clear", c.isSet(Calendar.YEAR));
    }

    public void testIsSetAfterSet() {
        Calendar c = gmtCalendar();
        assertFalse("YEAR initially unset", c.isSet(Calendar.YEAR));
        c.set(Calendar.YEAR, 2000);
        assertTrue("YEAR set after set", c.isSet(Calendar.YEAR));
    }

    public void testGetInvalidFieldThrows() {
        try {
            gmtCalendar().get(Calendar.FIELD_COUNT);
            fail("get(FIELD_COUNT) should throw");
        } catch (ArrayIndexOutOfBoundsException expected) {
            // expected
        }
    }

    public void testSetTimeInMillisEpochGmt() {
        Calendar c = gmtCalendar();
        c.setTimeInMillis(0L);
        assertEquals("epoch YEAR", 1970, c.get(Calendar.YEAR));
        assertEquals("epoch MONTH", Calendar.JANUARY, c.get(Calendar.MONTH));
        assertEquals("epoch DATE", 1, c.get(Calendar.DATE));
        assertEquals("epoch HOUR_OF_DAY", 0, c.get(Calendar.HOUR_OF_DAY));
    }

    public void testSetTimeDate() {
        Calendar c = gmtCalendar();
        c.setTime(new Date(0L));
        assertEquals("setTime YEAR", 1970, c.get(Calendar.YEAR));
        assertEquals("setTime millis", 0L, c.getTimeInMillis());
    }

    public void testGetTimeReturnsDate() {
        Calendar c = gmtCalendar();
        c.setTimeInMillis(123456789L);
        assertEquals("getTime millis", 123456789L, c.getTime().getTime());
    }

    public void testSetTimeInMillisRecomputesFields() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 1);
        c.setTimeInMillis(0L);
        assertEquals("YEAR after reset", 1970, c.get(Calendar.YEAR));
    }

    public void testGetTimeZoneNotNull() {
        assertNotNull("default timezone", Calendar.getInstance().getTimeZone());
    }

    public void testSetTimeZone() {
        Calendar c = gmtCalendar();
        TimeZone zone = TimeZone.getTimeZone("GMT+03:00");
        c.setTimeZone(zone);
        assertEquals("timezone id", "GMT+03:00", c.getTimeZone().getID());
    }

    public void testSetTimeZoneChangesFields() {
        Calendar c = gmtCalendar();
        c.setTimeInMillis(0L);
        c.setTimeZone(TimeZone.getTimeZone("GMT+01:00"));
        assertEquals("hour in GMT+01:00", 1, c.get(Calendar.HOUR_OF_DAY));
    }

    public void testGetTimeInMillisAfterSetFields() {
        Calendar c = gmtCalendar();
        c.set(2000, Calendar.JANUARY, 1, 0, 0, 0);
        assertEquals("2000-01-01 GMT", 946684800000L, c.getTimeInMillis());
    }

    public void testAddDayAcrossMonth() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 31);
        c.add(Calendar.DAY_OF_MONTH, 1);
        assertEquals("month after add day", Calendar.FEBRUARY, c.get(Calendar.MONTH));
        assertEquals("date after add day", 1, c.get(Calendar.DATE));
    }

    public void testAddMonthClampsLeapYear() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 31);
        c.add(Calendar.MONTH, 1);
        assertEquals("leap month", Calendar.FEBRUARY, c.get(Calendar.MONTH));
        assertEquals("leap date", 29, c.get(Calendar.DATE));
    }

    public void testAddMonthClampsNonLeapYear() {
        Calendar c = calendarAt(2001, Calendar.JANUARY, 31);
        c.add(Calendar.MONTH, 1);
        assertEquals("non-leap month", Calendar.FEBRUARY, c.get(Calendar.MONTH));
        assertEquals("non-leap date", 28, c.get(Calendar.DATE));
    }

    public void testAddYearFromLeapDay() {
        Calendar c = calendarAt(2000, Calendar.FEBRUARY, 29);
        c.add(Calendar.YEAR, 1);
        assertEquals("year", 2001, c.get(Calendar.YEAR));
        assertEquals("date", 28, c.get(Calendar.DATE));
    }

    public void testAddNegativeDay() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 2);
        c.add(Calendar.DAY_OF_MONTH, -1);
        assertEquals("date after negative add", 1, c.get(Calendar.DATE));
    }

    public void testAddZoneOffsetThrows() {
        try {
            gmtCalendar().add(Calendar.ZONE_OFFSET, 1);
            fail("add(ZONE_OFFSET) should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testAddDstOffsetThrows() {
        try {
            gmtCalendar().add(Calendar.DST_OFFSET, 1);
            fail("add(DST_OFFSET) should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testRollMonthKeepsYear() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 31);
        c.roll(Calendar.MONTH, 1);
        assertEquals("roll year", 2000, c.get(Calendar.YEAR));
        assertEquals("roll month", Calendar.FEBRUARY, c.get(Calendar.MONTH));
        assertEquals("roll date", 29, c.get(Calendar.DATE));
    }

    public void testRollDayOfMonthWrapsWithinMonth() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 31);
        c.roll(Calendar.DAY_OF_MONTH, 1);
        assertEquals("roll month stays", Calendar.JANUARY, c.get(Calendar.MONTH));
        assertEquals("roll date wraps", 1, c.get(Calendar.DATE));
    }

    public void testAfterAndBefore() {
        Calendar a = calendarAt(2000, Calendar.JANUARY, 1);
        Calendar b = calendarAt(2000, Calendar.JANUARY, 2);
        assertTrue("Jan1 before Jan2", a.before(b));
        assertFalse("Jan1 after Jan2", a.after(b));
        assertTrue("Jan2 after Jan1", b.after(a));
    }

    public void testCompareTo() {
        Calendar a = calendarAt(2000, Calendar.JANUARY, 1);
        Calendar b = calendarAt(2000, Calendar.JANUARY, 2);
        assertEquals("earlier compareTo", -1, a.compareTo(b));
        assertEquals("later compareTo", 1, b.compareTo(a));
        assertEquals("equal compareTo", 0, a.compareTo((Calendar) a.clone()));
    }

    public void testCompareToNullThrows() {
        try {
            gmtCalendar().compareTo(null);
            fail("compareTo(null) should throw");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testEqualsSameCalendar() {
        Calendar a = calendarAt(2000, Calendar.JANUARY, 1);
        Calendar b = calendarAt(2000, Calendar.JANUARY, 1);
        assertTrue("equal calendars", a.equals(b));
    }

    public void testEqualsDifferentTime() {
        Calendar a = calendarAt(2000, Calendar.JANUARY, 1);
        Calendar b = calendarAt(2000, Calendar.JANUARY, 2);
        assertFalse("different times", a.equals(b));
    }

    public void testEqualsNonCalendarFalse() {
        assertFalse("non-calendar", gmtCalendar().equals("not a calendar"));
    }

    public void testHashCodeConsistentWithEquals() {
        Calendar a = calendarAt(2000, Calendar.JANUARY, 1);
        Calendar b = calendarAt(2000, Calendar.JANUARY, 1);
        assertEquals("equal hash", a.hashCode(), b.hashCode());
    }

    public void testCloneEqualsOriginal() {
        Calendar a = calendarAt(2000, Calendar.JANUARY, 1);
        Calendar clone = (Calendar) a.clone();
        assertTrue("clone equals", a.equals(clone));
    }

    public void testCloneIndependent() {
        Calendar a = calendarAt(2000, Calendar.JANUARY, 1);
        Calendar clone = (Calendar) a.clone();
        clone.set(Calendar.YEAR, 1999);
        assertEquals("original unchanged", 2000, a.get(Calendar.YEAR));
        assertEquals("clone changed", 1999, clone.get(Calendar.YEAR));
    }

    public void testActualMaximumDayOfMonthLeap() {
        Calendar c = calendarAt(2000, Calendar.FEBRUARY, 1);
        assertEquals("Feb 2000 max", 29, c.getActualMaximum(Calendar.DAY_OF_MONTH));
    }

    public void testActualMaximumDayOfMonthNonLeap() {
        Calendar c = calendarAt(2001, Calendar.FEBRUARY, 1);
        assertEquals("Feb 2001 max", 28, c.getActualMaximum(Calendar.DAY_OF_MONTH));
    }

    public void testActualMaximumDayOfYearLeap() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 1);
        assertEquals("leap day of year max", 366, c.getActualMaximum(Calendar.DAY_OF_YEAR));
    }

    public void testActualMinimumDayOfMonth() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 15);
        assertEquals("day of month min", 1, c.getActualMinimum(Calendar.DAY_OF_MONTH));
    }

    public void testMaximumAndMinimumDayOfMonth() {
        Calendar c = gmtCalendar();
        assertEquals("maximum day", 31, c.getMaximum(Calendar.DAY_OF_MONTH));
        assertEquals("minimum day", 1, c.getMinimum(Calendar.DAY_OF_MONTH));
    }

    public void testLeastMaximumDayOfMonth() {
        assertEquals("least maximum day", 28, gmtCalendar().getLeastMaximum(Calendar.DAY_OF_MONTH));
    }

    public void testGreatestMinimumDayOfMonth() {
        assertEquals("greatest minimum day", 1, gmtCalendar().getGreatestMinimum(Calendar.DAY_OF_MONTH));
    }

    public void testFirstDayOfWeekSetGet() {
        Calendar c = gmtCalendar();
        c.setFirstDayOfWeek(Calendar.MONDAY);
        assertEquals("first day", Calendar.MONDAY, c.getFirstDayOfWeek());
    }

    public void testMinimalDaysInFirstWeekSetGet() {
        Calendar c = gmtCalendar();
        c.setMinimalDaysInFirstWeek(4);
        assertEquals("minimal days", 4, c.getMinimalDaysInFirstWeek());
    }

    public void testWeekOfMonthForJan31() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 31);
        c.setFirstDayOfWeek(Calendar.SUNDAY);
        c.setMinimalDaysInFirstWeek(1);
        assertEquals("week of month Jan 31", 6, c.get(Calendar.WEEK_OF_MONTH));
    }

    public void testWeekOfYearForJan1() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 1);
        c.setFirstDayOfWeek(Calendar.SUNDAY);
        c.setMinimalDaysInFirstWeek(1);
        assertEquals("week of year Jan 1", 1, c.get(Calendar.WEEK_OF_YEAR));
    }

    public void testLenientDefaultTrue() {
        assertTrue("default lenient", gmtCalendar().isLenient());
    }

    public void testSetLenientFalse() {
        Calendar c = gmtCalendar();
        c.setLenient(false);
        assertFalse("lenient false", c.isLenient());
    }

    public void testLenientNormalizesInvalidDate() {
        Calendar c = calendarAt(2001, Calendar.FEBRUARY, 30);
        c.getTimeInMillis();
        assertEquals("normalized month", Calendar.MARCH, c.get(Calendar.MONTH));
        assertEquals("normalized date", 2, c.get(Calendar.DATE));
    }

    public void testNonLenientInvalidDateThrows() {
        Calendar c = calendarAt(2001, Calendar.FEBRUARY, 30);
        c.setLenient(false);
        try {
            c.getTimeInMillis();
            fail("non-lenient invalid date should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDisplayNameMonthLong() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 1);
        assertEquals("January", "January", c.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.US));
    }

    public void testDisplayNameDayOfWeek() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 2);
        assertEquals("Sunday", "Sunday", c.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.US));
    }

    public void testDisplayNameAmPm() {
        Calendar c = gmtCalendar();
        c.set(Calendar.HOUR_OF_DAY, 13);
        assertEquals("PM", "PM", c.getDisplayName(Calendar.AM_PM, Calendar.LONG, Locale.US));
    }

    public void testDisplayNameForUnsupportedFieldNull() {
        assertNull("YEAR has no display name", gmtCalendar().getDisplayName(Calendar.YEAR, Calendar.LONG, Locale.US));
    }

    public void testDisplayNameInvalidFieldThrows() {
        try {
            gmtCalendar().getDisplayName(-1, Calendar.LONG, Locale.US);
            fail("bad field should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDisplayNameInvalidStyleThrows() {
        try {
            gmtCalendar().getDisplayName(Calendar.MONTH, 99, Locale.US);
            fail("bad style should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDisplayNameNullLocaleThrows() {
        try {
            gmtCalendar().getDisplayName(Calendar.MONTH, Calendar.LONG, null);
            fail("null locale should throw");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testDisplayNamesMonthAllStyles() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 1);
        Map<String, Integer> names = c.getDisplayNames(Calendar.MONTH, Calendar.ALL_STYLES, Locale.US);
        assertNotNull("month names", names);
        assertEquals("January", Calendar.JANUARY, names.get("January").intValue());
        assertEquals("Jan", Calendar.JANUARY, names.get("Jan").intValue());
    }

    public void testDisplayNamesDayOfWeekLong() {
        Map<String, Integer> names = gmtCalendar().getDisplayNames(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.US);
        assertNotNull("day names", names);
        assertEquals("Sunday", Calendar.SUNDAY, names.get("Sunday").intValue());
    }

    public void testDisplayNamesUnsupportedFieldNull() {
        assertNull("YEAR names", gmtCalendar().getDisplayNames(Calendar.YEAR, Calendar.ALL_STYLES, Locale.US));
    }

    public void testDisplayNamesInvalidStyleThrows() {
        try {
            gmtCalendar().getDisplayNames(Calendar.MONTH, 99, Locale.US);
            fail("bad style should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDisplayNamesNullLocaleThrows() {
        try {
            gmtCalendar().getDisplayNames(Calendar.MONTH, Calendar.LONG, null);
            fail("null locale should throw");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testToStringContainsFields() {
        Calendar c = calendarAt(2000, Calendar.JANUARY, 1);
        String s = c.toString();
        assertTrue("contains lenient", s.contains("lenient="));
        assertTrue("contains YEAR", s.contains("YEAR="));
        assertTrue("contains MONTH", s.contains("MONTH="));
    }

    public void testLocaleForLanguageTag() {
        Locale l = Locale.forLanguageTag("en-US");
        assertEquals("language", "en", l.getLanguage());
        assertEquals("country", "US", l.getCountry());
    }

    public void testLocaleBuilder() {
        Locale l = new Locale.Builder().setLanguage("fr").setRegion("CA").build();
        assertEquals("builder language", "fr", l.getLanguage());
        assertEquals("builder country", "CA", l.getCountry());
    }

    public void testLocaleHasAndStripExtensions() {
        Locale l = Locale.forLanguageTag("en-US-u-ca-gregory");
        assertTrue("has extensions", l.hasExtensions());
        Locale stripped = l.stripExtensions();
        assertFalse("extensions stripped", stripped.hasExtensions());
        assertEquals("stripped language", "en", stripped.getLanguage());
        assertEquals("stripped country", "US", stripped.getCountry());
    }

    public void testCurrencyNumericCodeUsd() {
        assertEquals("USD numeric", 840, Currency.getInstance("USD").getNumericCode());
    }

    public void testCurrencyNumericCodeEur() {
        assertEquals("EUR numeric", 978, Currency.getInstance("EUR").getNumericCode());
    }

    public void testCurrencyNumericCodeJpy() {
        assertEquals("JPY numeric", 392, Currency.getInstance("JPY").getNumericCode());
    }

    public void testCurrencyDefaultFractionDigits() {
        assertEquals("USD fraction", 2, Currency.getInstance("USD").getDefaultFractionDigits());
        assertEquals("JPY fraction", 0, Currency.getInstance("JPY").getDefaultFractionDigits());
    }

    public void testCurrencyInvalidCodeThrows() {
        try {
            Currency.getInstance("ZZZ");
            fail("invalid currency should throw");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testObjectsEquals() {
        assertTrue("null equals null", Objects.equals(null, null));
        assertTrue("same string", Objects.equals("a", "a"));
        assertFalse("different", Objects.equals("a", "b"));
    }

    public void testObjectsHashCode() {
        assertEquals("null hash", 0, Objects.hashCode(null));
        assertEquals("string hash", "a".hashCode(), Objects.hashCode("a"));
    }

    public void testObjectsRequireNonNull() {
        Object o = new Object();
        assertSame("returns same object", o, Objects.requireNonNull(o));
        try {
            Objects.requireNonNull(null);
            fail("requireNonNull(null) should throw");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testObjectsToStringDefault() {
        assertEquals("null default", "fallback", Objects.toString(null, "fallback"));
        assertEquals("non-null", "x", Objects.toString("x", "fallback"));
    }

    public void testOptionalOfAndGet() {
        Optional<String> o = Optional.of("x");
        assertTrue("present", o.isPresent());
        assertEquals("get", "x", o.get());
    }

    public void testOptionalOfNullable() {
        assertEquals("value", "x", Optional.ofNullable("x").get());
        assertFalse("null absent", Optional.ofNullable(null).isPresent());
    }

    public void testOptionalMap() {
        assertEquals("mapped", "xy", Optional.of("x").map(s -> s + "y").get());
    }

    public void testOptionalFilter() {
        assertEquals("kept", "x", Optional.of("x").filter(s -> s.length() == 1).get());
        assertFalse("filtered out", Optional.of("x").filter(s -> s.isEmpty()).isPresent());
    }

    public void testOptionalOfNullThrows() {
        try {
            Optional.of(null);
            fail("Optional.of(null) should throw");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testOptionalEmptyGetThrows() {
        try {
            Optional.empty().get();
            fail("Optional.empty().get() should throw");
        } catch (NoSuchElementException expected) {
            // expected
        }
    }
}
