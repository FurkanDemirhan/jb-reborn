package com.jbr.selftest.tests;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.MonthDay;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** java.time date-only value types: LocalDate, Year, YearMonth, MonthDay, DayOfWeek, Month. */
public class JavaTimeLocalDateTests {

    // ---------- LocalDate ----------

    public void testLocalDateOfAccessors() {
        LocalDate d = LocalDate.of(2016, 2, 29);
        assertEquals("LocalDate.of getYear", 2016, d.getYear());
        assertEquals("LocalDate.of getMonthValue", 2, d.getMonthValue());
        assertEquals("LocalDate.of getDayOfMonth", 29, d.getDayOfMonth());
    }

    public void testLocalDateOfInvalidDayThrows() {
        assertThrows("LocalDate.of 2019-02-29", DateTimeException.class, () -> LocalDate.of(2019, 2, 29));
    }

    public void testLocalDateOfInvalidMonthThrows() {
        assertThrows("LocalDate.of month 13", DateTimeException.class, () -> LocalDate.of(2016, 13, 1));
        assertThrows("LocalDate.of month 0", DateTimeException.class, () -> LocalDate.of(2016, 0, 1));
    }

    public void testLocalDateOfInvalidDayOfMonthThrows() {
        assertThrows("LocalDate.of day 0", DateTimeException.class, () -> LocalDate.of(2016, 1, 0));
        assertThrows("LocalDate.of day 32", DateTimeException.class, () -> LocalDate.of(2016, 1, 32));
    }

    public void testLocalDateParse() {
        assertEquals("LocalDate.parse ISO text", LocalDate.of(2016, 2, 29), LocalDate.parse("2016-02-29"));
        assertEquals("LocalDate.parse year 1", LocalDate.of(1, 1, 1), LocalDate.parse("0001-01-01"));
    }

    public void testLocalDateParseInvalidDateThrows() {
        assertThrows("LocalDate.parse 2016-02-30", DateTimeParseException.class, () -> LocalDate.parse("2016-02-30"));
        assertThrows("LocalDate.parse 2016-13-01", DateTimeParseException.class, () -> LocalDate.parse("2016-13-01"));
    }

    public void testLocalDateParseMalformedThrows() {
        assertThrows("LocalDate.parse 2016-2-9", DateTimeParseException.class, () -> LocalDate.parse("2016-2-9"));
        assertThrows("LocalDate.parse empty", DateTimeParseException.class, () -> LocalDate.parse(""));
    }

    public void testLocalDateIsLeapYear() {
        assertTrue("LocalDate 2016 isLeapYear", LocalDate.of(2016, 1, 1).isLeapYear());
        assertFalse("LocalDate 2017 isLeapYear", LocalDate.of(2017, 1, 1).isLeapYear());
        assertFalse("LocalDate 1900 isLeapYear", LocalDate.of(1900, 1, 1).isLeapYear());
        assertTrue("LocalDate 2000 isLeapYear", LocalDate.of(2000, 1, 1).isLeapYear());
    }

    public void testLocalDateLengthOfMonth() {
        assertEquals("February 2016 lengthOfMonth", 29, LocalDate.of(2016, 2, 1).lengthOfMonth());
        assertEquals("February 2017 lengthOfMonth", 28, LocalDate.of(2017, 2, 1).lengthOfMonth());
        assertEquals("April lengthOfMonth", 30, LocalDate.of(2016, 4, 1).lengthOfMonth());
        assertEquals("January lengthOfMonth", 31, LocalDate.of(2016, 1, 1).lengthOfMonth());
    }

    public void testLocalDateLengthOfYear() {
        assertEquals("LocalDate 2016 lengthOfYear", 366, LocalDate.of(2016, 5, 5).lengthOfYear());
        assertEquals("LocalDate 2017 lengthOfYear", 365, LocalDate.of(2017, 5, 5).lengthOfYear());
    }

    public void testLocalDateGetDayOfYear() {
        assertEquals("getDayOfYear Jan 1", 1, LocalDate.of(2016, 1, 1).getDayOfYear());
        assertEquals("getDayOfYear Feb 29", 60, LocalDate.of(2016, 2, 29).getDayOfYear());
        assertEquals("getDayOfYear Dec 31 leap", 366, LocalDate.of(2016, 12, 31).getDayOfYear());
        assertEquals("getDayOfYear Dec 31 common", 365, LocalDate.of(2017, 12, 31).getDayOfYear());
    }

