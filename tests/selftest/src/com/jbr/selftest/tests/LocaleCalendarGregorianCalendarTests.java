package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

public class LocaleCalendarGregorianCalendarTests {

    private static GregorianCalendar gmt() {
        return new GregorianCalendar(TimeZone.getTimeZone("GMT"), Locale.US);
    }

    private static GregorianCalendar date(int year, int month, int day) {
        GregorianCalendar c = gmt();
        c.clear();
        c.set(year, month, day);
        return c;
    }

    private static GregorianCalendar dateTime(int year, int month, int day,
            int hour, int minute, int second) {
        GregorianCalendar c = date(year, month, day);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, second);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    private static GregorianCalendar weekCalendar(int year, int month, int day,
            int firstDay, int minimalDays) {
        GregorianCalendar c = date(year, month, day);
        c.setFirstDayOfWeek(firstDay);
        c.setMinimalDaysInFirstWeek(minimalDays);
        return c;
    }

    private static void assertDate(String msg, GregorianCalendar c,
            int year, int month, int day) {
        assertEquals(msg + " year", year, c.get(Calendar.YEAR));
        assertEquals(msg + " month", month, c.get(Calendar.MONTH));
        assertEquals(msg + " day", day, c.get(Calendar.DATE));
    }

    private static void assertTime(String msg, GregorianCalendar c,
            int hour, int minute, int second) {
        assertEquals(msg + " hour", hour, c.get(Calendar.HOUR_OF_DAY));
        assertEquals(msg + " minute", minute, c.get(Calendar.MINUTE));
        assertEquals(msg + " second", second, c.get(Calendar.SECOND));
    }

