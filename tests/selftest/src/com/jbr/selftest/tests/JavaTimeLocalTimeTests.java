package com.jbr.selftest.tests;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.assertFalse;

public class JavaTimeLocalTimeTests {

    public void testLocalTimeConstants() {
        assertEquals("LocalTime.MIDNIGHT equals MIN", LocalTime.MIN, LocalTime.MIDNIGHT);
        assertEquals("LocalTime.NOON hour", 12, LocalTime.NOON.getHour());
        assertEquals("LocalTime.MAX hour", 23, LocalTime.MAX.getHour());
        assertEquals("LocalTime.MAX minute", 59, LocalTime.MAX.getMinute());
        assertEquals("LocalTime.MAX second", 59, LocalTime.MAX.getSecond());
        assertEquals("LocalTime.MAX nano", 999999999, LocalTime.MAX.getNano());
    }

    public void testLocalTimeOf() {
        LocalTime t = LocalTime.of(13, 5, 6, 7);
        assertEquals("of hour", 13, t.getHour());
        assertEquals("of minute", 5, t.getMinute());
        assertEquals("of second", 6, t.getSecond());
        assertEquals("of nano", 7, t.getNano());
    }

    public void testLocalTimeOfDefaultsSecondsAndNanos() {
        LocalTime t = LocalTime.of(8, 9);
        assertEquals("of(h,m) second", 0, t.getSecond());
        assertEquals("of(h,m) nano", 0, t.getNano());
    }

    public void testLocalTimeOfInvalidHour() {
        assertThrows("LocalTime.of rejects hour 24", DateTimeException.class, new com.jbr.selftest.JbrCheck.Block() {
            public void run() throws Throwable { LocalTime.of(24, 0); }
        });
    }

    public void testLocalTimeOfInvalidMinute() {
        assertThrows("LocalTime.of rejects minute 60", DateTimeException.class, new com.jbr.selftest.JbrCheck.Block() {
            public void run() throws Throwable { LocalTime.of(0, 60); }
        });
    }

    public void testLocalTimeOfInvalidSecond() {
        assertThrows("LocalTime.of rejects second 60", DateTimeException.class, new com.jbr.selftest.JbrCheck.Block() {
            public void run() throws Throwable { LocalTime.of(0, 0, 60); }
        });
    }

    public void testLocalTimeOfInvalidNano() {
        assertThrows("LocalTime.of rejects nano 1000000000", DateTimeException.class, new com.jbr.selftest.JbrCheck.Block() {
            public void run() throws Throwable { LocalTime.of(0, 0, 0, 1000000000); }
        });
    }

    public void testLocalTimeOfSecondOfDay() {
        assertEquals("ofSecondOfDay 3661", LocalTime.of(1, 1, 1), LocalTime.ofSecondOfDay(3661));
    }

    public void testLocalTimeOfSecondOfDayBoundary() {
        assertEquals("ofSecondOfDay 0", LocalTime.MIN, LocalTime.ofSecondOfDay(0));
        assertEquals("ofSecondOfDay 86399", LocalTime.MAX, LocalTime.ofSecondOfDay(86399).withNano(999999999));
    }

    public void testLocalTimeOfSecondOfDayInvalid() {
        assertThrows("ofSecondOfDay rejects 86400", DateTimeException.class, new com.jbr.selftest.JbrCheck.Block() {
            public void run() throws Throwable { LocalTime.ofSecondOfDay(86400); }
        });
    }

    public void testLocalTimeOfNanoOfDay() {
        assertEquals("ofNanoOfDay 1h2m3s4n", LocalTime.of(1, 2, 3, 4), LocalTime.ofNanoOfDay(3723000000004L));
    }

    public void testLocalTimeOfNanoOfDayInvalid() {
        assertThrows("ofNanoOfDay rejects 86400s", DateTimeException.class, new com.jbr.selftest.JbrCheck.Block() {
            public void run() throws Throwable { LocalTime.ofNanoOfDay(86400000000000L); }
        });
    }

    public void testLocalTimeToSecondOfDay() {
        assertEquals("toSecondOfDay", 3661, LocalTime.of(1, 1, 1).toSecondOfDay());
    }

    public void testLocalTimeToNanoOfDay() {
        assertEquals("toNanoOfDay", 3723000000004L, LocalTime.of(1, 2, 3, 4).toNanoOfDay());
    }

    public void testLocalTimeSecondOfDayRoundTrip() {
        LocalTime t = LocalTime.of(22, 33, 44);
        assertEquals("secondOfDay round-trip", t, LocalTime.ofSecondOfDay(t.toSecondOfDay()));
    }

    public void testLocalTimeNanoOfDayRoundTrip() {
        LocalTime t = LocalTime.of(22, 33, 44, 555666777);
        assertEquals("nanoOfDay round-trip", t, LocalTime.ofNanoOfDay(t.toNanoOfDay()));
    }

