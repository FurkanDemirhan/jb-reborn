package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.chrono.IsoChronology;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalQueries;
import java.time.format.DateTimeFormatter;

/** Narrow probes that localise a native crash (JavaTimeFormatTests.testIsoLocalDateTimeFormat segfaults). */
public class CrashProbeTests {
    public void testD1LdtToEpochSecond() { assertEquals("e", 1354528800L, dt().toEpochSecond(ZoneOffset.UTC) - 0L + 0L - 0L); }
    public void testD2OdtOf() { assertNotNull("o", OffsetDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.ofHours(2))); }
    public void testD3OdtEpoch() { assertEquals("o", 1354521600L, OffsetDateTime.of(2012, 12, 3, 8, 0, 0, 0, ZoneOffset.UTC).toEpochSecond()); }
    public void testD4OdtIsEqual() { assertTrue("eq", OffsetDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.ofHours(2)).isEqual(OffsetDateTime.of(2012, 12, 3, 8, 0, 0, 0, ZoneOffset.UTC))); }
    public void testZE1LdtToInstant() { assertNotNull("i", dt().toInstant(ZoneOffset.UTC)); }
    public void testZE2OdtToInstant() { assertNotNull("i", OffsetDateTime.of(2012, 12, 3, 8, 0, 0, 0, ZoneOffset.UTC).toInstant()); }
    public void testE3InstantEquals() { assertEquals("i", java.time.Instant.ofEpochSecond(5), java.time.Instant.ofEpochSecond(5)); }
    public void testE4InstantToString() { assertEquals("s", "1970-01-01T00:00:05Z", java.time.Instant.ofEpochSecond(5).toString()); }
    public void testF1InstantEpoch() { assertNotNull("i", java.time.Instant.EPOCH); }
    public void testF2OfEpochSecond1() { assertNotNull("i", java.time.Instant.ofEpochSecond(5)); }
    public void testF3OfEpochSecond2() { assertNotNull("i", java.time.Instant.ofEpochSecond(1, 2)); }
    public void testF4Nano() { assertEquals("n", 0, dt().toLocalTime().getNano()); }
    public void testF5EpochSecond() { assertEquals("n", 1354529730L, dt().toEpochSecond(ZoneOffset.UTC)); }
    private static LocalDateTime dt() { return LocalDateTime.of(2012, 12, 3, 10, 15, 30); }
    public void testC1Chrono() { assertNotNull("q", TemporalQueries.chronology()); }
    public void testC2LocalDate() { assertNotNull("q", dt().query(TemporalQueries.localDate())); }
    public void testC3LocalTime() { assertNotNull("q", dt().query(TemporalQueries.localTime())); }
    public void testC4Precision() { assertNotNull("q", dt().query(TemporalQueries.precision())); }
    public void testC5DateChrono() { assertNotNull("q", dt().toLocalDate().query(TemporalQueries.chronology())); }
    public void testC6TimeChrono() { LocalTime.of(1, 2).query(TemporalQueries.chronology()); }
    public void testC7Offset() { dt().query(TemporalQueries.offset()); }
    public void testC8Zone() { dt().query(TemporalQueries.zone()); }
    public void testZB1QueryChrono() { assertNotNull("c", dt().query(TemporalQueries.chronology())); }
    public void testZB2QueryZone() { dt().query(TemporalQueries.zoneId()); }
    public void testZB3Supported() { assertTrue("s", dt().isSupported(ChronoField.EPOCH_DAY)); }
    public void testZB4IsoDate() { assertNotNull("d", IsoChronology.INSTANCE.date(dt())); }
    public void testZB5GetChrono() { assertNotNull("c", DateTimeFormatter.ISO_LOCAL_DATE_TIME.getChronology()); }
    public void testZB6DateOfDt() { assertEquals("d", "2012-12-03", DateTimeFormatter.ISO_LOCAL_DATE.format(dt())); }
    public void testZB7TimeOfDt() { assertEquals("t", "10:15:30", DateTimeFormatter.ISO_LOCAL_TIME.format(dt())); }
    public void testZB8Get() { assertEquals("y", 2012, dt().get(ChronoField.YEAR)); assertEquals("e", 15677L, dt().getLong(ChronoField.EPOCH_DAY)); }
    public void testZB9ToLocalDate() { assertEquals("ld", LocalDate.of(2012, 12, 3), dt().toLocalDate()); }
    public void testA1Of() { LocalDateTime dt = LocalDateTime.of(2012, 12, 3, 10, 15, 30); assertNotNull("dt", dt); }
    public void testA2ToString() { assertEquals("ts", "2012-12-03T10:15:30", LocalDateTime.of(2012, 12, 3, 10, 15, 30).toString()); }
    public void testA3FormatDate() { assertEquals("d", "2012-12-03", DateTimeFormatter.ISO_LOCAL_DATE.format(LocalDate.of(2012, 12, 3))); }
    public void testA4FormatTime() { assertEquals("t", "10:15:30", DateTimeFormatter.ISO_LOCAL_TIME.format(LocalTime.of(10, 15, 30))); }
    public void testA50Field() { assertNotNull("f", DateTimeFormatter.ISO_LOCAL_DATE_TIME); }
    public void testA51ToString() { assertNotNull("s", DateTimeFormatter.ISO_LOCAL_DATE_TIME.toString()); }
    public void testZ52BigStack() throws Exception {
        final Throwable[] err = new Throwable[1]; final String[] res = new String[1];
        Thread t = new Thread(null, new Runnable() { public void run() { try { res[0] = DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.of(2012, 12, 3, 10, 15, 30)); } catch (Throwable e) { err[0] = e; } } }, "big", 16 << 20);
        t.start(); t.join(); if (err[0] != null) throw new AssertionError("thrown " + err[0]); assertEquals("r", "2012-12-03T10:15:30", res[0]);
    }
    public void testZ5FormatDateTime() { assertEquals("dt", "2012-12-03T10:15:30", DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.of(2012, 12, 3, 10, 15, 30))); }
    public void testZ6ParseDateTime() { assertEquals("p", LocalDateTime.of(2012, 12, 3, 10, 15, 30), LocalDateTime.parse("2012-12-03T10:15:30")); }
}
