package com.jbr.selftest.tests;

import android.database.CharArrayBuffer;
import android.database.ContentObserver;
import android.database.Cursor;
import android.database.CursorWrapper;
import android.database.DataSetObserver;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;

import java.util.Arrays;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for android.database.CursorWrapper delegation, exercising every method
 * through a real SQLiteCursor over an in-memory SQLite database.
 */
public class SqliteCursorWrapperTests {

    private static final int ID = 0;
    private static final int NAME = 1;
    private static final int SCORE = 2;
    private static final int DATA = 3;
    private static final int N = 4;

    private static final String COLUMNS = "SELECT id, name, score, data, n FROM t";

    /** Owns a database and a CursorWrapper over a query on it. */
    private static final class Fixture {
        final SQLiteDatabase db;
        final Cursor raw;
        final CursorWrapper cursor;

        Fixture(boolean empty) {
            db = SQLiteDatabase.create(null);
            db.execSQL("CREATE TABLE t (id INTEGER PRIMARY KEY, name TEXT, score REAL, data BLOB, n INTEGER)");
            db.execSQL("INSERT INTO t VALUES (1, 'alpha', 1.5, x'0102', NULL)");
            db.execSQL("INSERT INTO t VALUES (2, 'beta', 2.5, x'0304', 42)");
            db.execSQL("INSERT INTO t VALUES (3, NULL, NULL, NULL, 7)");
            raw = db.rawQuery(empty ? COLUMNS + " WHERE id > 100" : COLUMNS + " ORDER BY id", null);
            cursor = new CursorWrapper(raw);
        }

        void close() {
            cursor.close();
            db.close();
        }
    }

    private static Fixture fixture() {
        return new Fixture(false);
    }

    private static Fixture emptyFixture() {
        return new Fixture(true);
    }

    // ----- wrapping -----

    public void testGetWrappedCursorReturnsWrappedInstance() {
        Fixture f = fixture();
        assertSame("getWrappedCursor returns the wrapped cursor", f.raw, f.cursor.getWrappedCursor());
        f.close();
    }

    public void testNestedWrapperReturnsInnerWrapper() {
        Fixture f = fixture();
        CursorWrapper outer = new CursorWrapper(f.cursor);
        assertSame("nested wrapper returns inner wrapper", f.cursor, outer.getWrappedCursor());
        outer.close();
        f.db.close();
    }

    // ----- count -----

    public void testGetCount() {
        Fixture f = fixture();
        assertEquals("getCount is 3 for three rows", 3, f.cursor.getCount());
        f.close();
    }

    public void testGetCountEmpty() {
        Fixture f = emptyFixture();
        assertEquals("getCount is 0 for empty result", 0, f.cursor.getCount());
        f.close();
    }

    // ----- positioning -----

    public void testMoveToFirst() {
        Fixture f = fixture();
        assertTrue("moveToFirst succeeds", f.cursor.moveToFirst());
        assertEquals("first row id", 1, f.cursor.getInt(ID));
        f.close();
    }

    public void testMoveToFirstEmpty() {
        Fixture f = emptyFixture();
        assertFalse("moveToFirst fails on empty result", f.cursor.moveToFirst());
        f.close();
    }

    public void testMoveToNext() {
        Fixture f = fixture();
        assertTrue("moveToNext from before-first succeeds", f.cursor.moveToNext());
        assertEquals("moveToNext lands on position 0", 0, f.cursor.getPosition());
        f.close();
    }

    public void testMoveToNextPastLast() {
        Fixture f = fixture();
        f.cursor.moveToLast();
        assertFalse("moveToNext past last fails", f.cursor.moveToNext());
        f.close();
    }

    public void testMoveToLast() {
        Fixture f = fixture();
        assertTrue("moveToLast succeeds", f.cursor.moveToLast());
        assertEquals("last row id", 3, f.cursor.getInt(ID));
        f.close();
    }

