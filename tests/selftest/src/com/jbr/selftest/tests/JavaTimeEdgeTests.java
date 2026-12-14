package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import com.jbr.selftest.JbrCheck;
import java.time.*;
import java.time.chrono.*;
import java.time.format.*;
import java.time.temporal.*;
import java.util.*;

public class JavaTimeEdgeTests {

    private static final ZoneId ISTANBUL = ZoneId.of("Europe/Istanbul");
    private static final ZoneOffset PLUS3 = ZoneOffset.ofHours(3);

    public void testLocalDateMinMaxEpochDayRoundTrip() {
        assertEquals("LocalDate.MIN epoch round trip", LocalDate.MIN,
                LocalDate.ofEpochDay(LocalDate.MIN.toEpochDay()));
        assertEquals("LocalDate.MAX epoch round trip", LocalDate.MAX,
                LocalDate.ofEpochDay(LocalDate.MAX.toEpochDay()));
    }

    public void testLocalDateYearBounds() {
        assertEquals("Year.MIN_VALUE is LocalDate.MIN", LocalDate.MIN,
                LocalDate.of(Year.MIN_VALUE, 1, 1));
        assertEquals("Year.MAX_VALUE is LocalDate.MAX", LocalDate.MAX,
                LocalDate.of(Year.MAX_VALUE, 12, 31));
    }

    public void testLocalDateLeapYear1900() {
        assertFalse("1900 is not a leap year", LocalDate.of(1900, 1, 1).isLeapYear());
    }

    public void testLocalDateLeapYear2000() {
        assertTrue("2000 is a leap year", LocalDate.of(2000, 1, 1).isLeapYear());
    }

