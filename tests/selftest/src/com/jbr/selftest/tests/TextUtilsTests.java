package com.jbr.selftest.tests;

import android.os.Parcel;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.SpannedString;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for the Context-free parts of {@link TextUtils}.
 */
public class TextUtilsTests {

    public TextUtilsTests() {
    }

    public void testGetCharsString() {
        char[] buf = new char[3];
        TextUtils.getChars("abcd", 1, 4, buf, 0);
        assertEquals("chars", "bcd", new String(buf));
    }

    public void testGetCharsStringBuilder() {
        char[] buf = new char[2];
        TextUtils.getChars(new StringBuilder("abcd"), 2, 4, buf, 0);
        assertEquals("chars", "cd", new String(buf));
    }

    public void testGetCharsCustom() {
        char[] buf = new char[3];
        TextUtils.getChars(new SpannableStringBuilder("abcd"), 1, 4, buf, 0);
        assertEquals("chars", "bcd", new String(buf));
    }

    public void testGetCharsSpanned() {
        char[] buf = new char[2];
        TextUtils.getChars(new SpannableString("abcd"), 1, 3, buf, 0);
        assertEquals("chars", "bc", new String(buf));
    }

    public void testIndexOfChar() {
        assertEquals("found", 1, TextUtils.indexOf("abcabc", 'b'));
        assertEquals("missing", -1, TextUtils.indexOf("abc", 'z'));
    }

    public void testIndexOfCharFrom() {
        assertEquals("from", 4, TextUtils.indexOf("abcabc", 'b', 2));
    }

    public void testIndexOfCharRange() {
        assertEquals("range", 4, TextUtils.indexOf("abcabc", 'b', 2, 6));
        assertEquals("range miss", -1, TextUtils.indexOf("abcabc", 'b', 2, 4));
    }

    public void testIndexOfCharNotFound() {
        assertEquals("missing", -1, TextUtils.indexOf(new SpannableStringBuilder("abc"), 'z', 0, 3));
    }

    public void testLastIndexOfChar() {
        assertEquals("last", 4, TextUtils.lastIndexOf("abcabc", 'b'));
    }

    public void testLastIndexOfCharFrom() {
        assertEquals("from", 1, TextUtils.lastIndexOf("abcabc", 'b', 3));
    }

    public void testLastIndexOfCharRange() {
        assertEquals("range", 4, TextUtils.lastIndexOf("abcabc", 'b', 2, 5));
    }

    public void testLastIndexOfNegative() {
        assertEquals("negative", -1, TextUtils.lastIndexOf("abc", 'a', 0, -1));
    }

    public void testIndexOfCharSequence() {
        assertEquals("found", 2, TextUtils.indexOf("abcabc", "ca"));
        assertEquals("missing", -1, TextUtils.indexOf("abc", "zz"));
    }

    public void testIndexOfCharSequenceFrom() {
        assertEquals("from", 3, TextUtils.indexOf("abcabc", "ab", 1));
    }

    public void testIndexOfCharSequenceRange() {
        assertEquals("range", 3, TextUtils.indexOf("abcabc", "ab", 1, 6));
        assertEquals("range miss", -1, TextUtils.indexOf("abcabc", "ab", 1, 3));
    }

    public void testIndexOfEmptyNeedle() {
        assertEquals("empty needle", 2, TextUtils.indexOf("abc", "", 2, 3));
    }

    public void testRegionMatchesTrue() {
        assertTrue("match", TextUtils.regionMatches("abcdef", 1, "xbcdy", 1, 3));
    }

    public void testRegionMatchesFalse() {
        assertFalse("mismatch", TextUtils.regionMatches("abcdef", 1, "xbxdy", 1, 3));
    }

    public void testRegionMatchesZeroLength() {
        assertTrue("zero length", TextUtils.regionMatches("abc", 1, "xyz", 2, 0));
    }

    public void testSubstringString() {
        assertEquals("string", "bc", TextUtils.substring("abcd", 1, 3));
    }

    public void testSubstringBuilder() {
        assertEquals("builder", "bc", TextUtils.substring(new StringBuilder("abcd"), 1, 3));
    }

    public void testSubstringBuffer() {
        assertEquals("buffer", "bc", TextUtils.substring(new StringBuffer("abcd"), 1, 3));
    }

    public void testSubstringCustom() {
        assertEquals("custom", "bc", TextUtils.substring(new SpannableString("abcd"), 1, 3));
    }