    public void testMoveToLastEmpty() {
        Fixture f = emptyFixture();
        assertFalse("moveToLast fails on empty result", f.cursor.moveToLast());
        f.close();
    }

    public void testMoveToPosition() {
        Fixture f = fixture();
        assertTrue("moveToPosition(1) succeeds", f.cursor.moveToPosition(1));
        assertEquals("second row id", 2, f.cursor.getInt(ID));
        assertEquals("position is 1", 1, f.cursor.getPosition());
        f.close();
    }

    public void testMoveToPositionPastEnd() {
        Fixture f = fixture();
        assertFalse("moveToPosition(count) fails", f.cursor.moveToPosition(3));
        f.close();
    }

    public void testMoveToPositionNegative() {
        Fixture f = fixture();
        assertFalse("moveToPosition(-1) fails", f.cursor.moveToPosition(-1));
        f.close();
    }

    public void testMoveToPositionEmpty() {
        Fixture f = emptyFixture();
        assertFalse("moveToPosition(0) fails on empty result", f.cursor.moveToPosition(0));
        f.close();
    }

    public void testMoveToPrevious() {
        Fixture f = fixture();
        f.cursor.moveToLast();
        assertTrue("moveToPrevious succeeds", f.cursor.moveToPrevious());
        assertEquals("previous row id", 2, f.cursor.getInt(ID));
        f.close();
    }

