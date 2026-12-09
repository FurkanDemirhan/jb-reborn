package com.jbr.selftest.tests;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.MonthDay;
import java.time.Period;
import java.time.Year;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

import static com.jbr.selftest.JbrCheck.*;

public class JavaTimeValueTests {

    public void testYearOfAndGetters() {
        Year y = Year.of(2012);
        assertEquals("value", 2012, y.getValue());
        assertEquals("length", 366, y.length());
    }

    public void testYearIsLeap() {
        assertTrue("2012", Year.of(2012).isLeap());
        assertFalse("2011", Year.of(2011).isLeap());
        assertTrue("2000", Year.isLeap(2000));
        assertFalse("1900", Year.isLeap(1900));
        assertTrue("year 0", Year.of(0).isLeap());
    }

    public void testYearLength() {
        assertEquals("2012", 366, Year.of(2012).length());
        assertEquals("2011", 365, Year.of(2011).length());
    }

    public void testYearAtDay() {
        assertEquals("day 60", LocalDate.of(2012, 2, 29), Year.of(2012).atDay(60));
    }

    public void testYearAtDayInvalid() {
        assertThrows("day 367", java.time.DateTimeException.class, new Block() {
            public void run() throws Throwable {
                Year.of(2012).atDay(367);
            }
        });
    }

    public void testYearAtMonth() {
        assertEquals("atMonth int", YearMonth.of(2012, 2), Year.of(2012).atMonth(2));
        assertEquals("atMonth enum", YearMonth.of(2012, 2), Year.of(2012).atMonth(Month.FEBRUARY));
    }

    public void testYearAtMonthDay() {
        assertEquals("atMonthDay", LocalDate.of(2012, 2, 29), Year.of(2012).atMonthDay(MonthDay.of(2, 29)));
    }

    public void testYearPlusMinus() {
        assertEquals("plus", Year.of(2013), Year.of(2012).plusYears(1));
        assertEquals("minus", Year.of(2011), Year.of(2012).minusYears(1));
    }

    public void testYearParse() {
        assertEquals("parse", Year.of(2012), Year.parse("2012"));
    }

    public void testYearCompare() {
        assertTrue("2012 < 2013", Year.of(2012).compareTo(Year.of(2013)) < 0);
        assertEquals("equals", Year.of(2012), Year.of(2012));
    }

    public void testYearMonthOfAndGetters() {
        YearMonth ym = YearMonth.of(2012, 2);
        assertEquals("year", 2012, ym.getYear());
        assertEquals("month", 2, ym.getMonthValue());
        assertEquals("month enum", Month.FEBRUARY, ym.getMonth());
    }

    public void testYearMonthLengthOfMonth() {
        assertEquals("Feb 2012", 29, YearMonth.of(2012, 2).lengthOfMonth());
        assertEquals("Feb 2011", 28, YearMonth.of(2011, 2).lengthOfMonth());
    }

    public void testYearMonthLengthOfYear() {
        assertEquals("2012", 366, YearMonth.of(2012, 1).lengthOfYear());
        assertEquals("2011", 365, YearMonth.of(2011, 1).lengthOfYear());
        assertTrue("2012 leap", YearMonth.of(2012, 1).isLeapYear());
    }

    public void testYearMonthAtDay() {
        assertEquals("Feb 29", LocalDate.of(2012, 2, 29), YearMonth.of(2012, 2).atDay(29));
        assertThrows("Feb 30", java.time.DateTimeException.class, new Block() {
            public void run() throws Throwable {
                YearMonth.of(2012, 2).atDay(30);
            }
        });
    }

    public void testYearMonthAtEndOfMonth() {
        assertEquals("Feb 2012 end", LocalDate.of(2012, 2, 29), YearMonth.of(2012, 2).atEndOfMonth());
        assertEquals("April end", LocalDate.of(2012, 4, 30), YearMonth.of(2012, 4).atEndOfMonth());
    }

