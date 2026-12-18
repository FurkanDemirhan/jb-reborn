package com.jbr.selftest.tests;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;

import static com.jbr.selftest.JbrCheck.*;

public class JavaTimeInstantTests {

    public void testInstantConstants() {
        assertEquals("epoch second", 0L, Instant.EPOCH.getEpochSecond());
        assertEquals("epoch nano", 0, Instant.EPOCH.getNano());
        assertTrue("min before max", Instant.MIN.isBefore(Instant.MAX));
        assertEquals("max nano", 999999999, Instant.MAX.getNano());
    }

    public void testInstantOfEpochMilli() {
        assertEquals("1000 ms", 1L, Instant.ofEpochMilli(1000).getEpochSecond());
        assertEquals("-1000 ms", -1L, Instant.ofEpochMilli(-1000).getEpochSecond());
    }

    public void testInstantOfEpochSecondNormalizesNano() {
        Instant i = Instant.ofEpochSecond(1, 1000000000);
        assertEquals("second", 2L, i.getEpochSecond());
        assertEquals("nano", 0, i.getNano());
    }

    public void testInstantOfEpochSecondNegativeAdjust() {
        Instant i = Instant.ofEpochSecond(-1, 1);
        assertEquals("second", -1L, i.getEpochSecond());
        assertEquals("nano", 1, i.getNano());
    }

    public void testInstantToEpochMilli() {
        assertEquals("1.5s", 1500L, Instant.ofEpochSecond(1, 500000000).toEpochMilli());
    }

    public void testInstantPlusMinus() {
        Instant i = Instant.EPOCH.plusSeconds(90).minusMillis(500);
        assertEquals("seconds", 89L, i.getEpochSecond());
        assertEquals("nano", 500000000, i.getNano());
    }

    public void testInstantTruncatedToSeconds() {
        assertEquals("truncate", Instant.ofEpochSecond(1), Instant.ofEpochSecond(1, 500000000).truncatedTo(ChronoUnit.SECONDS));
    }

    public void testInstantAtOffset() {
        OffsetDateTime odt = Instant.EPOCH.atOffset(ZoneOffset.ofHours(2));
        assertEquals("hour", 2, odt.getHour());
        assertEquals("minute", 0, odt.getMinute());
        assertEquals("offset", ZoneOffset.ofHours(2), odt.getOffset());
    }

    public void testInstantAtZone() {
        assertEquals("local", java.time.LocalDateTime.of(1970, 1, 1, 0, 0), Instant.EPOCH.atZone(ZoneOffset.UTC).toLocalDateTime());
    }

    public void testInstantCompare() {
        assertTrue("1ms after epoch", Instant.ofEpochMilli(1).isAfter(Instant.EPOCH));
        assertTrue("compare", Instant.EPOCH.compareTo(Instant.ofEpochMilli(1)) < 0);
    }

    public void testInstantToString() {
        assertEquals("epoch", "1970-01-01T00:00:00Z", Instant.EPOCH.toString());
        assertEquals("1.5s", "1970-01-01T00:00:01.500Z", Instant.ofEpochMilli(1500).toString());
    }

    public void testInstantParseRoundTrip() {
        assertEquals("parse", Instant.ofEpochMilli(1500), Instant.parse("1970-01-01T00:00:01.500Z"));
    }

    public void testInstantDurationBetween() {
        assertEquals("between", Duration.ofSeconds(90), Duration.between(Instant.EPOCH, Instant.ofEpochSecond(90)));
    }

    public void testInstantIsSupported() {
        assertTrue("instant seconds", Instant.EPOCH.isSupported(ChronoField.INSTANT_SECONDS));
        assertFalse("day of month", Instant.EPOCH.isSupported(ChronoField.DAY_OF_MONTH));
    }

    public void testZoneOffsetUtc() {
        assertEquals("total seconds", 0, ZoneOffset.UTC.getTotalSeconds());
        assertEquals("id", "Z", ZoneOffset.UTC.getId());
    }

