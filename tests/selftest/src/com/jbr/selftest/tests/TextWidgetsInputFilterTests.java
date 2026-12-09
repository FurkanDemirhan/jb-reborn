package com.jbr.selftest.tests;

import android.graphics.Typeface;
import android.text.InputFilter;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.SpannedString;
import android.text.style.StyleSpan;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for {@link android.text.InputFilter} (AllCaps, LengthFilter) and for the way
 * SpannableStringBuilder applies filters, against documented Android 10 behaviour.
 */
public class TextWidgetsInputFilterTests {

    private static final String EMOJI = "\uD83D\uDE00";

    private static Spanned dest(String s) {
        return new SpannedString(s);
    }

    // ---------------------------------------------------------------- LengthFilter

    public void testLengthFilterGetMax() {
        InputFilter.LengthFilter f = new InputFilter.LengthFilter(7);
        assertEquals("LengthFilter.getMax", 7, f.getMax());
    }

    public void testLengthFilterGetMaxZero() {
        InputFilter.LengthFilter f = new InputFilter.LengthFilter(0);
        assertEquals("LengthFilter.getMax zero", 0, f.getMax());
    }

    public void testLengthFilterGetMaxNegative() {
        InputFilter.LengthFilter f = new InputFilter.LengthFilter(-3);
        assertEquals("LengthFilter.getMax negative", -3, f.getMax());
    }

    public void testLengthFilterAcceptsShortSource() {
        InputFilter.LengthFilter f = new InputFilter.LengthFilter(5);
        CharSequence r = f.filter("ab", 0, 2, dest(""), 0, 0);
        assertNull("short source accepted", r);
    }

    public void testLengthFilterRejectsWhenDestFull() {
        CharSequence r = new InputFilter.LengthFilter(3).filter("x", 0, 1, dest("abc"), 3, 3);
        assertEquals("full dest rejects", "", r.toString());
    }

    public void testLengthFilterTruncatesLongSource() {
        CharSequence r = new InputFilter.LengthFilter(3).filter("abcdef", 0, 6, dest(""), 0, 0);
        assertEquals("long source truncated", "abc", r.toString());
    }

    public void testLengthFilterExactFitAccepted() {
        assertNull("exact fit accepted",
                new InputFilter.LengthFilter(3).filter("abc", 0, 3, dest(""), 0, 0));
    }

    public void testLengthFilterZeroMaxRejects() {
        CharSequence r = new InputFilter.LengthFilter(0).filter("a", 0, 1, dest(""), 0, 0);
        assertEquals("zero max rejects", "", r.toString());
    }

    public void testLengthFilterNegativeMaxRejects() {
        CharSequence r = new InputFilter.LengthFilter(-1).filter("a", 0, 1, dest(""), 0, 0);
        assertEquals("negative max rejects", "", r.toString());
    }

    public void testLengthFilterReplacementFreesSpace() {
        CharSequence r = new InputFilter.LengthFilter(5).filter("xy", 0, 2, dest("abcd"), 1, 3);
        assertNull("replacement within limit", r);
    }

    public void testLengthFilterReplacementTruncates() {
        CharSequence r = new InputFilter.LengthFilter(5).filter("xyzw", 0, 4, dest("abcd"), 1, 3);
        assertEquals("replacement truncated", "xyz", r.toString());
    }

    public void testLengthFilterDeletionAllowed() {
        CharSequence r = new InputFilter.LengthFilter(10).filter("", 0, 0, dest("abcdef"), 2, 4);
        assertNull("deletion allowed", r);
    }

    public void testLengthFilterTruncatesWithStartOffset() {
        CharSequence r = new InputFilter.LengthFilter(2).filter("xxabc", 2, 5, dest(""), 0, 0);
        assertEquals("start offset truncation", "ab", r.toString());
    }

    public void testLengthFilterStartOffsetExactFit() {
        assertNull("start offset exact fit",
                new InputFilter.LengthFilter(2).filter("xxab", 2, 4, dest(""), 0, 0));
    }

    public void testLengthFilterEmptySourceIntoFullDest() {
        CharSequence r = new InputFilter.LengthFilter(2).filter("", 0, 0, dest("ab"), 2, 2);
        assertEquals("empty source into full dest", "", r.toString());
    }

    public void testLengthFilterDeletionFromOverfullDest() {
        CharSequence r = new InputFilter.LengthFilter(1).filter("", 0, 0, dest("abc"), 0, 1);
        assertEquals("overfull dest rejects deletion", "", r.toString());
    }

