package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.zone.ZoneOffsetTransition;
import java.time.zone.ZoneRules;
import java.util.Date;
import java.util.TimeZone;

public class JavaTimeZonedTests {

    private static ZoneId istanbul() {
        return ZoneId.of("Europe/Istanbul");
    }

    private static ZoneOffsetTransition nextTransition(Instant from, boolean gap) {
        ZoneRules rules = istanbul().getRules();
        ZoneOffsetTransition transition = rules.nextTransition(from);
        while (transition != null && transition.isGap() != gap) {
            transition = rules.nextTransition(transition.getInstant());
        }
        assertNotNull("Istanbul transition", transition);
        return transition;
    }

    public void testUtcZoneIdId() {
        assertEquals("ZoneId UTC id", "UTC", ZoneId.of("UTC").getId());
    }

    public void testUtcZoneIdRulesFixed() {
        assertTrue("UTC rules are fixed", ZoneId.of("UTC").getRules().isFixedOffset());
        assertEquals("UTC offset", ZoneOffset.UTC, ZoneId.of("UTC").getRules().getOffset(Instant.EPOCH));
    }

    public void testZoneOffsetUtcTotalSeconds() {
        assertEquals("UTC total seconds", 0L, ZoneOffset.UTC.getTotalSeconds());
        assertEquals("UTC id", "Z", ZoneOffset.UTC.getId());
    }

    public void testZoneOffsetOfHours() {
        ZoneOffset offset = ZoneOffset.ofHours(2);
        assertEquals("+02:00 id", "+02:00", offset.getId());
        assertEquals("+02:00 seconds", 7200L, offset.getTotalSeconds());
    }

    public void testZoneOffsetOfHoursMinutes() {
        ZoneOffset offset = ZoneOffset.ofHoursMinutes(5, 30);
        assertEquals("+05:30 id", "+05:30", offset.getId());
        assertEquals("+05:30 seconds", 19800L, offset.getTotalSeconds());
    }

    public void testZoneOffsetOfHoursMinutesNegative() {
        ZoneOffset offset = ZoneOffset.ofHoursMinutes(-5, -30);
        assertEquals("-05:30 id", "-05:30", offset.getId());
    }

    public void testZoneOffsetOfTotalSeconds() {
        ZoneOffset offset = ZoneOffset.ofTotalSeconds(-3600);
        assertEquals("-01:00 id", "-01:00", offset.getId());
    }

    public void testZoneOffsetBoundaryMax() {
        ZoneOffset offset = ZoneOffset.ofTotalSeconds(18 * 3600);
        assertEquals("+18:00 id", "+18:00", offset.getId());
    }

    public void testZoneOffsetBoundaryTooLarge() {
        try {
            ZoneOffset.ofTotalSeconds(18 * 3600 + 1);
            fail("ZoneOffset accepted more than 18 hours");
        } catch (DateTimeException expected) {
            // expected
        }
    }

    public void testZoneOffsetNormalized() {
        assertEquals("normalized +02:00", ZoneOffset.ofHours(2), ZoneOffset.ofHours(2).normalized());
        assertEquals("normalized UTC", ZoneOffset.UTC, ZoneOffset.UTC.normalized());
    }

    public void testZoneOffsetGetRules() {
        assertTrue("offset rules fixed", ZoneOffset.ofHours(2).getRules().isFixedOffset());
        assertEquals("offset rule offset", ZoneOffset.ofHours(2),
                ZoneOffset.ofHours(2).getRules().getOffset(Instant.EPOCH));
    }

    public void testZoneIdOfOffsetUtcPrefix() {
        ZoneId zone = ZoneId.ofOffset("UTC", ZoneOffset.ofHours(2));
        assertEquals("UTC+02:00 offset", ZoneOffset.ofHours(2), zone.getRules().getOffset(Instant.EPOCH));
        assertTrue("UTC prefix id", zone.getId().endsWith("+02:00"));
    }

    public void testZoneIdEuropeIstanbulId() {
        assertEquals("Istanbul id", "Europe/Istanbul", istanbul().getId());
    }

    public void testZoneIdEuropeIstanbulWinterOffset() {
        assertEquals("Istanbul 2014 winter", ZoneOffset.ofHours(2),
                istanbul().getRules().getOffset(Instant.parse("2014-01-15T12:00:00Z")));
    }

    public void testZoneIdEuropeIstanbulSummerOffset() {
        assertEquals("Istanbul 2014 summer", ZoneOffset.ofHours(3),
                istanbul().getRules().getOffset(Instant.parse("2014-07-15T12:00:00Z")));
    }

