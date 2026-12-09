package com.jbr.selftest.tests;

import android.os.Parcel;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.SpannedString;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

import static com.jbr.selftest.JbrCheck.*;

public class TextWidgetsTextUtilsTests {

    public void testIsEmptyNull() {
        assertTrue("isEmpty(null)", TextUtils.isEmpty(null));
    }

    public void testIsEmptyEmptyVariants() {
        assertTrue("isEmpty(empty String)", TextUtils.isEmpty(""));
        assertTrue("isEmpty(empty StringBuilder)", TextUtils.isEmpty(new StringBuilder()));
        assertTrue("isEmpty(empty SpannableString)", TextUtils.isEmpty(new SpannableString("")));
    }

    public void testIsEmptyNonEmpty() {
        assertFalse("isEmpty(space)", TextUtils.isEmpty(" "));
        assertFalse("isEmpty(text)", TextUtils.isEmpty("a"));
        assertFalse("isEmpty(StringBuilder)", TextUtils.isEmpty(new StringBuilder("x")));
    }

    public void testEqualsBothNull() {
        assertTrue("equals(null, null)", TextUtils.equals(null, null));
    }

    public void testEqualsNullVsEmpty() {
        assertFalse("equals(null, empty)", TextUtils.equals(null, ""));
        assertFalse("equals(empty, null)", TextUtils.equals("", null));
    }

    public void testEqualsStrings() {
        assertTrue("equals same String", TextUtils.equals("abc", "abc"));
        assertFalse("equals different String", TextUtils.equals("abc", "abd"));
        assertFalse("equals different length", TextUtils.equals("abc", "ab"));
    }

    public void testEqualsMixedCharSequence() {
        assertTrue("equals String/StringBuilder", TextUtils.equals("abc", new StringBuilder("abc")));
        assertTrue("equals SpannableString/String",
                TextUtils.equals(new SpannableString("abc"), "abc"));
        assertFalse("equals mixed mismatch",
                TextUtils.equals(new SpannableString("abc"), new StringBuilder("abd")));
    }

    public void testEqualsSameObject() {
        StringBuilder sb = new StringBuilder("x");
        assertTrue("equals same instance", TextUtils.equals(sb, sb));
    }

    public void testTrimmedLengthEmptyAndSpaces() {
        assertEquals("trimmed empty", 0, TextUtils.getTrimmedLength(""));
        assertEquals("trimmed spaces", 0, TextUtils.getTrimmedLength("   "));
        assertEquals("trimmed tabs/newlines", 0, TextUtils.getTrimmedLength("\t\n "));
    }

    public void testTrimmedLengthText() {
        assertEquals("trimmed padded text", 3, TextUtils.getTrimmedLength("  abc  "));
        assertEquals("trimmed no padding", 3, TextUtils.getTrimmedLength("abc"));
        assertEquals("trimmed one side", 3, TextUtils.getTrimmedLength("abc "));
    }

    public void testTrimmedLengthInternalWhitespace() {
        assertEquals("internal space kept", 3, TextUtils.getTrimmedLength("a b"));
        assertEquals("internal tab kept", 3, TextUtils.getTrimmedLength(" a\tb "));
    }

    public void testSubstringString() {
        assertEquals("substring String", "ell", TextUtils.substring("hello", 1, 4));
        assertEquals("substring empty range", "", TextUtils.substring("hello", 2, 2));
    }

    public void testSubstringStringBuilder() {
        assertEquals("substring StringBuilder", "ell",
                TextUtils.substring(new StringBuilder("hello"), 1, 4));
    }

    public void testSubstringStringBuffer() {
        assertEquals("substring StringBuffer", "ell",
                TextUtils.substring(new StringBuffer("hello"), 1, 4));
    }