    public void testLengthFilterSpannedSourceStaysSpanned() {
        SpannableString src = new SpannableString("abcdef");
        CharSequence r = new InputFilter.LengthFilter(3).filter(src, 0, 6, dest(""), 0, 0);
        assertTrue("truncated result is Spanned", r instanceof Spanned);
        assertEquals("truncated spanned text", "abc", r.toString());
    }

    public void testLengthFilterDoesNotModifyDest() {
        SpannableStringBuilder d = new SpannableStringBuilder("abcd");
        new InputFilter.LengthFilter(2).filter("xy", 0, 2, d, 1, 3);
        assertEquals("dest unchanged", "abcd", d.toString());
    }

    public void testLengthFilterHighSurrogateAtCutRejected() {
        CharSequence r = new InputFilter.LengthFilter(1).filter(EMOJI, 0, 2, dest(""), 0, 0);
        assertEquals("cut before lone high surrogate", "", r.toString());
    }

    public void testLengthFilterHighSurrogateKeepsPrecedingChar() {
        CharSequence r = new InputFilter.LengthFilter(2).filter("a" + EMOJI, 0, 3, dest(""), 0, 0);
        assertEquals("high surrogate not split", "a", r.toString());
    }

    public void testLengthFilterLowSurrogateNotCut() {
        CharSequence r = new InputFilter.LengthFilter(2).filter(EMOJI + "b", 0, 3, dest(""), 0, 0);
        assertEquals("complete surrogate pair kept", EMOJI, r.toString());
    }

    public void testLengthFilterHighSurrogateWithStartOffsetRejected() {
        CharSequence r = new InputFilter.LengthFilter(1).filter("xx" + EMOJI, 2, 4, dest(""), 0, 0);
        assertEquals("cut at high surrogate after start", "", r.toString());
    }

    public void testLengthFilterHighSurrogateAfterStartOffsetKeepsPrefix() {
        CharSequence r = new InputFilter.LengthFilter(2).filter("xx" + EMOJI + "y", 2, 5, dest(""), 0, 0);
        assertEquals("surrogate pair kept after start", EMOJI, r.toString());
    }

    public void testLengthFilterSurrogateExactFitAccepted() {
        assertNull("exact surrogate fit",
                new InputFilter.LengthFilter(2).filter(EMOJI, 0, 2, dest(""), 0, 0));
    }

    public void testLengthFilterMaxOneTruncates() {
        CharSequence r = new InputFilter.LengthFilter(1).filter("ab", 0, 2, dest(""), 0, 0);
        assertEquals("max one truncates", "a", r.toString());
    }

    public void testLengthFilterEmptySourceEmptyDest() {
        assertNull("empty source empty dest",
                new InputFilter.LengthFilter(3).filter("", 0, 0, dest(""), 0, 0));
    }

    public void testLengthFilterZeroMaxEmptySource() {
        CharSequence r = new InputFilter.LengthFilter(0).filter("", 0, 0, dest(""), 0, 0);
        assertEquals("zero max empty source", "", r.toString());
    }

    public void testLengthFilterAsInterface() {
        InputFilter f = new InputFilter.LengthFilter(2);
        CharSequence r = f.filter("abc", 0, 3, dest(""), 0, 0);
        assertEquals("interface filter truncates", "ab", r.toString());
    }

    // ---------------------------------------------------------------- AllCaps

    public void testAllCapsUppercasesLowercase() {
        CharSequence r = new InputFilter.AllCaps().filter("abc", 0, 3, dest(""), 0, 0);
        assertEquals("lowercase uppercased", "ABC", r.toString());
    }

    public void testAllCapsUppercasesMixedCase() {
        CharSequence r = new InputFilter.AllCaps().filter("aBcD", 0, 4, dest(""), 0, 0);
        assertEquals("mixed case uppercased", "ABCD", r.toString());
    }

    public void testAllCapsReturnsNullForUppercase() {
        assertNull("uppercase accepted",
                new InputFilter.AllCaps().filter("ABC", 0, 3, dest(""), 0, 0));
    }

    public void testAllCapsReturnsNullForDigits() {
        assertNull("digits accepted",
                new InputFilter.AllCaps().filter("123!?", 0, 5, dest(""), 0, 0));
    }