    public void testLocalDatePlusDaysAcrossLeapDay() {
        LocalDate feb28 = LocalDate.of(2016, 2, 28);
        assertEquals("plusDays(1) leap", LocalDate.of(2016, 2, 29), feb28.plusDays(1));
        assertEquals("plusDays(2) leap", LocalDate.of(2016, 3, 1), feb28.plusDays(2));
        assertEquals("plusDays(0)", feb28, feb28.plusDays(0));
    }

    public void testLocalDateMinusDaysAcrossLeapDay() {
        assertEquals("minusDays(1) from Mar 1", LocalDate.of(2016, 2, 29), LocalDate.of(2016, 3, 1).minusDays(1));
        assertEquals("minusDays(0)", LocalDate.of(2016, 3, 1), LocalDate.of(2016, 3, 1).minusDays(0));
    }

    public void testLocalDatePlusMonthsClamps() {
        assertEquals("plusMonths leap clamp", LocalDate.of(2016, 2, 29), LocalDate.of(2016, 1, 31).plusMonths(1));
        assertEquals("plusMonths common clamp", LocalDate.of(2017, 2, 28), LocalDate.of(2017, 1, 31).plusMonths(1));
    }

    public void testLocalDatePlusYearsFromLeapDay() {
        LocalDate leap = LocalDate.of(2016, 2, 29);
        assertEquals("plusYears(1) clamps", LocalDate.of(2017, 2, 28), leap.plusYears(1));
        assertEquals("plusYears(4) stays leap", LocalDate.of(2020, 2, 29), leap.plusYears(4));
    }

    public void testLocalDateWithYearClamps() {
        assertEquals("withYear clamps Feb 29", LocalDate.of(2017, 2, 28), LocalDate.of(2016, 2, 29).withYear(2017));
    }

    public void testLocalDateWithMonthClamps() {
        assertEquals("withMonth(2) clamp leap", LocalDate.of(2016, 2, 29), LocalDate.of(2016, 1, 31).withMonth(2));
        assertEquals("withMonth(2) clamp common", LocalDate.of(2017, 2, 28), LocalDate.of(2017, 1, 31).withMonth(2));
        assertEquals("withMonth(4)", LocalDate.of(2016, 4, 30), LocalDate.of(2016, 1, 31).withMonth(4));
    }

    public void testLocalDateWithDayOfMonth() {
        assertEquals("withDayOfMonth", LocalDate.of(2016, 2, 15), LocalDate.of(2016, 2, 1).withDayOfMonth(15));
        assertThrows("withDayOfMonth 30 in Feb", DateTimeException.class, () -> LocalDate.of(2016, 2, 1).withDayOfMonth(30));
    }

    public void testLocalDateWithDayOfYear() {
        assertEquals("withDayOfYear 60 leap", LocalDate.of(2016, 2, 29), LocalDate.of(2016, 1, 1).withDayOfYear(60));
        assertEquals("withDayOfYear 365 common", LocalDate.of(2017, 12, 31), LocalDate.of(2017, 1, 1).withDayOfYear(365));
        assertThrows("withDayOfYear 366 common", DateTimeException.class, () -> LocalDate.of(2017, 1, 1).withDayOfYear(366));
    }

    public void testLocalDateGetDayOfWeek() {
        assertEquals("2000-01-01 dayOfWeek", DayOfWeek.SATURDAY, LocalDate.of(2000, 1, 1).getDayOfWeek());
        assertEquals("1970-01-01 dayOfWeek", DayOfWeek.THURSDAY, LocalDate.of(1970, 1, 1).getDayOfWeek());
        assertEquals("2016-02-29 dayOfWeek", DayOfWeek.MONDAY, LocalDate.of(2016, 2, 29).getDayOfWeek());
    }

    public void testLocalDateCompareTo() {
        LocalDate a = LocalDate.of(2016, 2, 29);
        LocalDate b = LocalDate.of(2016, 3, 1);
        assertTrue("compareTo earlier < later", a.compareTo(b) < 0);
        assertTrue("compareTo later > earlier", b.compareTo(a) > 0);
        assertEquals("compareTo equal", 0, a.compareTo(LocalDate.of(2016, 2, 29)));
    }