    public void testLocalTimePlusHoursAcrossMidnight() {
        assertEquals("plusHours wraps midnight", LocalTime.of(0, 30), LocalTime.of(23, 30).plusHours(1));
    }

    public void testLocalTimeMinusHoursAcrossMidnight() {
        assertEquals("minusHours wraps midnight", LocalTime.of(23, 30), LocalTime.of(0, 30).minusHours(1));
    }

    public void testLocalTimePlusMinutesAcrossMidnight() {
        assertEquals("plusMinutes wraps midnight", LocalTime.of(0, 1), LocalTime.of(23, 59).plusMinutes(2));
    }

    public void testLocalTimeMinusMinutesAcrossMidnight() {
        assertEquals("minusMinutes wraps midnight", LocalTime.of(23, 59), LocalTime.of(0, 1).minusMinutes(2));
    }

    public void testLocalTimePlusSecondsAcrossMidnight() {
        assertEquals("plusSeconds wraps midnight", LocalTime.of(0, 0, 1), LocalTime.of(23, 59, 59).plusSeconds(2));
    }

    public void testLocalTimePlusNanosWrapsAtMax() {
        assertEquals("MAX plus 1ns is MIN", LocalTime.MIN, LocalTime.MAX.plusNanos(1));
    }

    public void testLocalTimeMinusNanosWrapsAtMin() {
        assertEquals("MIN minus 1ns is MAX", LocalTime.MAX, LocalTime.MIN.minusNanos(1));
    }

    public void testLocalTimePlusZeroIsSame() {
        LocalTime t = LocalTime.of(7, 8, 9);
        assertEquals("plus zero", t, t.plusHours(0).plusMinutes(0).plusSeconds(0).plusNanos(0));
    }

    public void testLocalTimePlusDuration() {
        assertEquals("plus Duration 25h", LocalTime.of(1, 0), LocalTime.of(0, 0).plus(Duration.ofHours(25)));
    }

    public void testLocalTimeMinusDuration() {
        assertEquals("minus Duration 25h", LocalTime.of(23, 0), LocalTime.of(0, 0).minus(Duration.ofHours(25)));
    }

    public void testLocalTimeWithHour() {
        assertEquals("withHour", LocalTime.of(3, 4, 5), LocalTime.of(1, 4, 5).withHour(3));
    }

    public void testLocalTimeWithMinute() {
        assertEquals("withMinute", LocalTime.of(1, 9, 5), LocalTime.of(1, 4, 5).withMinute(9));
    }

    public void testLocalTimeWithSecond() {
        assertEquals("withSecond", LocalTime.of(1, 4, 9), LocalTime.of(1, 4, 5).withSecond(9));
    }

    public void testLocalTimeWithNano() {
        assertEquals("withNano", LocalTime.of(1, 4, 5, 9), LocalTime.of(1, 4, 5).withNano(9));
    }

    public void testLocalTimeWithInvalidHour() {
        assertThrows("withHour rejects 24", DateTimeException.class, new com.jbr.selftest.JbrCheck.Block() {
            public void run() throws Throwable { LocalTime.NOON.withHour(24); }
        });
    }

    public void testLocalTimeTruncatedToHours() {
        assertEquals("truncatedTo HOURS", LocalTime.of(12, 0), LocalTime.of(12, 34, 56, 789).truncatedTo(ChronoUnit.HOURS));
    }

    public void testLocalTimeTruncatedToMinutes() {
        assertEquals("truncatedTo MINUTES", LocalTime.of(12, 34), LocalTime.of(12, 34, 56, 789).truncatedTo(ChronoUnit.MINUTES));
    }

    public void testLocalTimeTruncatedToSeconds() {
        assertEquals("truncatedTo SECONDS", LocalTime.of(12, 34, 56), LocalTime.of(12, 34, 56, 789).truncatedTo(ChronoUnit.SECONDS));
    }

    public void testLocalTimeTruncatedToNanosIsIdentity() {
        LocalTime t = LocalTime.of(12, 34, 56, 789);
        assertEquals("truncatedTo NANOS", t, t.truncatedTo(ChronoUnit.NANOS));
    }

    public void testLocalTimeCompareTo() {
        assertTrue("earlier compareTo < 0", LocalTime.of(10, 0).compareTo(LocalTime.of(11, 0)) < 0);
        assertTrue("later compareTo > 0", LocalTime.of(11, 0).compareTo(LocalTime.of(10, 0)) > 0);
        assertEquals("equal compareTo", 0, LocalTime.of(10, 0).compareTo(LocalTime.of(10, 0)));
    }