    public void testZoneIdEuropeIstanbulPost2016Offset() {
        assertEquals("Istanbul 2017 summer", ZoneOffset.ofHours(3),
                istanbul().getRules().getOffset(Instant.parse("2017-07-15T12:00:00Z")));
    }

    public void testZoneIdInvalidThrows() {
        try {
            ZoneId.of("No/Such");
            fail("ZoneId.of accepted an invalid id");
        } catch (DateTimeException expected) {
            // expected
        }
    }

    public void testZoneIdEquals() {
        assertEquals("same ZoneId", ZoneId.of("UTC"), ZoneId.of("UTC"));
        assertEquals("Z is UTC offset", ZoneOffset.UTC, ZoneId.of("Z"));
    }

    public void testZonedDateTimeOfUtc() {
        ZonedDateTime value = ZonedDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.UTC);
        assertEquals("ZDT year", 2020L, value.getYear());
        assertEquals("ZDT offset", ZoneOffset.UTC, value.getOffset());
        assertEquals("ZDT zone", ZoneOffset.UTC, value.getZone());
    }

    public void testZonedDateTimeOfFixedOffset() {
        ZonedDateTime value = ZonedDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHours(5));
        assertEquals("ZDT fixed offset", ZoneOffset.ofHours(5), value.getOffset());
        assertEquals("ZDT fixed hour", 3L, value.getHour());
    }

    public void testZonedDateTimeParseOffset() {
        ZonedDateTime value = ZonedDateTime.parse("2020-01-02T03:04:05+02:00");
        assertEquals("parsed offset", ZoneOffset.ofHours(2), value.getOffset());
        assertEquals("parsed instant", Instant.parse("2020-01-02T01:04:05Z"), value.toInstant());
    }

    public void testZonedDateTimeParseZone() {
        ZonedDateTime value = ZonedDateTime.parse("2020-07-02T03:04:05+03:00[Europe/Istanbul]");
        assertEquals("parsed zone", istanbul(), value.getZone());
        assertEquals("parsed zone offset", ZoneOffset.ofHours(3), value.getOffset());
    }

    public void testZonedDateTimeToInstant() {
        ZonedDateTime value = ZonedDateTime.of(2020, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        assertEquals("ZDT to instant", Instant.parse("2020-01-01T00:00:00Z"), value.toInstant());
    }

    public void testZonedDateTimeToOffsetDateTime() {
        ZonedDateTime value = ZonedDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHours(2));
        assertEquals("ZDT to ODT", OffsetDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHours(2)),
                value.toOffsetDateTime());
    }

    public void testZonedDateTimeWithZoneSameInstant() {
        ZonedDateTime utc = ZonedDateTime.of(2020, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        ZonedDateTime local = utc.withZoneSameInstant(istanbul());
        assertEquals("same instant", utc.toInstant(), local.toInstant());
        assertEquals("Istanbul hour", 3L, local.getHour());
    }

    public void testZonedDateTimeWithZoneSameLocal() {
        ZonedDateTime utc = ZonedDateTime.of(2020, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        ZonedDateTime local = utc.withZoneSameLocal(istanbul());
        assertEquals("same local time", utc.toLocalDateTime(), local.toLocalDateTime());
        assertTrue("instant changed", !utc.toInstant().equals(local.toInstant()));
    }

    public void testZonedDateTimeOfInstant() {
        ZonedDateTime value = ZonedDateTime.ofInstant(Instant.EPOCH, ZoneOffset.UTC);
        assertEquals("epoch ZDT", LocalDateTime.of(1970, 1, 1, 0, 0), value.toLocalDateTime());
    }

    public void testZonedDateTimeOfLocal() {
        LocalDateTime local = LocalDateTime.of(2020, 1, 2, 3, 4, 5);
        ZonedDateTime value = ZonedDateTime.ofLocal(local, ZoneOffset.UTC, null);
        assertEquals("ofLocal", ZonedDateTime.of(local, ZoneOffset.UTC), value);
    }

    public void testZonedDateTimeGetOffset() {
        ZonedDateTime value = ZonedDateTime.of(2020, 7, 2, 3, 4, 5, 0, istanbul());
        assertEquals("Istanbul summer offset", ZoneOffset.ofHours(3), value.getOffset());
    }

    public void testZonedDateTimeToLocalDate() {
        ZonedDateTime value = ZonedDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.UTC);
        assertEquals("ZDT local date", LocalDate.of(2020, 1, 2), value.toLocalDate());
    }

    public void testZonedDateTimeGapResolvesForward() {
        ZoneOffsetTransition gap = nextTransition(Instant.parse("2014-01-01T00:00:00Z"), true);
        ZonedDateTime value = ZonedDateTime.of(gap.getDateTimeBefore(), istanbul());
        assertEquals("gap offset after", gap.getOffsetAfter(), value.getOffset());
        assertTrue("gap local time moved forward", value.toLocalDateTime().isAfter(gap.getDateTimeBefore()));
    }

    public void testZonedDateTimeOverlapUsesEarlierOffset() {
        ZoneOffsetTransition overlap = nextTransition(Instant.parse("2014-07-01T00:00:00Z"), false);
        ZonedDateTime value = ZonedDateTime.of(overlap.getDateTimeAfter(), istanbul());
        assertEquals("overlap default earlier", overlap.getOffsetBefore(), value.getOffset());
    }

    public void testZonedDateTimeWithEarlierOffsetAtOverlap() {
        ZoneOffsetTransition overlap = nextTransition(Instant.parse("2014-07-01T00:00:00Z"), false);
        ZonedDateTime later = ZonedDateTime.of(overlap.getDateTimeAfter(), istanbul())
                .withLaterOffsetAtOverlap();
        assertEquals("later overlap offset", overlap.getOffsetAfter(), later.getOffset());
        assertEquals("earlier overlap offset", overlap.getOffsetBefore(),
                later.withEarlierOffsetAtOverlap().getOffset());
    }

    public void testZonedDateTimePlusHoursAcrossGap() {
        ZoneOffsetTransition gap = nextTransition(Instant.parse("2014-01-01T00:00:00Z"), true);
        ZonedDateTime before = ZonedDateTime.of(gap.getDateTimeBefore().minusHours(1), istanbul());
        ZonedDateTime after = before.plusHours(2);
        assertEquals("plusHours keeps instant arithmetic",
                before.toInstant().plusSeconds(7200), after.toInstant());
    }

    public void testZonedDateTimeMinusHoursAcrossOverlap() {
        ZoneOffsetTransition overlap = nextTransition(Instant.parse("2014-07-01T00:00:00Z"), false);
        ZonedDateTime after = ZonedDateTime.of(overlap.getDateTimeAfter().plusHours(1), istanbul());
        ZonedDateTime before = after.minusHours(2);
        assertEquals("minusHours keeps instant arithmetic",
                after.toInstant().minusSeconds(7200), before.toInstant());
    }

    public void testZonedDateTimeZoneAndOffsetFrom() {
        ZonedDateTime value = ZonedDateTime.of(2020, 7, 2, 3, 4, 5, 0, istanbul());
        assertEquals("ZoneId.from", istanbul(), ZoneId.from(value));
        assertEquals("ZoneOffset.from", ZoneOffset.ofHours(3), ZoneOffset.from(value));
    }

    public void testOffsetDateTimeOf() {
        OffsetDateTime value = OffsetDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHours(2));
        assertEquals("ODT offset", ZoneOffset.ofHours(2), value.getOffset());
        assertEquals("ODT local", LocalDateTime.of(2020, 1, 2, 3, 4, 5), value.toLocalDateTime());
    }

    public void testOffsetDateTimeParse() {
        OffsetDateTime value = OffsetDateTime.parse("2020-01-02T03:04:05+02:00");
        assertEquals("ODT parsed offset", ZoneOffset.ofHours(2), value.getOffset());
        assertEquals("ODT parsed instant", Instant.parse("2020-01-02T01:04:05Z"), value.toInstant());
    }

    public void testOffsetDateTimeToInstant() {
        OffsetDateTime value = OffsetDateTime.parse("2020-01-02T03:04:05Z");
        assertEquals("ODT to instant", Instant.parse("2020-01-02T03:04:05Z"), value.toInstant());
    }

    public void testOffsetDateTimeAtZoneSameInstant() {
        OffsetDateTime value = OffsetDateTime.parse("2020-01-02T03:04:05+02:00");
        ZonedDateTime zoned = value.atZoneSameInstant(istanbul());
        assertEquals("ODT same instant", value.toInstant(), zoned.toInstant());
        assertEquals("ODT zone", istanbul(), zoned.getZone());
    }

    public void testOffsetDateTimeWithOffsetSameInstant() {
        OffsetDateTime value = OffsetDateTime.parse("2020-01-02T03:04:05+02:00");
        OffsetDateTime utc = value.withOffsetSameInstant(ZoneOffset.UTC);
        assertEquals("ODT same instant after offset change", value.toInstant(), utc.toInstant());
        assertEquals("ODT UTC hour", 1L, utc.getHour());
    }

    public void testOffsetDateTimeToZonedDateTime() {
        OffsetDateTime value = OffsetDateTime.parse("2020-01-02T03:04:05+02:00");
        assertEquals("ODT to ZDT", ZonedDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHours(2)),
                value.toZonedDateTime());
    }

    public void testOffsetDateTimeGetOffset() {
        assertEquals("ODT getOffset", ZoneOffset.ofHours(-5),
                OffsetDateTime.parse("2020-01-02T03:04:05-05:00").getOffset());
    }

    public void testOffsetDateTimeEquals() {
        assertEquals("ODT equals", OffsetDateTime.parse("2020-01-02T03:04:05+02:00"),
                OffsetDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHours(2)));
    }

    public void testTimeZoneFromUtcZoneId() {
        TimeZone timeZone = TimeZone.getTimeZone(ZoneId.of("UTC"));
        assertEquals("UTC raw offset", 0L, timeZone.getRawOffset());
        assertFalse("UTC has no daylight", timeZone.useDaylightTime());
    }

    public void testTimeZoneFromIstanbulZoneId() {
        TimeZone timeZone = TimeZone.getTimeZone(istanbul());
        assertEquals("Istanbul TimeZone id", "Europe/Istanbul", timeZone.getID());
        assertEquals("Istanbul TimeZone round trip", istanbul(), timeZone.toZoneId());
    }

    public void testTimeZoneToZoneIdRoundTrip() {
        ZoneId zone = ZoneId.of("UTC");
        assertEquals("TimeZone round trip", zone, TimeZone.getTimeZone(zone).toZoneId());
    }

    public void testDateFromInstant() {
        Date date = Date.from(Instant.ofEpochMilli(123456789L));
        assertEquals("Date.from millis", 123456789L, date.getTime());
    }

    public void testDateToInstantRoundTrip() {
        Instant instant = Instant.ofEpochMilli(987654321L);
        assertEquals("Date round trip", instant, new Date(instant.toEpochMilli()).toInstant());
    }

    public void testClockFixedInstant() {
        Instant instant = Instant.parse("2020-01-02T03:04:05Z");
        Clock clock = Clock.fixed(instant, ZoneOffset.UTC);
        assertEquals("fixed clock instant", instant, clock.instant());
    }

    public void testClockFixedZone() {
        Clock clock = Clock.fixed(Instant.EPOCH, istanbul());
        assertEquals("fixed clock zone", istanbul(), clock.getZone());
    }

    public void testClockFixedMillis() {
        Instant instant = Instant.parse("2020-01-02T03:04:05Z");
        assertEquals("fixed clock millis", instant.toEpochMilli(), Clock.fixed(instant, ZoneOffset.UTC).millis());
    }

    public void testClockFixedWithZoneKeepsInstant() {
        Instant instant = Instant.parse("2020-01-02T03:04:05Z");
        Clock clock = Clock.fixed(instant, ZoneOffset.UTC).withZone(istanbul());
        assertEquals("withZone keeps instant", instant, clock.instant());
        assertEquals("withZone changes zone", istanbul(), clock.getZone());
    }

    public void testInstantToEpochMilli() {
        assertEquals("epoch milli round trip", 123456789L,
                Instant.ofEpochMilli(123456789L).toEpochMilli());
    }

    public void testZonedDateTimeToDate() {
        ZonedDateTime value = ZonedDateTime.of(2020, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHours(2));
        assertEquals("ZDT to Date", value.toInstant().toEpochMilli(), Date.from(value.toInstant()).getTime());
    }

    public void testOffsetDateTimeToDate() {
        OffsetDateTime value = OffsetDateTime.parse("2020-01-02T03:04:05+02:00");
        assertEquals("ODT to Date", value.toInstant().toEpochMilli(), Date.from(value.toInstant()).getTime());
    }

    public void testZoneOffsetTransitionGap() {
        ZoneOffsetTransition gap = nextTransition(Instant.parse("2014-01-01T00:00:00Z"), true);
        assertTrue("transition is gap", gap.isGap());
        assertFalse("gap duration not negative", gap.getDuration().isNegative());
    }

    public void testZoneOffsetTransitionOverlap() {
        ZoneOffsetTransition overlap = nextTransition(Instant.parse("2014-07-01T00:00:00Z"), false);
        assertTrue("transition is overlap", overlap.isOverlap());
        assertTrue("overlap duration negative", overlap.getDuration().isNegative());
    }

    public void testZoneOffsetTransitionInstantAndOffsets() {
        ZoneOffsetTransition gap = nextTransition(Instant.parse("2014-01-01T00:00:00Z"), true);
        assertEquals("gap instant offset before", gap.getOffsetBefore(),
                gap.getInstant().atOffset(gap.getOffsetBefore()).getOffset());
        assertEquals("gap instant offset after", gap.getOffsetAfter(),
                gap.getInstant().atOffset(gap.getOffsetAfter()).getOffset());
    }
}
