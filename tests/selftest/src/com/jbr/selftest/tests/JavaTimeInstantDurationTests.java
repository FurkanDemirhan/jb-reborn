package com.jbr.selftest.tests;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for java.time Instant/Duration/Period, ChronoUnit.between and
 * TemporalAdjusters against Android 10 (Java 8) documented behaviour.
 */
public class JavaTimeInstantDurationTests {

    // ------------------------------------------------------------ Instant

    public void testInstantEpochFields() {
        assertEquals("Instant.EPOCH epoch second", 0, Instant.EPOCH.getEpochSecond());
        assertEquals("Instant.EPOCH nano", 0, Instant.EPOCH.getNano());
    }

    public void testInstantOfEpochSecond() {
        Instant i = Instant.ofEpochSecond(3);
        assertEquals("ofEpochSecond(3) seconds", 3, i.getEpochSecond());
        assertEquals("ofEpochSecond(3) nano", 0, i.getNano());
    }

    public void testInstantOfEpochSecondNormalizesNegativeNano() {
        Instant i = Instant.ofEpochSecond(1, -1);
        assertEquals("ofEpochSecond(1,-1) seconds", 0, i.getEpochSecond());
        assertEquals("ofEpochSecond(1,-1) nano", 999999999, i.getNano());
    }

    public void testInstantOfEpochSecondNormalizesLargeNano() {
        Instant i = Instant.ofEpochSecond(3, 1000000000);
        assertEquals("ofEpochSecond(3,1e9) seconds", 4, i.getEpochSecond());
        assertEquals("ofEpochSecond(3,1e9) nano", 0, i.getNano());
    }

    public void testInstantOfEpochMilliRoundTrip() {
        assertEquals("ofEpochMilli/toEpochMilli round trip", 1234L,
                Instant.ofEpochMilli(1234).toEpochMilli());
    }

    public void testInstantOfEpochMilliNegativeFloors() {
        Instant i = Instant.ofEpochMilli(-1);
        assertEquals("ofEpochMilli(-1) seconds", -1, i.getEpochSecond());
        assertEquals("ofEpochMilli(-1) nano", 999000000, i.getNano());
    }

    public void testInstantPlusSeconds() {
        assertEquals("EPOCH.plusSeconds(5)", 5L, Instant.EPOCH.plusSeconds(5).getEpochSecond());
    }

    public void testInstantPlusMillis() {
        assertEquals("EPOCH.plusMillis(1500)", Instant.ofEpochSecond(1, 500000000),
                Instant.EPOCH.plusMillis(1500));
    }

    public void testInstantMinusSeconds() {
        assertEquals("ofEpochSecond(5).minusSeconds(2)", 3L,
                Instant.ofEpochSecond(5).minusSeconds(2).getEpochSecond());
    }

    public void testInstantPlusDuration() {
        assertEquals("EPOCH.plus(Duration.ofSeconds(90))", Instant.ofEpochSecond(90),
                Instant.EPOCH.plus(Duration.ofSeconds(90)));
    }

    public void testInstantTruncatedToHours() {
        assertEquals("truncatedTo(HOURS)", Instant.ofEpochSecond(3600),
                Instant.ofEpochSecond(3661).truncatedTo(ChronoUnit.HOURS));
    }

    public void testInstantTruncatedToDays() {
        assertEquals("truncatedTo(DAYS)", Instant.ofEpochSecond(86400),
                Instant.ofEpochSecond(90061).truncatedTo(ChronoUnit.DAYS));
    }

    public void testInstantCompareTo() {
        assertTrue("EPOCH compareTo +1s is negative",
                Instant.EPOCH.compareTo(Instant.ofEpochSecond(1)) < 0);
    }

    public void testInstantIsBeforeIsAfter() {
        assertTrue("EPOCH isBefore +1s", Instant.EPOCH.isBefore(Instant.ofEpochSecond(1)));
        assertTrue("+1s isAfter EPOCH", Instant.ofEpochSecond(1).isAfter(Instant.EPOCH));
        assertFalse("EPOCH isAfter EPOCH", Instant.EPOCH.isAfter(Instant.EPOCH));
    }