    private static void expectIllegalArgument(String msg, Runnable action) {
        try {
            action.run();
            fail(msg);
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    // constants and constructors

    public void testBcAndAdConstants() {
        assertEquals("BC", 0, GregorianCalendar.BC);
        assertEquals("AD", 1, GregorianCalendar.AD);
    }





    public void testConstructorYearMonthDay() {
        GregorianCalendar c = new GregorianCalendar(2020, Calendar.FEBRUARY, 29);
        assertEquals("year", 2020, c.get(Calendar.YEAR));
        assertEquals("month", Calendar.FEBRUARY, c.get(Calendar.MONTH));
        assertEquals("day", 29, c.get(Calendar.DATE));
    }

    public void testConstructorWithHourAndMinute() {
        GregorianCalendar c = new GregorianCalendar(
                2020, Calendar.MARCH, 14, 15, 9);
        assertEquals("hour", 15, c.get(Calendar.HOUR_OF_DAY));
        assertEquals("minute", 9, c.get(Calendar.MINUTE));
    }

    public void testConstructorWithSecond() {
        GregorianCalendar c = new GregorianCalendar(
                2020, Calendar.MARCH, 14, 15, 9, 26);
        assertTime("constructor time", c, 15, 9, 26);
    }

    // leap years

    public void testIsLeapYearDivisibleByFour() {
        assertTrue("2004 is leap", gmt().isLeapYear(2004));
    }

    public void testIsLeapYearCenturyNotLeap() {
        assertFalse("1900 is not leap", gmt().isLeapYear(1900));
    }

    public void testIsLeapYearDivisibleByFourHundred() {
        assertTrue("2000 is leap", gmt().isLeapYear(2000));
    }

    public void testIsLeapYearNonLeap() {
        assertFalse("2001 is not leap", gmt().isLeapYear(2001));
    }

    public void testIsLeapYearBeforeCutoverUsesJulianRule() {
        assertTrue("1500 is Julian leap", gmt().isLeapYear(1500));
    }

    public void testIsLeapYearSixteenHundred() {
        assertTrue("1600 is leap", gmt().isLeapYear(1600));
    }

    public void testIsLeapYearSeventeenHundred() {
        assertFalse("1700 is not leap", gmt().isLeapYear(1700));
    }

    public void testIsLeapYearFollowsGregorianChange() {
        GregorianCalendar c = gmt();
        c.setGregorianChange(new Date(0));
        assertTrue("1900 is Julian leap after cutover change", c.isLeapYear(1900));
    }

    // Gregorian cutover

    public void testDefaultGregorianChangeIsInAd1582() {
        GregorianCalendar c = gmt();
        Date change = c.getGregorianChange();
        assertNotNull("cutover date", change);
        c.setTime(change);
        assertEquals("cutover year", 1582, c.get(Calendar.YEAR));
        assertEquals("cutover era", GregorianCalendar.AD, c.get(Calendar.ERA));
    }

    public void testSetGregorianChangeUpdatesCutover() {
        GregorianCalendar c = gmt();
        c.setGregorianChange(new Date(0));
        assertEquals("cutover", 0L, c.getGregorianChange().getTime());
    }

    public void testSetGregorianChangeCanMakeDateJulian() {
        GregorianCalendar c = date(1900, Calendar.FEBRUARY, 28);
        c.setGregorianChange(new Date(0));
        c.set(1900, Calendar.FEBRUARY, 28);
        assertEquals("1900 leap under Julian cutover", 29,
                c.getActualMaximum(Calendar.DATE));
    }

    // equals, hashCode, clone

    public void testEqualsSameFields() {
        assertEquals("same date", date(2020, Calendar.JANUARY, 1),
                date(2020, Calendar.JANUARY, 1));
    }

    public void testEqualsDifferentDate() {
        assertFalse("different date", date(2020, Calendar.JANUARY, 1)
                .equals(date(2020, Calendar.JANUARY, 2)));
    }

    public void testEqualsDifferentGregorianChange() {
        GregorianCalendar a = date(2020, Calendar.JANUARY, 1);
        GregorianCalendar b = date(2020, Calendar.JANUARY, 1);
        b.setGregorianChange(new Date(0));
        assertFalse("different cutover", a.equals(b));
    }

    public void testEqualsNullAndOtherType() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        assertFalse("null", c.equals(null));
        assertFalse("other type", c.equals("2020-01-01"));
    }

    public void testHashCodeEqualForEqualCalendars() {
        GregorianCalendar a = date(2020, Calendar.JANUARY, 1);
        GregorianCalendar b = date(2020, Calendar.JANUARY, 1);
        assertEquals("equal calendars hash", a.hashCode(), b.hashCode());
    }

    public void testCloneIsIndependent() {
        GregorianCalendar original = date(2020, Calendar.JANUARY, 1);
        GregorianCalendar copy = (GregorianCalendar) original.clone();
        assertEquals("clone equal", original, copy);
        copy.add(Calendar.DATE, 1);
        assertFalse("clone changed", original.equals(copy));
        assertDate("original unchanged", original, 2020, Calendar.JANUARY, 1);
    }

    public void testClonePreservesGregorianChange() {
        GregorianCalendar original = date(2020, Calendar.JANUARY, 1);
        original.setGregorianChange(new Date(0));
        GregorianCalendar copy = (GregorianCalendar) original.clone();
        assertEquals("clone cutover", 0L, copy.getGregorianChange().getTime());
    }

    // limits

    public void testGetMaximumDateIs31() {
        assertEquals("DATE max", 31, gmt().getMaximum(Calendar.DATE));
    }

    public void testGetMaximumMonthIs11() {
        assertEquals("MONTH max", 11, gmt().getMaximum(Calendar.MONTH));
    }

    public void testGetMaximumYearIsLarge() {
        assertEquals("YEAR max", 292278994, gmt().getMaximum(Calendar.YEAR));
    }

    public void testGetMinimumDateIs1() {
        assertEquals("DATE min", 1, gmt().getMinimum(Calendar.DATE));
    }

    public void testGetMinimumMonthIs0() {
        assertEquals("MONTH min", 0, gmt().getMinimum(Calendar.MONTH));
    }

    public void testGetMinimumZoneOffset() {
        assertEquals("ZONE_OFFSET min", -13 * 3600 * 1000,
                gmt().getMinimum(Calendar.ZONE_OFFSET));
    }

    public void testGetLeastMaximumDateIs28() {
        assertEquals("DATE least max", 28,
                gmt().getLeastMaximum(Calendar.DATE));
    }

    public void testGetLeastMaximumWeekOfYearIs50() {
        assertEquals("WEEK_OF_YEAR least max", 50,
                gmt().getLeastMaximum(Calendar.WEEK_OF_YEAR));
    }

    public void testGetGreatestMinimumMatchesMinimum() {
        GregorianCalendar c = gmt();
        int[] fields = { Calendar.ERA, Calendar.YEAR, Calendar.MONTH,
                Calendar.DATE, Calendar.DAY_OF_YEAR, Calendar.HOUR_OF_DAY,
                Calendar.AM_PM };
        for (int field : fields) {
            assertEquals("greatest minimum " + field,
                    c.getMinimum(field), c.getGreatestMinimum(field));
        }
    }

    public void testGetActualMinimumMatchesMinimum() {
        GregorianCalendar c = gmt();
        int[] fields = { Calendar.ERA, Calendar.YEAR, Calendar.MONTH,
                Calendar.DATE, Calendar.DAY_OF_YEAR, Calendar.HOUR_OF_DAY,
                Calendar.AM_PM };
        for (int field : fields) {
            assertEquals("actual minimum " + field,
                    c.getMinimum(field), c.getActualMinimum(field));
        }
    }

    // actual maximum

    public void testActualMaximumDateJanuary() {
        assertEquals("January days", 31,
                date(2020, Calendar.JANUARY, 1).getActualMaximum(Calendar.DATE));
    }

    public void testActualMaximumDateFebruaryNonLeap() {
        assertEquals("February 2021 days", 28,
                date(2021, Calendar.FEBRUARY, 1).getActualMaximum(Calendar.DATE));
    }

    public void testActualMaximumDateFebruaryLeap() {
        assertEquals("February 2020 days", 29,
                date(2020, Calendar.FEBRUARY, 1).getActualMaximum(Calendar.DATE));
    }

    public void testActualMaximumDateApril() {
        assertEquals("April days", 30,
                date(2020, Calendar.APRIL, 1).getActualMaximum(Calendar.DATE));
    }

    public void testActualMaximumDayOfYearLeap() {
        assertEquals("leap day of year", 366,
                date(2020, Calendar.JANUARY, 1).getActualMaximum(
                        Calendar.DAY_OF_YEAR));
    }

    public void testActualMaximumDayOfYearNonLeap() {
        assertEquals("non-leap day of year", 365,
                date(2021, Calendar.JANUARY, 1).getActualMaximum(
                        Calendar.DAY_OF_YEAR));
    }

    public void testActualMaximumDayOfWeekInMonth() {
        assertEquals("January 2020 week-in-month", 5,
                date(2020, Calendar.JANUARY, 1).getActualMaximum(
                        Calendar.DAY_OF_WEEK_IN_MONTH));
    }

    // week fields

    public void testDayOfWeekKnownDate() {
        assertEquals("2020-01-01 weekday", Calendar.WEDNESDAY,
                date(2020, Calendar.JANUARY, 1).get(Calendar.DAY_OF_WEEK));
    }

    public void testDayOfYearLeapYearEnd() {
        assertEquals("2020-12-31 day of year", 366,
                date(2020, Calendar.DECEMBER, 31).get(Calendar.DAY_OF_YEAR));
    }

    public void testWeekOfYearIsoExample() {
        assertEquals("ISO week of 1998-01-01", 1,
                weekCalendar(1998, Calendar.JANUARY, 1, Calendar.MONDAY, 4)
                        .get(Calendar.WEEK_OF_YEAR));
    }

    public void testWeekOfYearSundayExample() {
        assertEquals("Sunday week of 1998-01-01", 53,
                weekCalendar(1998, Calendar.JANUARY, 1, Calendar.SUNDAY, 4)
                        .get(Calendar.WEEK_OF_YEAR));
    }

    public void testWeekOfYearFirstSundayWeek() {
        assertEquals("Sunday week of 1998-01-04", 1,
                weekCalendar(1998, Calendar.JANUARY, 4, Calendar.SUNDAY, 4)
                        .get(Calendar.WEEK_OF_YEAR));
    }

    public void testWeekOfMonthBeforeWeekOne() {
        assertEquals("week-of-month 1998-01-01", 0,
                weekCalendar(1998, Calendar.JANUARY, 1, Calendar.SUNDAY, 4)
                        .get(Calendar.WEEK_OF_MONTH));
    }

    public void testWeekOfMonthFirstWeek() {
        assertEquals("week-of-month 1998-01-04", 1,
                weekCalendar(1998, Calendar.JANUARY, 4, Calendar.SUNDAY, 4)
                        .get(Calendar.WEEK_OF_MONTH));
    }

    public void testWeekOfMonthMinimalDaysThree() {
        assertEquals("week-of-month with 3 minimal days", 1,
                weekCalendar(1998, Calendar.JANUARY, 1, Calendar.SUNDAY, 3)
                        .get(Calendar.WEEK_OF_MONTH));
    }

    public void testActualMaximumWeekOfYear1998() {
        assertEquals("1998 ISO weeks", 53,
                weekCalendar(1998, Calendar.JANUARY, 1, Calendar.MONDAY, 4)
                        .getActualMaximum(Calendar.WEEK_OF_YEAR));
    }

    // add

    public void testAddDateWithinMonth() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        c.add(Calendar.DATE, 1);
        assertDate("add one date", c, 2020, Calendar.JANUARY, 2);
    }