    public void testJoinArray() {
        assertEquals("join", "a,1,null", TextUtils.join(",", new Object[] {"a", 1, null}));
    }

    public void testJoinEmptyArray() {
        assertEquals("empty", "", TextUtils.join(",", new Object[0]));
    }

    public void testJoinIterable() {
        assertEquals("join", "a-b", TextUtils.join("-", Arrays.asList("a", "b")));
    }

    public void testSplitString() {
        String[] parts = TextUtils.split("a,b", ",");
        assertEquals("count", 2, parts.length);
        assertEquals("first", "a", parts[0]);
        assertEquals("second", "b", parts[1]);
    }

    public void testSplitEmpty() {
        assertEquals("empty", 0, TextUtils.split("", ",").length);
    }

    public void testSplitPattern() {
        String[] parts = TextUtils.split("a1b2c", Pattern.compile("[0-9]"));
        assertEquals("count", 3, parts.length);
        assertEquals("last", "c", parts[2]);
    }

    public void testSplitTrailingEmpty() {
        String[] parts = TextUtils.split("a,", ",");
        assertEquals("count", 2, parts.length);
        assertEquals("trailing", "", parts[1]);
    }

    public void testSimpleSplitter() {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(',');
        splitter.setString("a,b");
        assertTrue("has a", splitter.hasNext());
        assertEquals("a", splitter.next());
        assertEquals("b", splitter.next());
        assertFalse("done", splitter.hasNext());
    }

    public void testSimpleSplitterTrailingDelimiter() {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(',');
        splitter.setString("a,b,");
        assertEquals("a", splitter.next());
        assertEquals("b", splitter.next());
        assertFalse("no trailing empty", splitter.hasNext());
    }

    public void testSimpleSplitterRemoveThrows() {
        final TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(',');
        splitter.setString("a");
        assertThrows("remove", UnsupportedOperationException.class, new Block() {
            public void run() throws Throwable {
                splitter.remove();
            }
        });
    }

    public void testStringOrSpannedStringNull() {
        assertNull("null", TextUtils.stringOrSpannedString(null));
    }

    public void testStringOrSpannedStringSpanned() {
        CharSequence out = TextUtils.stringOrSpannedString(new SpannableString("ab"));
        assertTrue("converted", out instanceof SpannedString);
        assertEquals("text", "ab", out.toString());
    }

    public void testStringOrSpannedStringSpannedString() {
        SpannedString in = new SpannedString("ab");
        assertSame("same", in, TextUtils.stringOrSpannedString(in));
    }

    public void testStringOrSpannedStringPlain() {
        assertEquals("plain", "ab", TextUtils.stringOrSpannedString("ab").toString());
    }

    public void testIsEmptyNull() {
        assertTrue("null", TextUtils.isEmpty(null));
    }

    public void testIsEmptyEmpty() {
        assertTrue("empty", TextUtils.isEmpty(""));
    }

    public void testIsEmptyNonEmpty() {
        assertFalse("non-empty", TextUtils.isEmpty("a"));
    }

    public void testGetTrimmedLength() {
        assertEquals("trim", 2, TextUtils.getTrimmedLength("  ab  "));
    }

    public void testGetTrimmedLengthAllSpace() {
        assertEquals("all space", 0, TextUtils.getTrimmedLength("   "));
    }

    public void testGetTrimmedLengthEmpty() {
        assertEquals("empty", 0, TextUtils.getTrimmedLength(""));
    }

    public void testEqualsBothNull() {
        assertTrue("both null", TextUtils.equals(null, null));
    }

    public void testEqualsNullAndText() {
        assertFalse("null vs text", TextUtils.equals(null, "a"));
    }

    public void testEqualsSame() {
        assertTrue("same", TextUtils.equals("ab", "ab"));
    }

    public void testEqualsDifferentTypes() {
        assertTrue("different types", TextUtils.equals("ab", new StringBuilder("ab")));
    }

    public void testEqualsDifferentLength() {
        assertFalse("length", TextUtils.equals("ab", "abc"));
    }

    public void testGetReverse() {
        assertEquals("reverse", "cba", TextUtils.getReverse("abc", 0, 3).toString());
    }

    public void testGetReverseRange() {
        assertEquals("range", "dcb", TextUtils.getReverse("abcdef", 1, 4).toString());
    }