    public void testLocalDateInvalidLeapDayThrows() {
        assertThrows("LocalDate.of rejects 2019-02-29", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        LocalDate.of(2019, 2, 29);
                    }
                });
    }

    public void testLocalDatePlusDaysAcrossLeapDay() {
        LocalDate feb28 = LocalDate.of(2020, 2, 28);
        assertEquals("plus one day reaches leap day", LocalDate.of(2020, 2, 29),
                feb28.plusDays(1));
        assertEquals("plus two days reaches March", LocalDate.of(2020, 3, 1),
                feb28.plusDays(2));
    }

    public void testLocalDatePlusMonthsClampsToEndOfMonth() {
        LocalDate jan31 = LocalDate.of(2020, 1, 31);
        assertEquals("January 31 plus one month clamps", LocalDate.of(2020, 2, 29),
                jan31.plusMonths(1));
        assertEquals("January 31 plus two months", LocalDate.of(2020, 3, 31),
                jan31.plusMonths(2));
    }

    public void testLocalDateMinusMonthsClampsToEndOfMonth() {
        assertEquals("March 31 minus one month clamps", LocalDate.of(2020, 2, 29),
                LocalDate.of(2020, 3, 31).minusMonths(1));
    }

    public void testLocalDateWithDayOfMonthInvalidThrows() {
        assertThrows("withDayOfMonth rejects February 30", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        LocalDate.of(2020, 2, 1).withDayOfMonth(30);
                    }
                });
    }

    public void testLocalDateAtStartOfDayKeepsDate() {
        LocalDate date = LocalDate.of(2020, 2, 29);
        ZonedDateTime start = date.atStartOfDay(ISTANBUL);
        assertEquals("start of day keeps date", date, start.toLocalDate());
        assertEquals("start of day is midnight", LocalTime.MIN, start.toLocalTime());
    }

    public void testLocalDateUntilDays() {
        LocalDate start = LocalDate.of(2019, 12, 31);
        LocalDate end = LocalDate.of(2020, 3, 1);
        assertEquals("days between across leap day", 61L, ChronoUnit.DAYS.between(start, end));
    }

    public void testLocalDateIsSupportedFields() {
        LocalDate date = LocalDate.of(2020, 2, 29);
        assertTrue("date supports day of month", date.isSupported(ChronoField.DAY_OF_MONTH));
        assertFalse("date does not support hour", date.isSupported(ChronoField.HOUR_OF_DAY));
    }

    public void testLocalDateGetUnsupportedFieldThrows() {
        assertThrows("get(hour) is unsupported", UnsupportedTemporalTypeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        LocalDate.of(2020, 2, 29).get(ChronoField.HOUR_OF_DAY);
                    }
                });
    }

    public void testLocalDateRangeDayOfMonthLeapFebruary() {
        ValueRange range = LocalDate.of(2020, 2, 1).range(ChronoField.DAY_OF_MONTH);
        assertEquals("leap February minimum day", 1L, range.getMinimum());
        assertEquals("leap February maximum day", 29L, range.getMaximum());
    }

    public void testLocalTimeConstantsNanoOfDay() {
        assertEquals("LocalTime.MIN nano of day", 0L, LocalTime.MIN.toNanoOfDay());
        assertEquals("LocalTime.MAX nano of day", 86399999999999L,
                LocalTime.MAX.toNanoOfDay());
    }

    public void testLocalTimeOfSecondOfDayBounds() {
        assertEquals("second of day zero", LocalTime.MIN, LocalTime.ofSecondOfDay(0));
        assertEquals("last second of day", LocalTime.of(23, 59, 59),
                LocalTime.ofSecondOfDay(86399));
        assertThrows("second of day 86400 is invalid", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        LocalTime.ofSecondOfDay(86400);
                    }
                });
    }

    public void testLocalTimeOfNanoOfDayBounds() {
        assertEquals("nano of day zero", LocalTime.MIN, LocalTime.ofNanoOfDay(0));
        assertEquals("maximum nano of day", LocalTime.MAX,
                LocalTime.ofNanoOfDay(86399999999999L));
        assertThrows("nano of day above maximum is invalid", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        LocalTime.ofNanoOfDay(86400000000000L);
                    }
                });
    }

    public void testLocalTimeMaxPlusNanosWraps() {
        assertEquals("max time plus one nano wraps to min", LocalTime.MIN,
                LocalTime.MAX.plusNanos(1));
    }

    public void testLocalTimeMinMinusNanosWraps() {
        assertEquals("min time minus one nano wraps to max", LocalTime.MAX,
                LocalTime.MIN.minusNanos(1));
    }

    public void testLocalTimeTruncatedToHour() {
        assertEquals("truncate to hour", LocalTime.of(13, 0),
                LocalTime.of(13, 45, 59, 123456789).truncatedTo(ChronoUnit.HOURS));
    }

    public void testLocalTimeTruncatedToDay() {
        assertEquals("truncate to day", LocalTime.MIN,
                LocalTime.of(13, 45, 59).truncatedTo(ChronoUnit.DAYS));
    }

    public void testLocalTimeToSecondOfDayRoundTrip() {
        LocalTime time = LocalTime.of(12, 34, 56);
        assertEquals("second of day value", 45296, time.toSecondOfDay());
        assertEquals("ofSecondOfDay round trip", time,
                LocalTime.ofSecondOfDay(time.toSecondOfDay()));
    }

    public void testLocalTimePlusHoursWraps() {
        assertEquals("midnight after 23:30 plus one hour", LocalTime.of(0, 30),
                LocalTime.of(23, 30).plusHours(1));
    }

    public void testLocalTimeCompareToAcrossMidnight() {
        assertTrue("23:59 is after 00:00",
                LocalTime.of(23, 59).compareTo(LocalTime.MIDNIGHT) > 0);
    }

    public void testLocalTimeWithNanoInvalidThrows() {
        assertThrows("withNano rejects one billion", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        LocalTime.NOON.withNano(1000000000);
                    }
                });
    }

    public void testLocalTimeRangeNanoOfDay() {
        ValueRange range = LocalTime.NOON.range(ChronoField.NANO_OF_DAY);
        assertEquals("nano of day minimum", 0L, range.getMinimum());
        assertEquals("nano of day maximum", 86399999999999L, range.getMaximum());
    }

    public void testLocalDateTimeEpochSecondRoundTrip() {
        LocalDateTime dateTime = LocalDateTime.of(2020, 2, 29, 12, 34, 56, 123456789);
        ZoneOffset offset = ZoneOffset.ofHours(5);
        long epochSecond = dateTime.toEpochSecond(offset);
        assertEquals("LocalDateTime epoch second round trip", dateTime,
                LocalDateTime.ofEpochSecond(epochSecond, dateTime.getNano(), offset));
    }

    public void testLocalDateTimeOfEpochSecondNormalizesNano() {
        assertThrows("nano out of range is rejected", DateTimeException.class, new Block() {
            public void run() {
                LocalDateTime.ofEpochSecond(0, 1500000000, ZoneOffset.UTC);
            }
        });
    }

    public void testLocalDateTimeAtZoneKeepsLocalFields() {
        LocalDateTime dateTime = LocalDateTime.of(2020, 6, 1, 12, 0);
        ZonedDateTime zoned = dateTime.atZone(ISTANBUL);
        assertEquals("atZone keeps local date time", dateTime, zoned.toLocalDateTime());
        assertEquals("atZone instant matches offset", dateTime.toInstant(zoned.getOffset()),
                zoned.toInstant());
    }

    public void testLocalDateTimeToStringOmitsZeroSeconds() {
        assertEquals("seconds omitted when zero", "2020-02-29T12:30",
                LocalDateTime.of(2020, 2, 29, 12, 30).toString());
    }

    public void testLocalDateTimeCompareTo() {
        assertTrue("later date time compares greater",
                LocalDateTime.of(2020, 2, 29, 12, 0)
                        .compareTo(LocalDateTime.of(2020, 2, 29, 11, 59)) > 0);
    }

    public void testLocalDateTimeAtOffset() {
        LocalDateTime dateTime = LocalDateTime.of(2020, 2, 29, 12, 0);
        OffsetDateTime offsetDateTime = dateTime.atOffset(PLUS3);
        assertEquals("atOffset keeps local time", dateTime,
                offsetDateTime.toLocalDateTime());
        assertEquals("atOffset keeps offset", PLUS3, offsetDateTime.getOffset());
    }

    public void testZonedDateTimeWithZoneSameInstant() {
        ZonedDateTime original = ZonedDateTime.of(2020, 1, 1, 0, 0, 0, 0, PLUS3);
        ZonedDateTime utc = original.withZoneSameInstant(ZoneOffset.UTC);
        assertEquals("same instant is preserved", original.toInstant(), utc.toInstant());
        assertEquals("UTC local date moved back", LocalDate.of(2019, 12, 31),
                utc.toLocalDate());
        assertEquals("UTC local hour moved back", 21, utc.getHour());
    }

    public void testZonedDateTimeWithZoneSameLocalChangesInstant() {
        ZonedDateTime original = ZonedDateTime.of(2020, 1, 1, 0, 0, 0, 0, PLUS3);
        ZonedDateTime utc = original.withZoneSameLocal(ZoneOffset.UTC);
        assertEquals("same local time is preserved", original.toLocalDateTime(),
                utc.toLocalDateTime());
        assertFalse("instant changes when offset changes", original.toInstant()
                .equals(utc.toInstant()));
    }

    public void testZonedDateTimeOfInstantAtOffset() {
        ZonedDateTime zoned = ZonedDateTime.ofInstant(Instant.EPOCH, ZoneOffset.ofHours(5));
        assertEquals("epoch at plus five is five o'clock", LocalTime.of(5, 0),
                zoned.toLocalTime());
    }

    public void testZonedDateTimeToOffsetDateTime() {
        ZonedDateTime zoned = ZonedDateTime.of(2020, 2, 29, 23, 59, 59, 0, ISTANBUL);
        OffsetDateTime offsetDateTime = zoned.toOffsetDateTime();
        assertEquals("offset date time keeps instant", zoned.toInstant(),
                offsetDateTime.toInstant());
        assertEquals("offset date time keeps offset", zoned.getOffset(),
                offsetDateTime.getOffset());
    }

    public void testZonedDateTimeTruncatedToDays() {
        ZonedDateTime zoned = ZonedDateTime.of(2020, 2, 29, 12, 34, 56, 0, ISTANBUL);
        assertEquals("truncated to day is midnight", LocalTime.MIN,
                zoned.truncatedTo(ChronoUnit.DAYS).toLocalTime());
    }

    public void testZonedDateTimeIstanbulInstantRoundTrip() {
        ZonedDateTime zoned = ZonedDateTime.of(2020, 6, 1, 12, 0, 0, 0, ISTANBUL);
        assertEquals("Istanbul round trip", zoned,
                ZonedDateTime.ofInstant(zoned.toInstant(), ISTANBUL));
        assertEquals("Istanbul zone id", "Europe/Istanbul", zoned.getZone().getId());
    }

    public void testOffsetDateTimeEpochSecondRoundTrip() {
        OffsetDateTime dateTime = OffsetDateTime.of(2020, 2, 29, 12, 34, 56, 123456789, PLUS3);
        assertEquals("OffsetDateTime epoch second round trip", dateTime,
                OffsetDateTime.ofInstant(Instant.ofEpochSecond(dateTime.toEpochSecond(),
                        dateTime.getNano()), dateTime.getOffset()));
    }

    public void testOffsetDateTimeWithOffsetSameInstant() {
        OffsetDateTime original = OffsetDateTime.of(2020, 1, 1, 12, 0, 0, 0, PLUS3);
        OffsetDateTime utc = original.withOffsetSameInstant(ZoneOffset.UTC);
        assertEquals("same instant preserved", original.toInstant(), utc.toInstant());
        assertEquals("local hour shifted to nine", 9, utc.getHour());
    }

    public void testOffsetDateTimeWithOffsetSameLocal() {
        OffsetDateTime original = OffsetDateTime.of(2020, 1, 1, 12, 0, 0, 0, PLUS3);
        OffsetDateTime utc = original.withOffsetSameLocal(ZoneOffset.UTC);
        assertEquals("same local time preserved", original.toLocalDateTime(),
                utc.toLocalDateTime());
        assertFalse("instant differs", original.toInstant().equals(utc.toInstant()));
    }

    public void testOffsetDateTimeToZonedDateTime() {
        OffsetDateTime offsetDateTime = OffsetDateTime.of(2020, 1, 1, 12, 0, 0, 0, PLUS3);
        assertEquals("zoned zone is the offset", PLUS3,
                offsetDateTime.toZonedDateTime().getZone());
    }

    public void testOffsetDateTimeToString() {
        assertEquals("offset date time string", "2020-02-29T23:59:59+03:00",
                OffsetDateTime.of(2020, 2, 29, 23, 59, 59, 0, PLUS3).toString());
    }

    public void testInstantEpochMilliNegative() {
        assertEquals("negative instant to epoch milli", -500L,
                Instant.ofEpochSecond(-1, 500000000).toEpochMilli());
    }

    public void testInstantOfEpochMilliRoundTripNegative() {
        assertEquals("negative epoch milli round trip", -1234L,
                Instant.ofEpochMilli(-1234L).toEpochMilli());
    }

    public void testInstantTruncatedToMillis() {
        assertEquals("truncate to millis", Instant.ofEpochMilli(1999),
                Instant.ofEpochSecond(1, 999999999).truncatedTo(ChronoUnit.MILLIS));
    }

    public void testInstantUntilDuration() {
        assertEquals("instant until duration", Duration.ofMillis(1500),
                Instant.EPOCH.until(Instant.ofEpochMilli(1500), ChronoUnit.NANOS) == 0
                        ? Duration.ofMillis(1500) : Duration.between(Instant.EPOCH,
                        Instant.ofEpochMilli(1500)));
    }

    public void testInstantMinusDuration() {
        assertEquals("instant minus duration", Instant.ofEpochSecond(-1),
                Instant.EPOCH.minus(Duration.ofSeconds(1)));
    }

    public void testInstantCompareTo() {
        assertTrue("later instant compares greater",
                Instant.ofEpochSecond(1).compareTo(Instant.EPOCH) > 0);
    }

    public void testInstantMaxPlusThrows() {
        assertThrows("Instant.MAX plus one second overflows", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        Instant.MAX.plusSeconds(1);
                    }
                });
    }

    public void testInstantMinMinusThrows() {
        assertThrows("Instant.MIN minus one second overflows", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        Instant.MIN.minusSeconds(1);
                    }
                });
    }

    public void testDurationOfSecondsNormalizesNegative() {
        assertEquals("negative duration normalizes", Duration.ofMillis(-500),
                Duration.ofSeconds(-1, 500000000));
    }

    public void testDurationGetSecondsAndNanoNegative() {
        Duration duration = Duration.ofSeconds(0, -1);
        assertEquals("negative duration seconds", -1L, duration.getSeconds());
        assertEquals("negative duration nano", 999999999L, duration.getNano());
    }

    public void testDurationPlusSecondsOverflow() {
        assertThrows("duration plus overflows", ArithmeticException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        Duration.ofSeconds(Long.MAX_VALUE).plusSeconds(1);
                    }
                });
    }

    public void testDurationToNanosOverflow() {
        assertThrows("duration toNanos overflows", ArithmeticException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        Duration.ofSeconds(Long.MAX_VALUE).toNanos();
                    }
                });
    }

    public void testDurationToMillisTruncatesPositive() {
        assertEquals("toMillis truncates", 1L, Duration.ofNanos(1999999).toMillis());
    }

    public void testDurationDividedByZero() {
        assertThrows("duration divide by zero", ArithmeticException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        Duration.ofSeconds(1).dividedBy(0);
                    }
                });
    }

    public void testDurationBetweenInstants() {
        assertEquals("duration between instants", Duration.ofMillis(2500),
                Duration.between(Instant.EPOCH, Instant.ofEpochMilli(2500)));
    }

    public void testDurationParseIso() {
        assertEquals("parse PT1H30M", Duration.ofMinutes(90), Duration.parse("PT1H30M"));
    }

    public void testDurationParseNegativeFraction() {
        assertEquals("parse -PT1.5S", Duration.ofMillis(-1500), Duration.parse("-PT1.5S"));
    }

    public void testDurationParseInvalidThrows() {
        assertThrows("invalid duration text", DateTimeParseException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        Duration.parse("1H");
                    }
                });
    }

    public void testDurationToStringFraction() {
        assertEquals("duration string", "PT1H1M1.5S",
                Duration.ofSeconds(3661, 500000000).toString());
    }

    public void testDurationCompare() {
        assertTrue("longer duration compares greater",
                Duration.ofSeconds(2).compareTo(Duration.ofSeconds(1)) > 0);
    }

    public void testPeriodNormalized() {
        assertEquals("period normalization", Period.of(2, 1, 0),
                Period.of(0, 25, 0).normalized());
    }

    public void testPeriodAddToEndOfMonth() {
        assertEquals("period add clamps to month end", LocalDate.of(2020, 2, 29),
                Period.ofMonths(1).addTo(LocalDate.of(2020, 1, 31)));
    }

    public void testPeriodSubtractFromEndOfMonth() {
        assertEquals("negative period clamps to month end", LocalDate.of(2020, 2, 29),
                Period.ofMonths(-1).addTo(LocalDate.of(2020, 3, 31)));
    }

    public void testPeriodParseIso() {
        assertEquals("parse period", Period.of(1, 2, 3), Period.parse("P1Y2M3D"));
    }

    public void testPeriodParseNegativeDay() {
        assertEquals("parse negative period", Period.ofDays(-1), Period.parse("-P1D"));
    }

    public void testPeriodToString() {
        assertEquals("period string", "P1Y2M3D", Period.of(1, 2, 3).toString());
        assertEquals("zero period string", "P0D", Period.ZERO.toString());
    }

    public void testPeriodIsNegativeDaysOnly() {
        assertTrue("negative days period", Period.ofDays(-1).isNegative());
        assertFalse("positive days period", Period.ofDays(1).isNegative());
    }

    public void testPeriodZeroIsZero() {
        assertTrue("Period.ZERO is zero", Period.ZERO.isZero());
        assertFalse("Period.ofDays(1) is not zero", Period.ofDays(1).isZero());
    }

    public void testYearIsLeap() {
        assertTrue("2000 leap", Year.of(2000).isLeap());
        assertFalse("1900 not leap", Year.of(1900).isLeap());
        assertTrue("2024 leap", Year.of(2024).isLeap());
    }

    public void testYearAtDayLeap() {
        assertEquals("day 60 of leap year", LocalDate.of(2020, 2, 29),
                Year.of(2020).atDay(60));
    }

    public void testYearAtDayInvalidNonLeapThrows() {
        assertThrows("day 366 invalid in 2019", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        Year.of(2019).atDay(366);
                    }
                });
    }

    public void testYearAtMonthAtDay() {
        assertEquals("year at month at day", LocalDate.of(2020, 2, 29),
                Year.of(2020).atMonth(2).atDay(29));
    }

    public void testYearLength() {
        assertEquals("leap year length", 366, Year.of(2020).length());
        assertEquals("common year length", 365, Year.of(2019).length());
    }

    public void testYearIsValidMonthDay() {
        assertTrue("2020 accepts February 29", Year.of(2020)
                .isValidMonthDay(MonthDay.of(2, 29)));
        assertFalse("2019 rejects February 29", Year.of(2019)
                .isValidMonthDay(MonthDay.of(2, 29)));
    }

    public void testYearMonthLengthOfMonthLeap() {
        assertEquals("2020-02 length", 29, YearMonth.of(2020, 2).lengthOfMonth());
        assertEquals("2019-02 length", 28, YearMonth.of(2019, 2).lengthOfMonth());
    }

    public void testYearMonthAtEndOfMonth() {
        assertEquals("2020-02 end", LocalDate.of(2020, 2, 29),
                YearMonth.of(2020, 2).atEndOfMonth());
    }

    public void testYearMonthPlusMonthsWrapsYear() {
        assertEquals("December plus one month", YearMonth.of(2021, 1),
                YearMonth.of(2020, 12).plusMonths(1));
    }

    public void testYearMonthMinusMonthsWrapsYear() {
        assertEquals("January minus one month", YearMonth.of(2019, 12),
                YearMonth.of(2020, 1).minusMonths(1));
    }

    public void testYearMonthIsValidDay() {
        assertTrue("2020-02 accepts 29", YearMonth.of(2020, 2).isValidDay(29));
        assertFalse("2019-02 rejects 29", YearMonth.of(2019, 2).isValidDay(29));
    }

    public void testYearMonthAtDayInvalidThrows() {
        assertThrows("YearMonth at invalid day", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        YearMonth.of(2019, 2).atDay(29);
                    }
                });
    }

    public void testMonthDayIsValidYearLeap() {
        MonthDay monthDay = MonthDay.of(2, 29);
        assertTrue("February 29 valid in 2020", monthDay.isValidYear(2020));
        assertFalse("February 29 invalid in 2019", monthDay.isValidYear(2019));
    }

    public void testMonthDayWithMonth() {
        assertEquals("withMonth", MonthDay.of(4, 29), MonthDay.of(2, 29).withMonth(4));
    }

    public void testMonthDayAtYearLeap() {
        assertEquals("February 29 at leap year", LocalDate.of(2020, 2, 29),
                MonthDay.of(2, 29).atYear(2020));
    }

    public void testMonthDayParse() {
        assertEquals("parse month day", MonthDay.of(2, 29), MonthDay.parse("--02-29"));
    }

    public void testMonthDayToString() {
        assertEquals("month day string", "--02-29", MonthDay.of(2, 29).toString());
    }

    public void testDayOfWeekOfBounds() {
        assertEquals("day one is Monday", DayOfWeek.MONDAY, DayOfWeek.of(1));
        assertEquals("day seven is Sunday", DayOfWeek.SUNDAY, DayOfWeek.of(7));
        assertThrows("day zero invalid", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        DayOfWeek.of(0);
                    }
                });
        assertThrows("day eight invalid", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        DayOfWeek.of(8);
                    }
                });
    }

    public void testDayOfWeekPlusWraps() {
        assertEquals("Sunday plus one", DayOfWeek.MONDAY, DayOfWeek.SUNDAY.plus(1));
        assertEquals("Monday minus one", DayOfWeek.SUNDAY, DayOfWeek.MONDAY.minus(1));
    }

    public void testDayOfWeekFromLocalDate() {
        assertEquals("2020-02-29 is Saturday", DayOfWeek.SATURDAY,
                DayOfWeek.from(LocalDate.of(2020, 2, 29)));
    }

    public void testDayOfWeekValue() {
        assertEquals("Monday value", 1, DayOfWeek.MONDAY.getValue());
        assertEquals("Sunday value", 7, DayOfWeek.SUNDAY.getValue());
    }

    public void testMonthOfBounds() {
        assertEquals("month one", Month.JANUARY, Month.of(1));
        assertEquals("month twelve", Month.DECEMBER, Month.of(12));
        assertThrows("month zero invalid", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        Month.of(0);
                    }
                });
        assertThrows("month thirteen invalid", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        Month.of(13);
                    }
                });
    }

    public void testMonthPlusWraps() {
        assertEquals("December plus one", Month.JANUARY, Month.DECEMBER.plus(1));
    }

    public void testMonthMinMaxLength() {
        assertEquals("February minimum length", 28, Month.FEBRUARY.minLength());
        assertEquals("February maximum length", 29, Month.FEBRUARY.maxLength());
        assertEquals("April minimum length", 30, Month.APRIL.minLength());
        assertEquals("April maximum length", 30, Month.APRIL.maxLength());
    }

    public void testMonthFirstDayOfYearLeap() {
        assertEquals("March first day leap", 61, Month.MARCH.firstDayOfYear(true));
        assertEquals("March first day common", 60, Month.MARCH.firstDayOfYear(false));
    }

    public void testMonthFromTemporal() {
        assertEquals("month from date", Month.FEBRUARY,
                Month.from(LocalDate.of(2020, 2, 29)));
    }

    public void testIsoLocalDateParseInvalidLeapDayThrows() {
        assertThrows("ISO date rejects 2019-02-29", DateTimeParseException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        LocalDate.parse("2019-02-29", DateTimeFormatter.ISO_LOCAL_DATE);
                    }
                });
    }

    public void testIsoLocalTimeParseNanos() {
        assertEquals("ISO time with nanos", LocalTime.of(12, 34, 56, 123456789),
                LocalTime.parse("12:34:56.123456789", DateTimeFormatter.ISO_LOCAL_TIME));
    }

    public void testIsoLocalDateTimeParse() {
        assertEquals("ISO local date time", LocalDateTime.of(2020, 2, 29, 23, 59, 59),
                LocalDateTime.parse("2020-02-29T23:59:59",
                        DateTimeFormatter.ISO_LOCAL_DATE_TIME));
    }

    public void testIsoInstantParse() {
        assertEquals("ISO instant", Instant.parse("2020-02-29T23:59:59Z"),
                DateTimeFormatter.ISO_INSTANT.parse("2020-02-29T23:59:59Z",
                        Instant::from));
    }

    public void testIsoOffsetDateTimeParse() {
        assertEquals("ISO offset date time", OffsetDateTime.of(2020, 2, 29, 23, 59, 59, 0,
                        PLUS3),
                OffsetDateTime.parse("2020-02-29T23:59:59+03:00",
                        DateTimeFormatter.ISO_OFFSET_DATE_TIME));
    }

    public void testIsoZonedDateTimeParse() {
        ZonedDateTime parsed = ZonedDateTime.parse(
                "2020-02-29T23:59:59+03:00[Europe/Istanbul]",
                DateTimeFormatter.ISO_ZONED_DATE_TIME);
        assertEquals("zoned parse zone", "Europe/Istanbul", parsed.getZone().getId());
        assertEquals("zoned parse offset", PLUS3, parsed.getOffset());
    }

    public void testIsoWeekDateParse() {
        assertEquals("ISO week date 2020-W09-6", LocalDate.of(2020, 2, 29),
                LocalDate.parse("2020-W09-6", DateTimeFormatter.ISO_WEEK_DATE));
    }

    public void testIsoOrdinalDateParse() {
        assertEquals("ISO ordinal date 2020-060", LocalDate.of(2020, 2, 29),
                LocalDate.parse("2020-060", DateTimeFormatter.ISO_ORDINAL_DATE));
    }

    public void testBasicIsoDateParse() {
        assertEquals("basic ISO date", LocalDate.of(2020, 2, 29),
                LocalDate.parse("20200229", DateTimeFormatter.BASIC_ISO_DATE));
    }

    public void testPatternRoundTrip() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(
                "uuuu/MM/dd HH:mm:ss", Locale.US);
        LocalDateTime dateTime = LocalDateTime.of(2020, 2, 29, 12, 34, 56);
        assertEquals("pattern format", "2020/02/29 12:34:56", formatter.format(dateTime));
        assertEquals("pattern parse", dateTime, LocalDateTime.parse(
                "2020/02/29 12:34:56", formatter));
    }

    public void testPatternLiteralQuotes() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(
                "uuuu'Y'MM'M'dd'D'", Locale.US);
        LocalDate date = LocalDate.of(2020, 2, 29);
        assertEquals("literal pattern format", "2020Y02M29D", formatter.format(date));
        assertEquals("literal pattern parse", date, LocalDate.parse("2020Y02M29D",
                formatter));
    }

    public void testStrictResolverRejectsInvalidLeapDay() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(ResolverStyle.STRICT);
        assertThrows("strict resolver rejects 2019-02-29", DateTimeParseException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        LocalDate.parse("2019-02-29", formatter);
                    }
                });
    }

    public void testFirstDayOfNextMonthLeap() {
        assertEquals("first day of next month", LocalDate.of(2020, 2, 1),
                LocalDate.of(2020, 1, 31).with(TemporalAdjusters.firstDayOfNextMonth()));
    }

    public void testLastDayOfMonthLeap() {
        assertEquals("last day of leap February", LocalDate.of(2020, 2, 29),
                LocalDate.of(2020, 2, 1).with(TemporalAdjusters.lastDayOfMonth()));
    }

    public void testNextDayOfWeek() {
        assertEquals("next Monday after Saturday", LocalDate.of(2020, 3, 2),
                LocalDate.of(2020, 2, 29).with(
                        TemporalAdjusters.next(DayOfWeek.MONDAY)));
    }

    public void testPreviousDayOfWeek() {
        assertEquals("previous Monday before Saturday", LocalDate.of(2020, 2, 24),
                LocalDate.of(2020, 2, 29).with(
                        TemporalAdjusters.previous(DayOfWeek.MONDAY)));
    }

    public void testNextOrSameDayOfWeek() {
        LocalDate saturday = LocalDate.of(2020, 2, 29);
        assertEquals("nextOrSame on same day", saturday,
                saturday.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY)));
        assertEquals("nextOrSame on next day", LocalDate.of(2020, 3, 1),
                saturday.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)));
    }

    public void testDayOfWeekInMonthSecondTuesday() {
        assertEquals("second Tuesday of February 2020", LocalDate.of(2020, 2, 11),
                LocalDate.of(2020, 2, 1).with(
                        TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.TUESDAY)));
    }

    public void testFirstInMonthMonday() {
        assertEquals("first Monday of February 2020", LocalDate.of(2020, 2, 3),
                LocalDate.of(2020, 2, 1).with(
                        TemporalAdjusters.firstInMonth(DayOfWeek.MONDAY)));
    }

    public void testLastInMonthSaturday() {
        assertEquals("last Saturday of February 2020", LocalDate.of(2020, 2, 29),
                LocalDate.of(2020, 2, 1).with(
                        TemporalAdjusters.lastInMonth(DayOfWeek.SATURDAY)));
    }

    public void testOfDateAdjuster() {
        TemporalAdjuster plusTwo = TemporalAdjusters.ofDateAdjuster(
                d -> d.plusDays(2));
        assertEquals("custom date adjuster", LocalDate.of(2020, 3, 2),
                LocalDate.of(2020, 2, 29).with(plusTwo));
    }

    public void testPreviousOrSameDayOfWeek() {
        LocalDate saturday = LocalDate.of(2020, 2, 29);
        assertEquals("previousOrSame on same day", saturday,
                saturday.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY)));
        assertEquals("previousOrSame previous day", LocalDate.of(2020, 2, 24),
                saturday.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
    }

    public void testChronoUnitDaysBetweenAcrossLeap() {
        assertEquals("days across leap", 2L, ChronoUnit.DAYS.between(
                LocalDate.of(2020, 2, 28), LocalDate.of(2020, 3, 1)));
    }

    public void testChronoUnitWeeksBetween() {
        assertEquals("weeks between", 2L, ChronoUnit.WEEKS.between(
                LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 15)));
    }

    public void testChronoUnitHoursBetweenTruncates() {
        assertEquals("hours truncate", 1L, ChronoUnit.HOURS.between(
                Instant.EPOCH, Instant.ofEpochSecond(5400)));
    }

    public void testChronoUnitMinutesBetween() {
        assertEquals("minutes between", 90L, ChronoUnit.MINUTES.between(
                Instant.EPOCH, Instant.ofEpochSecond(5400)));
    }

    public void testChronoUnitIsDateBasedTimeBased() {
        assertTrue("days are date based", ChronoUnit.DAYS.isDateBased());
        assertTrue("hours are time based", ChronoUnit.HOURS.isTimeBased());
    }

    public void testChronoUnitMonthsBetweenSameDay() {
        assertEquals("months between same day", 2L, ChronoUnit.MONTHS.between(
                LocalDate.of(2020, 1, 15), LocalDate.of(2020, 3, 15)));
    }

    public void testChronoUnitYearsBetweenSameDate() {
        assertEquals("years between leap days", 4L, ChronoUnit.YEARS.between(
                LocalDate.of(2016, 2, 29), LocalDate.of(2020, 2, 29)));
    }

    public void testZoneOffsetOfHoursBounds() {
        assertEquals("plus 18 hours", 64800, ZoneOffset.ofHours(18).getTotalSeconds());
        assertEquals("minus 18 hours", -64800, ZoneOffset.ofHours(-18).getTotalSeconds());
        assertThrows("plus 19 hours invalid", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        ZoneOffset.ofHours(19);
                    }
                });
    }

    public void testZoneOffsetOfHoursMinutes() {
        assertEquals("plus five thirty", 19800,
                ZoneOffset.ofHoursMinutes(5, 30).getTotalSeconds());
    }

    public void testZoneOffsetOfTotalSecondsBounds() {
        assertEquals("maximum total seconds", 64800,
                ZoneOffset.ofTotalSeconds(64800).getTotalSeconds());
        assertThrows("total seconds above maximum", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        ZoneOffset.ofTotalSeconds(64801);
                    }
                });
    }

    public void testZoneOffsetParse() {
        assertEquals("parse offset", ZoneOffset.ofHoursMinutes(5, 30),
                ZoneOffset.of("+05:30"));
    }

    public void testZoneOffsetInvalidParseThrows() {
        assertThrows("parse invalid offset", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        ZoneOffset.of("+18:01");
                    }
                });
    }

    public void testZoneIdOfZEqualsUtc() {
        assertEquals("Z is UTC offset", ZoneOffset.UTC, ZoneId.of("Z"));
    }

    public void testZoneIdOfOffsetEqualsOffset() {
        assertEquals("offset id becomes ZoneOffset", ZoneOffset.ofHours(1),
                ZoneId.of("+01:00"));
    }

    public void testZoneIdOfUtcId() {
        assertEquals("UTC id is kept", "UTC", ZoneId.of("UTC").getId());
    }

    public void testZoneIdInvalidThrows() {
        assertThrows("invalid zone id", DateTimeException.class,
                new JbrCheck.Block() {
                    public void run() throws Throwable {
                        ZoneId.of("Not/AZone");
                    }
                });
    }

    public void testZoneIdNormalizedFixedOffset() {
        ZoneOffset offset = ZoneOffset.ofHours(2);
        assertEquals("fixed offset normalizes to itself", offset, offset.normalized());
    }

    public void testZoneIdGetRulesForIstanbulNotNull() {
        assertNotNull("Istanbul rules exist", ISTANBUL.getRules());
    }

    public void testZoneIdIstanbulRoundTrip() {
        assertEquals("Istanbul id", "Europe/Istanbul", ISTANBUL.getId());
        assertEquals("Istanbul lookup round trip", ISTANBUL,
                ZoneId.of(ISTANBUL.getId()));
    }

    public void testZoneIdFromZonedDateTime() {
        ZonedDateTime zoned = ZonedDateTime.of(2020, 2, 29, 12, 0, 0, 0, ISTANBUL);
        assertEquals("ZoneId.from", ISTANBUL, ZoneId.from(zoned));
    }

    public void testClockFixedInstant() {
        Instant instant = Instant.ofEpochSecond(123456789L, 987654321L);
        assertEquals("fixed clock instant", instant,
                Clock.fixed(instant, ISTANBUL).instant());
    }

    public void testClockFixedZone() {
        assertEquals("fixed clock zone", ISTANBUL,
                Clock.fixed(Instant.EPOCH, ISTANBUL).getZone());
    }

    public void testClockFixedMillis() {
        Instant instant = Instant.ofEpochSecond(123L, 456000000L);
        assertEquals("fixed clock millis", instant.toEpochMilli(),
                Clock.fixed(instant, ZoneOffset.UTC).millis());
    }

    public void testClockSystemUtcZone() {
        assertEquals("system UTC zone", ZoneOffset.UTC, Clock.systemUTC().getZone());
    }

    public void testClockOffsetAddsDuration() {
        Clock fixed = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        assertEquals("offset clock instant", Instant.ofEpochSecond(3600),
                Clock.offset(fixed, Duration.ofHours(1)).instant());
    }

    public void testClockTickSecondsTruncates() {
        Clock fixed = Clock.fixed(Instant.ofEpochSecond(12, 345000000),
                ZoneOffset.UTC);
        assertEquals("tick seconds truncates", Instant.ofEpochSecond(12),
                Clock.tick(fixed, Duration.ofSeconds(1)).instant());
    }

    public void testClockWithZoneKeepsInstant() {
        Clock fixed = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        Clock istanbul = fixed.withZone(ISTANBUL);
        assertEquals("withZone keeps instant", fixed.instant(), istanbul.instant());
        assertEquals("withZone changes zone", ISTANBUL, istanbul.getZone());
    }

    public void testDateFromInstantEpoch() {
        assertEquals("Date from epoch", 0L, Date.from(Instant.EPOCH).getTime());
    }

    public void testDateFromInstantTruncatesMillis() {
        assertEquals("Date.from truncates to millis", 1999L,
                Date.from(Instant.ofEpochSecond(1, 999999999)).getTime());
    }

    public void testDateToInstantRoundTrip() {
        Date date = new Date(1234L);
        assertEquals("Date to instant round trip", 1234L,
                Instant.ofEpochMilli(date.getTime()).toEpochMilli());
    }

    public void testTimeZoneFromFixedOffset() {
        assertEquals("TimeZone raw offset", 7200000,
                TimeZone.getTimeZone(ZoneOffset.ofHours(2)).getRawOffset());
    }

    public void testTimeZoneUnknownFallsBackToGmt() {
        assertEquals("unknown TimeZone id is GMT", "GMT",
                TimeZone.getTimeZone("Not/AZone").getID());
    }

    public void testCalendarToInstantMatchesMillis() {
        Calendar calendar = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        calendar.setTimeInMillis(123456789L);
        assertEquals("Calendar toInstant", Instant.ofEpochMilli(123456789L),
                calendar.toInstant());
    }

    public void testTimeZoneUtcRawOffset() {
        assertEquals("UTC raw offset", 0,
                TimeZone.getTimeZone("UTC").getRawOffset());
    }

    public void testDateEqualsFromSameInstant() {
        assertTrue("Date equality from same instant",
                Date.from(Instant.EPOCH).equals(new Date(0)));
    }

    public void testIsoChronologyDate() {
        assertEquals("IsoChronology date", LocalDate.of(2020, 2, 29),
                IsoChronology.INSTANCE.date(2020, 2, 29));
    }

    public void testIsoChronologyLeapYear() {
        assertTrue("IsoChronology 2000 leap", IsoChronology.INSTANCE.isLeapYear(2000));
        assertFalse("IsoChronology 1900 not leap",
                IsoChronology.INSTANCE.isLeapYear(1900));
    }

    public void testIsoChronologyEraValues() {
        assertEquals("CE era value", 1, IsoEra.CE.getValue());
        assertEquals("BCE era value", 0, IsoEra.BCE.getValue());
        assertEquals("eraOf one is CE", IsoEra.CE,
                IsoChronology.INSTANCE.eraOf(1));
    }

    public void testChronologyFromLocalDate() {
        assertEquals("Chronology.from date", IsoChronology.INSTANCE,
                Chronology.from(LocalDate.of(2020, 2, 29)));
    }

    public void testIsoChronologyPeriod() {
        ChronoPeriod period = IsoChronology.INSTANCE.period(1, 2, 3);
        assertEquals("chrono period years", 1L, period.get(ChronoUnit.YEARS));
        assertEquals("chrono period months", 2L, period.get(ChronoUnit.MONTHS));
        assertEquals("chrono period days", 3L, period.get(ChronoUnit.DAYS));
    }

    public void testIsoChronologyDateNowWithClock() {
        Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        assertEquals("IsoChronology dateNow", LocalDate.of(1970, 1, 1),
                IsoChronology.INSTANCE.dateNow(clock));
    }

    public void testLocalDateToString() {
        assertEquals("LocalDate string", "2020-02-29",
                LocalDate.of(2020, 2, 29).toString());
    }

    public void testLocalTimeToStringOmitsSeconds() {
        assertEquals("LocalTime omits zero seconds", "12:30",
                LocalTime.of(12, 30).toString());
    }

    public void testInstantToStringFraction() {
        assertTrue("Instant string has nanosecond fraction",
                Instant.ofEpochSecond(0, 1).toString().contains(".000000001Z"));
    }

    public void testZonedDateTimeToStringContainsZone() {
        assertTrue("ZonedDateTime string contains zone",
                ZonedDateTime.of(2020, 2, 29, 12, 0, 0, 0, ISTANBUL)
                        .toString().contains("[Europe/Istanbul]"));
    }

    public void testYearMonthToString() {
        assertEquals("YearMonth string", "2020-02", YearMonth.of(2020, 2).toString());
    }

    public void testYearToString() {
        assertEquals("Year string", "2020", Year.of(2020).toString());
    }
}