    public void testLocalTimeIsBeforeAfter() {
        assertTrue("10:00 isBefore 11:00", LocalTime.of(10, 0).isBefore(LocalTime.of(11, 0)));
        assertTrue("11:00 isAfter 10:00", LocalTime.of(11, 0).isAfter(LocalTime.of(10, 0)));
        assertFalse("10:00 is not after itself", LocalTime.of(10, 0).isAfter(LocalTime.of(10, 0)));
    }

    public void testLocalTimeEquals() {
        assertEquals("equals same values", LocalTime.of(1, 2, 3, 4), LocalTime.of(1, 2, 3, 4));
        assertFalse("not equals different nano", LocalTime.of(1, 2, 3, 4).equals(LocalTime.of(1, 2, 3, 5)));
    }

    public void testLocalTimeToString() {
        assertEquals("MIDNIGHT toString", "00:00", LocalTime.MIDNIGHT.toString());
        assertEquals("NOON toString", "12:00", LocalTime.NOON.toString());
        assertEquals("toString with seconds", "13:05:06", LocalTime.of(13, 5, 6).toString());
    }

    public void testLocalTimeFormatIso() {
        assertEquals("ISO_LOCAL_TIME format", "13:05:06", DateTimeFormatter.ISO_LOCAL_TIME.format(LocalTime.of(13, 5, 6)));
    }

    public void testLocalTimeParseIso() {
        assertEquals("parse ISO hour minute", LocalTime.of(13, 5), LocalTime.parse("13:05"));
        assertEquals("parse ISO with seconds", LocalTime.of(13, 5, 6), LocalTime.parse("13:05:06"));
    }

    public void testLocalTimeParseIsoNanos() {
        assertEquals("parse ISO nanos", LocalTime.of(13, 5, 6, 123456789), LocalTime.parse("13:05:06.123456789"));
    }