    public void testInstantEqualsAcrossFactories() {
        assertEquals("ofEpochSecond(1) equals ofEpochMilli(1000)", Instant.ofEpochMilli(1000),
                Instant.ofEpochSecond(1));
    }

    public void testInstantHashCodeAgreesWithEquals() {
        assertEquals("equal instants share hashCode", Instant.ofEpochMilli(1000).hashCode(),
                Instant.ofEpochSecond(1).hashCode());
    }

    public void testInstantParseRoundTrip() {
        Instant i = Instant.ofEpochSecond(1234567890, 123456789);
        assertEquals("Instant parse/toString round trip", i, Instant.parse(i.toString()));
    }

    public void testInstantParseRejectsGarbage() {
        assertThrows("Instant.parse(\"not-an-instant\")", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                Instant.parse("not-an-instant");
            }
        });
    }

    public void testInstantToStringEpoch() {
        assertEquals("Instant.EPOCH.toString", "1970-01-01T00:00:00Z", Instant.EPOCH.toString());
    }

    public void testInstantToStringWithMillis() {
        assertEquals("1ms toString", "1970-01-01T00:00:00.001Z",
                Instant.ofEpochSecond(0, 1000000).toString());
    }

    public void testInstantMaxPlusSecondsOverflows() {
        assertThrows("Instant.MAX.plusSeconds(1)", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                Instant.MAX.plusSeconds(1);
            }
        });
    }

    public void testInstantMinMinusSecondsOverflows() {
        assertThrows("Instant.MIN.minusSeconds(1)", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                Instant.MIN.minusSeconds(1);
            }
        });
    }

    public void testInstantPlusDurationOverflows() {
        assertThrows("Instant.MAX.plus(1s)", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                Instant.MAX.plus(Duration.ofSeconds(1));
            }
        });
    }

    // ----------------------------------------------------------- Duration

    public void testDurationZeroFields() {
        assertEquals("Duration.ZERO seconds", 0, Duration.ZERO.getSeconds());
        assertEquals("Duration.ZERO nano", 0, Duration.ZERO.getNano());
    }

    public void testDurationOfSecondsNormalizesNegativeNano() {
        Duration d = Duration.ofSeconds(1, -1);
        assertEquals("ofSeconds(1,-1) seconds", 0, d.getSeconds());
        assertEquals("ofSeconds(1,-1) nano", 999999999, d.getNano());
    }

    public void testDurationOfSecondsNormalizesLargeNano() {
        Duration d = Duration.ofSeconds(1, 1000000000);
        assertEquals("ofSeconds(1,1e9) seconds", 2, d.getSeconds());
        assertEquals("ofSeconds(1,1e9) nano", 0, d.getNano());
    }

    public void testDurationOfNanosNegative() {
        Duration d = Duration.ofNanos(-1);
        assertEquals("ofNanos(-1) seconds", -1, d.getSeconds());
        assertEquals("ofNanos(-1) nano", 999999999, d.getNano());
    }

    public void testDurationOfMillis() {
        assertEquals("ofMillis(1500)", Duration.ofSeconds(1, 500000000), Duration.ofMillis(1500));
    }

    public void testDurationOfMinutesHoursDays() {
        assertEquals("ofMinutes(1)", 60L, Duration.ofMinutes(1).getSeconds());
        assertEquals("ofHours(1)", 3600L, Duration.ofHours(1).getSeconds());
        assertEquals("ofDays(1)", 86400L, Duration.ofDays(1).getSeconds());
    }

    public void testDurationEqualsNormalized() {
        assertEquals("ofSeconds(60) equals ofMinutes(1)", Duration.ofMinutes(1),
                Duration.ofSeconds(60));
        assertEquals("equal durations share hashCode", Duration.ofMinutes(1).hashCode(),
                Duration.ofSeconds(60).hashCode());
    }

    public void testDurationPlus() {
        assertEquals("ofSeconds(1).plus(500ms)", Duration.ofSeconds(1, 500000000),
                Duration.ofSeconds(1).plus(Duration.ofMillis(500)));
    }

    public void testDurationPlusSecondsMillisNanos() {
        Duration d = Duration.ofSeconds(1).plusSeconds(2).plusMillis(3).plusNanos(4);
        assertEquals("plus chain seconds", 3, d.getSeconds());
        assertEquals("plus chain nano", 3000004, d.getNano());
    }

    public void testDurationMinus() {
        assertEquals("ofSeconds(2).minus(500ms)", Duration.ofSeconds(1, 500000000),
                Duration.ofSeconds(2).minus(Duration.ofMillis(500)));
    }

    public void testDurationNegated() {
        assertEquals("(-0.5s).negated()", Duration.ofMillis(500),
                Duration.ofSeconds(-1, 500000000).negated());
    }

    public void testDurationAbs() {
        assertEquals("(-0.5s).abs()", Duration.ofMillis(500),
                Duration.ofSeconds(-1, 500000000).abs());
    }

    public void testDurationMultipliedBy() {
        assertEquals("1.2s * 3", Duration.ofSeconds(3, 600000000),
                Duration.ofSeconds(1, 200000000).multipliedBy(3));
    }

    public void testDurationMultipliedByOverflow() {
        assertThrows("2s * Long.MAX_VALUE", ArithmeticException.class, new Block() {
            public void run() throws Throwable {
                Duration.ofSeconds(2).multipliedBy(Long.MAX_VALUE);
            }
        });
    }

    public void testDurationDividedBy() {
        assertEquals("10s / 4", Duration.ofSeconds(2, 500000000), Duration.ofSeconds(10).dividedBy(4));
    }

    public void testDurationDividedByZero() {
        assertThrows("1s / 0", ArithmeticException.class, new Block() {
            public void run() throws Throwable {
                Duration.ofSeconds(1).dividedBy(0);
            }
        });
    }

    public void testDurationToMillis() {
        assertEquals("2.345s toMillis", 2345L, Duration.ofSeconds(2, 345000000).toMillis());
    }

    public void testDurationToNanosOverflow() {
        assertThrows("Long.MAX_VALUE seconds toNanos", ArithmeticException.class, new Block() {
            public void run() throws Throwable {
                Duration.ofSeconds(Long.MAX_VALUE).toNanos();
            }
        });
    }

    public void testDurationToDaysTruncates() {
        assertEquals("26h toDays", 1L, Duration.ofHours(26).toDays());
    }

    public void testDurationToHours() {
        assertEquals("90m toHours", 1L, Duration.ofMinutes(90).toHours());
    }

    public void testDurationIsZeroIsNegative() {
        assertTrue("ZERO isZero", Duration.ZERO.isZero());
        assertFalse("1ns isZero", Duration.ofNanos(1).isZero());
        assertTrue("-1s isNegative", Duration.ofSeconds(-1).isNegative());
        assertFalse("ZERO isNegative", Duration.ZERO.isNegative());
    }

    public void testDurationCompareTo() {
        assertTrue("1s compareTo 2s negative",
                Duration.ofSeconds(1).compareTo(Duration.ofSeconds(2)) < 0);
    }

    public void testDurationParse() {
        assertEquals("parse PT1H30M", Duration.ofMinutes(90), Duration.parse("PT1H30M"));
    }

    public void testDurationParseRoundTrip() {
        Duration d = Duration.ofSeconds(3661, 123456789);
        assertEquals("Duration parse/toString round trip", d, Duration.parse(d.toString()));
    }

    public void testDurationParseRejectsGarbage() {
        assertThrows("Duration.parse(\"garbage\")", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                Duration.parse("garbage");
            }
        });
    }

    public void testDurationBetweenInstants() {
        assertEquals("between 1.000000500 and 3.000000200",
                Duration.ofSeconds(1, 999999700),
                Duration.between(Instant.ofEpochSecond(1, 500), Instant.ofEpochSecond(3, 200)));
    }

    public void testDurationBetweenInstantsNegative() {
        assertEquals("between 2s and 1s", Duration.ofSeconds(-1),
                Duration.between(Instant.ofEpochSecond(2), Instant.ofEpochSecond(1)));
    }

    public void testDurationAddToInstant() {
        assertEquals("1s addTo EPOCH", Instant.ofEpochSecond(1),
                Duration.ofSeconds(1).addTo(Instant.EPOCH));
    }

    public void testDurationToString() {
        assertEquals("90s toString", "PT1M30S", Duration.ofSeconds(90).toString());
    }

    public void testDurationWithSecondsWithNanos() {
        assertEquals("withSeconds(5).withNanos(7)", Duration.ofSeconds(5, 7),
                Duration.ofSeconds(1, 2).withSeconds(5).withNanos(7));
    }

    // ------------------------------------------------------------- Period

    public void testPeriodZeroFields() {
        assertEquals("ZERO years", 0, Period.ZERO.getYears());
        assertEquals("ZERO months", 0, Period.ZERO.getMonths());
        assertEquals("ZERO days", 0, Period.ZERO.getDays());
    }

    public void testPeriodOfGetters() {
        Period p = Period.of(1, 2, 3);
        assertEquals("of years", 1, p.getYears());
        assertEquals("of months", 2, p.getMonths());
        assertEquals("of days", 3, p.getDays());
    }

    public void testPeriodOfWeeks() {
        assertEquals("ofWeeks(2) days", 14, Period.ofWeeks(2).getDays());
    }

    public void testPeriodOfMonthsYearsDays() {
        assertEquals("ofMonths(1)", 1, Period.ofMonths(1).getMonths());
        assertEquals("ofYears(1)", 1, Period.ofYears(1).getYears());
        assertEquals("ofDays(1)", 1, Period.ofDays(1).getDays());
    }

    public void testPeriodEquals() {
        assertEquals("of(0,1,0) equals ofMonths(1)", Period.ofMonths(1), Period.of(0, 1, 0));
        assertEquals("equal periods share hashCode", Period.ofMonths(1).hashCode(),
                Period.of(0, 1, 0).hashCode());
    }

    public void testPeriodNormalized() {
        assertEquals("of(1,15,40).normalized()", Period.of(2, 3, 40),
                Period.of(1, 15, 40).normalized());
    }

    public void testPeriodToTotalMonths() {
        assertEquals("of(2,3,10) total months", 27L, Period.of(2, 3, 10).toTotalMonths());
    }

    public void testPeriodPlus() {
        assertEquals("of(1,2,3).plus(1,1,1)", Period.of(2, 3, 4),
                Period.of(1, 2, 3).plus(Period.of(1, 1, 1)));
    }

    public void testPeriodMinus() {
        assertEquals("of(2,3,4).minus(1,1,1)", Period.of(1, 2, 3),
                Period.of(2, 3, 4).minus(Period.of(1, 1, 1)));
    }

    public void testPeriodNegated() {
        assertEquals("of(1,2,3).negated()", Period.of(-1, -2, -3), Period.of(1, 2, 3).negated());
    }

    public void testPeriodMultipliedBy() {
        assertEquals("of(1,2,3) * 2", Period.of(2, 4, 6), Period.of(1, 2, 3).multipliedBy(2));
    }

    public void testPeriodPlusYearsOverflow() {
        assertThrows("MAX years + 1", ArithmeticException.class, new Block() {
            public void run() throws Throwable {
                Period.of(Integer.MAX_VALUE, 0, 0).plusYears(1);
            }
        });
    }

    public void testPeriodParse() {
        assertEquals("parse P1Y2M3D", Period.of(1, 2, 3), Period.parse("P1Y2M3D"));
    }

    public void testPeriodParseRoundTrip() {
        Period p = Period.of(1, 2, 3);
        assertEquals("Period parse/toString round trip", p, Period.parse(p.toString()));
    }

    public void testPeriodParseRejectsGarbage() {
        assertThrows("Period.parse(\"garbage\")", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                Period.parse("garbage");
            }
        });
    }

    public void testPeriodBetweenDates() {
        assertEquals("between 2012-01-15 and 2013-02-16", Period.of(1, 1, 1),
                Period.between(LocalDate.of(2012, 1, 15), LocalDate.of(2013, 2, 16)));
    }

    public void testPeriodAddToLocalDate() {
        assertEquals("of(1,1,1).addTo(2012-01-15)", LocalDate.of(2013, 2, 16),
                Period.of(1, 1, 1).addTo(LocalDate.of(2012, 1, 15)));
    }

    public void testPeriodIsNegative() {
        assertTrue("of(0,0,-1) isNegative", Period.of(0, 0, -1).isNegative());
        assertFalse("ZERO isNegative", Period.ZERO.isNegative());
    }

    public void testPeriodToString() {
        assertEquals("of(1,2,3).toString", "P1Y2M3D", Period.of(1, 2, 3).toString());
        assertEquals("ZERO.toString", "P0D", Period.ZERO.toString());
    }

    public void testPeriodWithYearsMonthsDays() {
        assertEquals("withYears(5).withMonths(6).withDays(7)", Period.of(5, 6, 7),
                Period.of(1, 2, 3).withYears(5).withMonths(6).withDays(7));
    }

    // --------------------------------------------------------- ChronoUnit

    public void testChronoUnitSecondsBetween() {
        assertEquals("SECONDS between EPOCH and 5s", 5L,
                ChronoUnit.SECONDS.between(Instant.EPOCH, Instant.ofEpochSecond(5)));
    }

    public void testChronoUnitSecondsBetweenNegative() {
        assertEquals("SECONDS between 5s and EPOCH", -5L,
                ChronoUnit.SECONDS.between(Instant.ofEpochSecond(5), Instant.EPOCH));
    }

    public void testChronoUnitMinutesBetween() {
        assertEquals("MINUTES between EPOCH and 120s", 2L,
                ChronoUnit.MINUTES.between(Instant.EPOCH, Instant.ofEpochSecond(120)));
    }

    public void testChronoUnitHoursBetween() {
        assertEquals("HOURS between EPOCH and 7200s", 2L,
                ChronoUnit.HOURS.between(Instant.EPOCH, Instant.ofEpochSecond(7200)));
    }

    public void testChronoUnitMillisBetween() {
        assertEquals("MILLIS between EPOCH and 1.0005s", 1000L,
                ChronoUnit.MILLIS.between(Instant.EPOCH, Instant.ofEpochSecond(1, 500000)));
    }

    public void testChronoUnitNanosBetween() {
        assertEquals("NANOS between EPOCH and 1ns", 1L,
                ChronoUnit.NANOS.between(Instant.EPOCH, Instant.ofEpochSecond(0, 1)));
    }

    public void testChronoUnitHalfDaysBetween() {
        assertEquals("HALF_DAYS between EPOCH and 43200s", 1L,
                ChronoUnit.HALF_DAYS.between(Instant.EPOCH, Instant.ofEpochSecond(43200)));
    }

    public void testChronoUnitDaysBetweenExact() {
        assertEquals("DAYS between EPOCH and 172800s", 2L,
                ChronoUnit.DAYS.between(Instant.EPOCH, Instant.ofEpochSecond(172800)));
    }

    public void testChronoUnitWeeksBetween() {
        assertEquals("WEEKS between 2012-01-01 and 2012-01-15", 2L,
                ChronoUnit.WEEKS.between(LocalDate.of(2012, 1, 1), LocalDate.of(2012, 1, 15)));
    }

    public void testChronoUnitMonthsBetween() {
        assertEquals("MONTHS between 2012-01-15 and 2012-04-15", 3L,
                ChronoUnit.MONTHS.between(LocalDate.of(2012, 1, 15), LocalDate.of(2012, 4, 15)));
    }

    public void testChronoUnitYearsBetween() {
        assertEquals("YEARS between 2000-01-01 and 2004-01-01", 4L,
                ChronoUnit.YEARS.between(LocalDate.of(2000, 1, 1), LocalDate.of(2004, 1, 1)));
    }

    public void testChronoUnitDecadesBetween() {
        assertEquals("DECADES between 2000-01-01 and 2020-01-01", 2L,
                ChronoUnit.DECADES.between(LocalDate.of(2000, 1, 1), LocalDate.of(2020, 1, 1)));
    }

    // -------------------------------------------------- TemporalAdjusters

    public void testAdjusterFirstDayOfMonth() {
        assertEquals("firstDayOfMonth", LocalDate.of(2012, 2, 1),
                LocalDate.of(2012, 2, 10).with(TemporalAdjusters.firstDayOfMonth()));
    }

    public void testAdjusterLastDayOfMonth() {
        assertEquals("lastDayOfMonth", LocalDate.of(2012, 2, 29),
                LocalDate.of(2012, 2, 10).with(TemporalAdjusters.lastDayOfMonth()));
    }

    public void testAdjusterFirstDayOfNextMonth() {
        assertEquals("firstDayOfNextMonth", LocalDate.of(2012, 3, 1),
                LocalDate.of(2012, 2, 10).with(TemporalAdjusters.firstDayOfNextMonth()));
    }

    public void testAdjusterFirstDayOfYear() {
        assertEquals("firstDayOfYear", LocalDate.of(2012, 1, 1),
                LocalDate.of(2012, 2, 10).with(TemporalAdjusters.firstDayOfYear()));
    }

    public void testAdjusterLastDayOfYear() {
        assertEquals("lastDayOfYear", LocalDate.of(2012, 12, 31),
                LocalDate.of(2012, 2, 10).with(TemporalAdjusters.lastDayOfYear()));
    }

    public void testAdjusterFirstDayOfNextYear() {
        assertEquals("firstDayOfNextYear", LocalDate.of(2013, 1, 1),
                LocalDate.of(2012, 2, 10).with(TemporalAdjusters.firstDayOfNextYear()));
    }

    public void testAdjusterNext() {
        assertEquals("next(MONDAY) from Friday", LocalDate.of(2012, 2, 13),
                LocalDate.of(2012, 2, 10).with(TemporalAdjusters.next(DayOfWeek.MONDAY)));
    }

    public void testAdjusterNextOrSame() {
        assertEquals("nextOrSame(MONDAY) on Monday", LocalDate.of(2012, 2, 13),
                LocalDate.of(2012, 2, 13).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)));
    }

    public void testAdjusterPrevious() {
        assertEquals("previous(MONDAY) from Friday", LocalDate.of(2012, 2, 6),
                LocalDate.of(2012, 2, 10).with(TemporalAdjusters.previous(DayOfWeek.MONDAY)));
    }

    public void testAdjusterPreviousOrSame() {
        assertEquals("previousOrSame(MONDAY) on Monday", LocalDate.of(2012, 2, 13),
                LocalDate.of(2012, 2, 13).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
    }

    public void testAdjusterDayOfWeekInMonth() {
        assertEquals("2nd Tuesday of Feb 2012", LocalDate.of(2012, 2, 14),
                LocalDate.of(2012, 2, 10).with(
                        TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.TUESDAY)));
    }

    public void testAdjusterDayOfWeekInMonthNegative() {
        assertEquals("last Tuesday of Feb 2012", LocalDate.of(2012, 2, 28),
                LocalDate.of(2012, 2, 10).with(
                        TemporalAdjusters.dayOfWeekInMonth(-1, DayOfWeek.TUESDAY)));
    }

    public void testAdjusterNextWrapsYear() {
        assertEquals("next(MONDAY) from 2012-12-31", LocalDate.of(2013, 1, 7),
                LocalDate.of(2012, 12, 31).with(TemporalAdjusters.next(DayOfWeek.MONDAY)));
    }
}
