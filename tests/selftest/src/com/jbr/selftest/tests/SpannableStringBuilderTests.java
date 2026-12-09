package com.jbr.selftest.tests;

import android.text.SpanWatcher;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.Editable;
import android.text.InputFilter;
import android.text.Selection;
import android.text.style.ForegroundColorSpan;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for {@link SpannableStringBuilder} that do not need a Context.
 */
public class SpannableStringBuilderTests {

    public SpannableStringBuilderTests() {
    }

    public void testEmptyConstructor() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        assertEquals("length", 0, sb.length());
        assertEquals("text", "", sb.toString());
        assertEquals("spans", 0, sb.getSpans(0, 0, Object.class).length);
    }

    public void testConstructorFromString() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertEquals("length", 3, sb.length());
        assertEquals("text", "abc", sb.toString());
    }

    public void testConstructorFromSlice() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef", 1, 4);
        assertEquals("slice", "bcd", sb.toString());
        assertEquals("length", 3, sb.length());
    }

    public void testValueOfReturnsSameForBuilder() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertSame("same builder", sb, SpannableStringBuilder.valueOf(sb));
    }

    public void testValueOfCreatesForString() {
        CharSequence out = SpannableStringBuilder.valueOf("abc");
        assertTrue("is builder", out instanceof SpannableStringBuilder);
        assertEquals("text", "abc", out.toString());
    }

    public void testCharAtValid() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertTrue("first", sb.charAt(0) == 'a');
        assertTrue("last", sb.charAt(2) == 'c');
    }

    public void testCharAtNegativeThrows() {
        final SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertThrows("negative", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                sb.charAt(-1);
            }
        });
    }

    public void testCharAtTooLargeThrows() {
        final SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertThrows("too large", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                sb.charAt(3);
            }
        });
    }

    public void testLengthAfterAppend() {
        SpannableStringBuilder sb = new SpannableStringBuilder("ab");
        sb.append("cde");
        assertEquals("length", 5, sb.length());
        assertEquals("text", "abcde", sb.toString());
    }

    public void testAppendCharSequence() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append("abc");
        sb.append("def");
        assertEquals("appended", "abcdef", sb.toString());
    }

    public void testAppendRange() {
        SpannableStringBuilder sb = new SpannableStringBuilder("x");
        sb.append("abcdef", 2, 5);
        assertEquals("range", "xcde", sb.toString());
    }

    public void testAppendChar() {
        SpannableStringBuilder sb = new SpannableStringBuilder("ab");
        sb.append('c');
        assertEquals("char", "abc", sb.toString());
    }

    public void testAppendWithSpan() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        Object span = new Object();
        sb.append("de", span, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("start", 3, sb.getSpanStart(span));
        assertEquals("end", 5, sb.getSpanEnd(span));
        assertEquals("flags", Spanned.SPAN_EXCLUSIVE_EXCLUSIVE, sb.getSpanFlags(span));
    }

    public void testToString() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append("hello");
        sb.append(' ');
        sb.append("world");
        assertEquals("toString", "hello world", sb.toString());
    }

    public void testInsertCharSequence() {
        SpannableStringBuilder sb = new SpannableStringBuilder("ac");
        sb.insert(1, "b");
        assertEquals("insert", "abc", sb.toString());
    }

    public void testInsertRange() {
        SpannableStringBuilder sb = new SpannableStringBuilder("ad");
        sb.insert(1, "xbcx", 1, 3);
        assertEquals("insert range", "abcd", sb.toString());
    }

    public void testInsertAtEnd() {
        SpannableStringBuilder sb = new SpannableStringBuilder("ab");
        sb.insert(2, "cd");
        assertEquals("insert end", "abcd", sb.toString());
    }

    public void testDeleteRange() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        sb.delete(1, 4);
        assertEquals("delete", "aef", sb.toString());
    }

    public void testDeleteAll() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        sb.delete(0, 3);
        assertEquals("empty", "", sb.toString());
        assertEquals("length", 0, sb.length());
    }

    public void testClear() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        sb.clear();
        assertEquals("cleared", "", sb.toString());
    }

    public void testClearSpans() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        sb.setSpan(new Object(), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new Object(), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.clearSpans();
        assertEquals("spans removed", 0, sb.getSpans(0, 3, Object.class).length);
        assertEquals("text kept", "abc", sb.toString());
    }

    public void testReplaceSameLength() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcd");
        sb.replace(1, 3, "XY");
        assertEquals("replace", "aXYd", sb.toString());
    }

    public void testReplaceShorter() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        sb.replace(1, 5, "X");
        assertEquals("shorter", "aXf", sb.toString());
    }

    public void testReplaceLonger() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        sb.replace(1, 2, "XYZ");
        assertEquals("longer", "aXYZc", sb.toString());
    }

    public void testReplaceWithSpannedCopiesSpans() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcd");
        SpannableString src = new SpannableString("XY");
        ForegroundColorSpan span = new ForegroundColorSpan(0xFFFF0000);
        src.setSpan(span, 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.replace(1, 3, src);
        assertEquals("text", "aXYd", sb.toString());
        assertEquals("span start", 1, sb.getSpanStart(span));
        assertEquals("span end", 3, sb.getSpanEnd(span));
    }

    public void testReplaceNoOpReturnsThis() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertSame("no-op", sb, sb.replace(1, 1, ""));
    }

    public void testReplaceInvalidRangeThrows() {
        final SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertThrows("end before start", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                sb.replace(2, 1, "x");
            }
        });
        assertThrows("beyond length", IndexOutOfBoundsException.class, new Block() {
            public void run() throws Throwable {
                sb.replace(0, 4, "x");
            }
        });
    }

    public void testGetChars() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        char[] buf = new char[3];
        sb.getChars(1, 4, buf, 0);
        assertEquals("chars", "bcd", new String(buf));
    }

    public void testSubSequence() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        CharSequence sub = sb.subSequence(1, 4);
        assertEquals("sub", "bcd", sub.toString());
    }

    public void testSubSequenceCopiesSpans() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        sb.setSpan(span, 1, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        SpannableStringBuilder sub = (SpannableStringBuilder) sb.subSequence(1, 4);
        assertEquals("sub span start", 0, sub.getSpanStart(span));
        assertEquals("sub span end", 3, sub.getSpanEnd(span));
    }

    public void testSetSpanAndGetStartEnd() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        sb.setSpan(span, 1, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("start", 1, sb.getSpanStart(span));
        assertEquals("end", 4, sb.getSpanEnd(span));
    }

    public void testSetSpanFlags() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        sb.setSpan(span, 1, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("flags", Spanned.SPAN_INCLUSIVE_INCLUSIVE, sb.getSpanFlags(span));
    }

    public void testSetSpanSameObjectUpdates() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        sb.setSpan(span, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(span, 3, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("one span", 1, sb.getSpans(0, 6, Object.class).length);
        assertEquals("start", 3, sb.getSpanStart(span));
        assertEquals("end", 5, sb.getSpanEnd(span));
        assertEquals("flags", Spanned.SPAN_INCLUSIVE_INCLUSIVE, sb.getSpanFlags(span));
    }

    public void testSetSpanDoesNotDuplicate() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        sb.setSpan(span, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(span, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("count", 1, sb.getSpans(0, 6, Object.class).length);
    }

    public void testRemoveSpan() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        sb.setSpan(span, 1, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.removeSpan(span);
        assertEquals("start", -1, sb.getSpanStart(span));
        assertEquals("count", 0, sb.getSpans(0, 6, Object.class).length);
    }

    public void testRemoveUnknownSpanNoOp() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        sb.removeSpan(new Object());
        assertEquals("text", "abc", sb.toString());
    }

    public void testGetSpanStartUnknownMinusOne() {
        assertEquals("unknown", -1, new SpannableStringBuilder("abc").getSpanStart(new Object()));
    }

    public void testGetSpanEndUnknownMinusOne() {
        assertEquals("unknown", -1, new SpannableStringBuilder("abc").getSpanEnd(new Object()));
    }

    public void testGetSpanFlagsUnknownZero() {
        assertEquals("unknown", 0, new SpannableStringBuilder("abc").getSpanFlags(new Object()));
    }

    public void testGetSpansAll() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Object a = new Object();
        Object b = new Object();
        sb.setSpan(a, 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(b, 3, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        Object[] spans = sb.getSpans(0, 6, Object.class);
        assertEquals("count", 2, spans.length);
    }

    public void testGetSpansByType() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        ForegroundColorSpan fg = new ForegroundColorSpan(0xFFFF0000);
        Object plain = new Object();
        sb.setSpan(fg, 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(plain, 3, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ForegroundColorSpan[] spans = sb.getSpans(0, 6, ForegroundColorSpan.class);
        assertEquals("typed count", 1, spans.length);
        assertSame("typed span", fg, spans[0]);
    }

    public void testGetSpansRangeOverlap() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        sb.setSpan(span, 1, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("overlap", 1, sb.getSpans(2, 3, Object.class).length);
        assertEquals("touch end excluded", 0, sb.getSpans(4, 5, Object.class).length);
        assertEquals("touch start excluded", 0, sb.getSpans(0, 1, Object.class).length);
    }

    public void testGetSpansEmptyResult() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertEquals("empty", 0, sb.getSpans(0, 3, Object.class).length);
    }

    public void testGetSpansPriorityOrder() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        Object low = new Object();
        Object high = new Object();
        sb.setSpan(low, 0, 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE | (1 << Spanned.SPAN_PRIORITY_SHIFT));
        sb.setSpan(high, 0, 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE | (2 << Spanned.SPAN_PRIORITY_SHIFT));
        Object[] spans = sb.getSpans(0, 1, Object.class);
        assertEquals("count", 2, spans.length);
        assertSame("high priority first", high, spans[0]);
    }

    public void testGetSpansZeroLengthQuery() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        Object span = new Object();
        sb.setSpan(span, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        Object[] spans = sb.getSpans(1, 1, Object.class);
        assertEquals("zero length query", 1, spans.length);
    }

    public void testNextSpanTransition() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        sb.setSpan(new Object(), 2, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("start transition", 2, sb.nextSpanTransition(0, 6, Object.class));
        assertEquals("end transition", 4, sb.nextSpanTransition(2, 6, Object.class));
    }

    public void testNextSpanTransitionNoSpan() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertEquals("limit", 3, sb.nextSpanTransition(0, 3, Object.class));
    }

    public void testNextSpanTransitionKind() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        sb.setSpan(new Object(), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new ForegroundColorSpan(0), 3, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("plain transition", 1,
                sb.nextSpanTransition(0, 6, Object.class));
        assertEquals("typed transition", 3,
                sb.nextSpanTransition(0, 6, ForegroundColorSpan.class));
    }

    public void testParagraphSpanStartBoundaryThrows() {
        final SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertThrows("start boundary", RuntimeException.class, new Block() {
            public void run() throws Throwable {
                sb.setSpan(new Object(), 1, 2, Spanned.SPAN_PARAGRAPH);
            }
        });
    }

    public void testParagraphSpanEndBoundaryThrows() {
        final SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertThrows("end boundary", RuntimeException.class, new Block() {
            public void run() throws Throwable {
                sb.setSpan(new Object(), 0, 2, Spanned.SPAN_PARAGRAPH);
            }
        });
    }

    public void testParagraphSpanAtNewlineBoundaryAllowed() {
        SpannableStringBuilder sb = new SpannableStringBuilder("a\nb");
        Object span = new Object();
        sb.setSpan(span, 2, 3, Spanned.SPAN_PARAGRAPH);
        assertEquals("start", 2, sb.getSpanStart(span));
        assertEquals("end", 3, sb.getSpanEnd(span));
    }

    public void testZeroLengthExclusiveExclusiveIgnored() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        Object span = new Object();
        sb.setSpan(span, 1, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("ignored", -1, sb.getSpanStart(span));
    }

    public void testSpanAdjustOnInsertBefore() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcd");
        Object span = new Object();
        sb.setSpan(span, 1, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.insert(0, "X");
        assertEquals("start", 2, sb.getSpanStart(span));
        assertEquals("end", 4, sb.getSpanEnd(span));
    }

    public void testSpanAdjustOnInsertAfter() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcd");
        Object span = new Object();
        sb.setSpan(span, 1, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.insert(4, "X");
        assertEquals("start", 1, sb.getSpanStart(span));
        assertEquals("end", 3, sb.getSpanEnd(span));
    }

    public void testSpanRemovedWhenFullyDeleted() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        sb.setSpan(span, 1, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.delete(0, 5);
        assertEquals("removed", -1, sb.getSpanStart(span));
    }

    public void testAppendSpannedCopiesSpan() {
        SpannableStringBuilder sb = new SpannableStringBuilder("x");
        SpannableString src = new SpannableString("ab");
        Object span = new Object();
        src.setSpan(span, 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.append(src);
        assertEquals("start", 1, sb.getSpanStart(span));
        assertEquals("end", 3, sb.getSpanEnd(span));
    }

    public void testSpanWatcherAdded() {
        final int[] added = {-1, -1};
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        SpanWatcher watcher = new SpanWatcher() {
            public void onSpanAdded(Spannable text, Object what, int start, int end) {
                added[0] = start;
                added[1] = end;
            }
            public void onSpanRemoved(Spannable text, Object what, int start, int end) {
            }
            public void onSpanChanged(Spannable text, Object what,
                    int ostart, int oend, int nstart, int nend) {
            }
        };
        sb.setSpan(watcher, 0, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        sb.setSpan(new Object(), 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("added start", 1, added[0]);
        assertEquals("added end", 2, added[1]);
    }

    public void testSpanWatcherRemoved() {
        final int[] removed = {-1, -1};
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        SpanWatcher watcher = new SpanWatcher() {
            public void onSpanAdded(Spannable text, Object what, int start, int end) {
            }
            public void onSpanRemoved(Spannable text, Object what, int start, int end) {
                removed[0] = start;
                removed[1] = end;
            }
            public void onSpanChanged(Spannable text, Object what,
                    int ostart, int oend, int nstart, int nend) {
            }
        };
        sb.setSpan(watcher, 0, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        Object span = new Object();
        sb.setSpan(span, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.removeSpan(span);
        assertEquals("removed start", 1, removed[0]);
        assertEquals("removed end", 2, removed[1]);
    }

    public void testSpanWatcherChanged() {
        final int[] changed = {-1, -1, -1, -1};
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        SpanWatcher watcher = new SpanWatcher() {
            public void onSpanAdded(Spannable text, Object what, int start, int end) {
            }
            public void onSpanRemoved(Spannable text, Object what, int start, int end) {
            }
            public void onSpanChanged(Spannable text, Object what,
                    int ostart, int oend, int nstart, int nend) {
                changed[0] = ostart;
                changed[1] = oend;
                changed[2] = nstart;
                changed[3] = nend;
            }
        };
        sb.setSpan(watcher, 0, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        Object span = new Object();
        sb.setSpan(span, 1, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(span, 1, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("old start", 1, changed[0]);
        assertEquals("old end", 2, changed[1]);
        assertEquals("new start", 1, changed[2]);
        assertEquals("new end", 3, changed[3]);
    }

    public void testTextWatcherNotifications() {
        final int[] before = {-1, -1, -1};
        final int[] on = {-1, -1, -1};
        final int[] afterCount = {0};
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        TextWatcher watcher = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                before[0] = start;
                before[1] = count;
                before[2] = after;
            }
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                on[0] = start;
                on[1] = before;
                on[2] = count;
            }
            public void afterTextChanged(Editable s) {
                afterCount[0]++;
            }
        };
        sb.setSpan(watcher, 0, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        sb.replace(1, 2, "XY");
        assertEquals("before start", 1, before[0]);
        assertEquals("before count", 1, before[1]);
        assertEquals("before after", 2, before[2]);
        assertEquals("on start", 1, on[0]);
        assertEquals("on before", 1, on[1]);
        assertEquals("on count", 2, on[2]);
        assertEquals("after count", 1, afterCount[0]);
    }

    public void testSetFilters() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        InputFilter[] filters = new InputFilter[0];
        sb.setFilters(filters);
        assertSame("filters", filters, sb.getFilters());
    }

    public void testGetFiltersDefaultEmpty() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertEquals("default filters", 0, sb.getFilters().length);
    }

    public void testSetFiltersNullThrows() {
        final SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        assertThrows("null filters", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                sb.setFilters(null);
            }
        });
    }

    public void testReplaceAppliesFilter() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.setFilters(new InputFilter[] {
                new InputFilter() {
                    public CharSequence filter(CharSequence source, int start, int end,
                            Spanned dest, int dstart, int dend) {
                        return "Z";
                    }
                }
        });
        sb.replace(0, 0, "A");
        assertEquals("filtered", "Z", sb.toString());
    }

    public void testSelectionAdjustedOnReplace() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Selection.setSelection(sb, 2, 4);
        sb.replace(1, 5, "XY");
        assertEquals("text", "aXYf", sb.toString());
        assertEquals("selection start", 1, Selection.getSelectionStart(sb));
        assertEquals("selection end", 2, Selection.getSelectionEnd(sb));
    }

    public void testAppendMultiplePieces() {
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append("a");
        sb.append("b");
        sb.append("c");
        assertEquals("pieces", "abc", sb.toString());
    }

    public void testInsertSpannedCopiesSpan() {
        SpannableStringBuilder sb = new SpannableStringBuilder("ad");
        SpannableString src = new SpannableString("bc");
        Object span = new Object();
        src.setSpan(span, 0, 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.insert(1, src);
        assertEquals("text", "abcd", sb.toString());
        assertEquals("span start", 1, sb.getSpanStart(span));
        assertEquals("span end", 3, sb.getSpanEnd(span));
    }

    public void testDeleteSpanAtBoundary() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        sb.setSpan(span, 2, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.delete(4, 5);
        assertEquals("start", 2, sb.getSpanStart(span));
        assertEquals("end", 4, sb.getSpanEnd(span));
    }

    public void testGetSpansAfterClearSpans() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        sb.setSpan(new Object(), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.clearSpans();
        assertEquals("cleared", 0, sb.getSpans(0, 3, Object.class).length);
    }

    public void testReplaceEmptyWithSpan() {
        SpannableStringBuilder sb = new SpannableStringBuilder("abc");
        SpannableString src = new SpannableString("");
        Object span = new Object();
        src.setSpan(span, 0, 0, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        sb.replace(1, 1, src);
        assertEquals("text", "abc", sb.toString());
        assertEquals("span start", 1, sb.getSpanStart(span));
        assertEquals("span end", 1, sb.getSpanEnd(span));
    }
}
