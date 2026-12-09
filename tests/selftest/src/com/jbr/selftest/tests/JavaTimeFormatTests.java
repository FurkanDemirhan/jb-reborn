package com.jbr.selftest.tests;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.chrono.Chronology;
import java.time.chrono.IsoChronology;
import java.time.chrono.IsoEra;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import static com.jbr.selftest.JbrCheck.*;

public class JavaTimeFormatTests {

    public void testIsoLocalDateFormat() {
        assertEquals("format", "2012-12-03", DateTimeFormatter.ISO_LOCAL_DATE.format(LocalDate.of(2012, 12, 3)));
    }

    public void testIsoLocalDateParse() {
        assertEquals("parse", LocalDate.of(2012, 12, 3), LocalDate.parse("2012-12-03"));
    }

    public void testIsoLocalTimeFormat() {
        assertEquals("format", "10:15:30", DateTimeFormatter.ISO_LOCAL_TIME.format(LocalTime.of(10, 15, 30)));
    }

    public void testIsoLocalTimeFractionRoundTrip() {
        LocalTime t = LocalTime.of(10, 15, 30, 500000000);
        assertEquals("round trip", t, LocalTime.parse(t.format(DateTimeFormatter.ISO_LOCAL_TIME)));
    }

    public void testIsoLocalDateTimeFormat() {
        LocalDateTime dt = LocalDateTime.of(2012, 12, 3, 10, 15, 30);
        assertEquals("format", "2012-12-03T10:15:30", DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(dt));
        assertEquals("round trip", dt, LocalDateTime.parse("2012-12-03T10:15:30"));
    }

    public void testIsoInstantFormat() {
        assertEquals("epoch", "1970-01-01T00:00:00Z", DateTimeFormatter.ISO_INSTANT.format(Instant.EPOCH));
    }

    public void testIsoInstantParse() {
        Instant i = Instant.from(DateTimeFormatter.ISO_INSTANT.parse("1970-01-01T00:00:01.500Z"));
        assertEquals("parse", Instant.ofEpochMilli(1500), i);
    }

    public void testIsoOffsetDateTimeFormat() {
        OffsetDateTime o = OffsetDateTime.of(2012, 12, 3, 10, 15, 30, 0, ZoneOffset.ofHours(2));
        assertEquals("format", "2012-12-03T10:15:30+02:00", DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(o));
    }

    public void testIsoOffsetDateTimeParse() {
        OffsetDateTime o = OffsetDateTime.parse("2012-12-03T10:15:30+02:00");
        assertEquals("offset", ZoneOffset.ofHours(2), o.getOffset());
        assertEquals("hour", 10, o.getHour());
    }

    public void testIsoOrdinalDateFormat() {
        assertEquals("format", "2012-338", DateTimeFormatter.ISO_ORDINAL_DATE.format(LocalDate.of(2012, 12, 3)));
    }

    public void testIsoOrdinalDateParse() {
        assertEquals("parse", LocalDate.of(2012, 12, 3), LocalDate.parse("2012-338", DateTimeFormatter.ISO_ORDINAL_DATE));
    }

    public void testIsoWeekDateFormat() {
        assertEquals("format", "2012-W49-1", DateTimeFormatter.ISO_WEEK_DATE.format(LocalDate.of(2012, 12, 3)));
    }

    public void testIsoWeekDateParse() {
        assertEquals("parse", LocalDate.of(2012, 12, 3), LocalDate.parse("2012-W49-1", DateTimeFormatter.ISO_WEEK_DATE));
    }

    public void testBasicIsoDateFormat() {
        LocalDate d = LocalDate.of(2012, 12, 3);
        assertEquals("format", "20121203", DateTimeFormatter.BASIC_ISO_DATE.format(d));
        assertEquals("parse", d, LocalDate.parse("20121203", DateTimeFormatter.BASIC_ISO_DATE));
    }

    public void testIsoDateParse() {
        assertEquals("parse", LocalDate.of(2012, 12, 3), LocalDate.from(DateTimeFormatter.ISO_DATE.parse("2012-12-03")));
    }