    public void testAllCapsReturnsNullForEmpty() {
        assertNull("empty accepted",
                new InputFilter.AllCaps().filter("", 0, 0, dest(""), 0, 0));
    }

    public void testAllCapsReturnsNullForSurrogate() {
        assertNull("surrogate accepted",
                new InputFilter.AllCaps().filter(EMOJI, 0, 2, dest(""), 0, 0));
    }

    public void testAllCapsRespectsStartIndex() {
        assertNull("lowercase outside range ignored",
                new InputFilter.AllCaps().filter("aB", 1, 2, dest(""), 0, 0));
    }

    public void testAllCapsRespectsEndIndex() {
        assertNull("lowercase after end ignored",
                new InputFilter.AllCaps().filter("ABc", 0, 2, dest(""), 0, 0));
    }

    public void testAllCapsConvertsWholeRange() {
        CharSequence r = new InputFilter.AllCaps().filter("xabcx", 1, 4, dest(""), 0, 0);
        assertEquals("whole range converted", "ABC", r.toString());
    }

    public void testAllCapsReturnsStringForPlainSource() {
        CharSequence r = new InputFilter.AllCaps().filter("a", 0, 1, dest(""), 0, 0);
        assertTrue("plain result is String", r instanceof String);
    }

    public void testAllCapsReturnsSpannableStringForSpannedSource() {
        SpannableString src = new SpannableString("abc");
        CharSequence r = new InputFilter.AllCaps().filter(src, 0, 3, dest(""), 0, 0);
        assertTrue("spanned result is SpannableString", r instanceof SpannableString);
    }

    public void testAllCapsCopiesSpan() {
        SpannableString src = new SpannableString("abc");
        src.setSpan(new StyleSpan(Typeface.BOLD), 0, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        CharSequence r = new InputFilter.AllCaps().filter(src, 0, 3, dest(""), 0, 0);
        Object[] spans = ((Spanned) r).getSpans(0, r.length(), Object.class);
        assertEquals("span copied", 1, spans.length);
    }

    public void testAllCapsCopiesSpanAtOffset() {
        SpannableString src = new SpannableString("xabcx");
        src.setSpan(new StyleSpan(Typeface.BOLD), 1, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        CharSequence r = new InputFilter.AllCaps().filter(src, 1, 4, dest(""), 0, 0);
        Spanned out = (Spanned) r;
        Object[] spans = out.getSpans(0, out.length(), Object.class);
        assertEquals("span copied at offset", 1, spans.length);
        assertEquals("span start", 0, out.getSpanStart(spans[0]));
        assertEquals("span end", 3, out.getSpanEnd(spans[0]));
    }

    public void testAllCapsIgnoresDest() {
        CharSequence r = new InputFilter.AllCaps().filter("abc", 0, 3, dest("ZZZ"), 1, 2);
        assertEquals("dest ignored", "ABC", r.toString());
    }

    public void testAllCapsDoesNotModifyDest() {
        SpannableStringBuilder d = new SpannableStringBuilder("abc");
        new InputFilter.AllCaps().filter("xy", 0, 2, d, 0, 0);
        assertEquals("dest unchanged by AllCaps", "abc", d.toString());
    }

    public void testAllCapsSingleLowercaseChar() {
        CharSequence r = new InputFilter.AllCaps().filter("z", 0, 1, dest(""), 0, 0);
        assertEquals("single char uppercased", "Z", r.toString());
    }

    public void testAllCapsAsInterface() {
        InputFilter f = new InputFilter.AllCaps();
        assertNull("interface AllCaps accepts uppercase", f.filter("ABC", 0, 3, dest(""), 0, 0));
    }

    // ---------------------------------------------------------------- filters applied by an Editable

    public void testAppendFilteredByLength() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.setFilters(new InputFilter[] { new InputFilter.LengthFilter(3) });
        sb.append("abcd");
        assertEquals("append truncated", "abc", sb.toString());
    }

    public void testAppendRejectedWhenFull() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        sb.setFilters(new InputFilter[] { new InputFilter.LengthFilter(3) });
        sb.append("d");
        assertEquals("append rejected", "abc", sb.toString());
    }

    public void testAppendExactlyFits() {
        SpannableStringBuilder sb = new SpannableStringBuilder("ab");
        sb.setFilters(new InputFilter[] { new InputFilter.LengthFilter(4) });
        sb.append("cd");
        assertEquals("exact fit kept", "abcd", sb.toString());
    }