    public void testLocalDateIsBeforeAfter() {
        LocalDate a = LocalDate.of(2016, 2, 29);
        LocalDate b = LocalDate.of(2016, 3, 1);
        assertTrue("isBefore", a.isBefore(b));
        assertFalse("isAfter", a.isAfter(b));
        assertFalse("isBefore equal", a.isBefore(a));
    }

    public void testLocalDateEqualsHashCode() {
        LocalDate a = LocalDate.of(2016, 2, 29);
        LocalDate b = LocalDate.parse("2016-02-29");
        assertTrue("equals same date", a.equals(b));
        assertEquals("hashCode same date", a.hashCode(), b.hashCode());
        assertFalse("equals different date", a.equals(LocalDate.of(2016, 3, 1)));
    }

    public void testLocalDateEpochDayRoundTrip() {
        LocalDate d = LocalDate.of(2016, 2, 29);
        assertEquals("epochDay round trip", d, LocalDate.ofEpochDay(d.toEpochDay()));
    }

    public void testLocalDateOfEpochDay() {
        assertEquals("epoch day 0", LocalDate.of(1970, 1, 1), LocalDate.ofEpochDay(0));
        assertEquals("epoch day 10957", LocalDate.of(2000, 1, 1), LocalDate.ofEpochDay(10957));
    }

    public void testLocalDateToString() {
        assertEquals("LocalDate toString", "2016-02-29", LocalDate.of(2016, 2, 29).toString());
        assertEquals("LocalDate toString year 1", "0001-01-01", LocalDate.of(1, 1, 1).toString());
    }

    public void testLocalDateMinMaxRoundTrip() {
        assertEquals("MIN toString round trip", LocalDate.MIN, LocalDate.parse(LocalDate.MIN.toString()));
        assertEquals("MAX toString round trip", LocalDate.MAX, LocalDate.parse(LocalDate.MAX.toString()));
    }

    public void testLocalDateUntilDays() {
        assertEquals("until days across leap", 366, LocalDate.of(2016, 1, 1).until(LocalDate.of(2017, 1, 1), ChronoUnit.DAYS));
        assertEquals("until days negative", -1, LocalDate.of(2016, 1, 2).until(LocalDate.of(2016, 1, 1), ChronoUnit.DAYS));
    }

    // ---------- Year ----------

    public void testYearOfAndGetValue() {
        Year y = Year.of(2016);
        assertEquals("Year.of getValue", 2016, y.getValue());
        assertEquals("Year.of toString", "2016", y.toString());
    }

    public void testYearIsLeapStatic() {
        assertTrue("Year.isLeap 2016", Year.isLeap(2016));
        assertFalse("Year.isLeap 1900", Year.isLeap(1900));
        assertTrue("Year.isLeap 2000", Year.isLeap(2000));
    }

    public void testYearIsLeapInstance() {
        assertFalse("Year 1900 isLeap", Year.of(1900).isLeap());
        assertTrue("Year 2000 isLeap", Year.of(2000).isLeap());
    }

    public void testYearLength() {
        assertEquals("Year 2016 length", 366, Year.of(2016).length());
        assertEquals("Year 2017 length", 365, Year.of(2017).length());
    }

    public void testYearAtDay() {
        assertEquals("Year.atDay 60", LocalDate.of(2016, 2, 29), Year.of(2016).atDay(60));
        assertEquals("Year.atDay 366", LocalDate.of(2016, 12, 31), Year.of(2016).atDay(366));
        assertThrows("Year.atDay 367", DateTimeException.class, () -> Year.of(2016).atDay(367));
        assertThrows("Year.atDay 0", DateTimeException.class, () -> Year.of(2016).atDay(0));
    }

    public void testYearAtMonth() {
        assertEquals("Year.atMonth", YearMonth.of(2016, 2), Year.of(2016).atMonth(2));
    }

    public void testYearAtMonthDay() {
        assertEquals("Year.atMonthDay leap", LocalDate.of(2016, 2, 29), Year.of(2016).atMonthDay(MonthDay.of(2, 29)));
        assertEquals("Year.atMonthDay", LocalDate.of(2017, 1, 31), Year.of(2017).atMonthDay(MonthDay.of(1, 31)));
    }

