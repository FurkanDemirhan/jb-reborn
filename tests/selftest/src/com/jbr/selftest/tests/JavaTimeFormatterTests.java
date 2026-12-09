package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalAccessor;
import java.util.Locale;

public class JavaTimeFormatterTests {
    private static final LocalDate DATE = LocalDate.of(2021, 1, 2);
    private static final LocalTime TIME = LocalTime.of(13, 5, 7);
    private static final LocalDateTime DATE_TIME = LocalDateTime.of(DATE, TIME);

    public JavaTimeFormatterTests() {
    }

    public void testPatternIsoDateFormats() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        assertEquals("yyyy-MM-dd formats date", "2021-01-02", f.format(DATE));
    }

    public void testPatternIsoDateParses() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        assertEquals("yyyy-MM-dd parses date", DATE, LocalDate.parse("2021-01-02", f));
    }

    public void testPatternIsoTimeFormats() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("HH:mm:ss");
        assertEquals("HH:mm:ss formats time", "13:05:07", f.format(TIME));
    }

    public void testPatternIsoTimeParses() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("HH:mm:ss");
        assertEquals("HH:mm:ss parses time", TIME, LocalTime.parse("13:05:07", f));
    }

    public void testPatternHour12FormatsPm() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("hh a", Locale.US);
        assertEquals("hh a formats 13:05", "01 PM", f.format(TIME));
    }

    public void testPatternHour12MidnightIsTwelveAm() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("hh a", Locale.US);
        assertEquals("hh a at midnight", "12 AM", f.format(LocalTime.MIDNIGHT));
    }

    public void testPatternHour12NoonIsTwelvePm() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("hh a", Locale.US);
        assertEquals("hh a at noon", "12 PM", f.format(LocalTime.NOON));
    }

    public void testPatternHour12ParsesPm() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);
        assertEquals("hh:mm a parses 01:05 PM", LocalTime.of(13, 5), LocalTime.parse("01:05 PM", f));
    }

    public void testPatternHour12ParsesAm() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);
        assertEquals("hh:mm a parses 12:00 AM", LocalTime.MIDNIGHT, LocalTime.parse("12:00 AM", f));
    }

    public void testPatternHour24Formats() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("HH");
        assertEquals("HH at 05:00", "05", f.format(LocalTime.of(5, 0)));
        assertEquals("HH at 13:05", "13", f.format(TIME));
    }

    public void testPatternMinuteSecondPad() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("mm:ss");
        assertEquals("mm:ss pads", "05:07", f.format(TIME));
    }

    public void testPatternFraction() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("SSS");
        assertEquals("SSS formats millis", "123", f.format(LocalTime.of(13, 5, 7, 123000000)));
    }

    public void testPatternDayNameFull() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("EEEE", Locale.US);
        assertEquals("EEEE for 2021-01-02", "Saturday", f.format(DATE));
    }

    public void testPatternMonthShort() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("MMM", Locale.US);
        assertEquals("MMM for January", "Jan", f.format(DATE));
    }

    public void testPatternMonthFull() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("MMMM", Locale.US);
        assertEquals("MMMM for January", "January", f.format(DATE));
    }

    public void testPatternYearTwoDigit() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yy");
        assertEquals("yy for 2021", "21", f.format(DATE));
    }

    public void testPatternYearOneIsPadded() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        assertEquals("yyyy pads year 1", "0001-01-01", f.format(LocalDate.of(1, 1, 1)));
    }

    public void testPatternLiteralQuoted() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("'year:' yyyy");
        assertEquals("quoted literal", "year: 2021", f.format(DATE));
    }

    public void testPatternDoubleQuoteIsQuote() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy''MM");
        assertEquals("'' is a literal quote", "2021'01", f.format(DATE));
    }

    public void testPatternOptionalSectionFormats() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd['T'HH:mm]");
        assertEquals("optional section omitted", "2021-01-02", f.format(DATE));
    }

    public void testPatternOptionalSectionParses() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd['T'HH:mm]");
        assertEquals("optional section parses date", DATE, LocalDate.parse("2021-01-02", f));
    }

    public void testPatternOffsetXxxUtc() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("XXX");
        OffsetDateTime odt = OffsetDateTime.of(2021, 1, 2, 3, 4, 5, 0, ZoneOffset.UTC);
        assertEquals("XXX for UTC", "Z", f.format(odt));
    }

    public void testPatternOffsetXxxPlus() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("XXX");
        OffsetDateTime odt = OffsetDateTime.of(2021, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHours(2));
        assertEquals("XXX for +02:00", "+02:00", f.format(odt));
    }

    public void testPatternOffsetXxxNegativeHalf() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("XXX");
        OffsetDateTime odt =
                OffsetDateTime.of(2021, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHoursMinutes(-5, -30));
        assertEquals("XXX for -05:30", "-05:30", f.format(odt));
    }

    public void testPatternOffsetXx() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("XX");
        OffsetDateTime odt = OffsetDateTime.of(2021, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHours(2));
        assertEquals("XX for +02:00", "+0200", f.format(odt));
    }

    public void testPatternOffsetX() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("X");
        OffsetDateTime odt = OffsetDateTime.of(2021, 1, 2, 3, 4, 5, 0, ZoneOffset.ofHours(2));
        assertEquals("X for +02:00", "+02", f.format(odt));
    }

    public void testPatternZoneIdVv() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("VV");
        ZonedDateTime zdt = ZonedDateTime.of(DATE_TIME, ZoneId.of("Europe/Paris"));
        assertEquals("VV is zone id", "Europe/Paris", f.format(zdt));
    }

    public void testPatternZoneNameZzzUtc() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("zzz", Locale.US);
        ZonedDateTime zdt = ZonedDateTime.of(DATE_TIME, ZoneId.of("UTC"));
        assertEquals("zzz for UTC", "UTC", f.format(zdt));
    }

    public void testPatternWithLocaleUsMonth() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("MMM").withLocale(Locale.US);
        assertEquals("withLocale(US) MMM", "Jan", f.format(DATE));
    }

    public void testPatternDateTimeCombined() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        assertEquals("date and time pattern", "2021-01-02 13:05:07", f.format(DATE_TIME));
    }

    public void testPatternDateTimeParses() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        assertEquals("date and time parse", DATE_TIME, LocalDateTime.parse("2021-01-02 13:05:07", f));
    }

    public void testPatternMonthNameParses() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);
        assertEquals("MMM d, yyyy parses", DATE, LocalDate.parse("Jan 2, 2021", f));
    }

    public void testIsoLocalDateFormats() {
        assertEquals("ISO_LOCAL_DATE format", "2021-01-02",
                DateTimeFormatter.ISO_LOCAL_DATE.format(DATE));
    }

    public void testIsoLocalDateParses() {
        assertEquals("ISO_LOCAL_DATE parse", DATE,
                LocalDate.parse("2021-01-02", DateTimeFormatter.ISO_LOCAL_DATE));
    }

    public void testIsoLocalDateRejectsInvalidDay() {
        assertThrows("ISO_LOCAL_DATE rejects 2021-02-30", DateTimeParseException.class,
                new Block() {
                    public void run() throws Throwable {
                        LocalDate.parse("2021-02-30", DateTimeFormatter.ISO_LOCAL_DATE);
                    }
                });
    }

    public void testIsoLocalTimeFormats() {
        assertEquals("ISO_LOCAL_TIME format", "13:05:07",
                DateTimeFormatter.ISO_LOCAL_TIME.format(TIME));
    }

    public void testIsoLocalTimeNanos() {
        LocalTime t = LocalTime.of(3, 4, 5, 123456789);
        assertEquals("ISO_LOCAL_TIME nanos", "03:04:05.123456789",
                DateTimeFormatter.ISO_LOCAL_TIME.format(t));
    }

    public void testIsoLocalTimeParses() {
        assertEquals("ISO_LOCAL_TIME parse", TIME,
                LocalTime.parse("13:05:07", DateTimeFormatter.ISO_LOCAL_TIME));
    }

    public void testIsoLocalDateTimeFormats() {
        assertEquals("ISO_LOCAL_DATE_TIME format", "2021-01-02T13:05:07",
                DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(DATE_TIME));
    }

    public void testIsoLocalDateTimeParses() {
        assertEquals("ISO_LOCAL_DATE_TIME parse", DATE_TIME,
                LocalDateTime.parse("2021-01-02T13:05:07",
                        DateTimeFormatter.ISO_LOCAL_DATE_TIME));
    }

    public void testIsoInstantFormats() {
        assertEquals("ISO_INSTANT format", "2021-01-02T03:04:05Z",
                DateTimeFormatter.ISO_INSTANT.format(Instant.parse("2021-01-02T03:04:05Z")));
    }

    public void testIsoInstantParses() {
        assertEquals("ISO_INSTANT parse", "2021-01-02T03:04:05Z",
                Instant.parse("2021-01-02T03:04:05Z").toString());
    }

    public void testIsoInstantEpoch() {
        assertEquals("ISO_INSTANT epoch", "1970-01-01T00:00:00Z",
                DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochSecond(0)));
    }

    public void testIsoInstantFraction() {
        String s = DateTimeFormatter.ISO_INSTANT
                .format(Instant.parse("2021-01-02T03:04:05.120Z"));
        assertTrue("ISO_INSTANT keeps millis", s.endsWith(".120Z"));
    }

    public void testIsoOffsetDateTimeFormats() {
        OffsetDateTime odt = OffsetDateTime.of(2021, 1, 2, 3, 4, 5, 0,
                ZoneOffset.ofHours(2));
        assertEquals("ISO_OFFSET_DATE_TIME format", "2021-01-02T03:04:05+02:00",
                DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(odt));
    }

    public void testIsoOffsetDateTimeParses() {
        OffsetDateTime expected = OffsetDateTime.of(2021, 1, 2, 3, 4, 5, 0,
                ZoneOffset.ofHours(2));
        assertEquals("ISO_OFFSET_DATE_TIME parse", expected,
                OffsetDateTime.parse("2021-01-02T03:04:05+02:00",
                        DateTimeFormatter.ISO_OFFSET_DATE_TIME));
    }

    public void testIsoZonedDateTimeContainsZone() {
        ZonedDateTime zdt = ZonedDateTime.of(DATE_TIME, ZoneId.of("Europe/Paris"));
        String s = DateTimeFormatter.ISO_ZONED_DATE_TIME.format(zdt);
        assertTrue("ISO_ZONED_DATE_TIME has zone id", s.contains("[Europe/Paris]"));
    }

    public void testIsoZonedDateTimeRoundTrip() {
        ZonedDateTime zdt = ZonedDateTime.of(DATE_TIME, ZoneId.of("Europe/Paris"));
        String s = DateTimeFormatter.ISO_ZONED_DATE_TIME.format(zdt);
        assertEquals("ISO_ZONED_DATE_TIME round trip", zdt,
                ZonedDateTime.parse(s, DateTimeFormatter.ISO_ZONED_DATE_TIME));
    }

    public void testIsoDateConstant() {
        assertEquals("ISO_DATE format", "2021-01-02", DateTimeFormatter.ISO_DATE.format(DATE));
    }

    public void testIsoTimeConstant() {
        assertEquals("ISO_TIME format", "13:05:07", DateTimeFormatter.ISO_TIME.format(TIME));
    }

    public void testBasicIsoDateFormats() {
        assertEquals("BASIC_ISO_DATE format", "20210102",
                DateTimeFormatter.BASIC_ISO_DATE.format(DATE));
    }

    public void testBasicIsoDateParses() {
        assertEquals("BASIC_ISO_DATE parse", DATE,
                LocalDate.parse("20210102", DateTimeFormatter.BASIC_ISO_DATE));
    }

    public void testIsoOrdinalDate() {
        assertEquals("ISO_ORDINAL_DATE format", "2021-004",
                DateTimeFormatter.ISO_ORDINAL_DATE.format(LocalDate.of(2021, 1, 4)));
    }

    public void testIsoWeekDate() {
        assertEquals("ISO_WEEK_DATE format", "2021-W01-1",
                DateTimeFormatter.ISO_WEEK_DATE.format(LocalDate.of(2021, 1, 4)));
    }

    public void testLocalizedDateShortRoundTrip() {
        DateTimeFormatter f = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
                .withLocale(Locale.US);
        assertEquals("localized SHORT round trip", DATE,
                LocalDate.parse(f.format(DATE), f));
    }

    public void testLocalizedDateMediumRoundTrip() {
        DateTimeFormatter f = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(Locale.US);
        assertEquals("localized MEDIUM round trip", DATE,
                LocalDate.parse(f.format(DATE), f));
    }

    public void testLocalizedDateLongRoundTrip() {
        DateTimeFormatter f = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)
                .withLocale(Locale.US);
        assertEquals("localized LONG round trip", DATE,
                LocalDate.parse(f.format(DATE), f));
    }

    public void testLocalizedDateFullContainsWeekday() {
        DateTimeFormatter f = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                .withLocale(Locale.US);
        String s = f.format(DATE);
        assertTrue("FULL has weekday", s.contains("Saturday"));
        assertTrue("FULL has month name", s.contains("January"));
        assertTrue("FULL has year", s.contains("2021"));
    }

    public void testLocalizedDateStylesDiffer() {
        String shortText = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
                .withLocale(Locale.US).format(DATE);
        String fullText = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                .withLocale(Locale.US).format(DATE);
        assertTrue("SHORT and FULL differ", !shortText.equals(fullText));
    }

    public void testParseExceptionOnInvalidMonth() {
        assertThrows("month 13 rejected", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.parse("2021-13-01", DateTimeFormatter.ISO_LOCAL_DATE);
            }
        });
    }

    public void testParseExceptionOnGarbage() {
        assertThrows("garbage rejected", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.parse("garbage", DateTimeFormatter.ISO_LOCAL_DATE);
            }
        });
    }

    public void testParseExceptionOnEmpty() {
        assertThrows("empty text rejected", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.parse("", DateTimeFormatter.ISO_LOCAL_DATE);
            }
        });
    }

    public void testParseExceptionOnTrailingText() {
        assertThrows("trailing text rejected", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.parse("2021-01-02extra", DateTimeFormatter.ISO_LOCAL_DATE);
            }
        });
    }

    public void testParseExceptionCarriesParsedString() {
        try {
            LocalDate.parse("2021-13-01", DateTimeFormatter.ISO_LOCAL_DATE);
            fail("expected DateTimeParseException");
        } catch (DateTimeParseException e) {
            assertEquals("parsed string", "2021-13-01", e.getParsedString());
            assertTrue("error index set", e.getErrorIndex() >= 0);
        }
    }

    public void testParseExceptionIsDateTimeException() {
        DateTimeException e = new DateTimeParseException("msg", "text", 2);
        assertTrue("DateTimeParseException is DateTimeException",
                e instanceof DateTimeParseException);
        assertEquals("parsed string getter", "text",
                ((DateTimeParseException) e).getParsedString());
        assertEquals("error index getter", 2, ((DateTimeParseException) e).getErrorIndex());
        assertNotNull("message", e.getMessage());
    }

    public void testResolverDefaultIsSmart() {
        assertSame("default resolver", ResolverStyle.SMART,
                DateTimeFormatter.ofPattern("uuuu-MM-dd").getResolverStyle());
    }

    public void testIsoResolverIsStrict() {
        assertSame("ISO_LOCAL_DATE resolver", ResolverStyle.STRICT,
                DateTimeFormatter.ISO_LOCAL_DATE.getResolverStyle());
    }

    public void testResolverStrictRejectsFeb30() {
        final DateTimeFormatter f = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(ResolverStyle.STRICT);
        assertThrows("STRICT rejects 2021-02-30", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.parse("2021-02-30", f);
            }
        });
    }

    public void testResolverStrictRejectsFeb29NonLeap() {
        final DateTimeFormatter f = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(ResolverStyle.STRICT);
        assertThrows("STRICT rejects 2021-02-29", DateTimeParseException.class, new Block() {
            public void run() throws Throwable {
                LocalDate.parse("2021-02-29", f);
            }
        });
    }

    public void testResolverStrictAcceptsLeapDay() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(ResolverStyle.STRICT);
        assertEquals("STRICT accepts 2020-02-29", LocalDate.of(2020, 2, 29),
                LocalDate.parse("2020-02-29", f));
    }

    public void testResolverSmartClampsFeb30() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(ResolverStyle.SMART);
        assertEquals("SMART clamps 2021-02-30", LocalDate.of(2021, 2, 28),
                LocalDate.parse("2021-02-30", f));
    }

    public void testResolverSmartClampsApr31() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(ResolverStyle.SMART);
        assertEquals("SMART clamps 2021-04-31", LocalDate.of(2021, 4, 30),
                LocalDate.parse("2021-04-31", f));
    }

    public void testResolverLenientRollsFeb30() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(ResolverStyle.LENIENT);
        assertEquals("LENIENT rolls 2021-02-30", LocalDate.of(2021, 3, 2),
                LocalDate.parse("2021-02-30", f));
    }

    public void testResolverLenientRollsMonth13() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(ResolverStyle.LENIENT);
        assertEquals("LENIENT rolls month 13", LocalDate.of(2021, 1, 1),
                LocalDate.parse("2020-13-01", f));
    }

    public void testResolverLenientRollsApr31() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                .withResolverStyle(ResolverStyle.LENIENT);
        assertEquals("LENIENT rolls 2021-04-31", LocalDate.of(2021, 5, 1),
                LocalDate.parse("2021-04-31", f));
    }

    public void testResolverWithResolverStyleDoesNotMutate() {
        DateTimeFormatter base = DateTimeFormatter.ofPattern("uuuu-MM-dd");
        DateTimeFormatter strict = base.withResolverStyle(ResolverStyle.STRICT);
        assertSame("base stays SMART", ResolverStyle.SMART, base.getResolverStyle());
        assertSame("copy is STRICT", ResolverStyle.STRICT, strict.getResolverStyle());
        assertEquals("base still clamps", LocalDate.of(2021, 2, 28),
                LocalDate.parse("2021-02-30", base));
    }

    public void testResolverStyleValueOf() {
        assertSame("ResolverStyle.valueOf", ResolverStyle.LENIENT,
                ResolverStyle.valueOf("LENIENT"));
    }

    public void testWithZoneFormatsInstant() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneOffset.UTC);
        assertEquals("withZone epoch", "00:00", f.format(Instant.ofEpochSecond(0)));
    }

    public void testFormatToAppendable() {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter.ISO_LOCAL_DATE.formatTo(DATE, sb);
        assertEquals("formatTo", "2021-01-02", sb.toString());
    }

    public void testParseTemporalAccessor() {
        TemporalAccessor ta = DateTimeFormatter.ofPattern("yyyy-MM-dd").parse("2021-01-02");
        assertEquals("parse to TemporalAccessor", DATE, LocalDate.from(ta));
    }

    public void testDefaultParseLocalDate() {
        assertEquals("LocalDate.parse default", DATE, LocalDate.parse("2021-01-02"));
    }

    public void testDefaultParseLocalTime() {
        assertEquals("LocalTime.parse default", TIME, LocalTime.parse("13:05:07"));
    }

    public void testDefaultParseLocalDateTime() {
        assertEquals("LocalDateTime.parse default", DATE_TIME,
                LocalDateTime.parse("2021-01-02T13:05:07"));
    }

    public void testDefaultParseOffsetDateTime() {
        OffsetDateTime expected = OffsetDateTime.of(2021, 1, 2, 3, 4, 5, 0,
                ZoneOffset.ofHours(2));
        assertEquals("OffsetDateTime.parse default", expected,
                OffsetDateTime.parse("2021-01-02T03:04:05+02:00"));
    }

    public void testDefaultParseZonedDateTime() {
        ZonedDateTime zdt = ZonedDateTime.parse("2021-01-02T03:04:05+01:00[Europe/Paris]");
        assertEquals("ZonedDateTime.parse zone", ZoneId.of("Europe/Paris"), zdt.getZone());
    }

    public void testOfPatternNullThrows() {
        assertThrows("ofPattern(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                DateTimeFormatter.ofPattern(null);
            }
        });
    }

    public void testFormatNullThrows() {
        final DateTimeFormatter f = DateTimeFormatter.ISO_LOCAL_DATE;
        assertThrows("format(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                f.format(null);
            }
        });
    }
}