    public void testSubstringSpannedDropsSpans() {
        SpannableString s = new SpannableString("abcdef");
        s.setSpan(new ForegroundColorSpan(1), 1, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        String out = TextUtils.substring(s, 1, 4);
        assertEquals("substring chars", "bcd", out);
        assertEquals("substring returns String", String.class, out.getClass());
    }

    public void testGetCharsStringWithOffset() {
        char[] dest = new char[6];
        TextUtils.getChars("abcd", 1, 3, dest, 2);
        assertEquals("dest[2]", 'b', dest[2]);
        assertEquals("dest[3]", 'c', dest[3]);
    }

    public void testGetCharsStringBuilder() {
        char[] dest = new char[4];
        TextUtils.getChars(new StringBuilder("wxyz"), 0, 4, dest, 0);
        assertEquals("getChars StringBuilder", "wxyz", new String(dest));
    }

    public void testGetCharsGenericSequence() {
        char[] dest = new char[6];
        TextUtils.getChars(new SpannableString("abcd"), 1, 3, dest, 2);
        assertEquals("generic dest[2]", 'b', dest[2]);
        assertEquals("generic dest[3]", 'c', dest[3]);
    }

    public void testIndexOfCharString() {
        assertEquals("indexOf char", 1, TextUtils.indexOf("abcabc", 'b'));
        assertEquals("indexOf char missing", -1, TextUtils.indexOf("abc", 'z'));
    }

    public void testIndexOfCharStartEnd() {
        assertEquals("indexOf char start", 2, TextUtils.indexOf("abcabc", 'c', 2));
        assertEquals("indexOf char range", 3, TextUtils.indexOf("abcabc", 'a', 1, 5));
        assertEquals("indexOf char end exclusive", -1, TextUtils.indexOf("abcabc", 'c', 0, 2));
    }

    public void testIndexOfCharLongChunk() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 700; i++) sb.append('a');
        sb.append('b');
        for (int i = 0; i < 600; i++) sb.append('a');
        assertEquals("indexOf long sequence", 700, TextUtils.indexOf(sb, 'b'));
    }

    public void testLastIndexOfChar() {
        assertEquals("lastIndexOf char", 4, TextUtils.lastIndexOf("abcabc", 'b'));
        assertEquals("lastIndexOf missing", -1, TextUtils.lastIndexOf("abc", 'z'));
    }

    public void testLastIndexOfCharRange() {
        assertEquals("lastIndexOf last", 4, TextUtils.lastIndexOf("abcabc", 'b', 4));
        assertEquals("lastIndexOf range miss", -1, TextUtils.lastIndexOf("abcabc", 'b', 0, 0));
        assertEquals("lastIndexOf negative last", -1, TextUtils.lastIndexOf("abcabc", 'b', 0, -1));
        assertEquals("lastIndexOf clamps last", 4, TextUtils.lastIndexOf("abcabc", 'b', 0, 100));
    }

    public void testLastIndexOfCharLongChunk() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 300; i++) sb.append('a');
        sb.append('b');
        for (int i = 0; i < 800; i++) sb.append('a');
        assertEquals("lastIndexOf long sequence", 300, TextUtils.lastIndexOf(sb, 'b'));
    }

    public void testIndexOfSequence() {
        assertEquals("indexOf sequence", 6, TextUtils.indexOf("hello world", "world"));
        assertEquals("indexOf sequence missing", -1, TextUtils.indexOf("abc", "z"));
        assertEquals("indexOf sequence too long", -1, TextUtils.indexOf("abc", "abcd"));
    }

    public void testIndexOfSequenceStartEnd() {
        assertEquals("indexOf sequence start", 4, TextUtils.indexOf("abcabc", "bc", 2));
        assertEquals("indexOf sequence end", 1, TextUtils.indexOf("abcabc", "bc", 0, 3));
        assertEquals("indexOf sequence range miss", -1, TextUtils.indexOf("abcabc", "bc", 0, 2));
    }

    public void testIndexOfEmptyNeedle() {
        assertEquals("empty needle start", 2, TextUtils.indexOf("abc", "", 2, 3));
        assertEquals("empty needle zero", 0, TextUtils.indexOf("abc", ""));
    }

    public void testRegionMatches() {
        assertTrue("regionMatches true", TextUtils.regionMatches("abcdef", 1, "xbcdy", 1, 3));
        assertFalse("regionMatches false", TextUtils.regionMatches("abcdef", 1, "xbcdy", 1, 4));
        assertTrue("regionMatches zero length", TextUtils.regionMatches("abc", 1, "xyz", 2, 0));
    }

    public void testJoinArray() {
        Object[] tokens = new Object[] { "a", Integer.valueOf(2), null };
        assertEquals("join array", "a-2-null", TextUtils.join("-", tokens));
        assertEquals("join empty array", "", TextUtils.join("-", new Object[0]));
    }

    public void testJoinIterable() {
        List<String> tokens = Arrays.asList("a", "b", "c");
        assertEquals("join iterable", "a|b|c", TextUtils.join("|", tokens));
        assertEquals("join empty iterable", "", TextUtils.join("|", Collections.<String>emptyList()));
    }

    public void testSplitEmpty() {
        assertEquals("split empty string length", 0, TextUtils.split("", ",").length);
        assertEquals("split empty pattern length", 0,
                TextUtils.split("", Pattern.compile(",")).length);
    }

    public void testSplitKeepsTrailingEmpty() {
        String[] parts = TextUtils.split("a,b,", ",");
        assertEquals("split length", 3, parts.length);
        assertEquals("split first", "a", parts[0]);
        assertEquals("split second", "b", parts[1]);
        assertEquals("split trailing", "", parts[2]);
    }

    public void testSplitPattern() {
        String[] parts = TextUtils.split("a,b,", Pattern.compile(","));
        assertEquals("split pattern length", 3, parts.length);
        assertEquals("split pattern trailing", "", parts[2]);
    }

    public void testSplitNullExpressionThrows() {
        assertThrows("split null expression", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                TextUtils.split("a", (String) null);
            }
        });
        assertThrows("split null text", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                TextUtils.split((String) null, ",");
            }
        });
    }

    public void testSimpleStringSplitter() {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(',');
        splitter.setString("a,b,c");
        assertTrue("splitter hasNext", splitter.hasNext());
        assertEquals("splitter first", "a", splitter.next());
        assertEquals("splitter second", "b", splitter.next());
        assertEquals("splitter third", "c", splitter.next());
        assertFalse("splitter exhausted", splitter.hasNext());
    }

    public void testSimpleStringSplitterTrailingDelimiter() {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(',');
        splitter.setString("a,b,");
        assertEquals("trailing first", "a", splitter.next());
        assertEquals("trailing second", "b", splitter.next());
        assertFalse("trailing no empty token", splitter.hasNext());
    }

    public void testSimpleStringSplitterLeadingDelimiter() {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(',');
        splitter.setString(",a");
        assertEquals("leading empty token", "", splitter.next());
        assertEquals("leading second", "a", splitter.next());
        assertFalse("leading exhausted", splitter.hasNext());
    }

    public void testSimpleStringSplitterResetAndRemove() {
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString("x");
        assertEquals("reset first", "x", splitter.next());
        splitter.setString("y:z");
        assertEquals("reset second", "y", splitter.next());
        assertEquals("reset third", "z", splitter.next());
        assertThrows("splitter remove", UnsupportedOperationException.class, new Block() {
            public void run() throws Throwable {
                new TextUtils.SimpleStringSplitter(',').remove();
            }
        });
    }

    public void testStringOrSpannedStringNullAndPlain() {
        assertNull("null stays null", TextUtils.stringOrSpannedString(null));
        assertEquals("plain String", "abc",
                TextUtils.stringOrSpannedString(new StringBuilder("abc")).toString());
    }

    public void testStringOrSpannedStringConvertsSpanned() {
        SpannableString s = new SpannableString("abc");
        s.setSpan(new ForegroundColorSpan(1), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        CharSequence out = TextUtils.stringOrSpannedString(s);
        assertTrue("converted to SpannedString", out instanceof SpannedString);
        assertEquals("converted chars", "abc", out.toString());
        assertEquals("converted span count", 1,
                ((Spanned) out).getSpans(0, 3, ForegroundColorSpan.class).length);
    }

    public void testStringOrSpannedStringKeepsSpannedString() {
        SpannedString s = new SpannedString("abc");
        assertSame("SpannedString identity", s, TextUtils.stringOrSpannedString(s));
    }

    public void testGetReverse() {
        CharSequence reversed = TextUtils.getReverse("abc", 0, 3);
        assertEquals("reverse length", 3, reversed.length());
        assertEquals("reverse chars", "cba", reversed.toString());
        assertEquals("reverse charAt", 'c', reversed.charAt(0));
    }

    public void testGetReverseRange() {
        CharSequence reversed = TextUtils.getReverse("abcdef", 1, 4);
        assertEquals("reverse range length", 3, reversed.length());
        assertEquals("reverse range chars", "dcb", reversed.toString());
        assertEquals("reverse subsequence", "dc", reversed.subSequence(1, 3).toString());
    }

    public void testHtmlEncodeSpecialChars() {
        assertEquals("html special chars", "&lt;&gt;&amp;&#39;&quot;",
                TextUtils.htmlEncode("<>&'\""));
    }

    public void testHtmlEncodePlainAndEmpty() {
        assertEquals("html plain", "abc 123", TextUtils.htmlEncode("abc 123"));
        assertEquals("html empty", "", TextUtils.htmlEncode(""));
        assertEquals("html non-ascii", "\u00e9", TextUtils.htmlEncode("\u00e9"));
    }

    public void testConcatEmptyAndSingle() {
        assertEquals("concat empty", "", TextUtils.concat().toString());
        assertEquals("concat single", "abc", TextUtils.concat("abc").toString());
    }

    public void testConcatPlain() {
        CharSequence out = TextUtils.concat("ab", new StringBuilder("cd"), "ef");
        assertEquals("concat plain chars", "abcdef", out.toString());
        assertEquals("concat plain type", String.class, out.getClass());
    }

    public void testConcatSpans() {
        SpannableString a = new SpannableString("ab");
        a.setSpan(new ForegroundColorSpan(1), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        CharSequence out = TextUtils.concat(a, "cd");
        assertTrue("concat spanned", out instanceof Spanned);
        ForegroundColorSpan[] spans =
                ((Spanned) out).getSpans(0, out.length(), ForegroundColorSpan.class);
        assertEquals("concat span count", 1, spans.length);
        assertEquals("concat span start", 0, ((Spanned) out).getSpanStart(spans[0]));
        assertEquals("concat span end", 1, ((Spanned) out).getSpanEnd(spans[0]));
    }

    public void testReplaceSingleSource() {
        CharSequence out = TextUtils.replace("a b a", new String[] { "a" },
                new CharSequence[] { "X" });
        assertEquals("replace first occurrence only", "X b a", out.toString());
    }

    public void testReplaceMultipleSources() {
        CharSequence out = TextUtils.replace("one two three",
                new String[] { "one", "three" }, new CharSequence[] { "1", "3" });
        assertEquals("replace multiple", "1 two 3", out.toString());
        CharSequence longer = TextUtils.replace("a", new String[] { "a" },
                new CharSequence[] { "long" });
        assertEquals("replace longer", "long", longer.toString());
    }

    public void testExpandTemplate() {
        assertEquals("expand two values", "A and B",
                TextUtils.expandTemplate("^1 and ^2", "A", "B").toString());
    }

    public void testExpandTemplateCaretEscape() {
        assertEquals("expand caret escape", "a^b",
                TextUtils.expandTemplate("a^^b").toString());
    }

    public void testExpandTemplateTenUsesFirstValue() {
        assertEquals("expand ^10", "X0",
                TextUtils.expandTemplate("^10", "X").toString());
    }

    public void testExpandTemplateMissingValueThrows() {
        assertThrows("expand missing value", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                TextUtils.expandTemplate("^2", "only one");
            }
        });
    }

    public void testExpandTemplateTooManyValuesThrows() {
        assertThrows("expand too many values", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                TextUtils.expandTemplate("x", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10");
            }
        });
    }

    public void testExpandTemplateZeroThrows() {
        assertThrows("expand ^0", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                TextUtils.expandTemplate("^0", "x");
            }
        });
    }

    public void testExpandTemplateTrailingCaret() {
        assertEquals("expand trailing caret", "x^",
                TextUtils.expandTemplate("x^").toString());
    }

    public void testCopySpansFromTrimsAndOffsets() {
        SpannableString src = new SpannableString("abcdef");
        src.setSpan(new ForegroundColorSpan(1), 2, 5, Spanned.SPAN_EXCLUSIVE_INCLUSIVE);
        SpannableString dest = new SpannableString("123456");
        TextUtils.copySpansFrom(src, 1, 4, Object.class, dest, 2);
        ForegroundColorSpan[] spans =
                dest.getSpans(0, dest.length(), ForegroundColorSpan.class);
        assertEquals("copied span count", 1, spans.length);
        assertEquals("copied start", 3, dest.getSpanStart(spans[0]));
        assertEquals("copied end", 5, dest.getSpanEnd(spans[0]));
        assertEquals("copied flags", Spanned.SPAN_EXCLUSIVE_INCLUSIVE,
                dest.getSpanFlags(spans[0]));
    }

    public void testCopySpansFromKindFilter() {
        SpannableString src = new SpannableString("abcdef");
        src.setSpan(new ForegroundColorSpan(1), 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        src.setSpan(new StyleSpan(1), 2, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        SpannableString dest = new SpannableString("123456");
        TextUtils.copySpansFrom(src, 0, 6, ForegroundColorSpan.class, dest, 0);
        assertEquals("filtered span count", 1,
                dest.getSpans(0, dest.length(), Object.class).length);
    }

    public void testCopySpansFromNullKind() {
        SpannableString src = new SpannableString("abcdef");
        src.setSpan(new ForegroundColorSpan(1), 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        src.setSpan(new StyleSpan(1), 2, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        SpannableString dest = new SpannableString("123456");
        TextUtils.copySpansFrom(src, 0, 6, null, dest, 0);
        assertEquals("null kind copies all", 2,
                dest.getSpans(0, dest.length(), Object.class).length);
    }

    public void testRemoveEmptySpans() {
        SpannableString sp = new SpannableString("abcdef");
        Object empty = new Object();
        Object full = new Object();
        sp.setSpan(empty, 2, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sp.setSpan(full, 1, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        Object[] spans = sp.getSpans(0, sp.length(), Object.class);
        Object[] out = TextUtils.removeEmptySpans(spans, sp, Object.class);
        assertEquals("non-empty span count", 1, out.length);
        assertSame("non-empty span kept", full, out[0]);
    }

    public void testRemoveEmptySpansReturnsSameWhenNoEmpty() {
        SpannableString sp = new SpannableString("abcdef");
        Object full = new Object();
        sp.setSpan(full, 1, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        Object[] spans = new Object[] { full };
        assertSame("same array when nothing removed",
                spans, TextUtils.removeEmptySpans(spans, sp, Object.class));
    }

    public void testGetCapsModeNegativeOffset() {
        assertEquals("negative offset", 0,
                TextUtils.getCapsMode("abc", -1, TextUtils.CAP_MODE_WORDS));
    }

    public void testGetCapsModeCharacters() {
        assertEquals("characters mode", TextUtils.CAP_MODE_CHARACTERS,
                TextUtils.getCapsMode("abc", 0, TextUtils.CAP_MODE_CHARACTERS));
    }

    public void testGetCapsModeStartOfText() {
        assertEquals("start of text", TextUtils.CAP_MODE_WORDS,
                TextUtils.getCapsMode("abc", 0, TextUtils.CAP_MODE_WORDS));
    }

    public void testGetCapsModeAfterNewline() {
        assertEquals("after newline", TextUtils.CAP_MODE_WORDS,
                TextUtils.getCapsMode("a\nb", 2, TextUtils.CAP_MODE_WORDS));
    }

    public void testGetCapsModeSentence() {
        assertEquals("after sentence", TextUtils.CAP_MODE_SENTENCES,
                TextUtils.getCapsMode("Hi. ", 4, TextUtils.CAP_MODE_SENTENCES));
    }

    public void testGetCapsModeAbbreviation() {
        assertEquals("abbreviation no sentence", 0,
                TextUtils.getCapsMode("U.S. ", 5, TextUtils.CAP_MODE_SENTENCES));
    }

    public void testGetCapsModeMidWord() {
        assertEquals("mid word", 0,
                TextUtils.getCapsMode("hello", 3, TextUtils.CAP_MODE_WORDS));
        assertEquals("after space", TextUtils.CAP_MODE_WORDS,
                TextUtils.getCapsMode("hello ", 6, TextUtils.CAP_MODE_WORDS));
    }

    public void testPackRangeRoundTrip() {
        long packed = TextUtils.packRangeInLong(7, 9);
        assertEquals("packed start", 7, TextUtils.unpackRangeStartFromLong(packed));
        assertEquals("packed end", 9, TextUtils.unpackRangeEndFromLong(packed));
    }

    public void testPackRangeNegativeValues() {
        long packed = TextUtils.packRangeInLong(-1, -2);
        assertEquals("negative start", -1, TextUtils.unpackRangeStartFromLong(packed));
        assertEquals("negative end", -2, TextUtils.unpackRangeEndFromLong(packed));
    }

    public void testDelimitedStringContains() {
        assertTrue("contains a", TextUtils.delimitedStringContains("a,b,c", ',', "a"));
        assertTrue("contains b", TextUtils.delimitedStringContains("a,b,c", ',', "b"));
        assertTrue("contains c", TextUtils.delimitedStringContains("a,b,c", ',', "c"));
        assertFalse("contains d", TextUtils.delimitedStringContains("a,b,c", ',', "d"));
        assertFalse("contains empty item", TextUtils.delimitedStringContains("a,b,c", ',', ""));
        assertFalse("contains empty string", TextUtils.delimitedStringContains("", ',', "a"));
    }

    public void testDelimitedStringContainsBoundaries() {
        assertTrue("whole token", TextUtils.delimitedStringContains("aa,bb", ',', "aa"));
        assertFalse("prefix token", TextUtils.delimitedStringContains("aa,bb", ',', "a"));
        assertFalse("suffix token", TextUtils.delimitedStringContains("aa,bb", ',', "b"));
        assertTrue("last token", TextUtils.delimitedStringContains("x,y", ',', "y"));
        assertFalse("no delimiter", TextUtils.delimitedStringContains("abc", ',', "ab"));
    }

    public void testIsGraphicChar() {
        assertTrue("graphic a", TextUtils.isGraphic('a'));
        assertTrue("graphic e-acute", TextUtils.isGraphic('\u00e9'));
        assertFalse("graphic space", TextUtils.isGraphic(' '));
        assertFalse("graphic newline", TextUtils.isGraphic('\n'));
        assertFalse("graphic nul", TextUtils.isGraphic('\u0000'));
    }

    public void testIsGraphicSequence() {
        assertTrue("graphic sequence", TextUtils.isGraphic("a \n"));
        assertFalse("graphic blank sequence", TextUtils.isGraphic(" \n"));
        assertFalse("graphic empty sequence", TextUtils.isGraphic(""));
    }

    public void testIsDigitsOnly() {
        assertTrue("digits", TextUtils.isDigitsOnly("123"));
        assertTrue("empty digits", TextUtils.isDigitsOnly(""));
        assertTrue("arabic digits", TextUtils.isDigitsOnly("\u0661\u0662\u0663"));
        assertFalse("digits with letter", TextUtils.isDigitsOnly("12a"));
        assertFalse("digits with space", TextUtils.isDigitsOnly("12 3"));
    }

    public void testGetOffsetBeforeAfterPlain() {
        assertEquals("before 0", 0, TextUtils.getOffsetBefore("abc", 0));
        assertEquals("before 1", 0, TextUtils.getOffsetBefore("abc", 1));
        assertEquals("before 2", 1, TextUtils.getOffsetBefore("abc", 2));
        assertEquals("before 3", 2, TextUtils.getOffsetBefore("abc", 3));
        assertEquals("after 0", 1, TextUtils.getOffsetAfter("abc", 0));
        assertEquals("after 2", 3, TextUtils.getOffsetAfter("abc", 2));
        assertEquals("after 3", 3, TextUtils.getOffsetAfter("abc", 3));
    }

    public void testGetOffsetBeforeAfterSurrogate() {
        String text = "a\uD83D\uDE00b";
        assertEquals("before surrogate pair", 1, TextUtils.getOffsetBefore(text, 3));
        assertEquals("after surrogate pair", 3, TextUtils.getOffsetAfter(text, 1));
    }

    public void testGetLayoutDirectionNullAndRoot() {
        assertEquals("null locale LTR", View.LAYOUT_DIRECTION_LTR,
                TextUtils.getLayoutDirectionFromLocale(null));
        assertEquals("root locale LTR", View.LAYOUT_DIRECTION_LTR,
                TextUtils.getLayoutDirectionFromLocale(java.util.Locale.ROOT));
    }

    public void testWriteToParcelPlain() {
        Parcel p = Parcel.obtain();
        TextUtils.writeToParcel("abc", p, 0);
        p.setDataPosition(0);
        CharSequence out = TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(p);
        p.recycle();
        assertEquals("parcel plain chars", "abc", out.toString());
        assertEquals("parcel plain type", String.class, out.getClass());
    }

    public void testWriteToParcelNull() {
        Parcel p = Parcel.obtain();
        TextUtils.writeToParcel(null, p, 0);
        p.setDataPosition(0);
        CharSequence out = TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(p);
        p.recycle();
        assertNull("parcel null", out);
    }

    public void testWriteToParcelSpanned() {
        SpannableString s = new SpannableString("abc");
        s.setSpan(new ForegroundColorSpan(0xFFFF0000), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        Parcel p = Parcel.obtain();
        TextUtils.writeToParcel(s, p, 0);
        p.setDataPosition(0);
        CharSequence out = TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(p);
        p.recycle();
        assertTrue("parcel spanned type", out instanceof Spanned);
        ForegroundColorSpan[] spans =
                ((Spanned) out).getSpans(0, out.length(), ForegroundColorSpan.class);
        assertEquals("parcel span count", 1, spans.length);
        assertEquals("parcel span start", 1, ((Spanned) out).getSpanStart(spans[0]));
        assertEquals("parcel span end", 2, ((Spanned) out).getSpanEnd(spans[0]));
    }

    public void testEllipsizeWideEnoughReturnsOriginal() {
        TextPaint paint = new TextPaint();
        paint.setTextSize(10);
        CharSequence text = "hello";
        CharSequence out = TextUtils.ellipsize(text, paint, 1000000f,
                TextUtils.TruncateAt.END, false, null,
                TextDirectionHeuristics.FIRSTSTRONG_LTR, "...");
        assertSame("wide enough returns original", text, out);
    }

    public void testEllipsizeNoSpaceReturnsEmpty() {
        TextPaint paint = new TextPaint();
        paint.setTextSize(10);
        CharSequence out = TextUtils.ellipsize("hello", paint, -1f,
                TextUtils.TruncateAt.END, false, null,
                TextDirectionHeuristics.FIRSTSTRONG_LTR, "...");
        assertEquals("no space yields empty", "", out.toString());
    }
}