    public void testYearMonthPlusMonthsWrap() {
        assertEquals("+13 months", YearMonth.of(2013, 2), YearMonth.of(2012, 1).plusMonths(13));
        assertEquals("-1 month", YearMonth.of(2011, 12), YearMonth.of(2012, 1).minusMonths(1));
    }

    public void testYearMonthPlusYears() {
        assertEquals("+1 year", YearMonth.of(2013, 1), YearMonth.of(2012, 1).plusYears(1));
    }

    public void testYearMonthParse() {
        assertEquals("parse", YearMonth.of(2012, 2), YearMonth.parse("2012-02"));
    }

    public void testYearMonthWithMonth() {
        assertEquals("withMonth", YearMonth.of(2012, 2), YearMonth.of(2012, 1).withMonth(2));
    }

    public void testYearMonthUntilMonths() {
        assertEquals("months", 13L, YearMonth.of(2012, 1).until(YearMonth.of(2013, 2), ChronoUnit.MONTHS));
    }

    public void testMonthDayOfAndGetters() {
        MonthDay md = MonthDay.of(2, 29);
        assertEquals("month", Month.FEBRUARY, md.getMonth());
        assertEquals("day", 29, md.getDayOfMonth());
    }

    public void testMonthDayOfInvalid() {
        assertThrows("Feb 30", java.time.DateTimeException.class, new Block() {
            public void run() throws Throwable {
                MonthDay.of(2, 30);
            }
        });
    }

    public void testMonthDayIsValidYear() {
        assertTrue("2012", MonthDay.of(2, 29).isValidYear(2012));
        assertFalse("2011", MonthDay.of(2, 29).isValidYear(2011));
        assertTrue("2000", MonthDay.of(2, 29).isValidYear(2000));
    }

    public void testMonthDayAtYearAdjusts() {
        assertEquals("non leap", LocalDate.of(2011, 2, 28), MonthDay.of(2, 29).atYear(2011));
        assertEquals("leap", LocalDate.of(2012, 2, 29), MonthDay.of(2, 29).atYear(2012));
    }

    public void testMonthDayWithMonth() {
        assertEquals("Feb 29 -> Apr 29", MonthDay.of(4, 29), MonthDay.of(2, 29).withMonth(4));
    }

    public void testMonthDayWithDayInvalid() {
        assertThrows("April 31", java.time.DateTimeException.class, new Block() {
            public void run() throws Throwable {
                MonthDay.of(4, 30).withDayOfMonth(31);
            }
        });
    }

    public void testMonthDayParse() {
        assertEquals("parse", MonthDay.of(2, 29), MonthDay.parse("--02-29"));
    }

    public void testMonthDayCompare() {
        assertTrue("Jan < Feb", MonthDay.of(1, 1).compareTo(MonthDay.of(2, 1)) < 0);
    }

    public void testMonthLength() {
        assertEquals("Jan", 31, Month.JANUARY.length(false));
        assertEquals("Feb non leap", 28, Month.FEBRUARY.length(false));
        assertEquals("Feb leap", 29, Month.FEBRUARY.length(true));
        assertEquals("April", 30, Month.APRIL.length(false));
    }

    public void testMonthMinMaxLength() {
        assertEquals("Feb min", 28, Month.FEBRUARY.minLength());
        assertEquals("Feb max", 29, Month.FEBRUARY.maxLength());
        assertEquals("April min", 30, Month.APRIL.minLength());
        assertEquals("April max", 30, Month.APRIL.maxLength());
    }

    public void testMonthFirstDayOfYear() {
        assertEquals("Jan", 1, Month.JANUARY.firstDayOfYear(false));
        assertEquals("Feb", 32, Month.FEBRUARY.firstDayOfYear(false));
        assertEquals("Mar non leap", 60, Month.MARCH.firstDayOfYear(false));
        assertEquals("Mar leap", 61, Month.MARCH.firstDayOfYear(true));
    }