    public void testYearIsValidMonthDay() {
        assertTrue("Year 2016 valid --02-29", Year.of(2016).isValidMonthDay(MonthDay.of(2, 29)));
        assertFalse("Year 2017 invalid --02-29", Year.of(2017).isValidMonthDay(MonthDay.of(2, 29)));
        assertTrue("Year 2017 valid --01-31", Year.of(2017).isValidMonthDay(MonthDay.of(1, 31)));
    }

    public void testYearPlusMinusYears() {
        assertEquals("Year.plusYears", Year.of(2017), Year.of(2016).plusYears(1));
        assertEquals("Year.minusYears", Year.of(2000), Year.of(2016).minusYears(16));
    }

    public void testYearParse() {
        assertEquals("Year.parse", Year.of(2016), Year.parse("2016"));
        assertThrows("Year.parse 2016-02", DateTimeParseException.class, () -> Year.parse("2016-02"));
    }

    public void testYearCompareToEquals() {
        Year a = Year.of(2016);
        assertTrue("Year.compareTo", a.compareTo(Year.of(2017)) < 0);
        assertEquals("Year.equals", a, Year.parse("2016"));
    }

    public void testYearMinMaxConstants() {
        assertEquals("Year.MIN_VALUE", -999999999, Year.MIN_VALUE);
        assertEquals("Year.MAX_VALUE", 999999999, Year.MAX_VALUE);
    }

    // ---------- YearMonth ----------

    public void testYearMonthOfAccessors() {
        YearMonth ym = YearMonth.of(2016, 2);
        assertEquals("YearMonth getYear", 2016, ym.getYear());
        assertEquals("YearMonth getMonthValue", 2, ym.getMonthValue());
        assertEquals("YearMonth toString", "2016-02", ym.toString());
    }

    public void testYearMonthOfMonthEnum() {
        assertEquals("YearMonth.of Month", YearMonth.of(2016, 2), YearMonth.of(2016, Month.FEBRUARY));
    }

    public void testYearMonthOfInvalidMonthThrows() {
        assertThrows("YearMonth month 13", DateTimeException.class, () -> YearMonth.of(2016, 13));
        assertThrows("YearMonth month 0", DateTimeException.class, () -> YearMonth.of(2016, 0));
    }

    public void testYearMonthLengthOfMonth() {
        assertEquals("YearMonth Feb 2016 length", 29, YearMonth.of(2016, 2).lengthOfMonth());
        assertEquals("YearMonth Feb 2017 length", 28, YearMonth.of(2017, 2).lengthOfMonth());
    }

    public void testYearMonthLengthOfYear() {
        assertEquals("YearMonth 2016 lengthOfYear", 366, YearMonth.of(2016, 2).lengthOfYear());
        assertEquals("YearMonth 2017 lengthOfYear", 365, YearMonth.of(2017, 2).lengthOfYear());
    }

    public void testYearMonthIsLeapYear() {
        assertTrue("YearMonth 2016 isLeapYear", YearMonth.of(2016, 1).isLeapYear());
        assertFalse("YearMonth 1900 isLeapYear", YearMonth.of(1900, 1).isLeapYear());
    }

    public void testYearMonthPlusMonthsWrapsYear() {
        assertEquals("YearMonth plusMonths", YearMonth.of(2017, 2), YearMonth.of(2016, 2).plusMonths(12));
        assertEquals("YearMonth plusMonths 13", YearMonth.of(2017, 3), YearMonth.of(2016, 2).plusMonths(13));
    }

    public void testYearMonthMinusMonthsWrapsYear() {
        assertEquals("YearMonth minusMonths", YearMonth.of(2015, 11), YearMonth.of(2016, 1).minusMonths(2));
    }

    public void testYearMonthWithYearAndMonth() {
        assertEquals("YearMonth withYear", YearMonth.of(2017, 2), YearMonth.of(2016, 2).withYear(2017));
        assertEquals("YearMonth withMonth", YearMonth.of(2016, 2), YearMonth.of(2016, 1).withMonth(2));
    }