    public void testAppendAllCaps() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.setFilters(new InputFilter[] { new InputFilter.AllCaps() });
        sb.append("abc");
        assertEquals("append uppercased", "ABC", sb.toString());
    }

    public void testReplaceFilteredByLength() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcd");
        sb.setFilters(new InputFilter[] { new InputFilter.LengthFilter(4) });
        sb.replace(0, 2, "XY");
        assertEquals("replace within limit", "XYcd", sb.toString());
    }

    public void testReplaceTruncated() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcd");
        sb.setFilters(new InputFilter[] { new InputFilter.LengthFilter(4) });
        sb.replace(0, 2, "WXYZ");
        assertEquals("replace truncated", "WXcd", sb.toString());
    }

    public void testDeleteNotBlocked() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcd");
        sb.setFilters(new InputFilter[] { new InputFilter.LengthFilter(2) });
        sb.delete(1, 3);
        assertEquals("delete allowed", "ad", sb.toString());
    }

    public void testInsertFiltered() {
        SpannableStringBuilder sb = new SpannableStringBuilder("ac");
        sb.setFilters(new InputFilter[] { new InputFilter.LengthFilter(3) });
        sb.insert(1, "b");
        assertEquals("insert allowed", "abc", sb.toString());
    }

    public void testSetFiltersNullDisablesFilter() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.setFilters(new InputFilter[] { new InputFilter.LengthFilter(1) });
        sb.setFilters(new InputFilter[0]);
        sb.append("abc");
        assertEquals("filters removed", "abc", sb.toString());
    }

    // ---------------------------------------------------------------- filter contract (arguments, results)

    public void testFilterReceivesAppendArguments() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        Recorder rec = new Recorder();
        sb.setFilters(new InputFilter[] { rec });
        sb.append("xy");
        assertEquals("filter called once", 1, rec.calls);
        assertEquals("source text", "xy", rec.sourceText);
        assertEquals("source start", 0, rec.start);
        assertEquals("source end", 2, rec.end);
        assertEquals("dest text", "abc", rec.destText);
        assertEquals("dest start", 3, rec.dstart);
        assertEquals("dest end", 3, rec.dend);
    }

    public void testFilterReceivesReplaceArguments() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcd");
        Recorder rec = new Recorder();
        sb.setFilters(new InputFilter[] { rec });
        sb.replace(1, 3, "Z");
        assertEquals("source text", "Z", rec.sourceText);
        assertEquals("source start", 0, rec.start);
        assertEquals("source end", 1, rec.end);
        assertEquals("dest text", "abcd", rec.destText);
        assertEquals("dest start", 1, rec.dstart);
        assertEquals("dest end", 3, rec.dend);
    }

    public void testFilterReceivesDeleteArguments() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcd");
        Recorder rec = new Recorder();
        sb.setFilters(new InputFilter[] { rec });
        sb.delete(1, 3);
        assertEquals("empty source text", "", rec.sourceText);
        assertEquals("source start", 0, rec.start);
        assertEquals("source end", 0, rec.end);
        assertEquals("dest text", "abcd", rec.destText);
        assertEquals("dest start", 1, rec.dstart);
        assertEquals("dest end", 3, rec.dend);
    }

    public void testFilterCanReplaceInsertedText() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.setFilters(new InputFilter[] { new InputFilter() {
            public CharSequence filter(CharSequence source, int start, int end,
                                       Spanned dest, int dstart, int dend) {
                return "ZZ";
            }
        } });
        sb.append("x");
        assertEquals("filter result used", "ZZ", sb.toString());
    }

    public void testFilterCanRejectInsertedText() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.setFilters(new InputFilter[] { new InputFilter() {
            public CharSequence filter(CharSequence source, int start, int end,
                                       Spanned dest, int dstart, int dend) {
                return "";
            }
        } });
        sb.append("x");
        assertEquals("filter result rejected", "", sb.toString());
    }

    private static final class Recorder implements InputFilter {
        int calls;
        int start;
        int end;
        int dstart;
        int dend;
        String sourceText;
        String destText;

        public CharSequence filter(CharSequence source, int start, int end,
                                   Spanned dest, int dstart, int dend) {
            calls++;
            this.start = start;
            this.end = end;
            this.dstart = dstart;
            this.dend = dend;
            this.sourceText = source.toString();
            this.destText = dest.toString();
            return null;
        }
    }
}