    public void testMonthOfInvalid() {
        assertEquals("December", Month.DECEMBER, Month.of(12));
        assertThrows("month 13", java.time.DateTimeException.class, new Block() {
            public void run() throws Throwable {
                Month.of(13);
            }
        });
    }

    public void testMonthPlus() {
        assertEquals("Jan + 11", Month.DECEMBER, Month.JANUARY.plus(11));
        assertEquals("Dec + 1", Month.JANUARY, Month.DECEMBER.plus(1));
    }

    public void testMonthMinus() {
        assertEquals("Jan - 1", Month.DECEMBER, Month.JANUARY.minus(1));
    }

    public void testMonthValueOf() {
        assertEquals("valueOf", Month.JANUARY, Month.valueOf("JANUARY"));
        assertEquals("name", "JANUARY", Month.JANUARY.name());
        assertEquals("value", 1, Month.JANUARY.getValue());
    }

    public void testDayOfWeekValues() {
        assertEquals("Monday", 1, DayOfWeek.MONDAY.getValue());
        assertEquals("Sunday", 7, DayOfWeek.SUNDAY.getValue());
    }

    public void testDayOfWeekOf() {
        assertEquals("7", DayOfWeek.SUNDAY, DayOfWeek.of(7));
        assertThrows("0", java.time.DateTimeException.class, new Block() {
            public void run() throws Throwable {
                DayOfWeek.of(0);
            }
        });
        assertThrows("8", java.time.DateTimeException.class, new Block() {
            public void run() throws Throwable {
                DayOfWeek.of(8);
            }
        });
    }

    public void testDayOfWeekPlusWraps() {
        assertEquals("Sunday + 1", DayOfWeek.MONDAY, DayOfWeek.SUNDAY.plus(1));
        assertEquals("Monday + 7", DayOfWeek.MONDAY, DayOfWeek.MONDAY.plus(7));
    }

    public void testDayOfWeekMinusWraps() {
        assertEquals("Monday - 1", DayOfWeek.SUNDAY, DayOfWeek.MONDAY.minus(1));
    }

    public void testDayOfWeekValueOf() {
        assertEquals("valueOf", DayOfWeek.MONDAY, DayOfWeek.valueOf("MONDAY"));
        assertEquals("name", "MONDAY", DayOfWeek.MONDAY.name());
    }

    public void testDayOfWeekCompare() {
        assertTrue("Monday < Sunday", DayOfWeek.MONDAY.compareTo(DayOfWeek.SUNDAY) < 0);
    }

    public void testDayOfWeekFromDate() {
        assertEquals("from", DayOfWeek.MONDAY, DayOfWeek.from(LocalDate.of(2012, 12, 3)));
    }

    public void testPeriodOfAndGetters() {
        Period p = Period.of(1, 2, 3);
        assertEquals("years", 1, p.getYears());
        assertEquals("months", 2, p.getMonths());
        assertEquals("days", 3, p.getDays());
    }

    public void testPeriodParse() {
        assertEquals("parse", Period.of(1, 2, 3), Period.parse("P1Y2M3D"));
    }

    public void testPeriodNormalized() {
        assertEquals("normalized", Period.of(2, 2, 3), Period.of(1, 14, 3).normalized());
    }

    public void testPeriodToTotalMonths() {
        assertEquals("total months", 14L, Period.of(1, 2, 0).toTotalMonths());
    }

    public void testPeriodOfWeeks() {
        assertEquals("2 weeks", 14, Period.ofWeeks(2).getDays());
    }

    public void testPeriodAddToDate() {
        assertEquals("addTo", LocalDate.of(2012, 3, 1), Period.of(0, 1, 1).addTo(LocalDate.of(2012, 1, 31)));
    }

    public void testPeriodSubtractFromDate() {
        assertEquals("subtractFrom", LocalDate.of(2011, 12, 31), Period.of(0, 0, 1).subtractFrom(LocalDate.of(2012, 1, 1)));
    }