    public void testYearMonthAtDay() {
        assertEquals("YearMonth atDay", LocalDate.of(2016, 2, 1), YearMonth.of(2016, 2).atDay(1));
        assertThrows("YearMonth atDay 30", DateTimeException.class, () -> YearMonth.of(2016, 2).atDay(30));
    }

    public void testYearMonthAtEndOfMonth() {
        assertEquals("atEndOfMonth leap", LocalDate.of(2016, 2, 29), YearMonth.of(2016, 2).atEndOfMonth());
        assertEquals("atEndOfMonth common", LocalDate.of(2017, 2, 28), YearMonth.of(2017, 2).atEndOfMonth());
    }

    public void testYearMonthParse() {
        assertEquals("YearMonth.parse", YearMonth.of(2016, 2), YearMonth.parse("2016-02"));
        assertThrows("YearMonth.parse 2016-13", DateTimeParseException.class, () -> YearMonth.parse("2016-13"));
        assertThrows("YearMonth.parse 2016-2", DateTimeParseException.class, () -> YearMonth.parse("2016-2"));
    }

    public void testYearMonthCompareToAndEquals() {
        YearMonth a = YearMonth.of(2016, 2);
        YearMonth b = YearMonth.of(2016, 3);
        assertTrue("YearMonth compareTo", a.compareTo(b) < 0);
        assertTrue("YearMonth isBefore", a.isBefore(b));
        assertFalse("YearMonth isAfter", a.isAfter(b));
        assertEquals("YearMonth equals", a, YearMonth.parse("2016-02"));
    }

    // ---------- MonthDay ----------

    public void testMonthDayOfGetters() {
        MonthDay md = MonthDay.of(2, 29);
        assertEquals("MonthDay getMonth", Month.FEBRUARY, md.getMonth());
        assertEquals("MonthDay getDayOfMonth", 29, md.getDayOfMonth());
        assertEquals("MonthDay toString", "--02-29", md.toString());
    }

    public void testMonthDayOfInvalidThrows() {
        assertThrows("MonthDay Feb 30", DateTimeException.class, () -> MonthDay.of(2, 30));
        assertThrows("MonthDay month 13", DateTimeException.class, () -> MonthDay.of(13, 1));
        assertThrows("MonthDay day 0", DateTimeException.class, () -> MonthDay.of(1, 0));
    }

    public void testMonthDayIsValidYear() {
        MonthDay md = MonthDay.of(2, 29);
        assertTrue("--02-29 valid in 2016", md.isValidYear(2016));
        assertFalse("--02-29 invalid in 2017", md.isValidYear(2017));
        assertTrue("--01-31 valid in 2017", MonthDay.of(1, 31).isValidYear(2017));
    }

    public void testMonthDayAtYearLeap() {
        assertEquals("MonthDay.atYear leap", LocalDate.of(2016, 2, 29), MonthDay.of(2, 29).atYear(2016));
    }

    public void testMonthDayAtYearClamps() {
        assertEquals("MonthDay.atYear clamps", LocalDate.of(2017, 2, 28), MonthDay.of(2, 29).atYear(2017));
    }

    public void testMonthDayWithMonthClamps() {
        assertEquals("MonthDay.withMonth clamp", MonthDay.of(2, 29), MonthDay.of(1, 31).withMonth(2));
    }

    public void testMonthDayWithDayOfMonth() {
        assertEquals("MonthDay.withDayOfMonth", MonthDay.of(2, 28), MonthDay.of(2, 29).withDayOfMonth(28));
        assertThrows("MonthDay.withDayOfMonth 30", DateTimeException.class, () -> MonthDay.of(2, 1).withDayOfMonth(30));
    }

    public void testMonthDayParse() {
        assertEquals("MonthDay.parse", MonthDay.of(2, 29), MonthDay.parse("--02-29"));
        assertThrows("MonthDay.parse 02-29", DateTimeParseException.class, () -> MonthDay.parse("02-29"));
        assertThrows("MonthDay.parse --02-30", DateTimeParseException.class, () -> MonthDay.parse("--02-30"));
    }

    public void testMonthDayCompareToEquals() {
        MonthDay a = MonthDay.of(2, 29);
        assertTrue("MonthDay compareTo", a.compareTo(MonthDay.of(3, 1)) < 0);
        assertEquals("MonthDay equals", a, MonthDay.parse("--02-29"));
    }