    public void testMoveForward() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertTrue("move(2) succeeds", f.cursor.move(2));
        assertEquals("move(2) reaches last row", 3, f.cursor.getInt(ID));
        f.close();
    }

    public void testMoveBackward() {
        Fixture f = fixture();
        f.cursor.moveToLast();
        assertTrue("move(-1) succeeds", f.cursor.move(-1));
        assertEquals("move(-1) reaches second row", 2, f.cursor.getInt(ID));
        f.close();
    }

    public void testMovePastEndFails() {
        Fixture f = fixture();
        f.cursor.moveToLast();
        assertFalse("move(1) past last fails", f.cursor.move(1));
        f.close();
    }

    public void testGetPositionInitiallyMinusOne() {
        Fixture f = fixture();
        assertEquals("initial position is -1", -1, f.cursor.getPosition());
        f.close();
    }

    public void testGetPositionAfterMoveToFirst() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("position after moveToFirst is 0", 0, f.cursor.getPosition());
        f.close();
    }

    public void testMoveToFirstTwiceIsIdempotent() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertTrue("second moveToFirst succeeds", f.cursor.moveToFirst());
        assertEquals("second moveToFirst stays at 0", 0, f.cursor.getPosition());
        f.close();
    }

    public void testMoveToLastThenMoveToFirst() {
        Fixture f = fixture();
        f.cursor.moveToLast();
        assertTrue("moveToFirst after moveToLast succeeds", f.cursor.moveToFirst());
        assertEquals("back at first row", 1, f.cursor.getInt(ID));
        f.close();
    }

    // ----- position predicates -----

    public void testIsFirst() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertTrue("isFirst at position 0", f.cursor.isFirst());
        f.close();
    }

    public void testIsLast() {
        Fixture f = fixture();
        f.cursor.moveToLast();
        assertTrue("isLast at last position", f.cursor.isLast());
        f.close();
    }

    public void testIsBeforeFirstInitially() {
        Fixture f = fixture();
        assertTrue("isBeforeFirst on fresh cursor", f.cursor.isBeforeFirst());
        f.close();
    }

    public void testIsBeforeFirstAfterNegativeMove() {
        Fixture f = fixture();
        f.cursor.moveToPosition(-1);
        assertTrue("isBeforeFirst after moveToPosition(-1)", f.cursor.isBeforeFirst());
        f.close();
    }

    public void testIsAfterLastAfterMovingPastEnd() {
        Fixture f = fixture();
        f.cursor.moveToLast();
        f.cursor.moveToNext();
        assertTrue("isAfterLast after failed moveToNext", f.cursor.isAfterLast());
        f.close();
    }

    // ----- columns -----

    public void testGetColumnCount() {
        Fixture f = fixture();
        assertEquals("getColumnCount is 5", 5, f.cursor.getColumnCount());
        f.close();
    }

    public void testGetColumnCountEmpty() {
        Fixture f = emptyFixture();
        assertEquals("getColumnCount is 5 even with no rows", 5, f.cursor.getColumnCount());
        f.close();
    }

    public void testGetColumnNames() {
        Fixture f = fixture();
        String[] names = f.cursor.getColumnNames();
        assertEquals("column name count", 5, names.length);
        assertEquals("first column name", "id", names[0]);
        assertEquals("last column name", "n", names[4]);
        f.close();
    }

    public void testGetColumnName() {
        Fixture f = fixture();
        assertEquals("getColumnName(2)", "score", f.cursor.getColumnName(2));
        f.close();
    }

    public void testGetColumnIndex() {
        Fixture f = fixture();
        assertEquals("getColumnIndex(data)", 3, f.cursor.getColumnIndex("data"));
        f.close();
    }

    public void testGetColumnIndexMissing() {
        Fixture f = fixture();
        assertEquals("getColumnIndex of unknown column is -1", -1, f.cursor.getColumnIndex("missing"));
        f.close();
    }

    public void testGetColumnIndexOrThrow() {
        Fixture f = fixture();
        assertEquals("getColumnIndexOrThrow(score)", 2, f.cursor.getColumnIndexOrThrow("score"));
        f.close();
    }

    public void testGetColumnIndexOrThrowMissing() {
        Fixture f = fixture();
        assertThrows("getColumnIndexOrThrow of unknown column",
                IllegalArgumentException.class,
                () -> f.cursor.getColumnIndexOrThrow("missing"));
        f.close();
    }

    // ----- typed getters -----

    public void testGetInt() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("getInt reads id", 1, f.cursor.getInt(ID));
        f.close();
    }

    public void testGetLong() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("getLong reads id", 1L, f.cursor.getLong(ID));
        f.close();
    }

    public void testGetShort() {
        Fixture f = fixture();
        f.cursor.moveToPosition(1);
        assertEquals("getShort reads n", 42, f.cursor.getShort(N));
        f.close();
    }

    public void testGetDoubleFromReal() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("getDouble reads score", 1.5, f.cursor.getDouble(SCORE), 0.0);
        f.close();
    }

    public void testGetDoubleFromInteger() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("getDouble converts id", 1.0, f.cursor.getDouble(ID), 0.0);
        f.close();
    }

    public void testGetFloat() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("getFloat reads score", 1.5, (double) f.cursor.getFloat(SCORE), 0.0001);
        f.close();
    }

    public void testGetString() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("getString reads name", "alpha", f.cursor.getString(NAME));
        f.close();
    }

    public void testGetStringNull() {
        Fixture f = fixture();
        f.cursor.moveToPosition(2);
        assertNull("getString of NULL column is null", f.cursor.getString(NAME));
        f.close();
    }

    public void testGetBlob() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertTrue("getBlob reads data bytes",
                Arrays.equals(new byte[] {1, 2}, f.cursor.getBlob(DATA)));
        f.close();
    }

    public void testGetBlobNull() {
        Fixture f = fixture();
        f.cursor.moveToPosition(2);
        assertNull("getBlob of NULL column is null", f.cursor.getBlob(DATA));
        f.close();
    }

    public void testGetTypeInteger() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("type of id is INTEGER", Cursor.FIELD_TYPE_INTEGER, f.cursor.getType(ID));
        f.close();
    }

    public void testGetTypeString() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("type of name is STRING", Cursor.FIELD_TYPE_STRING, f.cursor.getType(NAME));
        f.close();
    }

    public void testGetTypeFloat() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("type of score is FLOAT", Cursor.FIELD_TYPE_FLOAT, f.cursor.getType(SCORE));
        f.close();
    }

    public void testGetTypeBlob() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("type of data is BLOB", Cursor.FIELD_TYPE_BLOB, f.cursor.getType(DATA));
        f.close();
    }

    public void testGetTypeNull() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertEquals("type of NULL column is NULL", Cursor.FIELD_TYPE_NULL, f.cursor.getType(N));
        f.close();
    }

    public void testIsNull() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertTrue("isNull for NULL column", f.cursor.isNull(N));
        f.close();
    }

    public void testIsNotNull() {
        Fixture f = fixture();
        f.cursor.moveToFirst();
        assertFalse("isNull false for non-null column", f.cursor.isNull(NAME));
        f.close();
    }

    // ----- buffers and extras -----

    public void testCopyStringToBuffer() {
        Fixture f = fixture();
        CharArrayBuffer buffer = new CharArrayBuffer(8);
        f.cursor.moveToFirst();
        f.cursor.copyStringToBuffer(NAME, buffer);
        assertEquals("sizeCopied is length of name", 5, buffer.sizeCopied);
        assertEquals("buffer content", "alpha", new String(buffer.data, 0, buffer.sizeCopied));
        f.close();
    }

    public void testCopyStringToBufferNullSetsSizeCopiedZero() {
        Fixture f = fixture();
        CharArrayBuffer buffer = new CharArrayBuffer(8);
        f.cursor.moveToPosition(2);
        f.cursor.copyStringToBuffer(NAME, buffer);
        assertEquals("sizeCopied is 0 for NULL column", 0, buffer.sizeCopied);
        f.close();
    }

    public void testGetExtrasNeverNull() {
        Fixture f = fixture();
        assertNotNull("getExtras is never null", f.cursor.getExtras());
        f.close();
    }

    public void testGetNotificationUriNullByDefault() {
        Fixture f = fixture();
        assertNull("getNotificationUri is null without setNotificationUri",
                f.cursor.getNotificationUri());
        f.close();
    }

    // ----- observers -----

    public void testRegisterAndUnregisterDataSetObserver() {
        Fixture f = fixture();
        DataSetObserver observer = new DataSetObserver() { };
        f.cursor.registerDataSetObserver(observer);
        f.cursor.unregisterDataSetObserver(observer);
        f.close();
    }

    public void testRegisterAndUnregisterContentObserver() {
        Fixture f = fixture();
        ContentObserver observer = new ContentObserver(null) { };
        f.cursor.registerContentObserver(observer);
        f.cursor.unregisterContentObserver(observer);
        f.close();
    }

    // ----- misc -----

    public void testGetWantsAllOnMoveCallsDelegates() {
        Fixture f = fixture();
        assertEquals("wantsAllOnMoveCalls matches the wrapped cursor",
                f.raw.getWantsAllOnMoveCalls(), f.cursor.getWantsAllOnMoveCalls());
        f.close();
    }

    public void testRequerySeesInsertedRow() {
        Fixture f = fixture();
        f.db.execSQL("INSERT INTO t VALUES (4, 'delta', 4.5, NULL, 9)");
        assertTrue("requery succeeds", f.cursor.requery());
        assertEquals("requery sees the inserted row", 4, f.cursor.getCount());
        f.close();
    }

    public void testIsClosedInitiallyFalse() {
        Fixture f = fixture();
        assertFalse("isClosed false before close", f.cursor.isClosed());
        f.close();
    }

    public void testCloseSetsIsClosed() {
        Fixture f = fixture();
        f.cursor.close();
        assertTrue("isClosed true after close", f.cursor.isClosed());
        f.db.close();
    }

    public void testCloseClosesUnderlyingCursor() {
        Fixture f = fixture();
        f.cursor.close();
        assertTrue("wrapped cursor is closed too", f.raw.isClosed());
        f.db.close();
    }
}
