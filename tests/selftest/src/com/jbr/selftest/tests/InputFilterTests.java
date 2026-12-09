package com.jbr.selftest.tests;

import android.text.InputFilter;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for the Context-free {@link InputFilter} implementations.
 */
public class InputFilterTests {

    public InputFilterTests() {
    }

    public void testLengthFilterGetMax() {
        assertEquals("max", 5, new InputFilter.LengthFilter(5).getMax());
    }

    public void testLengthFilterGetMaxZero() {
        assertEquals("max zero", 0, new InputFilter.LengthFilter(0).getMax());
    }

    public void testLengthFilterRejectsWhenFull() {
        InputFilter.LengthFilter filter = new InputFilter.LengthFilter(3);
        CharSequence out = filter.filter("x", 0, 1,
                new SpannableString("abc"), 3, 3);
        assertEquals("rejected", "", out);
    }

    public void testLengthFilterAcceptsWhenRoom() {
        InputFilter.LengthFilter filter = new InputFilter.LengthFilter(3);
        CharSequence out = filter.filter("c", 0, 1,
                new SpannableString("ab"), 2, 2);
        assertNull("accepted", out);
    }

    public void testLengthFilterTruncates() {
        InputFilter.LengthFilter filter = new InputFilter.LengthFilter(3);
        CharSequence out = filter.filter("abcd", 0, 4,
                new SpannableString(""), 0, 0);
        assertEquals("truncated", "abc", out.toString());
    }

    public void testLengthFilterSurrogateBoundary() {
        InputFilter.LengthFilter filter = new InputFilter.LengthFilter(1);
        CharSequence out = filter.filter("\uD83D\uDE00", 0, 2,
                new SpannableString(""), 0, 0);
        assertEquals("surrogate rejected", "", out);
    }

    public void testLengthFilterReplacementRoom() {
        InputFilter.LengthFilter filter = new InputFilter.LengthFilter(3);
        CharSequence out = filter.filter("XY", 0, 2,
                new SpannableString("abc"), 1, 2);
        assertEquals("replacement", "X", out.toString());
    }

    public void testLengthFilterEmptySource() {
        InputFilter.LengthFilter filter = new InputFilter.LengthFilter(3);
        CharSequence out = filter.filter("", 0, 0,
                new SpannableString("abc"), 1, 2);
        assertNull("empty source accepted", out);
    }

    public void testAllCapsLower() {
        InputFilter.AllCaps filter = new InputFilter.AllCaps();
        CharSequence out = filter.filter("ab", 0, 2,
                new SpannableString(""), 0, 0);
        assertEquals("upper", "AB", out.toString());
    }

    public void testAllCapsNoLowerReturnsNull() {
        InputFilter.AllCaps filter = new InputFilter.AllCaps();
        CharSequence out = filter.filter("AB", 0, 2,
                new SpannableString(""), 0, 0);
        assertNull("already upper", out);
    }

    public void testAllCapsEmptyReturnsNull() {
        InputFilter.AllCaps filter = new InputFilter.AllCaps();
        CharSequence out = filter.filter("", 0, 0,
                new SpannableString(""), 0, 0);
        assertNull("empty", out);
    }

    public void testAllCapsPreservesSpans() {
        InputFilter.AllCaps filter = new InputFilter.AllCaps();
        SpannableString source = new SpannableString("ab");
        ForegroundColorSpan span = new ForegroundColorSpan(0xFFFF0000);
        source.setSpan(span, 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        CharSequence out = filter.filter(source, 0, 2,
                new SpannableString(""), 0, 0);
        assertTrue("spanned result", out instanceof Spanned);
        Spanned sp = (Spanned) out;
        assertEquals("text", "AB", sp.toString());
        ForegroundColorSpan[] spans = sp.getSpans(0, 2, ForegroundColorSpan.class);
        assertEquals("span count", 1, spans.length);
    }
}