    // ---------- DayOfWeek ----------

    public void testDayOfWeekOf() {
        assertEquals("DayOfWeek.of(1)", DayOfWeek.MONDAY, DayOfWeek.of(1));
        assertEquals("DayOfWeek.of(7)", DayOfWeek.SUNDAY, DayOfWeek.of(7));
        assertEquals("DayOfWeek getValue", 4, DayOfWeek.of(4).getValue());
    }

    public void testDayOfWeekOfInvalidThrows() {
        assertThrows("DayOfWeek.of(0)", DateTimeException.class, () -> DayOfWeek.of(0));
        assertThrows("DayOfWeek.of(8)", DateTimeException.class, () -> DayOfWeek.of(8));
    }

    public void testDayOfWeekPlusWraps() {
        assertEquals("MONDAY.plus(1)", DayOfWeek.TUESDAY, DayOfWeek.MONDAY.plus(1));
        assertEquals("SUNDAY.plus(1)", DayOfWeek.MONDAY, DayOfWeek.SUNDAY.plus(1));
        assertEquals("MONDAY.plus(7)", DayOfWeek.MONDAY, DayOfWeek.MONDAY.plus(7));
    }

    public void testDayOfWeekMinusWraps() {
        assertEquals("MONDAY.minus(1)", DayOfWeek.SUNDAY, DayOfWeek.MONDAY.minus(1));
    }



    public void testDayOfWeekValues() {
        assertEquals("DayOfWeek.values length", 7, DayOfWeek.values().length);
        assertTrue("MONDAY compareTo SUNDAY", DayOfWeek.MONDAY.compareTo(DayOfWeek.SUNDAY) < 0);
    }

    // ---------- Month ----------

    public void testMonthOf() {
        assertEquals("Month.of(1)", Month.JANUARY, Month.of(1));
        assertEquals("Month.of(12)", Month.DECEMBER, Month.of(12));
        assertEquals("Month getValue", 2, Month.FEBRUARY.getValue());
    }

    public void testMonthOfInvalidThrows() {
        assertThrows("Month.of(0)", DateTimeException.class, () -> Month.of(0));
        assertThrows("Month.of(13)", DateTimeException.class, () -> Month.of(13));
    }

    public void testMonthValues() {
        assertEquals("Month.values length", 12, Month.values().length);
        assertEquals("Month.values first", Month.JANUARY, Month.values()[0]);
    }

    public void testMonthPlusWraps() {
        assertEquals("DECEMBER.plus(1)", Month.JANUARY, Month.DECEMBER.plus(1));
        assertEquals("JANUARY.plus(13)", Month.FEBRUARY, Month.JANUARY.plus(13));
    }

    public void testMonthMinusWraps() {
        assertEquals("JANUARY.minus(1)", Month.DECEMBER, Month.JANUARY.minus(1));
    }

    public void testMonthLength() {
        assertEquals("February length leap", 29, Month.FEBRUARY.length(true));
        assertEquals("February length common", 28, Month.FEBRUARY.length(false));
        assertEquals("April length leap", 30, Month.APRIL.length(true));
        assertEquals("January length", 31, Month.JANUARY.length(false));
    }

    public void testMonthMinMaxLength() {
        assertEquals("February minLength", 28, Month.FEBRUARY.minLength());
        assertEquals("February maxLength", 29, Month.FEBRUARY.maxLength());
        assertEquals("April minLength", 30, Month.APRIL.minLength());
        assertEquals("April maxLength", 30, Month.APRIL.maxLength());
    }

    public void testMonthFirstDayOfYear() {
        assertEquals("February firstDay leap", 32, Month.FEBRUARY.firstDayOfYear(true));
        assertEquals("March firstDay leap", 61, Month.MARCH.firstDayOfYear(true));
        assertEquals("March firstDay common", 60, Month.MARCH.firstDayOfYear(false));
    }

    public void testMonthFirstMonthOfQuarter() {
        assertEquals("May quarter", Month.APRIL, Month.MAY.firstMonthOfQuarter());
        assertEquals("January quarter", Month.JANUARY, Month.JANUARY.firstMonthOfQuarter());
        assertEquals("December quarter", Month.OCTOBER, Month.DECEMBER.firstMonthOfQuarter());
    }

}