    public void testAddDateAcrossMonth() {
        GregorianCalendar c = date(2021, Calendar.JANUARY, 31);
        c.add(Calendar.DATE, 1);
        assertDate("add across month", c, 2021, Calendar.FEBRUARY, 1);
    }

    public void testAddMonthClampsNonLeap() {
        GregorianCalendar c = date(2021, Calendar.JANUARY, 31);
        c.add(Calendar.MONTH, 1);
        assertDate("clamp to February 2021", c, 2021, Calendar.FEBRUARY, 28);
    }

    public void testAddMonthClampsLeap() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 31);
        c.add(Calendar.MONTH, 1);
        assertDate("clamp to February 2020", c, 2020, Calendar.FEBRUARY, 29);
    }

    public void testAddMonthAcrossYear() {
        GregorianCalendar c = date(2020, Calendar.DECEMBER, 15);
        c.add(Calendar.MONTH, 1);
        assertDate("December plus month", c, 2021, Calendar.JANUARY, 15);
    }

    public void testAddManyMonths() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 15);
        c.add(Calendar.MONTH, 13);
        assertDate("thirteen months", c, 2021, Calendar.FEBRUARY, 15);
    }

    public void testAddNegativeMonth() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 15);
        c.add(Calendar.MONTH, -1);
        assertDate("minus one month", c, 2019, Calendar.DECEMBER, 15);
    }

    public void testAddYearClampsLeapDay() {
        GregorianCalendar c = date(2020, Calendar.FEBRUARY, 29);
        c.add(Calendar.YEAR, 1);
        assertDate("leap day plus year", c, 2021, Calendar.FEBRUARY, 28);
    }

    public void testAddHourAcrossDay() {
        GregorianCalendar c = dateTime(2020, Calendar.JANUARY, 1, 23, 30, 0);
        c.add(Calendar.HOUR_OF_DAY, 1);
        assertDate("hour across day", c, 2020, Calendar.JANUARY, 2);
        assertTime("hour across day", c, 0, 30, 0);
    }

    public void testAddMinute() {
        GregorianCalendar c = dateTime(2020, Calendar.JANUARY, 1, 10, 59, 0);
        c.add(Calendar.MINUTE, 1);
        assertTime("add minute", c, 11, 0, 0);
    }

    public void testAddSecond() {
        GregorianCalendar c = dateTime(2020, Calendar.JANUARY, 1, 10, 0, 59);
        c.add(Calendar.SECOND, 1);
        assertTime("add second", c, 10, 1, 0);
    }

    public void testAddMillisecond() {
        GregorianCalendar c = dateTime(2020, Calendar.JANUARY, 1, 10, 0, 0);
        c.set(Calendar.MILLISECOND, 999);
        c.add(Calendar.MILLISECOND, 1);
        assertTime("add millisecond", c, 10, 0, 1);
        assertEquals("millisecond reset", 0, c.get(Calendar.MILLISECOND));
    }

    public void testAddAmPm() {
        GregorianCalendar c = dateTime(2020, Calendar.JANUARY, 1, 11, 0, 0);
        c.add(Calendar.AM_PM, 1);
        assertEquals("AM to PM hour", 23, c.get(Calendar.HOUR_OF_DAY));
    }

    public void testAddWeekOfYear() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        c.add(Calendar.WEEK_OF_YEAR, 1);
        assertDate("add week", c, 2020, Calendar.JANUARY, 8);
    }

    public void testAddDayOfWeek() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        c.add(Calendar.DAY_OF_WEEK, 1);
        assertDate("add weekday", c, 2020, Calendar.JANUARY, 2);
    }

    public void testAddEra() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        c.add(Calendar.ERA, -1);
        assertEquals("AD to BC", GregorianCalendar.BC, c.get(Calendar.ERA));
        c.add(Calendar.ERA, 1);
        assertEquals("BC to AD", GregorianCalendar.AD, c.get(Calendar.ERA));
    }

    public void testAddZeroNoChange() {
        GregorianCalendar c = dateTime(2020, Calendar.JANUARY, 1, 10, 20, 30);
        long before = c.getTimeInMillis();
        c.add(Calendar.DATE, 0);
        assertEquals("add zero", before, c.getTimeInMillis());
    }

    public void testAddInvalidFieldThrows() {
        final GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        expectIllegalArgument("add ZONE_OFFSET", new Runnable() {
            public void run() {
                c.add(Calendar.ZONE_OFFSET, 1);
            }
        });
    }

    public void testAddDstOffsetThrows() {
        final GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        expectIllegalArgument("add DST_OFFSET", new Runnable() {
            public void run() {
                c.add(Calendar.DST_OFFSET, 1);
            }
        });
    }

    // roll

    public void testRollDateForwardWraps() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 31);
        c.roll(Calendar.DATE, 1);
        assertDate("roll date forward", c, 2020, Calendar.JANUARY, 1);
    }

    public void testRollDateBackwardWraps() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        c.roll(Calendar.DATE, -1);
        assertDate("roll date backward", c, 2020, Calendar.JANUARY, 31);
    }

    public void testRollMonthForwardWrapsYear() {
        GregorianCalendar c = date(2020, Calendar.DECEMBER, 15);
        c.roll(Calendar.MONTH, 1);
        assertDate("roll December", c, 2020, Calendar.JANUARY, 15);
    }

    public void testRollMonthBackwardWrapsYear() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 15);
        c.roll(Calendar.MONTH, -1);
        assertDate("roll January back", c, 2020, Calendar.DECEMBER, 15);
    }

    public void testRollMonthClampsDate() {
        GregorianCalendar c = date(2021, Calendar.JANUARY, 31);
        c.roll(Calendar.MONTH, 1);
        assertDate("roll month clamps", c, 2021, Calendar.FEBRUARY, 28);
    }

    public void testRollHourOfDayWraps() {
        GregorianCalendar c = dateTime(2020, Calendar.JANUARY, 1, 23, 0, 0);
        c.roll(Calendar.HOUR_OF_DAY, 1);
        assertDate("roll hour date", c, 2020, Calendar.JANUARY, 1);
        assertEquals("roll hour", 0, c.get(Calendar.HOUR_OF_DAY));
    }

    public void testRollBooleanForward() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 15);
        c.roll(Calendar.DATE, true);
        assertDate("roll boolean forward", c, 2020, Calendar.JANUARY, 16);
    }

    public void testRollBooleanBackward() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 15);
        c.roll(Calendar.DATE, false);
        assertDate("roll boolean backward", c, 2020, Calendar.JANUARY, 14);
    }

    public void testRollZeroNoChange() {
        GregorianCalendar c = dateTime(2020, Calendar.JANUARY, 1, 10, 20, 30);
        long before = c.getTimeInMillis();
        c.roll(Calendar.DATE, 0);
        assertEquals("roll zero", before, c.getTimeInMillis());
    }

    public void testRollInvalidFieldThrows() {
        final GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        expectIllegalArgument("roll ZONE_OFFSET", new Runnable() {
            public void run() {
                c.roll(Calendar.ZONE_OFFSET, 1);
            }
        });
    }

    // setting, state and round trips

    public void testSetNormalizesLenientDate() {
        GregorianCalendar c = gmt();
        c.clear();
        c.set(2020, Calendar.JANUARY, 32);
        assertDate("lenient day 32", c, 2020, Calendar.FEBRUARY, 1);
    }

    public void testSetNormalizesLenientMonth() {
        GregorianCalendar c = gmt();
        c.clear();
        c.set(2020, 12, 15);
        assertDate("lenient month 12", c, 2021, Calendar.JANUARY, 15);
    }

    public void testSetNonLenientRejectsDate() {
        final GregorianCalendar c = gmt();
        c.clear();
        c.setLenient(false);
        c.set(2020, Calendar.FEBRUARY, 30);
        expectIllegalArgument("non-lenient February 30", new Runnable() {
            public void run() {
                c.getTimeInMillis();
            }
        });
    }

    public void testSetNonLenientRejectsHour() {
        final GregorianCalendar c = gmt();
        c.clear();
        c.setLenient(false);
        c.set(2020, Calendar.JANUARY, 1, 24, 0);
        expectIllegalArgument("non-lenient hour 24", new Runnable() {
            public void run() {
                c.getTimeInMillis();
            }
        });
    }

    public void testSetNonLenientRejectsMonth() {
        final GregorianCalendar c = gmt();
        c.clear();
        c.setLenient(false);
        c.set(Calendar.MONTH, 12);
        expectIllegalArgument("non-lenient month 12", new Runnable() {
            public void run() {
                c.getTimeInMillis();
            }
        });
    }

    public void testInvalidEraThrowsEvenWhenLenient() {
        final GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        c.set(Calendar.ERA, 5);
        expectIllegalArgument("invalid era", new Runnable() {
            public void run() {
                c.getTimeInMillis();
            }
        });
    }

    public void testClearUnsetsFields() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        c.clear();
        assertFalse("year unset", c.isSet(Calendar.YEAR));
        assertFalse("month unset", c.isSet(Calendar.MONTH));
        assertFalse("date unset", c.isSet(Calendar.DATE));
    }

    public void testIsSetAfterSet() {
        GregorianCalendar c = gmt();
        c.clear();
        c.set(Calendar.YEAR, 2020);
        assertTrue("year set", c.isSet(Calendar.YEAR));
        assertFalse("month not set", c.isSet(Calendar.MONTH));
    }

    public void testTimeInMillisRoundTrip() {
        GregorianCalendar c = dateTime(2020, Calendar.MARCH, 14, 15, 9, 26);
        c.set(Calendar.MILLISECOND, 789);
        long millis = c.getTimeInMillis();
        GregorianCalendar copy = gmt();
        copy.setTimeInMillis(millis);
        assertEquals("millis round trip", millis, copy.getTimeInMillis());
        assertDate("date round trip", copy, 2020, Calendar.MARCH, 14);
        assertTime("time round trip", copy, 15, 9, 26);
        assertEquals("millisecond round trip", 789,
                copy.get(Calendar.MILLISECOND));
    }

    public void testGetTimeMatchesTimeInMillis() {
        GregorianCalendar c = dateTime(2020, Calendar.MARCH, 14, 15, 9, 26);
        assertEquals("Date millis", c.getTimeInMillis(), c.getTime().getTime());
    }

    public void testSetTimeZoneUpdatesZoneOffset() {
        GregorianCalendar c = date(2020, Calendar.JANUARY, 1);
        c.setTimeZone(TimeZone.getTimeZone("GMT+02:00"));
        assertEquals("zone offset", 2 * 3600 * 1000,
                c.get(Calendar.ZONE_OFFSET));
    }

    public void testSerializationRoundTrip() throws Exception {
        GregorianCalendar c = dateTime(2020, Calendar.MARCH, 14, 15, 9, 26);
        c.setGregorianChange(new Date(0));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(c);
        out.close();
        ObjectInputStream in = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()));
        GregorianCalendar copy = (GregorianCalendar) in.readObject();
        in.close();
        assertEquals("serialized calendar", c, copy);
        assertEquals("serialized cutover", 0L,
                copy.getGregorianChange().getTime());
    }
}
