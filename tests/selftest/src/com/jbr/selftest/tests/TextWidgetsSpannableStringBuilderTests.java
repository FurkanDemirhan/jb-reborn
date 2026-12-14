package com.jbr.selftest.tests;

import android.text.Editable;
import android.text.InputFilter;
import android.text.NoCopySpan;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.SpanWatcher;
import android.text.Spanned;
import android.text.TextWatcher;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Behaviour tests for android.text.SpannableStringBuilder, matching the
 * documented Android 10 behaviour of its public API.
 */
public class TextWidgetsSpannableStringBuilderTests {

    public void testConstructorEmpty() {
        SpannableStringBuilder b = new SpannableStringBuilder();
        assertEquals("empty length", 0, b.length());
        assertEquals("empty text", "", b.toString());
    }

    public void testConstructorCopiesText() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        assertEquals("text copied", "hello", b.toString());
        assertEquals("length", 5, b.length());
    }

    public void testConstructorCopiesSpans() {
        SpannableString src = new SpannableString("hello");
        Object span = new Object();
        src.setSpan(span, 1, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        SpannableStringBuilder b = new SpannableStringBuilder(src);
        assertEquals("span start", 1, b.getSpanStart(span));
        assertEquals("span end", 3, b.getSpanEnd(span));
        assertEquals("span flags", Spanned.SPAN_INCLUSIVE_INCLUSIVE, b.getSpanFlags(span));
    }

    public void testConstructorSkipsNoCopySpan() {
        SpannableString src = new SpannableString("hello");
        NoCopyMarker marker = new NoCopyMarker();
        src.setSpan(marker, 0, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        SpannableStringBuilder b = new SpannableStringBuilder(src);
        assertEquals("NoCopySpan not copied", -1, b.getSpanStart(marker));
        assertEquals("no NoCopySpan in copy", 0, b.getSpans(0, 5, NoCopyMarker.class).length);
    }

    public void testConstructorSlice() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef", 2, 5);
        assertEquals("sliced text", "cde", b.toString());
    }

    public void testConstructorSliceClipsSpans() {
        SpannableString src = new SpannableString("abcdef");
        Object span = new Object();
        src.setSpan(span, 1, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        SpannableStringBuilder b = new SpannableStringBuilder(src, 2, 4);
        assertEquals("text", "cd", b.toString());
        assertEquals("clipped start", 0, b.getSpanStart(span));
        assertEquals("clipped end", 2, b.getSpanEnd(span));
    }

    public void testConstructorNegativeLengthThrows() {
        expectThrows("constructor end before start", StringIndexOutOfBoundsException.class,
                () -> new SpannableStringBuilder("abc", 2, 1));
    }

    public void testValueOfReturnsSameInstance() {
        SpannableStringBuilder b = new SpannableStringBuilder("x");
        assertSame("valueOf returns same builder", b, SpannableStringBuilder.valueOf(b));
    }

    public void testValueOfWrapsOtherCharSequence() {
        SpannableStringBuilder b = SpannableStringBuilder.valueOf("abc");
        assertEquals("wrapped text", "abc", b.toString());
        assertEquals("wrapped length", 3, b.length());
    }

    public void testCharAt() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        assertEquals("charAt 0", 'a', b.charAt(0));
        assertEquals("charAt 2", 'c', b.charAt(2));
    }

    public void testCharAtAfterInsert() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        b.insert(1, "XY");
        assertEquals("text", "aXYbc", b.toString());
        assertEquals("charAt 0", 'a', b.charAt(0));
        assertEquals("charAt 3", 'b', b.charAt(3));
        assertEquals("charAt 4", 'c', b.charAt(4));
    }

    public void testCharAtNegativeThrows() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        expectThrows("charAt(-1)", IndexOutOfBoundsException.class, () -> b.charAt(-1));
    }

    public void testCharAtPastEndThrows() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        expectThrows("charAt(length)", IndexOutOfBoundsException.class, () -> b.charAt(3));
    }

    public void testLengthAfterEdits() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        b.append("de");
        assertEquals("after append", 5, b.length());
        b.delete(1, 3);
        assertEquals("after delete", 3, b.length());
        b.replace(0, 3, "wxyz");
        assertEquals("after replace", 4, b.length());
    }

    public void testAppendReturnsThis() {
        SpannableStringBuilder b = new SpannableStringBuilder("a");
        assertSame("append returns this", b, b.append("b"));
        assertEquals("text", "ab", b.toString());
    }

    public void testAppendChar() {
        SpannableStringBuilder b = new SpannableStringBuilder("a");
        assertSame("append char returns this", b, b.append('b'));
        assertEquals("text", "ab", b.toString());
    }

    public void testAppendRange() {
        SpannableStringBuilder b = new SpannableStringBuilder("ab");
        b.append("cdef", 2, 4);
        assertEquals("range appended", "abef", b.toString());
    }

    public void testAppendWithSpan() {
        SpannableStringBuilder b = new SpannableStringBuilder("ab");
        Object span = new Object();
        b.append("cd", span, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("text", "abcd", b.toString());
        assertEquals("span start", 2, b.getSpanStart(span));
        assertEquals("span end", 4, b.getSpanEnd(span));
    }

    public void testInsert() {
        SpannableStringBuilder b = new SpannableStringBuilder("ad");
        assertSame("insert returns this", b, b.insert(1, "bc"));
        assertEquals("text", "abcd", b.toString());
    }

    public void testInsertRange() {
        SpannableStringBuilder b = new SpannableStringBuilder("ad");
        b.insert(1, "xbcy", 1, 3);
        assertEquals("range inserted", "abcd", b.toString());
    }

    public void testInsertAtEnd() {
        SpannableStringBuilder b = new SpannableStringBuilder("ab");
        b.insert(2, "cd");
        assertEquals("insert at length appends", "abcd", b.toString());
    }

    public void testDelete() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcd");
        assertSame("delete returns this", b, b.delete(1, 3));
        assertEquals("text", "ad", b.toString());
    }

    public void testDeleteAll() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        b.delete(0, 3);
        assertEquals("empty text", "", b.toString());
        assertEquals("zero length", 0, b.length());
    }

    public void testClear() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        b.clear();
        assertEquals("text cleared", "", b.toString());
        assertEquals("length cleared", 0, b.length());
    }

    public void testClearSpans() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        Object span = new Object();
        b.setSpan(span, 0, 2, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.clearSpans();
        assertEquals("text kept", "abc", b.toString());
        assertEquals("span removed", -1, b.getSpanStart(span));
    }

    public void testReplace() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        assertSame("replace returns this", b, b.replace(1, 2, "XY"));
        assertEquals("text", "aXYc", b.toString());
    }

    public void testReplaceWithSpannedAddsSpans() {
        SpannableStringBuilder b = new SpannableStringBuilder("ab");
        SpannableString src = new SpannableString("cd");
        Object span = new Object();
        src.setSpan(span, 0, 2, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.replace(1, 2, src);
        assertEquals("text", "acd", b.toString());
        assertEquals("span start", 1, b.getSpanStart(span));
        assertEquals("span end", 3, b.getSpanEnd(span));
    }

    public void testReplaceEndBeforeStartThrows() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        expectThrows("replace end before start", IndexOutOfBoundsException.class,
                () -> b.replace(2, 1, "x"));
    }

    public void testReplaceBeyondLengthThrows() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        expectThrows("replace beyond length", IndexOutOfBoundsException.class,
                () -> b.replace(0, 4, "x"));
    }

    public void testSetSpanAndGetSpan() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object span = new Object();
        b.setSpan(span, 1, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("start", 1, b.getSpanStart(span));
        assertEquals("end", 4, b.getSpanEnd(span));
        assertEquals("flags", Spanned.SPAN_INCLUSIVE_INCLUSIVE, b.getSpanFlags(span));
    }

    public void testSetSpanUpdatesExisting() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object span = new Object();
        b.setSpan(span, 1, 2, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.setSpan(span, 3, 5, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("updated start", 3, b.getSpanStart(span));
        assertEquals("updated end", 5, b.getSpanEnd(span));
        assertEquals("updated flags", Spanned.SPAN_EXCLUSIVE_EXCLUSIVE, b.getSpanFlags(span));
        assertEquals("single span kept", 1, b.getSpans(0, 5, Object.class).length);
    }

    public void testSetSpanFlagsPreserved() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object span = new Object();
        b.setSpan(span, 1, 3, Spanned.SPAN_POINT_POINT);
        assertEquals("point flags", Spanned.SPAN_POINT_POINT, b.getSpanFlags(span));
    }

    public void testRemoveSpan() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object span = new Object();
        b.setSpan(span, 1, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.removeSpan(span);
        assertEquals("start after removal", -1, b.getSpanStart(span));
        assertEquals("end after removal", -1, b.getSpanEnd(span));
        assertEquals("flags after removal", 0, b.getSpanFlags(span));
    }

    public void testRemoveUnknownSpanIsNoOp() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        b.removeSpan(new Object());
        assertEquals("text unchanged", "abc", b.toString());
    }

    public void testUnknownSpanAccessors() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        Object unknown = new Object();
        assertEquals("unknown start", -1, b.getSpanStart(unknown));
        assertEquals("unknown end", -1, b.getSpanEnd(unknown));
        assertEquals("unknown flags", 0, b.getSpanFlags(unknown));
    }

    public void testSetSpanOutOfRangeThrows() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        expectThrows("setSpan beyond length", IndexOutOfBoundsException.class,
                () -> b.setSpan(new Object(), 0, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE));
    }

    public void testSetSpanZeroLengthExclusiveExclusiveIgnored() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        Object span = new Object();
        b.setSpan(span, 1, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        assertEquals("zero-length EXCLUSIVE_EXCLUSIVE ignored", -1, b.getSpanStart(span));
    }

    public void testSetSpanZeroLengthPointAllowed() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        Object span = new Object();
        b.setSpan(span, 1, 1, Spanned.SPAN_POINT_POINT);
        assertEquals("point span start", 1, b.getSpanStart(span));
        assertEquals("point span end", 1, b.getSpanEnd(span));
    }

    public void testSetSpanParagraphStartNotAtBoundaryThrows() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        expectThrows("paragraph start mid-word", RuntimeException.class,
                () -> b.setSpan(new Object(), 1, 3, Spanned.SPAN_PARAGRAPH));
    }

    public void testSetSpanParagraphEndNotAtBoundaryThrows() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        expectThrows("paragraph end mid-word", RuntimeException.class,
                () -> b.setSpan(new Object(), 0, 2, Spanned.SPAN_PARAGRAPH));
    }

    public void testSetSpanParagraphAtNewlineBoundary() {
        SpannableStringBuilder b = new SpannableStringBuilder("a\nb");
        Object span = new Object();
        b.setSpan(span, 0, 2, Spanned.SPAN_PARAGRAPH);
        assertEquals("paragraph start", 0, b.getSpanStart(span));
        assertEquals("paragraph end", 2, b.getSpanEnd(span));
    }

    public void testGetSpansByType() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        String stringSpan = "tag";
        Object objectSpan = new Object();
        b.setSpan(stringSpan, 0, 2, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.setSpan(objectSpan, 1, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        String[] found = b.getSpans(0, 5, String.class);
        assertEquals("one String span", 1, found.length);
        assertSame("the String span", stringSpan, found[0]);
        assertEquals("both spans", 2, b.getSpans(0, 5, Object.class).length);
    }

    public void testGetSpansOverlapBoundaries() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        b.setSpan(span, 2, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("touching query end excluded", 0, b.getSpans(0, 2, Object.class).length);
        assertEquals("touching query start excluded", 0, b.getSpans(4, 6, Object.class).length);
        assertEquals("exact range included", 1, b.getSpans(2, 4, Object.class).length);
        assertEquals("overlapping range included", 1, b.getSpans(1, 3, Object.class).length);
    }

    public void testGetSpansPointQuery() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        b.setSpan(new Object(), 2, 2, Spanned.SPAN_POINT_POINT);
        b.setSpan(new Object(), 1, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("zero-length and covering spans found", 2, b.getSpans(2, 2, Object.class).length);
    }

    public void testGetSpansPriorityOrder() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object low = new Object();
        Object high = new Object();
        b.setSpan(low, 0, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE | (1 << Spanned.SPAN_PRIORITY_SHIFT));
        b.setSpan(high, 0, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE | (2 << Spanned.SPAN_PRIORITY_SHIFT));
        Object[] found = b.getSpans(0, 5, Object.class);
        assertEquals("two spans", 2, found.length);
        assertSame("highest priority first", high, found[0]);
        assertSame("lower priority second", low, found[1]);
    }

    public void testGetSpansEmpty() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        assertEquals("no spans", 0, b.getSpans(0, 3, Object.class).length);
    }

    public void testNextSpanTransition() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        b.setSpan(new Object(), 1, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.setSpan(new Object(), 4, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("first transition", 1, b.nextSpanTransition(0, 6, Object.class));
        assertEquals("span end transition", 3, b.nextSpanTransition(1, 6, Object.class));
        assertEquals("second span start", 4, b.nextSpanTransition(3, 6, Object.class));
        assertEquals("second span end", 5, b.nextSpanTransition(4, 6, Object.class));
        assertEquals("limit when no more", 6, b.nextSpanTransition(5, 6, Object.class));
    }

    public void testNextSpanTransitionNoSpans() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        assertEquals("limit returned", 6, b.nextSpanTransition(0, 6, Object.class));
        assertEquals("limit returned from middle", 4, b.nextSpanTransition(2, 4, Object.class));
    }

    public void testNextSpanTransitionNullKind() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        b.setSpan(new Object(), 2, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("null kind matches all spans", 2, b.nextSpanTransition(0, 6, null));
    }

    public void testSubSequenceText() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        CharSequence sub = b.subSequence(1, 4);
        assertEquals("sub text", "bcd", sub.toString());
        assertEquals("sub length", 3, sub.length());
    }

    public void testSubSequenceSpansClipped() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        b.setSpan(span, 1, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        Spanned sub = (Spanned) b.subSequence(2, 4);
        assertEquals("sub text", "cd", sub.toString());
        assertEquals("clipped start", 0, sub.getSpanStart(span));
        assertEquals("clipped end", 2, sub.getSpanEnd(span));
    }

    public void testSubSequenceDoesNotAffectOriginal() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        b.subSequence(0, 2).toString();
        assertEquals("original unchanged", "abcdef", b.toString());
    }

    public void testGetChars() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        b.insert(3, "XY");
        char[] dest = new char[6];
        b.getChars(1, 5, dest, 0);
        assertEquals("chars copied across the gap", "bcXY", new String(dest, 0, 4));
    }

    public void testGetCharsRangeThrows() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        char[] dest = new char[8];
        expectThrows("getChars beyond length", IndexOutOfBoundsException.class,
                () -> b.getChars(0, 4, dest, 0));
    }

    public void testToStringAfterEdits() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        b.append("def");
        b.delete(1, 2);
        b.insert(2, "Z");
        assertEquals("edited text", "acZdef", b.toString());
    }

    public void testInsertBeforeSpanShiftsSpan() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object span = new Object();
        b.setSpan(span, 2, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.insert(0, "XY");
        assertEquals("shifted start", 4, b.getSpanStart(span));
        assertEquals("shifted end", 6, b.getSpanEnd(span));
    }

    public void testInsertInsideSpanExtendsEnd() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object span = new Object();
        b.setSpan(span, 1, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.insert(2, "XX");
        assertEquals("start unchanged", 1, b.getSpanStart(span));
        assertEquals("end extended", 6, b.getSpanEnd(span));
    }

    public void testInsertAfterSpanKeepsSpan() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object span = new Object();
        b.setSpan(span, 1, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.insert(4, "XX");
        assertEquals("start unchanged", 1, b.getSpanStart(span));
        assertEquals("end unchanged", 3, b.getSpanEnd(span));
    }

    public void testDeleteBeforeSpanShiftsSpan() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object span = new Object();
        b.setSpan(span, 2, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.delete(0, 1);
        assertEquals("shifted start", 1, b.getSpanStart(span));
        assertEquals("shifted end", 3, b.getSpanEnd(span));
    }

    public void testDeleteInsideSpanShrinksSpan() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object span = new Object();
        b.setSpan(span, 1, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.delete(2, 3);
        assertEquals("start unchanged", 1, b.getSpanStart(span));
        assertEquals("end shrunk", 3, b.getSpanEnd(span));
    }

    public void testDeleteCoveringExclusiveSpanRemovesIt() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        Object span = new Object();
        b.setSpan(span, 1, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.delete(0, 5);
        assertEquals("span removed", -1, b.getSpanStart(span));
    }

    public void testReplaceBeforeSpanShiftsSpan() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        b.setSpan(span, 4, 6, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.replace(0, 2, "X");
        assertEquals("shifted start", 3, b.getSpanStart(span));
        assertEquals("shifted end", 5, b.getSpanEnd(span));
    }

    public void testReplaceAfterSpanKeepsSpan() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        Object span = new Object();
        b.setSpan(span, 0, 2, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.replace(3, 5, "XY");
        assertEquals("start unchanged", 0, b.getSpanStart(span));
        assertEquals("end unchanged", 2, b.getSpanEnd(span));
    }

    public void testTextWatcherNotifiedOnAppend() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        RecordingTextWatcher watcher = new RecordingTextWatcher();
        b.setSpan(watcher, 0, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.append("d");
        assertEquals("beforeTextChanged count", 1, watcher.beforeCount);
        assertEquals("onTextChanged count", 1, watcher.changedCount);
        assertEquals("afterTextChanged count", 1, watcher.afterCount);
        assertEquals("change start", 3, watcher.lastStart);
        assertEquals("removed before", 0, watcher.lastBefore);
        assertEquals("inserted count", 1, watcher.lastAfter);
    }

    public void testTextWatcherNotifiedOnReplace() {
        SpannableStringBuilder b = new SpannableStringBuilder("abcdef");
        RecordingTextWatcher watcher = new RecordingTextWatcher();
        b.setSpan(watcher, 0, 6, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.replace(1, 4, "XY");
        assertEquals("before count", 1, watcher.beforeCount);
        assertEquals("changed count", 1, watcher.changedCount);
        assertEquals("after count", 1, watcher.afterCount);
        assertEquals("start", 1, watcher.lastStart);
        assertEquals("removed", 3, watcher.lastBefore);
        assertEquals("added", 2, watcher.lastAfter);
        assertEquals("text", "aXYef", b.toString());
    }

    public void testTextWatcherNotNotifiedOnNoOpReplace() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        RecordingTextWatcher watcher = new RecordingTextWatcher();
        b.setSpan(watcher, 0, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.replace(1, 1, "", 0, 0);
        assertEquals("no beforeTextChanged", 0, watcher.beforeCount);
        assertEquals("no onTextChanged", 0, watcher.changedCount);
        assertEquals("no afterTextChanged", 0, watcher.afterCount);
    }

    public void testTextWatcherAfterTextChangedSeesNewText() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        RecordingTextWatcher watcher = new RecordingTextWatcher();
        b.setSpan(watcher, 0, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        b.append("d");
        assertEquals("afterTextChanged text", "abcd", watcher.lastText);
    }

    public void testSpanWatcherNotifiedOnAddAndChange() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        RecordingWatcher watcher = new RecordingWatcher();
        b.setSpan(watcher, 0, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        watcher.reset();
        Object span = new Object();
        b.setSpan(span, 1, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("onSpanAdded count", 1, watcher.addedCount);
        assertSame("added span", span, watcher.lastAdded);
        assertEquals("added start", 1, watcher.lastAddedStart);
        assertEquals("added end", 3, watcher.lastAddedEnd);
        b.setSpan(span, 2, 4, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("onSpanChanged count", 1, watcher.changedCount);
        assertEquals("old start", 1, watcher.lastOldStart);
        assertEquals("old end", 3, watcher.lastOldEnd);
        assertEquals("new start", 2, watcher.lastNewStart);
        assertEquals("new end", 4, watcher.lastNewEnd);
    }

    public void testSpanWatcherNotifiedOnRemove() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        RecordingWatcher watcher = new RecordingWatcher();
        b.setSpan(watcher, 0, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        Object span = new Object();
        b.setSpan(span, 1, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        watcher.reset();
        b.removeSpan(span);
        assertEquals("onSpanRemoved count", 1, watcher.removedCount);
        assertSame("removed span", span, watcher.lastRemoved);
        assertEquals("removed start", 1, watcher.lastRemovedStart);
        assertEquals("removed end", 3, watcher.lastRemovedEnd);
    }

    public void testSpanWatcherOutsideRangeNotNotified() {
        SpannableStringBuilder b = new SpannableStringBuilder("hello");
        RecordingWatcher watcher = new RecordingWatcher();
        b.setSpan(watcher, 0, 3, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        watcher.reset();
        b.setSpan(new Object(), 4, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE);
        assertEquals("no onSpanAdded outside watcher range", 0, watcher.addedCount);
    }

    public void testGetFiltersInitiallyEmpty() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        assertEquals("no filters by default", 0, b.getFilters().length);
    }

    public void testSetFiltersNullThrows() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        expectThrows("null filters", IllegalArgumentException.class, () -> b.setFilters(null));
    }

    public void testFilterAppliedOnAppend() {
        SpannableStringBuilder b = new SpannableStringBuilder();
        b.setFilters(new InputFilter[] { new UpperCaseFilter() });
        b.append("abc");
        assertEquals("filter uppercased text", "ABC", b.toString());
    }

    public void testFilterReceivesReplaceRange() {
        SpannableStringBuilder b = new SpannableStringBuilder("abc");
        RecordingFilter filter = new RecordingFilter();
        b.setFilters(new InputFilter[] { filter });
        b.replace(1, 2, "XY");
        assertEquals("filter dest start", 1, filter.lastDstart);
        assertEquals("filter dest end", 2, filter.lastDend);
        assertEquals("filter source", "XY", filter.lastSource);
        assertEquals("text replaced", "aXYc", b.toString());
    }

    public void testNullFilterLeavesTextUnchanged() {
        SpannableStringBuilder b = new SpannableStringBuilder();
        b.setFilters(new InputFilter[] { new NullFilter() });
        b.append("abc");
        assertEquals("null filter result keeps source", "abc", b.toString());
    }

    private static void expectThrows(String msg, Class<? extends Throwable> expected, Runnable body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return;
            }
            fail(msg + ": wrong exception " + t.getClass().getName());
        }
        fail(msg + ": no exception thrown");
    }

    static class NoCopyMarker implements NoCopySpan {
    }

    static class RecordingTextWatcher implements TextWatcher {
        int beforeCount;
        int changedCount;
        int afterCount;
        int lastStart = -1;
        int lastBefore = -1;
        int lastAfter = -1;
        String lastText;

        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            beforeCount++;
            lastStart = start;
            lastBefore = count;
            lastAfter = after;
        }

        public void onTextChanged(CharSequence s, int start, int before, int count) {
            changedCount++;
        }

        public void afterTextChanged(Editable s) {
            afterCount++;
            lastText = s.toString();
        }
    }

    static class RecordingWatcher implements SpanWatcher {
        int addedCount;
        int removedCount;
        int changedCount;
        Object lastAdded;
        Object lastRemoved;
        int lastAddedStart = -1;
        int lastAddedEnd = -1;
        int lastRemovedStart = -1;
        int lastRemovedEnd = -1;
        int lastOldStart = -1;
        int lastOldEnd = -1;
        int lastNewStart = -1;
        int lastNewEnd = -1;

        public void onSpanAdded(Spannable text, Object what, int start, int end) {
            addedCount++;
            lastAdded = what;
            lastAddedStart = start;
            lastAddedEnd = end;
        }

        public void onSpanRemoved(Spannable text, Object what, int start, int end) {
            removedCount++;
            lastRemoved = what;
            lastRemovedStart = start;
            lastRemovedEnd = end;
        }

        public void onSpanChanged(Spannable text, Object what, int ostart, int oend, int nstart,
                int nend) {
            changedCount++;
            lastOldStart = ostart;
            lastOldEnd = oend;
            lastNewStart = nstart;
            lastNewEnd = nend;
        }

        void reset() {
            addedCount = 0;
            removedCount = 0;
            changedCount = 0;
            lastAdded = null;
            lastRemoved = null;
            lastAddedStart = -1;
            lastAddedEnd = -1;
            lastRemovedStart = -1;
            lastRemovedEnd = -1;
            lastOldStart = -1;
            lastOldEnd = -1;
            lastNewStart = -1;
            lastNewEnd = -1;
        }
    }

    static class UpperCaseFilter implements InputFilter {
        public CharSequence filter(CharSequence source, int start, int end, Spanned dest,
                int dstart, int dend) {
            return source.subSequence(start, end).toString().toUpperCase();
        }
    }

    static class RecordingFilter implements InputFilter {
        int lastDstart = -1;
        int lastDend = -1;
        String lastSource;

        public CharSequence filter(CharSequence source, int start, int end, Spanned dest,
                int dstart, int dend) {
            lastDstart = dstart;
            lastDend = dend;
            lastSource = source.subSequence(start, end).toString();
            return null;
        }
    }

    static class NullFilter implements InputFilter {
        public CharSequence filter(CharSequence source, int start, int end, Spanned dest,
                int dstart, int dend) {
            return null;
        }
    }
}