    public void testPeriodBetween() {
        assertEquals("between", Period.of(1, 2, 5), Period.between(LocalDate.of(2012, 1, 15), LocalDate.of(2013, 3, 20)));
    }

    public void testPeriodNegated() {
        Period p = Period.of(1, 2, 3).negated();
        assertEquals("years", -1, p.getYears());
        assertEquals("months", -2, p.getMonths());
        assertEquals("days", -3, p.getDays());
        assertTrue("negative", p.isNegative());
        assertEquals("toString", "P-1Y-2M-3D", p.toString());
    }

    public void testPeriodPlusAndWith() {
        assertEquals("plusYears", Period.of(2, 2, 3), Period.of(1, 2, 3).plusYears(1));
        assertEquals("withMonths", Period.of(1, 5, 3), Period.of(1, 2, 3).withMonths(5));
    }

    public void testPeriodZero() {
        assertTrue("zero", Period.ZERO.isZero());
        assertFalse("not negative", Period.ZERO.isNegative());
    }

    public void testDurationConstants() {
        assertTrue("zero", Duration.ZERO.isZero());
        assertEquals("zero seconds", 0L, Duration.ZERO.getSeconds());
    }

    public void testDurationOfDaysHours() {
        assertEquals("2 days to hours", 48L, Duration.ofDays(2).toHours());
        assertEquals("1 hour to minutes", 60L, Duration.ofHours(1).toMinutes());
    }

    public void testDurationOfMillis() {
        Duration d = Duration.ofMillis(1500);
        assertEquals("seconds", 1L, d.getSeconds());
        assertEquals("nano", 500000000, d.getNano());
    }

    public void testDurationOfNanos() {
        Duration d = Duration.ofNanos(1);
        assertEquals("seconds", 0L, d.getSeconds());
        assertEquals("nano", 1, d.getNano());
    }

    public void testDurationOfSecondsNano() {
        Duration d = Duration.ofSeconds(1, 500000000);
        assertEquals("seconds", 1L, d.getSeconds());
        assertEquals("nano", 500000000, d.getNano());
    }

    public void testDurationParse() {
        assertEquals("PT1H30M", 5400L, Duration.parse("PT1H30M").getSeconds());
        assertEquals("P2DT3H", 183600L, Duration.parse("P2DT3H").getSeconds());
    }

    public void testDurationToStringFraction() {
        assertEquals("one nano", "PT0.000000001S", Duration.ofSeconds(0, 1).toString());
    }

    public void testDurationToMillisNanos() {
        Duration d = Duration.ofSeconds(1, 500000000);
        assertEquals("millis", 1500L, d.toMillis());
        assertEquals("nanos", 1500000000L, d.toNanos());
        assertEquals("minutes", 1L, Duration.ofSeconds(90).toMinutes());
    }

    public void testDurationNegatedRepresentation() {
        Duration d = Duration.ofSeconds(1, 500000000).negated();
        assertEquals("seconds", -2L, d.getSeconds());
        assertEquals("nano", 500000000, d.getNano());
        assertTrue("negative", d.isNegative());
    }

    public void testDurationMultipliedDivided() {
        assertEquals("multiplied", Duration.ofSeconds(2), Duration.ofSeconds(1).multipliedBy(2));
        assertEquals("divided", Duration.ofMillis(500), Duration.ofSeconds(1).dividedBy(2));
    }

    public void testDurationBetweenTimes() {
        assertEquals("between", Duration.ofMinutes(150), Duration.between(LocalTime.of(10, 0), LocalTime.of(12, 30)));
    }

    public void testDurationAddToTime() {
        assertEquals("addTo", LocalTime.of(11, 0), Duration.ofHours(1).addTo(LocalTime.of(10, 0)));
    }

    public void testDurationCompare() {
        assertTrue("1.5s > 1.4s", Duration.ofSeconds(1, 500000000).compareTo(Duration.ofSeconds(1, 400000000)) > 0);
        assertTrue("negative", Duration.ofSeconds(-1).isNegative());
    }
}