    public void testPatternFormatAndParse() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("uuuu/MM/dd");
        assertEquals("format", "2012/12/03", f.format(LocalDate.of(2012, 12, 3)));
        assertEquals("parse", LocalDate.of(2012, 12, 3), LocalDate.parse("2012/12/03", f));
    }

    public void testPatternLiteral() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("'date='uuuu");
        assertEquals("format", "date=2012", f.format(LocalDate.of(2012, 12, 3)));
    }

    public void testPatternWithLocale() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("uuuu", Locale.US);
        assertEquals("format", "2012", f.format(LocalDate.of(2012, 12, 3)));
    }

    public void testParseInvalidDay() {
        assertThrows("day 32", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.parse("2012-12-32");
            }
        });
    }

    public void testParseInvalidWidth() {
        assertThrows("single digit month", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.parse("2012-2-3");
            }
        });
    }

    public void testAdjusterFirstDayOfMonth() {
        assertEquals("first", LocalDate.of(2012, 12, 1), LocalDate.of(2012, 12, 15).with(TemporalAdjusters.firstDayOfMonth()));
    }

    public void testAdjusterLastDayOfMonth() {
        assertEquals("last", LocalDate.of(2012, 2, 29), LocalDate.of(2012, 2, 10).with(TemporalAdjusters.lastDayOfMonth()));
    }

    public void testAdjusterFirstDayOfNextMonth() {
        assertEquals("next", LocalDate.of(2013, 1, 1), LocalDate.of(2012, 12, 15).with(TemporalAdjusters.firstDayOfNextMonth()));
    }

    public void testAdjusterFirstDayOfYear() {
        assertEquals("first", LocalDate.of(2012, 1, 1), LocalDate.of(2012, 12, 15).with(TemporalAdjusters.firstDayOfYear()));
    }

    public void testAdjusterLastDayOfYear() {
        assertEquals("last", LocalDate.of(2012, 12, 31), LocalDate.of(2012, 12, 15).with(TemporalAdjusters.lastDayOfYear()));
    }

    public void testAdjusterNext() {
        assertEquals("next Monday", LocalDate.of(2012, 12, 10), LocalDate.of(2012, 12, 3).with(TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)));
    }

    public void testAdjusterNextOrSame() {
        assertEquals("same Monday", LocalDate.of(2012, 12, 3), LocalDate.of(2012, 12, 3).with(TemporalAdjusters.nextOrSame(java.time.DayOfWeek.MONDAY)));
    }

    public void testAdjusterPrevious() {
        assertEquals("previous Sunday", LocalDate.of(2012, 12, 2), LocalDate.of(2012, 12, 3).with(TemporalAdjusters.previous(java.time.DayOfWeek.SUNDAY)));
    }

    public void testAdjusterPreviousOrSame() {
        assertEquals("same Monday", LocalDate.of(2012, 12, 3), LocalDate.of(2012, 12, 3).with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)));
    }

    public void testAdjusterDayOfWeekInMonth() {
        assertEquals("second Monday", LocalDate.of(2012, 12, 10), LocalDate.of(2012, 12, 15).with(TemporalAdjusters.dayOfWeekInMonth(2, java.time.DayOfWeek.MONDAY)));
    }

    public void testAdjusterFirstInMonth() {
        assertEquals("first Friday", LocalDate.of(2012, 12, 7), LocalDate.of(2012, 12, 15).with(TemporalAdjusters.firstInMonth(java.time.DayOfWeek.FRIDAY)));
    }

    public void testAdjusterLastInMonth() {
        assertEquals("last Friday", LocalDate.of(2012, 12, 28), LocalDate.of(2012, 12, 15).with(TemporalAdjusters.lastInMonth(java.time.DayOfWeek.FRIDAY)));
    }

    public void testChronoUnitDaysBetween() {
        assertEquals("days", 31L, ChronoUnit.DAYS.between(LocalDate.of(2012, 1, 1), LocalDate.of(2012, 2, 1)));
    }

    public void testChronoUnitMonthsBetweenClamped() {
        assertEquals("months", 1L, ChronoUnit.MONTHS.between(LocalDate.of(2012, 1, 31), LocalDate.of(2012, 3, 1)));
    }

    public void testChronoUnitWeeksBetween() {
        assertEquals("weeks", 2L, ChronoUnit.WEEKS.between(LocalDate.of(2012, 1, 1), LocalDate.of(2012, 1, 15)));
    }

    public void testChronoUnitHoursBetween() {
        assertEquals("hours", 2L, ChronoUnit.HOURS.between(LocalTime.of(10, 0), LocalTime.of(12, 30)));
    }

    public void testChronoUnitMinutesBetween() {
        assertEquals("minutes", 150L, ChronoUnit.MINUTES.between(LocalTime.of(10, 0), LocalTime.of(12, 30)));
    }

    public void testChronoUnitIsDateBased() {
        assertTrue("days", ChronoUnit.DAYS.isDateBased());
        assertTrue("months", ChronoUnit.MONTHS.isDateBased());
        assertFalse("hours", ChronoUnit.HOURS.isDateBased());
        assertFalse("minutes", ChronoUnit.MINUTES.isDateBased());
    }

    public void testChronoUnitIsDurationEstimated() {
        assertFalse("days", ChronoUnit.DAYS.isDurationEstimated());
        assertTrue("months", ChronoUnit.MONTHS.isDurationEstimated());
        assertFalse("hours", ChronoUnit.HOURS.isDurationEstimated());
    }

    public void testChronoUnitGetDuration() {
        assertEquals("days", java.time.Duration.ofHours(24), ChronoUnit.DAYS.getDuration());
        assertEquals("hours", java.time.Duration.ofHours(1), ChronoUnit.HOURS.getDuration());
    }

    public void testIsoChronologyId() {
        assertEquals("id", "ISO", IsoChronology.INSTANCE.getId());
    }

    public void testIsoChronologyDate() {
        assertEquals("date", LocalDate.of(2012, 12, 3), IsoChronology.INSTANCE.date(2012, 12, 3));
    }

    public void testIsoChronologyDateYearDay() {
        assertEquals("day 60", LocalDate.of(2012, 2, 29), IsoChronology.INSTANCE.dateYearDay(2012, 60));
    }

    public void testIsoChronologyIsLeapYear() {
        assertTrue("2012", IsoChronology.INSTANCE.isLeapYear(2012));
        assertFalse("2011", IsoChronology.INSTANCE.isLeapYear(2011));
    }

    public void testIsoChronologyDateEpochDay() {
        assertEquals("epoch day", LocalDate.of(1970, 1, 1), IsoChronology.INSTANCE.dateEpochDay(0));
    }

    public void testIsoChronologyDateNowClock() {
        Clock c = Clock.fixed(Instant.ofEpochMilli(0), ZoneOffset.UTC);
        assertEquals("now", LocalDate.of(1970, 1, 1), IsoChronology.INSTANCE.dateNow(c));
    }

    public void testChronologyOf() {
        Chronology c = Chronology.of("ISO");
        assertEquals("id", "ISO", c.getId());
    }

    public void testIsoChronologyEra() {
        assertEquals("era", IsoEra.CE, IsoChronology.INSTANCE.eraOf(1));
        assertEquals("proleptic year", 2012, IsoChronology.INSTANCE.prolepticYear(IsoEra.CE, 2012));
    }

    public void testDateFromInstantEpoch() {
        assertEquals("epoch", 0L, Date.from(Instant.EPOCH).getTime());
    }

    public void testDateFromInstantMillis() {
        assertEquals("millis", 123456789L, Date.from(Instant.ofEpochMilli(123456789)).getTime());
    }

    public void testDateFromInstantTruncatesNanos() {
        assertEquals("1.5s", 1500L, Date.from(Instant.ofEpochSecond(1, 500000000)).getTime());
    }

    public void testTimeZoneGetTimeZoneOffset() {
        TimeZone tz = TimeZone.getTimeZone("UTC");
        assertNotNull("timezone", tz);
        assertEquals("offset", 0, tz.getOffset(0L));
    }

    public void testCalendarUtcFields() {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.setTimeInMillis(0);
        assertEquals("year", 1970, cal.get(Calendar.YEAR));
        assertEquals("month", Calendar.JANUARY, cal.get(Calendar.MONTH));
        assertEquals("day", 1, cal.get(Calendar.DAY_OF_MONTH));
        assertEquals("dow", Calendar.THURSDAY, cal.get(Calendar.DAY_OF_WEEK));
        assertEquals("hour", 0, cal.get(Calendar.HOUR_OF_DAY));
    }

    public void testCalendarKnownMillis() {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.setTimeInMillis(123456789L);
        assertEquals("year", 1970, cal.get(Calendar.YEAR));
        assertEquals("day", 2, cal.get(Calendar.DAY_OF_MONTH));
        assertEquals("hour", 10, cal.get(Calendar.HOUR_OF_DAY));
        assertEquals("minute", 17, cal.get(Calendar.MINUTE));
        assertEquals("second", 36, cal.get(Calendar.SECOND));
        assertEquals("millis", 789, cal.get(Calendar.MILLISECOND));
    }

    public void testCalendarToLocalDateTime() {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.clear();
        cal.set(2012, Calendar.DECEMBER, 3, 10, 15, 30);
        Instant i = Instant.ofEpochMilli(cal.getTimeInMillis());
        assertEquals("calendar to local", LocalDateTime.of(2012, 12, 3, 10, 15, 30), LocalDateTime.ofInstant(i, ZoneOffset.UTC));
    }

    public void testDateToCalendarRoundTrip() {
        Date d = new Date(123456789L);
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.setTime(d);
        assertEquals("millis", 123456789L, cal.getTimeInMillis());
    }
}
