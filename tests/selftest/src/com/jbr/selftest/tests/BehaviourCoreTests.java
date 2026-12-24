package com.jbr.selftest.tests;

import java.nio.ByteBuffer;
import java.nio.charset.CoderResult;
import java.nio.charset.CodingErrorAction;
import java.text.Bidi;
import java.text.BreakIterator;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.Map;
import java.util.SimpleTimeZone;
import java.util.TimeZone;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;

import static com.jbr.selftest.JbrCheck.*;

/** Java library behaviour aligned with Android 10 (stage sBEHJ). */
public class BehaviourCoreTests {

    private static int targetSdk() throws Exception {
        Class<?> vm = Class.forName("dalvik.system.VMRuntime");
        return (Integer) vm.getMethod("getTargetSdkVersion").invoke(vm.getMethod("getRuntime").invoke(null));
    }

    private static SimpleDateFormat utc(String pattern) {
        SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f;
    }

    /** ISO 8601 weeks: Monday first, 4 days in week 1 */
    private static SimpleDateFormat iso(String pattern) {
        SimpleDateFormat f = utc(pattern);
        GregorianCalendar c = new GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.US);
        c.setFirstDayOfWeek(Calendar.MONDAY);
        c.setMinimalDaysInFirstWeek(4);
        f.setCalendar(c);
        return f;
    }

    public void testSplitLeadingEmpty() throws Exception {
        boolean modern = targetSdk() > 28;
        assertEquals("empty pattern", modern ? "[a, b]" : "[, a, b]", Arrays.toString("ab".split("")));
        assertEquals("lookahead at 0", "[abc]", Arrays.toString("abc".split("(?=a)")));
        assertEquals("Pattern.split", "[a, b]", Arrays.toString(Pattern.compile(",").split("a,b,,")));
        assertEquals("real leading empty stays", "[, a]", Arrays.toString(",a".split(",")));
    }

    public void testCompareAndCodePoint() {
        assertEquals("Byte", 7, Byte.valueOf((byte) 7).compareTo((byte) 0));
        assertEquals("Short", -7, Short.compare((short) 0, (short) 7));
        assertEquals("non-surrogates", -56514463, Character.toCodePoint('a', 'a'));
        assertEquals("surrogates", 0x1F600, Character.toCodePoint('\uD83D', '\uDE00'));
        assertThrows("codePointAt", StringIndexOutOfBoundsException.class, new Block() {
            public void run() { Character.codePointAt((CharSequence) "a", 1); }
        });
        assertThrows("toChars", ArrayIndexOutOfBoundsException.class, new Block() {
            public void run() { Character.toChars(0x1F600, new char[1], 0); }
        });
    }

    public void testToStrings() {
        assertEquals("package", "package java.lang, Unknown, version 0.0", String.class.getPackage().toString());
        assertTrue("buffer", ByteBuffer.allocate(3).toString().endsWith("[pos=0 lim=3 cap=3]"));
        assertEquals("overflow", "OVERFLOW", CoderResult.OVERFLOW.toString());
        assertEquals("malformed", "MALFORMED[2]", CoderResult.malformedForLength(2).toString());
        assertEquals("action", "IGNORE", CodingErrorAction.IGNORE.toString());
    }

    public void testBreakIteratorWithoutText() {
        BreakIterator b = BreakIterator.getCharacterInstance(Locale.US);
        assertTrue("isBoundary(0)", b.isBoundary(0));
        assertEquals("following", BreakIterator.DONE, b.following(0));
        assertEquals("preceding", BreakIterator.DONE, b.preceding(0));
    }

    public void testBidiRunRange() throws Exception {
        final Bidi b = new Bidi("abc", Bidi.DIRECTION_LEFT_TO_RIGHT);
        if (targetSdk() >= 24) {
            assertThrows("run 7", IllegalArgumentException.class, new Block() {
                public void run() { b.getRunLevel(7); }
            });
        } else {
            assertEquals("lenient for old apps", 0, b.getRunLevel(7));
        }
        assertTrue("toString: run count", b.toString().endsWith("runs: 1]"));
    }

    public void testNewPatternLetters() throws ParseException {
        Date d = new Date(1451606400000L);   // Friday 2016-01-01 00:00 UTC
        assertEquals("chars", "GyMdkHmsSEDFwWahKzZYuXLcbB", new java.text.DateFormatSymbols().getLocalPatternChars());
        assertEquals("Y u", "2015 5", iso("YYYY u").format(d));
        assertEquals("X", "Z|Z|Z", utc("X|XX|XXX").format(d));
        SimpleDateFormat india = utc("HH:mm X XX XXX");
        india.setTimeZone(new SimpleTimeZone(19800000, "x"));
        assertEquals("X offset", "05:30 +05 +0530 +05:30", india.format(d));
        assertEquals("b B print nothing", "[]", utc("'['bB']'").format(d));
        assertEquals("parse X", d.getTime(), utc("yyyy-MM-dd'T'HH:mmXXX").parse("2016-01-01T05:30+05:30").getTime());
        assertEquals("parse Z", d.getTime(), utc("yyyy-MM-dd'T'HH:mmX").parse("2016-01-01T00:00Z").getTime());
        assertEquals("parse Y u", d.getTime(), iso("YYYY-'W'ww-u").parse("2015-W53-5").getTime());
        utc("L c").formatToCharacterIterator(d);
        utc("bB yyyy").formatToCharacterIterator(d);
        assertThrows("XXXX", IllegalArgumentException.class, new Block() {
            public void run() { utc("XXXX"); }
        });
    }

    public void testUtcNames() {
        TimeZone z = TimeZone.getTimeZone("UTC");
        assertEquals("long", "Coordinated Universal Time", z.getDisplayName(false, TimeZone.LONG, Locale.US));
        assertEquals("short", "UTC", z.getDisplayName(false, TimeZone.SHORT, Locale.US));
        assertEquals("format z", "UTC", utc("z").format(new Date(0)));
    }

    public void testCalendarNames() {
        Calendar c = new GregorianCalendar(2020, Calendar.JANUARY, 1);
        Map<String, Integer> era = c.getDisplayNames(Calendar.ERA, Calendar.ALL_STYLES, Locale.US);
        assertEquals("era size", 6, era.size());
        assertEquals("Before Christ", Integer.valueOf(0), era.get("Before Christ"));
        assertEquals("narrow month", "J", c.getDisplayName(Calendar.MONTH, 4 /* NARROW_FORMAT */, Locale.US));
        assertNull("ambiguous narrow months", c.getDisplayNames(Calendar.MONTH, 4, Locale.US));
        assertTrue("all months", c.getDisplayNames(Calendar.MONTH, Calendar.ALL_STYLES, Locale.US).containsKey("January"));
    }

    public void testSimpleTimeZoneAndZip() {
        SimpleTimeZone z = new SimpleTimeZone(0, "x");
        z.setStartYear(2000);
        assertFalse("setStartYear alone", z.useDaylightTime());
        ZipEntry e = new ZipEntry("a");
        e.setTime(0);
        assertEquals("before 1980", 0L, e.getTime());
        assertEquals("copy", 0L, new ZipEntry(e).getTime());
    }
}
