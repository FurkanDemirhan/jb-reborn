package com.jbr.selftest.tests;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.time.Period;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

import static com.jbr.selftest.JbrCheck.*;

public class JavaTimeTests {

    public void testLocalDateOfValid() {
        LocalDate d = LocalDate.of(2012, 2, 29);
        assertEquals("year", 2012, d.getYear());
        assertEquals("month", Month.FEBRUARY, d.getMonth());
        assertEquals("day", 29, d.getDayOfMonth());
        assertEquals("dayOfYear", 60, d.getDayOfYear());
    }

    public void testLocalDateOfInvalidDay() {
        assertThrows("2011-02-29 is invalid", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.of(2011, 2, 29);
            }
        });
    }

    public void testLocalDateOfInvalidMonth() {
        assertThrows("month 13 is invalid", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.of(2012, 13, 1);
            }
        });
    }

    public void testLocalDateOfYearDayLeap() {
        assertEquals("2012 day 60", LocalDate.of(2012, 2, 29), LocalDate.ofYearDay(2012, 60));
    }

    public void testLocalDateOfYearDayNonLeap() {
        assertEquals("2011 day 60", LocalDate.of(2011, 3, 1), LocalDate.ofYearDay(2011, 60));
    }

    public void testLocalDateOfYearDayInvalid() {
        assertThrows("2011 has no day 366", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.ofYearDay(2011, 366);
            }
        });
    }

    public void testLocalDateEpochDayZero() {
        assertEquals("epoch day 0", LocalDate.of(1970, 1, 1), LocalDate.ofEpochDay(0));
    }

    public void testLocalDateEpochDayNegative() {
        assertEquals("epoch day -1", LocalDate.of(1969, 12, 31), LocalDate.ofEpochDay(-1));
    }

    public void testLocalDateEpochDayRoundTrip() {
        LocalDate d = LocalDate.of(2012, 12, 3);
        assertEquals("epoch day round trip", d, LocalDate.ofEpochDay(d.toEpochDay()));
    }

    public void testLocalDateParseIso() {
        assertEquals("parse", LocalDate.of(2012, 12, 3), LocalDate.parse("2012-12-03"));
    }

    public void testLocalDateParseInvalidDay() {
        assertThrows("day 32 is invalid", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.parse("2012-12-32");
            }
        });
    }

    public void testLocalDatePlusDaysAcrossYear() {
        assertEquals("plus one day", LocalDate.of(2012, 1, 1), LocalDate.of(2011, 12, 31).plusDays(1));
    }

    public void testLocalDatePlusMonthsClampsLeap() {
        assertEquals("Jan 31 + 1M", LocalDate.of(2012, 2, 29), LocalDate.of(2012, 1, 31).plusMonths(1));
    }

    public void testLocalDatePlusMonthsClampsNonLeap() {
        assertEquals("Jan 31 + 1M", LocalDate.of(2011, 2, 28), LocalDate.of(2011, 1, 31).plusMonths(1));
    }

    public void testLocalDateMinusYears() {
        assertEquals("Feb 29 - 1Y", LocalDate.of(2011, 2, 28), LocalDate.of(2012, 2, 29).minusYears(1));
    }

    public void testLocalDatePlusWeeks() {
        assertEquals("plus 2 weeks", LocalDate.of(2012, 12, 17), LocalDate.of(2012, 12, 3).plusWeeks(2));
    }

    public void testLocalDateWithDayOfMonthInvalid() {
        assertThrows("April has 30 days", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.of(2012, 4, 1).withDayOfMonth(31);
            }
        });
    }

    public void testLocalDateWithAdjusterLastDay() {
        LocalDate d = LocalDate.of(2012, 2, 10).with(TemporalAdjusters.lastDayOfMonth());
        assertEquals("last day of month", LocalDate.of(2012, 2, 29), d);
    }

    public void testLocalDateDayOfWeek() {
        assertEquals("2012-12-03", DayOfWeek.MONDAY, LocalDate.of(2012, 12, 3).getDayOfWeek());
        assertEquals("2012-12-02", DayOfWeek.SUNDAY, LocalDate.of(2012, 12, 2).getDayOfWeek());
    }

    public void testLocalDateLengthOfMonth() {
        assertEquals("Feb 2012", 29, LocalDate.of(2012, 2, 1).lengthOfMonth());
        assertEquals("Feb 2011", 28, LocalDate.of(2011, 2, 1).lengthOfMonth());
        assertEquals("April", 30, LocalDate.of(2012, 4, 1).lengthOfMonth());
    }

    public void testLocalDateLengthOfYear() {
        assertEquals("2012", 366, LocalDate.of(2012, 1, 1).lengthOfYear());
        assertEquals("2011", 365, LocalDate.of(2011, 1, 1).lengthOfYear());
    }

    public void testLocalDateLeapYear() {
        assertTrue("2012", LocalDate.of(2012, 1, 1).isLeapYear());
        assertFalse("2011", LocalDate.of(2011, 1, 1).isLeapYear());
        assertTrue("2000", LocalDate.of(2000, 1, 1).isLeapYear());
        assertFalse("1900", LocalDate.of(1900, 1, 1).isLeapYear());
    }

    public void testLocalDateUntilDays() {
        assertEquals("days", 31L, LocalDate.of(2012, 1, 1).until(LocalDate.of(2012, 2, 1), ChronoUnit.DAYS));
    }

    public void testLocalDateUntilPeriod() {
        Period p = LocalDate.of(2012, 1, 1).until(LocalDate.of(2013, 3, 5));
        assertEquals("period", Period.of(1, 2, 4), p);
    }

    public void testLocalDateCompare() {
        LocalDate a = LocalDate.of(2012, 12, 3);
        LocalDate b = LocalDate.of(2012, 12, 4);
        assertTrue("a < b", a.compareTo(b) < 0);
        assertTrue("a before b", a.isBefore(b));
        assertFalse("a after b", a.isAfter(b));
        assertEquals("equals", a, LocalDate.of(2012, 12, 3));
    }

    public void testLocalDateAtTime() {
        LocalDate d = LocalDate.of(2012, 12, 3);
        assertEquals("atTime", LocalDateTime.of(2012, 12, 3, 10, 15), d.atTime(LocalTime.of(10, 15)));
        assertEquals("atTime hms", LocalDateTime.of(2012, 12, 3, 10, 15, 30), d.atTime(10, 15, 30));
    }

    public void testLocalDateAtStartOfDay() {
        LocalDate d = LocalDate.of(2012, 12, 3);
        assertEquals("no zone", LocalDateTime.of(2012, 12, 3, 0, 0), d.atStartOfDay());
        assertEquals("zone date", d, d.atStartOfDay(ZoneOffset.UTC).toLocalDate());
        assertEquals("zone hour", 0, d.atStartOfDay(ZoneOffset.UTC).getHour());
    }

    public void testLocalDateWithYear() {
        assertEquals("withYear", LocalDate.of(2011, 12, 3), LocalDate.of(2012, 12, 3).withYear(2011));
    }

    public void testLocalDateFrom() {
        LocalDate d = LocalDate.of(2012, 12, 3);
        assertEquals("from", d, LocalDate.from(d));
    }

    public void testLocalDateIsSupported() {
        LocalDate d = LocalDate.of(2012, 12, 3);
        assertTrue("date field", d.isSupported(ChronoField.DAY_OF_MONTH));
        assertFalse("time field", d.isSupported(ChronoField.HOUR_OF_DAY));
    }

    public void testLocalTimeConstants() {
        assertEquals("midnight hour", 0, LocalTime.MIDNIGHT.getHour());
        assertEquals("noon hour", 12, LocalTime.NOON.getHour());
        assertEquals("min equals midnight", LocalTime.MIDNIGHT, LocalTime.MIN);
        assertEquals("max hour", 23, LocalTime.MAX.getHour());
        assertEquals("max nano", 999999999, LocalTime.MAX.getNano());
    }

    public void testLocalTimeOf() {
        LocalTime t = LocalTime.of(10, 15, 30, 500);
        assertEquals("hour", 10, t.getHour());
        assertEquals("minute", 15, t.getMinute());
        assertEquals("second", 30, t.getSecond());
        assertEquals("nano", 500, t.getNano());
    }

    public void testLocalTimeOfInvalidHour() {
        assertThrows("hour 24", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                LocalTime.of(24, 0);
            }
        });
    }

    public void testLocalTimeOfInvalidMinute() {
        assertThrows("minute 60", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                LocalTime.of(1, 60);
            }
        });
    }

    public void testLocalTimeOfNanoOfDayRoundTrip() {
        assertEquals("nano round trip", LocalTime.NOON, LocalTime.ofNanoOfDay(LocalTime.NOON.toNanoOfDay()));
    }

    public void testLocalTimeOfNanoOfDayInvalid() {
        assertThrows("one nano past max", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                LocalTime.ofNanoOfDay(LocalTime.MAX.toNanoOfDay() + 1);
            }
        });
    }

    public void testLocalTimeOfSecondOfDay() {
        assertEquals("3723 seconds", LocalTime.of(1, 2, 3), LocalTime.ofSecondOfDay(3723));
        assertEquals("last second", LocalTime.of(23, 59, 59), LocalTime.ofSecondOfDay(86399));
    }

    public void testLocalTimeOfSecondOfDayInvalid() {
        assertThrows("86400 seconds", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                LocalTime.ofSecondOfDay(86400);
            }
        });
    }

    public void testLocalTimeToSecondOfDay() {
        assertEquals("01:02:03", 3723, LocalTime.of(1, 2, 3).toSecondOfDay());
    }

    public void testLocalTimePlusHoursWraps() {
        assertEquals("23:00 + 2h", LocalTime.of(1, 0), LocalTime.of(23, 0).plusHours(2));
    }

    public void testLocalTimeMinusMinutes() {
        assertEquals("10:00 - 90m", LocalTime.of(8, 30), LocalTime.of(10, 0).minusMinutes(90));
    }

    public void testLocalTimeTruncatedToHours() {
        assertEquals("truncate", LocalTime.of(10, 0), LocalTime.of(10, 29, 30).truncatedTo(ChronoUnit.HOURS));
    }

    public void testLocalTimeWithNano() {
        assertEquals("withNano", LocalTime.of(10, 15, 30, 1), LocalTime.of(10, 15, 30).withNano(1));
    }

    public void testLocalTimeParse() {
        assertEquals("hms", LocalTime.of(10, 15, 30), LocalTime.parse("10:15:30"));
        assertEquals("hm", LocalTime.of(10, 15), LocalTime.parse("10:15"));
    }

    public void testLocalTimeParseInvalid() {
        assertThrows("hour 24", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalTime.parse("24:00");
            }
        });
    }

    public void testLocalTimeCompare() {
        LocalTime a = LocalTime.of(10, 0);
        LocalTime b = LocalTime.of(11, 0);
        assertTrue("a < b", a.compareTo(b) < 0);
        assertTrue("a before b", a.isBefore(b));
        assertFalse("a after b", a.isAfter(b));
    }

    public void testLocalTimeAtDate() {
        assertEquals("atDate", LocalDateTime.of(2012, 12, 3, 10, 15), LocalTime.of(10, 15).atDate(LocalDate.of(2012, 12, 3)));
    }

    public void testLocalTimeUntil() {
        LocalTime a = LocalTime.of(10, 0);
        LocalTime b = LocalTime.of(12, 30);
        assertEquals("hours", 2L, a.until(b, ChronoUnit.HOURS));
        assertEquals("minutes", 150L, a.until(b, ChronoUnit.MINUTES));
    }

    public void testLocalDateTimeOf() {
        LocalDateTime dt = LocalDateTime.of(2012, 12, 3, 10, 15, 30, 500);
        assertEquals("year", 2012, dt.getYear());
        assertEquals("hour", 10, dt.getHour());
        assertEquals("second", 30, dt.getSecond());
        assertEquals("nano", 500, dt.getNano());
    }

    public void testLocalDateTimeOfDateAndTime() {
        LocalDate d = LocalDate.of(2012, 12, 3);
        LocalTime t = LocalTime.of(10, 15);
        assertEquals("of(date,time)", LocalDateTime.of(2012, 12, 3, 10, 15), LocalDateTime.of(d, t));
        assertEquals("toLocalDate", d, LocalDateTime.of(d, t).toLocalDate());
        assertEquals("toLocalTime", t, LocalDateTime.of(d, t).toLocalTime());
    }

    public void testLocalDateTimeOfEpochSecondUtc() {
        assertEquals("epoch", LocalDateTime.of(1970, 1, 1, 0, 0), LocalDateTime.ofEpochSecond(0, 0, ZoneOffset.UTC));
    }

    public void testLocalDateTimeToEpochSecond() {
        assertEquals("epoch second", -7200L, LocalDateTime.of(1970, 1, 1, 0, 0).toEpochSecond(ZoneOffset.ofHours(2)));
    }

    public void testLocalDateTimeAtZoneToInstant() {
        Instant i = LocalDateTime.of(2012, 12, 3, 10, 15).atZone(ZoneOffset.UTC).toInstant();
        assertEquals("instant", Instant.parse("2012-12-03T10:15:00Z"), i);
    }

    public void testLocalDateTimePlusNanosCrossDay() {
        LocalDateTime dt = LocalDateTime.of(2012, 12, 3, 23, 59, 59, 999999999).plusNanos(1);
        assertEquals("next day", LocalDateTime.of(2012, 12, 4, 0, 0), dt);
    }

    public void testLocalDateTimePlusDays() {
        assertEquals("plus day", LocalDateTime.of(2012, 12, 4, 10, 15), LocalDateTime.of(2012, 12, 3, 10, 15).plusDays(1));
    }

    public void testLocalDateTimeMinusHours() {
        assertEquals("minus 25h", LocalDateTime.of(2012, 12, 2, 9, 0), LocalDateTime.of(2012, 12, 3, 10, 0).minusHours(25));
    }

    public void testLocalDateTimeWithNano() {
        assertEquals("withNano", LocalDateTime.of(2012, 12, 3, 10, 15, 30, 999), LocalDateTime.of(2012, 12, 3, 10, 15, 30).withNano(999));
    }

    public void testLocalDateTimeTruncatedToDays() {
        assertEquals("truncate", LocalDateTime.of(2012, 12, 3, 0, 0), LocalDateTime.of(2012, 12, 3, 10, 15, 30).truncatedTo(ChronoUnit.DAYS));
    }

    public void testLocalDateTimeParse() {
        assertEquals("parse", LocalDateTime.of(2012, 12, 3, 10, 15, 30), LocalDateTime.parse("2012-12-03T10:15:30"));
    }

    public void testLocalDateTimeParseInvalid() {
        assertThrows("hour 25", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalDateTime.parse("2012-12-03T25:00");
            }
        });
    }

    public void testLocalDateTimeCompare() {
        LocalDateTime a = LocalDateTime.of(2012, 12, 3, 10, 0);
        LocalDateTime b = LocalDateTime.of(2012, 12, 3, 11, 0);
        assertTrue("a < b", a.compareTo(b) < 0);
        assertTrue("a before b", a.isBefore(b));
    }

    public void testLocalDateTimeGetDayOfWeek() {
        assertEquals("2012-12-03", DayOfWeek.MONDAY, LocalDateTime.of(2012, 12, 3, 10, 0).getDayOfWeek());
    }

    public void testLocalDateTimeWithYearClamps() {
        assertEquals("Feb 29 -> Feb 28", LocalDateTime.of(2011, 2, 28, 10, 0), LocalDateTime.of(2012, 2, 29, 10, 0).withYear(2011));
    }
}