    public void testWriteToParcelPlainRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            TextUtils.writeToParcel("hello", p, 0);
            p.setDataPosition(0);
            CharSequence out = TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(p);
            assertEquals("round trip", "hello", out.toString());
        } finally {
            p.recycle();
        }
    }

    public void testWriteToParcelSpannedRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            SpannableString ss = new SpannableString("abc");
            ForegroundColorSpan span = new ForegroundColorSpan(0xFFFF0000);
            ss.setSpan(span, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            TextUtils.writeToParcel(ss, p, 0);
            p.setDataPosition(0);
            CharSequence out = TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(p);
            assertTrue("spanned", out instanceof Spanned);
            Spanned sp = (Spanned) out;
            ForegroundColorSpan[] spans = sp.getSpans(0, 3, ForegroundColorSpan.class);
            assertEquals("span count", 1, spans.length);
            assertEquals("span start", 1, sp.getSpanStart(spans[0]));
            assertEquals("span end", 2, sp.getSpanEnd(spans[0]));
        } finally {
            p.recycle();
        }
    }

    public void testWriteToParcelNullRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            TextUtils.writeToParcel(null, p, 0);
            p.setDataPosition(0);
            assertNull("null round trip", TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(p));
        } finally {
            p.recycle();
        }
    }

    public void testReplace() {
        CharSequence out = TextUtils.replace("aXb",
                new String[] {"X"}, new CharSequence[] {"Y"});
        assertEquals("replace", "aYb", out.toString());
    }

    public void testReplaceNoMatch() {
        CharSequence out = TextUtils.replace("abc",
                new String[] {"X"}, new CharSequence[] {"Y"});
        assertEquals("no match", "abc", out.toString());
    }

    public void testExpandTemplate() {
        assertEquals("template", "aXbY",
                TextUtils.expandTemplate("a^1b^2", "X", "Y").toString());
    }

    public void testExpandTemplateCaret() {
        assertEquals("caret", "a^b", TextUtils.expandTemplate("a^^b").toString());
    }

    public void testExpandTemplateMissingThrows() {
        assertThrows("missing", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                TextUtils.expandTemplate("^2", "X");
            }
        });
    }

    public void testExpandTemplateTooManyThrows() {
        final CharSequence[] ten = new CharSequence[10];
        Arrays.fill(ten, "x");
        assertThrows("too many", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                TextUtils.expandTemplate("^1", ten);
            }
        });
    }

    public void testGetOffsetBeforeSimple() {
        assertEquals("before", 1, TextUtils.getOffsetBefore("abc", 2));
    }

    public void testGetOffsetBeforeZero() {
        assertEquals("zero", 0, TextUtils.getOffsetBefore("abc", 0));
    }

    public void testGetOffsetBeforeSurrogate() {
        String s = "\uD83D\uDE00x";
        assertEquals("surrogate", 0, TextUtils.getOffsetBefore(s, 2));
    }

    public void testGetOffsetAfterSimple() {
        assertEquals("after", 2, TextUtils.getOffsetAfter("abc", 1));
    }

    public void testGetOffsetAfterEnd() {
        assertEquals("end", 3, TextUtils.getOffsetAfter("abc", 3));
    }

    public void testGetOffsetAfterSurrogate() {
        String s = "\uD83D\uDE00x";
        assertEquals("surrogate", 2, TextUtils.getOffsetAfter(s, 0));
    }

    public void testCopySpansFrom() {
        SpannableString source = new SpannableString("abcd");
        Object span = new Object();
        source.setSpan(span, 1, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        SpannableStringBuilder dest = new SpannableStringBuilder("12345");
        TextUtils.copySpansFrom(source, 1, 3, null, dest, 2);
        assertEquals("start", 2, dest.getSpanStart(span));
        assertEquals("end", 4, dest.getSpanEnd(span));
        assertEquals("flags", Spanned.SPAN_EXCLUSIVE_EXCLUSIVE, dest.getSpanFlags(span));
    }

    public void testCopySpansFromClamps() {
        SpannableString source = new SpannableString("abcd");
        Object span = new Object();
        source.setSpan(span, 0, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        SpannableStringBuilder dest = new SpannableStringBuilder("12345");
        TextUtils.copySpansFrom(source, 1, 3, null, dest, 0);
        assertEquals("start clamped", 0, dest.getSpanStart(span));
        assertEquals("end clamped", 2, dest.getSpanEnd(span));
    }

    public void testHtmlEncode() {
        assertEquals("encoded", "&lt;&gt;&amp;&#39;&quot;x",
                TextUtils.htmlEncode("<>&'\"x"));
    }

    public void testConcatEmpty() {
        assertEquals("empty", "", TextUtils.concat().toString());
    }

    public void testConcatSingleReturnsSame() {
        CharSequence only = "x";
        assertSame("single", only, TextUtils.concat(only));
    }

    public void testConcatPlain() {
        CharSequence out = TextUtils.concat("a", "b", "c");
        assertEquals("plain", "abc", out.toString());
    }

    public void testConcatSpanned() {
        SpannableString a = new SpannableString("a");
        ForegroundColorSpan span = new ForegroundColorSpan(0xFF00FF00);
        a.setSpan(span, 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        CharSequence out = TextUtils.concat(a, "b");
        assertTrue("spanned", out instanceof Spanned);
        Spanned sp = (Spanned) out;
        ForegroundColorSpan[] spans = sp.getSpans(0, 1, ForegroundColorSpan.class);
        assertEquals("span count", 1, spans.length);
        assertEquals("span start", 0, sp.getSpanStart(spans[0]));
        assertEquals("span end", 1, sp.getSpanEnd(spans[0]));
    }

    public void testIsGraphicChar() {
        assertTrue("letter", TextUtils.isGraphic('a'));
        assertFalse("space", TextUtils.isGraphic(' '));
        assertFalse("newline", TextUtils.isGraphic('\n'));
    }

    public void testIsGraphicSequence() {
        assertTrue("letter", TextUtils.isGraphic("a"));
        assertFalse("space", TextUtils.isGraphic(" "));
    }

    public void testIsGraphicEmpty() {
        assertFalse("empty", TextUtils.isGraphic(""));
    }

    public void testIsDigitsOnlyTrue() {
        assertTrue("digits", TextUtils.isDigitsOnly("123"));
    }

    public void testIsDigitsOnlyFalse() {
        assertFalse("letter", TextUtils.isDigitsOnly("12a"));
    }

    public void testIsDigitsOnlyEmpty() {
        assertTrue("empty", TextUtils.isDigitsOnly(""));
    }

    public void testGetCapsModeStart() {
        assertEquals("start word", TextUtils.CAP_MODE_WORDS,
                TextUtils.getCapsMode("hello", 0, TextUtils.CAP_MODE_WORDS));
    }

    public void testGetCapsModeCharacters() {
        assertEquals("characters", TextUtils.CAP_MODE_CHARACTERS,
                TextUtils.getCapsMode("hello", 0, TextUtils.CAP_MODE_CHARACTERS));
    }

    public void testGetCapsModeNegativeOffset() {
        assertEquals("negative", 0,
                TextUtils.getCapsMode("hello", -1, TextUtils.CAP_MODE_WORDS));
    }

    public void testGetCapsModeZeroModes() {
        assertEquals("zero modes", 0, TextUtils.getCapsMode("hello", 0, 0));
    }

    public void testGetLayoutDirectionNull() {
        assertEquals("null locale", 0, TextUtils.getLayoutDirectionFromLocale(null));
    }

    public void testGetLayoutDirectionRoot() {
        assertEquals("root locale", 0, TextUtils.getLayoutDirectionFromLocale(Locale.ROOT));
    }

    public void testEllipsizeFits() {
        TextPaint paint = new TextPaint();
        paint.setTextSize(20);
        CharSequence out = TextUtils.ellipsize("abc", paint, 1000,
                TextUtils.TruncateAt.END);
        assertEquals("fits", "abc", out.toString());
    }

    public void testEllipsizePreserveLengthFits() {
        TextPaint paint = new TextPaint();
        paint.setTextSize(20);
        CharSequence out = TextUtils.ellipsize("abc", paint, 1000,
                TextUtils.TruncateAt.END, true, null);
        assertEquals("fits preserve", "abc", out.toString());
    }

    public void testEllipsizeCallbackFits() {
        TextPaint paint = new TextPaint();
        paint.setTextSize(20);
        final int[] range = {-1, -1};
        TextUtils.EllipsizeCallback callback = new TextUtils.EllipsizeCallback() {
            public void ellipsized(int start, int end) {
                range[0] = start;
                range[1] = end;
            }
        };
        CharSequence out = TextUtils.ellipsize("abc", paint, 1000,
                TextUtils.TruncateAt.END, false, callback);
        assertEquals("text", "abc", out.toString());
        assertEquals("callback start", 0, range[0]);
        assertEquals("callback end", 0, range[1]);
    }
}