    public void testZoneOffsetOfHours() {
        assertEquals("+02:00", "+02:00", ZoneOffset.ofHours(2).getId());
        assertEquals("-03:30", "-03:30", ZoneOffset.ofHoursMinutes(-3, -30).getId());
        assertEquals("total", -12600, ZoneOffset.ofHoursMinutes(-3, -30).getTotalSeconds());
    }

    public void testZoneOffsetOfString() {
        assertEquals("+01:30", ZoneOffset.ofHoursMinutes(1, 30), ZoneOffset.of("+01:30"));
    }

    public void testZoneOffsetOfTotalSeconds() {
        assertEquals("3600", ZoneOffset.ofHours(1), ZoneOffset.ofTotalSeconds(3600));
    }

    public void testZoneOffsetMaxMin() {
        assertEquals("max", 64800, ZoneOffset.MAX.getTotalSeconds());
        assertEquals("min", -64800, ZoneOffset.MIN.getTotalSeconds());
    }

    public void testZoneOffsetOfHoursTooBig() {
        assertThrows("19 hours", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                ZoneOffset.ofHours(19);
            }
        });
    }

    public void testZoneOffsetOfInvalidString() {
        assertThrows("+19:00", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                ZoneOffset.of("+19:00");
            }
        });
    }

    public void testZoneIdOf() {
        assertEquals("UTC id", "UTC", ZoneId.of("UTC").getId());
        assertEquals("Z", ZoneOffset.UTC, ZoneId.of("Z"));
        assertEquals("+01:00", ZoneOffset.ofHours(1), ZoneId.of("+01:00"));
    }

    public void testZoneIdOfInvalid() {
        assertThrows("unknown zone", DateTimeException.class, new Block() {
            public void run() throws Throwable {
                ZoneId.of("Not/AZone");
            }
        });
    }

    public void testZoneIdSystemDefault() {
        assertNotNull("system default", ZoneId.systemDefault());
    }

    public void testZoneIdAvailableIds() {
        java.util.Set<String> ids = ZoneId.getAvailableZoneIds();
        assertNotNull("ids", ids);
        assertFalse("not empty", ids.isEmpty());
    }

    public void testZoneIdIstanbul() {
        ZoneId zone;
        try {
            zone = ZoneId.of("Europe/Istanbul");
        } catch (DateTimeException e) {
            skip("Europe/Istanbul not available");
            return;
        }
        assertEquals("id", "Europe/Istanbul", zone.getId());
        Instant summer = Instant.parse("2020-06-01T00:00:00Z");
        assertEquals("summer offset", ZoneOffset.ofHours(3), zone.getRules().getOffset(summer));
        assertEquals("round trip", summer, ZonedDateTime.ofInstant(summer, zone).toInstant());
    }

    public void testZoneOffsetRules() {
        ZoneOffset offset = ZoneOffset.ofHours(2);
        assertEquals("offset at epoch", offset, offset.getRules().getOffset(Instant.EPOCH));
    }

    public void testZonedDateTimeOf() {
        ZonedDateTime z = ZonedDateTime.of(2012, 12, 3, 10, 15, 30, 0, ZoneOffset.UTC);
        assertEquals("year", 2012, z.getYear());
        assertEquals("month", 12, z.getMonthValue());
        assertEquals("day", 3, z.getDayOfMonth());
        assertEquals("hour", 10, z.getHour());
        assertEquals("offset", ZoneOffset.UTC, z.getOffset());
    }

    public void testZonedDateTimeOfInstant() {
        ZonedDateTime z = ZonedDateTime.ofInstant(Instant.EPOCH, ZoneOffset.UTC);
        assertEquals("date", java.time.LocalDate.of(1970, 1, 1), z.toLocalDate());
        assertEquals("time", java.time.LocalTime.MIDNIGHT, z.toLocalTime());
    }

    public void testZonedDateTimeWithZoneSameInstant() {
        ZonedDateTime z = ZonedDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.UTC);
        ZonedDateTime shifted = z.withZoneSameInstant(ZoneOffset.ofHours(2));
        assertEquals("hour", 12, shifted.getHour());
        assertEquals("instant unchanged", z.toInstant(), shifted.toInstant());
    }

    public void testZonedDateTimeWithZoneSameLocal() {
        ZonedDateTime z = ZonedDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.UTC);
        ZonedDateTime sameLocal = z.withZoneSameLocal(ZoneOffset.ofHours(2));
        assertEquals("instant", Instant.parse("2012-12-03T08:00:00Z"), sameLocal.toInstant());
    }

    public void testZonedDateTimePlusDays() {
        ZonedDateTime z = ZonedDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.UTC).plusDays(1);
        assertEquals("date", java.time.LocalDate.of(2012, 12, 4), z.toLocalDate());
    }

    public void testZonedDateTimePlusMonthsClamps() {
        ZonedDateTime z = ZonedDateTime.of(2012, 1, 31, 10, 0, 0, 0, ZoneOffset.UTC).plusMonths(1);
        assertEquals("date", java.time.LocalDate.of(2012, 2, 29), z.toLocalDate());
    }

    public void testZonedDateTimeToEpochSecond() {
        assertEquals("epoch", 0L, ZonedDateTime.of(1970, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC).toEpochSecond());
    }

    public void testZonedDateTimeParseOffsetOnly() {
        ZonedDateTime z = ZonedDateTime.parse("2012-12-03T10:15:30+01:00");
        assertEquals("instant", Instant.parse("2012-12-03T09:15:30Z"), z.toInstant());
    }

    public void testZonedDateTimeCompare() {
        ZonedDateTime a = ZonedDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.UTC);
        ZonedDateTime b = ZonedDateTime.of(2013, 12, 3, 10, 0, 0, 0, ZoneOffset.UTC);
        assertTrue("a before b", a.isBefore(b));
    }

    public void testZonedDateTimeWithHour() {
        ZonedDateTime z = ZonedDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.UTC).withHour(5);
        assertEquals("hour", 5, z.getHour());
    }

    public void testZonedDateTimeTruncatedToDays() {
        ZonedDateTime z = ZonedDateTime.of(2012, 12, 3, 10, 15, 30, 0, ZoneOffset.UTC).truncatedTo(ChronoUnit.DAYS);
        assertEquals("hour", 0, z.getHour());
        assertEquals("minute", 0, z.getMinute());
    }

    public void testOffsetDateTimeOf() {
        OffsetDateTime o = OffsetDateTime.of(2012, 12, 3, 10, 15, 30, 0, ZoneOffset.ofHours(2));
        assertEquals("year", 2012, o.getYear());
        assertEquals("hour", 10, o.getHour());
        assertEquals("offset", ZoneOffset.ofHours(2), o.getOffset());
    }

    public void testOffsetDateTimeOfInstant() {
        OffsetDateTime o = OffsetDateTime.ofInstant(Instant.EPOCH, ZoneOffset.ofHours(2));
        assertEquals("hour", 2, o.getHour());
        assertEquals("instant", Instant.EPOCH, o.toInstant());
    }

    public void testOffsetDateTimeWithOffsetSameInstant() {
        OffsetDateTime o = OffsetDateTime.of(2012, 12, 3, 10, 15, 0, 0, ZoneOffset.ofHours(2));
        assertEquals("hour in UTC", 8, o.withOffsetSameInstant(ZoneOffset.UTC).getHour());
    }

    public void testOffsetDateTimeWithOffsetSameLocal() {
        OffsetDateTime o = OffsetDateTime.of(2012, 12, 3, 10, 15, 0, 0, ZoneOffset.ofHours(2));
        OffsetDateTime utc = o.withOffsetSameLocal(ZoneOffset.UTC);
        assertEquals("hour", 10, utc.getHour());
        assertEquals("offset", ZoneOffset.UTC, utc.getOffset());
        assertEquals("instant", Instant.parse("2012-12-03T10:15:00Z"), utc.toInstant());
    }

    public void testOffsetDateTimeParse() {
        OffsetDateTime o = OffsetDateTime.parse("2012-12-03T10:15:30+01:00");
        assertEquals("instant", Instant.parse("2012-12-03T09:15:30Z"), o.toInstant());
    }

    public void testOffsetDateTimeIsEqual() {
        OffsetDateTime a = OffsetDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.ofHours(2));
        OffsetDateTime b = OffsetDateTime.of(2012, 12, 3, 8, 0, 0, 0, ZoneOffset.UTC);
        assertTrue("same instant", a.isEqual(b));
        assertEquals("instant", a.toInstant(), b.toInstant());
    }

    public void testOffsetDateTimePlusDays() {
        OffsetDateTime o = OffsetDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.UTC).plusDays(1);
        assertEquals("day", 4, o.getDayOfMonth());
    }

    public void testOffsetDateTimeToString() {
        OffsetDateTime o = OffsetDateTime.of(2012, 12, 3, 10, 15, 30, 0, ZoneOffset.ofHours(2));
        assertEquals("toString", "2012-12-03T10:15:30+02:00", o.toString());
    }

    public void testClockFixed() {
        Instant i = Instant.ofEpochMilli(123456789);
        Clock c = Clock.fixed(i, ZoneOffset.UTC);
        assertEquals("instant", i, c.instant());
        assertEquals("millis", 123456789L, c.millis());
        assertEquals("zone", ZoneOffset.UTC, c.getZone());
    }

    public void testClockFixedZone() {
        Clock c = Clock.fixed(Instant.EPOCH, ZoneOffset.ofHours(2));
        assertEquals("zone", ZoneOffset.ofHours(2), c.getZone());
    }

    public void testClockOffset() {
        Clock c = Clock.offset(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC), Duration.ofSeconds(90));
        assertEquals("instant", Instant.ofEpochSecond(90), c.instant());
    }

    public void testClockWithZone() {
        Clock c = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC).withZone(ZoneOffset.ofHours(2));
        assertEquals("zone", ZoneOffset.ofHours(2), c.getZone());
    }

    public void testClockSystemUtcZone() {
        assertEquals("zone", ZoneOffset.UTC, Clock.systemUTC().getZone());
    }

    public void testClockTick() {
        Instant base = Instant.ofEpochSecond(125);
        Clock ticked = Clock.tick(Clock.fixed(base, ZoneOffset.UTC), Duration.ofSeconds(10));
        assertFalse("not after base", ticked.instant().isAfter(base));
        assertTrue("within 10s", Duration.between(ticked.instant(), base).compareTo(Duration.ofSeconds(10)) < 0);
        assertEquals("zone", ZoneOffset.UTC, ticked.getZone());
    }

    public void testRangeOfTimeField() {   // was NoSuchMethodError: invoke-super of an inherited interface default
        java.time.temporal.ValueRange hours = java.time.temporal.ValueRange.of(0, 23);
        assertEquals("LocalTime", hours, java.time.LocalTime.of(3, 4).range(ChronoField.HOUR_OF_DAY));
        assertEquals("LocalDateTime", hours, java.time.LocalDateTime.of(2020, 1, 2, 3, 4).range(ChronoField.HOUR_OF_DAY));
    }

    public void testArraysSpliterator() {
        assertEquals("size", Long.valueOf(2), Long.valueOf(java.util.Arrays.spliterator(new int[] {2, 1}).estimateSize()));
        assertTrue("asList ordered", java.util.Arrays.asList("b", "a").spliterator().hasCharacteristics(java.util.Spliterator.ORDERED));
    }
}