    public void testLocalTimeFormatPattern() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("HH:mm:ss");
        assertEquals("pattern format", "13:05:06", f.format(LocalTime.of(13, 5, 6)));
    }

    public void testLocalTimeParsePattern() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("HH:mm:ss");
        assertEquals("pattern parse", LocalTime.of(13, 5, 6), LocalTime.parse("13:05:06", f));
    }

    public void testLocalTimePatternRoundTrip() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("HH:mm:ss");
        LocalTime t = LocalTime.of(23, 59, 59);
        assertEquals("pattern round-trip", t, LocalTime.parse(f.format(t), f));
    }

    public void testLocalTimeParseInvalid() {
        assertThrows("parse rejects 24:00", DateTimeParseException.class, new com.jbr.selftest.JbrCheck.Block() {
            public void run() throws Throwable { LocalTime.parse("24:00"); }
        });
    }

    public void testLocalDateTimeOf() {
        LocalDateTime d = LocalDateTime.of(2020, 2, 29, 23, 59, 59, 123456789);
        assertEquals("LDT year", 2020, d.getYear());
        assertEquals("LDT month", 2, d.getMonthValue());
        assertEquals("LDT day", 29, d.getDayOfMonth());
        assertEquals("LDT time", LocalTime.of(23, 59, 59, 123456789), d.toLocalTime());
    }

    public void testLocalDateTimeOfDateAndTime() {
        LocalDateTime d = LocalDateTime.of(LocalDate.of(2021, 1, 2), LocalTime.of(3, 4, 5));
        assertEquals("LDT of(date,time)", LocalDateTime.of(2021, 1, 2, 3, 4, 5), d);
    }

    public void testLocalDateTimeToString() {
        assertEquals("LDT toString", "2020-01-02T03:04:05", LocalDateTime.of(2020, 1, 2, 3, 4, 5).toString());
    }

    public void testLocalDateTimeFormatIso() {
        LocalDateTime d = LocalDateTime.of(2020, 1, 2, 3, 4, 5);
        assertEquals("ISO_LOCAL_DATE_TIME format", "2020-01-02T03:04:05", DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(d));
    }

    public void testLocalDateTimeParseIso() {
        assertEquals("parse LDT ISO", LocalDateTime.of(2020, 1, 2, 3, 4, 5), LocalDateTime.parse("2020-01-02T03:04:05"));
    }

    public void testLocalDateTimeParseIsoNanos() {
        assertEquals("parse LDT ISO nanos", LocalDateTime.of(2020, 1, 2, 3, 4, 5, 123456789),
                LocalDateTime.parse("2020-01-02T03:04:05.123456789"));
    }

    public void testLocalDateTimePlusHoursAcrossMidnight() {
        LocalDateTime d = LocalDateTime.of(2020, 1, 1, 23, 30);
        assertEquals("LDT plusHours across midnight", LocalDateTime.of(2020, 1, 2, 0, 30), d.plusHours(1));
    }

    public void testLocalDateTimeMinusHoursAcrossMidnight() {
        LocalDateTime d = LocalDateTime.of(2020, 1, 1, 0, 30);
        assertEquals("LDT minusHours across midnight", LocalDateTime.of(2019, 12, 31, 23, 30), d.minusHours(1));
    }

    public void testLocalDateTimePlusDaysAcrossYear() {
        LocalDateTime d = LocalDateTime.of(2020, 12, 31, 12, 0);
        assertEquals("LDT plusDays across year", LocalDateTime.of(2021, 1, 1, 12, 0), d.plusDays(1));
    }

    public void testLocalDateTimeMinusDaysAcrossLeapDay() {
        LocalDateTime d = LocalDateTime.of(2020, 3, 1, 0, 0);
        assertEquals("LDT minusDays across leap day", LocalDateTime.of(2020, 2, 29, 0, 0), d.minusDays(1));
    }

    public void testLocalDateTimePlusNanosAcrossMidnight() {
        LocalDateTime d = LocalDateTime.of(2020, 1, 1, 23, 59, 59, 999999999);
        assertEquals("LDT plusNanos across midnight", LocalDateTime.of(2020, 1, 2, 0, 0), d.plusNanos(1));
    }

    public void testLocalDateTimeWithHour() {
        assertEquals("LDT withHour", LocalDateTime.of(2020, 1, 2, 9, 4, 5), LocalDateTime.of(2020, 1, 2, 3, 4, 5).withHour(9));
    }

    public void testLocalDateTimeWithMinute() {
        assertEquals("LDT withMinute", LocalDateTime.of(2020, 1, 2, 3, 9, 5), LocalDateTime.of(2020, 1, 2, 3, 4, 5).withMinute(9));
    }

    public void testLocalDateTimeWithSecond() {
        assertEquals("LDT withSecond", LocalDateTime.of(2020, 1, 2, 3, 4, 9), LocalDateTime.of(2020, 1, 2, 3, 4, 5).withSecond(9));
    }

    public void testLocalDateTimeWithNano() {
        assertEquals("LDT withNano", LocalDateTime.of(2020, 1, 2, 3, 4, 5, 9), LocalDateTime.of(2020, 1, 2, 3, 4, 5).withNano(9));
    }

    public void testLocalDateTimeWithDateFields() {
        LocalDateTime d = LocalDateTime.of(2020, 1, 2, 3, 4, 5);
        assertEquals("LDT withYear", LocalDateTime.of(2021, 1, 2, 3, 4, 5), d.withYear(2021));
        assertEquals("LDT withMonth", LocalDateTime.of(2020, 6, 2, 3, 4, 5), d.withMonth(6));
        assertEquals("LDT withDayOfMonth", LocalDateTime.of(2020, 1, 9, 3, 4, 5), d.withDayOfMonth(9));
    }

    public void testLocalDateTimeTruncatedToHours() {
        LocalDateTime d = LocalDateTime.of(2020, 1, 2, 3, 4, 5, 6);
        assertEquals("LDT truncatedTo HOURS", LocalDateTime.of(2020, 1, 2, 3, 0), d.truncatedTo(ChronoUnit.HOURS));
    }

    public void testLocalDateTimeCompareTo() {
        assertTrue("LDT earlier compareTo < 0",
                LocalDateTime.of(2020, 1, 1, 10, 0).compareTo(LocalDateTime.of(2020, 1, 1, 11, 0)) < 0);
        assertEquals("LDT equal compareTo", 0,
                LocalDateTime.of(2020, 1, 1, 10, 0).compareTo(LocalDateTime.of(2020, 1, 1, 10, 0)));
    }

    public void testLocalDateTimeIsBeforeAfter() {
        assertTrue("LDT isBefore", LocalDateTime.of(2020, 1, 1, 10, 0).isBefore(LocalDateTime.of(2020, 1, 1, 11, 0)));
        assertTrue("LDT isAfter", LocalDateTime.of(2020, 1, 1, 11, 0).isAfter(LocalDateTime.of(2020, 1, 1, 10, 0)));
        assertFalse("LDT not after itself", LocalDateTime.of(2020, 1, 1, 10, 0).isAfter(LocalDateTime.of(2020, 1, 1, 10, 0)));
    }

    public void testLocalDateTimeToLocalDateAndTime() {
        LocalDateTime d = LocalDateTime.of(2020, 1, 2, 3, 4, 5);
        assertEquals("LDT toLocalDate", LocalDate.of(2020, 1, 2), d.toLocalDate());
        assertEquals("LDT toLocalTime", LocalTime.of(3, 4, 5), d.toLocalTime());
    }

    public void testLocalDateTimeParseInvalid() {
        assertThrows("LDT parse rejects hour 24", DateTimeParseException.class, new com.jbr.selftest.JbrCheck.Block() {
            public void run() throws Throwable { LocalDateTime.parse("2020-01-01T24:00"); }
        });
    }
}
