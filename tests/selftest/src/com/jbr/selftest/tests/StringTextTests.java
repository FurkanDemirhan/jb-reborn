package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.MessageFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class StringTextTests {

    public void testStringBuilderAppendTypes() {
        StringBuilder sb = new StringBuilder();
        sb.append("s");
        sb.append(1);
        sb.append(2L);
        sb.append(true);
        sb.append('c');
        sb.append(new char[] { 'd', 'e' });
        assertEquals("builder append", "s12truecde", sb.toString());
    }

    public void testStringBuilderInsert() {
        StringBuilder sb = new StringBuilder("ac");
        sb.insert(1, "b");
        assertEquals("builder insert", "abc", sb.toString());
    }

    public void testStringBuilderDelete() {
        StringBuilder sb = new StringBuilder("abcdef");
        sb.delete(1, 4);
        assertEquals("builder delete", "aef", sb.toString());
    }

    public void testStringBuilderDeleteCharAt() {
        StringBuilder sb = new StringBuilder("abc");
        sb.deleteCharAt(1);
        assertEquals("builder deleteCharAt", "ac", sb.toString());
    }

    public void testStringBuilderReplace() {
        StringBuilder sb = new StringBuilder("abcdef");
        sb.replace(1, 4, "X");
        assertEquals("builder replace", "aXef", sb.toString());
    }

    public void testStringBuilderReverse() {
        StringBuilder sb = new StringBuilder("abc");
        assertSame("reverse returns this", sb, sb.reverse());
        assertEquals("builder reverse", "cba", sb.toString());
    }

    public void testStringBuilderSubstring() {
        StringBuilder sb = new StringBuilder("abcdef");
        assertEquals("builder substring", "bcd", sb.substring(1, 4));
        assertEquals("builder substring tail", "cdef", sb.substring(2));
    }

    public void testStringBuilderSetLength() {
        StringBuilder sb = new StringBuilder("abcdef");
        sb.setLength(3);
        assertEquals("builder setLength shorter", "abc", sb.toString());
        sb.setLength(5);
        assertEquals("builder setLength longer", "abc\u0000\u0000", sb.toString());
    }

    public void testStringBuilderSetCharAt() {
        StringBuilder sb = new StringBuilder("abc");
        sb.setCharAt(1, 'X');
        assertEquals("builder setCharAt", "aXc", sb.toString());
    }

    public void testStringBuilderIndexOf() {
        StringBuilder sb = new StringBuilder("abca");
        assertEquals("builder indexOf", 0, sb.indexOf("a"));
        assertEquals("builder lastIndexOf", 3, sb.lastIndexOf("a"));
        assertEquals("builder indexOf from", 3, sb.indexOf("a", 1));
    }

    public void testStringBuilderCapacity() {
        StringBuilder sb = new StringBuilder(32);
        assertTrue("builder capacity", sb.capacity() >= 32);
        sb.append("abcdef");
        assertTrue("builder capacity after append", sb.capacity() >= sb.length());
    }

    public void testStringBuilderEqualsIsIdentity() {
        StringBuilder sb = new StringBuilder("abc");
        assertTrue("builder identity equals", sb.equals(sb));
        assertFalse("builder not content equals", sb.equals(new StringBuilder("abc")));
    }

    public void testStringBuilderCodePointAt() {
        StringBuilder sb = new StringBuilder("A\uD83D\uDE00B");
        assertEquals("builder codePointAt", 0x1F600, sb.codePointAt(1));
        assertEquals("builder codePointCount", 3, sb.codePointCount(0, sb.length()));
    }

    public void testStringBufferOperations() {
        StringBuffer sb = new StringBuffer("abc");
        sb.append(1);
        sb.insert(0, "x");
        sb.reverse();
        assertEquals("buffer operations", "1cbax", sb.toString());
    }

    public void testStringBufferReplaceAndDelete() {
        StringBuffer sb = new StringBuffer("abcdef");
        sb.replace(1, 3, "X");
        sb.deleteCharAt(0);
        assertEquals("buffer replace/delete", "Xdef", sb.toString());
    }

    public void testStringFormatInt() {
        assertEquals("format int", "42", String.format(Locale.US, "%d", 42));
    }

    public void testStringFormatZeroPad() {
        assertEquals("format zero pad", "00042", String.format(Locale.US, "%05d", 42));
    }

    public void testStringFormatPlus() {
        assertEquals("format plus", "+42", String.format(Locale.US, "%+d", 42));
    }

    public void testStringFormatHex() {
        assertEquals("format hex", "2a", String.format(Locale.US, "%x", 42));
        assertEquals("format HEX", "2A", String.format(Locale.US, "%X", 42));
    }

    public void testStringFormatOctal() {
        assertEquals("format octal", "52", String.format(Locale.US, "%o", 42));
    }

    public void testStringFormatBoolean() {
        assertEquals("format boolean true", "true", String.format(Locale.US, "%b", Boolean.TRUE));
        assertEquals("format boolean false", "false", String.format(Locale.US, "%b", Boolean.FALSE));
        assertEquals("format boolean null", "false", String.format(Locale.US, "%b", (Object) null));
        assertEquals("format boolean non-boolean", "true", String.format(Locale.US, "%b", "x"));
    }

    public void testStringFormatChar() {
        assertEquals("format char", "A", String.format(Locale.US, "%c", 'A'));
    }

    public void testStringFormatString() {
        assertEquals("format string", "x", String.format(Locale.US, "%s", "x"));
        assertEquals("format string null", "null", String.format(Locale.US, "%s", (Object) null));
    }

    public void testStringFormatWidth() {
        assertEquals("format right width", "    x", String.format(Locale.US, "%5s", "x"));
        assertEquals("format left width", "x    ", String.format(Locale.US, "%-5s", "x"));
    }

    public void testStringFormatFloat() {
        assertEquals("format float", "3.140000", String.format(Locale.US, "%f", 3.14));
        assertEquals("format float precision", "3.14", String.format(Locale.US, "%.2f", 3.14));
    }

    public void testStringFormatGrouping() {
        assertEquals("format grouping int", "1,234,567", String.format(Locale.US, "%,d", 1234567));
        assertEquals("format grouping float", "1,234.50", String.format(Locale.US, "%,.2f", 1234.5));
    }

    public void testStringFormatPercent() {
        assertEquals("format percent", "%", String.format(Locale.US, "%%"));
    }

    public void testStringFormatMultipleArgs() {
        assertEquals("format multiple", "a=1", String.format(Locale.US, "%s=%d", "a", 1));
    }

    public void testStringFormatArgumentIndex() {
        assertEquals("format argument index", "x x", String.format(Locale.US, "%1$s %1$s", "x"));
    }

    public void testStringFormatConversionError() {
        assertThrows("format conversion error", java.util.IllegalFormatException.class, new Block() {
            public void run() {
                String.format(Locale.US, "%d", "x");
            }
        });
    }

    public void testStringFormatMissingArgument() {
        assertThrows("format missing argument", java.util.IllegalFormatException.class, new Block() {
            public void run() {
                String.format(Locale.US, "%d");
            }
        });
    }

    public void testSimpleDateFormatEpochUtc() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        assertEquals("epoch format", "1970-01-01 00:00:00", sdf.format(new Date(0)));
    }

    public void testSimpleDateFormatParseUtc() throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        assertEquals("epoch parse", 0L, sdf.parse("1970-01-01 00:00:00").getTime());
    }

    public void testSimpleDateFormatRoundTrip() throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        Date date = new Date(1234567890123L);
        assertEquals("date round trip", date.getTime(), sdf.parse(sdf.format(date)).getTime());
    }

    public void testSimpleDateFormatPattern() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy", Locale.US);
        assertEquals("pattern getter", "yyyy", sdf.toPattern());
        sdf.applyPattern("MM");
        assertEquals("pattern after apply", "MM", sdf.toPattern());
    }

    public void testSimpleDateFormatLenientFalse() {
        final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        sdf.setLenient(false);
        assertThrows("non-lenient parse", ParseException.class, new Block() {
            public void run() throws Throwable {
                sdf.parse("2020-13-01");
            }
        });
    }

    public void testDecimalFormatFixed() {
        DecimalFormat df = new DecimalFormat("0.00", new DecimalFormatSymbols(Locale.US));
        assertEquals("decimal fixed", "1.50", df.format(1.5));
    }

    public void testDecimalFormatGrouping() {
        DecimalFormat df = new DecimalFormat("#,##0", new DecimalFormatSymbols(Locale.US));
        assertEquals("decimal grouping", "1,235", df.format(1235));
        assertEquals("decimal grouping negative", "-1,235", df.format(-1235));
    }

    public void testDecimalFormatParse() throws Exception {
        DecimalFormat df = new DecimalFormat("0.00", new DecimalFormatSymbols(Locale.US));
        assertEquals("decimal parse", 1.5, df.parse("1.50").doubleValue(), 1e-9);
    }

    public void testDecimalFormatApplyPattern() {
        DecimalFormat df = new DecimalFormat("0", new DecimalFormatSymbols(Locale.US));
        df.applyPattern("00");
        assertEquals("decimal apply pattern", "05", df.format(5));
    }

    public void testDecimalFormatGroupingDisabled() {
        DecimalFormat df = new DecimalFormat("#,##0", new DecimalFormatSymbols(Locale.US));
        df.setGroupingUsed(false);
        assertEquals("decimal grouping off", "1235", df.format(1235));
    }

    public void testDecimalFormatMinFractionDigits() {
        DecimalFormat df = new DecimalFormat("0", new DecimalFormatSymbols(Locale.US));
        df.setMinimumFractionDigits(3);
        assertEquals("decimal min fraction", "1.500", df.format(1.5));
    }

    public void testDecimalFormatParseError() {
        final DecimalFormat df = new DecimalFormat("0", new DecimalFormatSymbols(Locale.US));
        assertThrows("decimal parse error", ParseException.class, new Block() {
            public void run() throws Throwable {
                df.parse("abc");
            }
        });
    }

    public void testMessageFormatStrings() {
        MessageFormat mf = new MessageFormat("Hello {0}, you have {1} items.", Locale.US);
        assertEquals("message format", "Hello Bob, you have 3 items.",
                mf.format(new Object[] { "Bob", "3" }));
    }

    public void testMessageFormatParse() throws Exception {
        MessageFormat mf = new MessageFormat("Hello {0}!", Locale.US);
        Object[] parsed = mf.parse("Hello Bob!");
        assertEquals("message parse", "Bob", parsed[0]);
    }

    public void testMessageFormatNumber() {
        MessageFormat mf = new MessageFormat("{0,number,integer}", Locale.US);
        assertEquals("message number", "3", mf.format(new Object[] { Integer.valueOf(3) }));
    }

    public void testMessageFormatApplyPattern() {
        MessageFormat mf = new MessageFormat("{0}", Locale.US);
        mf.applyPattern("{0}-{1}");
        assertEquals("message apply pattern", "a-b", mf.format(new Object[] { "a", "b" }));
    }

    public void testMessageFormatNull() {
        MessageFormat mf = new MessageFormat("{0}", Locale.US);
        assertEquals("message null", "null", mf.format(new Object[] { null }));
    }

    public void testMessageFormatParseError() {
        final MessageFormat mf = new MessageFormat("Hello {0}!", Locale.US);
        assertThrows("message parse error", ParseException.class, new Block() {
            public void run() throws Throwable {
                mf.parse("Bye");
            }
        });
    }
}
