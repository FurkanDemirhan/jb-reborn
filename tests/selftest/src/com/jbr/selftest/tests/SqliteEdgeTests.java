package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.CursorWrapper;
import android.database.DatabaseUtils;
import android.database.MatrixCursor;
import android.database.MergeCursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteCursorDriver;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteQuery;
import android.database.sqlite.SQLiteQueryBuilder;
import android.database.sqlite.SQLiteStatement;
import android.os.Bundle;
import android.os.Parcel;

import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Edge cases for android.database + android.database.sqlite.
 * Every test opens its own private in-memory database, so tests are independent.
 */
public class SqliteEdgeTests {

    private static SQLiteDatabase open() {
        return SQLiteDatabase.create(null);
    }

    private static void createTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE t (a INTEGER, b TEXT)");
    }

    private static long count(SQLiteDatabase db, String table) {
        SQLiteStatement st = db.compileStatement("SELECT count(*) FROM " + table);
        try {
            return st.simpleQueryForLong();
        } finally {
            st.close();
        }
    }

    private static long scalarLong(SQLiteDatabase db, String sql) {
        SQLiteStatement st = db.compileStatement(sql);
        try {
            return st.simpleQueryForLong();
        } finally {
            st.close();
        }
    }

    private static Map<String, String> map(String... pairs) {
        Map<String, String> m = new HashMap<String, String>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            m.put(pairs[i], pairs[i + 1]);
        }
        return m;
    }

    // ---------------------------------------------------------------
    // SQLiteDatabase: creation, execSQL, insert, update, delete, query
    // ---------------------------------------------------------------

    public void testCreateReturnsOpenWritableDatabase() {
        SQLiteDatabase db = open();
        try {
            assertTrue("create(null) is open", db.isOpen());
            assertFalse("create(null) is writable", db.isReadOnly());
        } finally {
            db.close();
        }
        assertFalse("closed database is not open", db.isOpen());
    }

    public void testExecSQLCreatesTableAndInsert() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'one')");
            assertEquals("one row after insert", 1L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testExecSQLWithBindArgsBindsIntegerAndString() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (?, ?)",
                    new Object[] { Integer.valueOf(7), "seven" });
            Cursor c = db.rawQuery("SELECT a, b FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertEquals("bound integer", 7L, c.getLong(0));
                assertEquals("bound string", "seven", c.getString(1));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testExecSQLWithBindArgsBindsDoubleAndNull() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (?, ?)",
                    new Object[] { Double.valueOf(1.5), null });
            Cursor c = db.rawQuery("SELECT a, b FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertEquals("bound double", 1.5, c.getDouble(0), 1e-9);
                assertTrue("bound null", c.isNull(1));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testExecSQLWithBindArgsBindsBooleanAsLong() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (?)", new Object[] { Boolean.TRUE });
            db.execSQL("INSERT INTO t (a) VALUES (?)", new Object[] { Boolean.FALSE });
            Cursor c = db.rawQuery("SELECT a FROM t ORDER BY a DESC", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertEquals("true bound as 1", 1L, c.getLong(0));
                assertTrue("second row", c.moveToNext());
                assertEquals("false bound as 0", 0L, c.getLong(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testExecSQLWithBindArgsBindsBlob() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            byte[] data = new byte[] { 1, 2, 3 };
            db.execSQL("INSERT INTO t (b) VALUES (?)", new Object[] { data });
            Cursor c = db.rawQuery("SELECT b FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertTrue("blob round trip", Arrays.equals(data, c.getBlob(0)));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testRawQueryWithSelectionArgs() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (b) VALUES ('bob')");
            db.execSQL("INSERT INTO t (b) VALUES ('alice')");
            Cursor c = db.rawQuery("SELECT b FROM t WHERE b = ?", new String[] { "bob" });
            try {
                assertEquals("one matching row", 1L, (long) c.getCount());
                assertTrue("row present", c.moveToFirst());
                assertEquals("matching value", "bob", c.getString(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testInsertReturnsRowId() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            ContentValues cv = new ContentValues();
            cv.put("b", "x");
            long first = db.insert("t", null, cv);
            long second = db.insert("t", null, cv);
            assertTrue("first row id positive", first > 0);
            assertEquals("row ids are consecutive", first + 1, second);
        } finally {
            db.close();
        }
    }

    public void testInsertEmptyValuesUsesNullColumnHack() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            long id = db.insert("t", "a", new ContentValues());
            assertTrue("row inserted", id > 0);
            Cursor c = db.rawQuery("SELECT a FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertTrue("null column", c.isNull(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testInsertDuplicateUniqueReturnsMinusOne() {
        SQLiteDatabase db = open();
        try {
            db.execSQL("CREATE TABLE u (a INTEGER UNIQUE)");
            ContentValues cv = new ContentValues();
            cv.put("a", 1);
            assertTrue("first insert ok", db.insert("u", null, cv) > 0);
            assertEquals("duplicate insert returns -1", -1L, db.insert("u", null, cv));
        } finally {
            db.close();
        }
    }

    public void testInsertOrThrowThrowsOnUniqueConflict() {
        final SQLiteDatabase db = open();
        try {
            db.execSQL("CREATE TABLE u (a INTEGER UNIQUE)");
            final ContentValues cv = new ContentValues();
            cv.put("a", 1);
            db.insertOrThrow("u", null, cv);
            assertThrows("insertOrThrow on duplicate", SQLiteConstraintException.class,
                    new Block() {
                        public void run() throws Throwable {
                            db.insertOrThrow("u", null, cv);
                        }
                    });
        } finally {
            db.close();
        }
    }

    public void testUpdateReturnsAffectedCountAndChangesValue() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'x')");
            ContentValues cv = new ContentValues();
            cv.put("b", "y");
            int n = db.update("t", cv, "b = ?", new String[] { "x" });
            assertEquals("one row updated", 1L, (long) n);
            Cursor c = db.rawQuery("SELECT b FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertEquals("updated value", "y", c.getString(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testUpdateWithoutMatchReturnsZero() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            ContentValues cv = new ContentValues();
            cv.put("a", 9);
            assertEquals("no rows updated", 0L, (long) db.update("t", cv, "a = 99", null));
        } finally {
            db.close();
        }
    }

    public void testDeleteReturnsAffectedCount() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'x')");
            db.execSQL("INSERT INTO t (a, b) VALUES (2, 'y')");
            int n = db.delete("t", "b = ?", new String[] { "x" });
            assertEquals("one row deleted", 1L, (long) n);
            assertEquals("one row remains", 1L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testDeleteWithNullWhereDeletesAll() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            db.execSQL("INSERT INTO t (a) VALUES (2)");
            assertEquals("both rows deleted", 2L, (long) db.delete("t", null, null));
            assertEquals("table empty", 0L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testQueryProjectionAndColumnNames() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'x')");
            Cursor c = db.query("t", new String[] { "b", "a" }, null, null, null, null, null);
            try {
                assertEquals("projected column count", 2L, (long) c.getColumnCount());
                assertEquals("first projected name", "b", c.getColumnName(0));
                assertEquals("second projected name", "a", c.getColumnName(1));
                assertEquals("column index", 1L, (long) c.getColumnIndex("a"));
                assertEquals("missing column index", -1L, (long) c.getColumnIndex("zz"));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryOrderByAndLimit() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            db.execSQL("INSERT INTO t (a) VALUES (2)");
            db.execSQL("INSERT INTO t (a) VALUES (3)");
            Cursor c = db.query("t", new String[] { "a" }, null, null, null, null, "a DESC", "2");
            try {
                assertEquals("limited rows", 2L, (long) c.getCount());
                assertTrue("row present", c.moveToFirst());
                assertEquals("descending first", 3L, c.getLong(0));
                assertTrue("second row", c.moveToNext());
                assertEquals("descending second", 2L, c.getLong(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryDistinctCollapsesDuplicates() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            db.execSQL("INSERT INTO t (a) VALUES (2)");
            Cursor c = db.query(true, "t", new String[] { "a" }, null, null, null, null, "a", null);
            try {
                assertEquals("distinct rows", 2L, (long) c.getCount());
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryGroupByAndHaving() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'x')");
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'x')");
            db.execSQL("INSERT INTO t (a, b) VALUES (2, 'y')");
            Cursor c = db.query("t", new String[] { "b", "count(*)" }, null, null, "b",
                    "count(*) > 1", null);
            try {
                assertEquals("one group survives", 1L, (long) c.getCount());
                assertTrue("group present", c.moveToFirst());
                assertEquals("group key", "x", c.getString(0));
                assertEquals("group size", 2L, c.getLong(1));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryEmptyResultCursor() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            Cursor c = db.query("t", null, null, null, null, null, null);
            try {
                assertEquals("empty count", 0L, (long) c.getCount());
                assertTrue("before first", c.isBeforeFirst());
                assertFalse("move to first fails", c.moveToFirst());
                assertEquals("position after failed moveToFirst == count", 0L, (long) c.getPosition());
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testCursorNavigationPositions() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            db.execSQL("INSERT INTO t (a) VALUES (2)");
            Cursor c = db.rawQuery("SELECT a FROM t ORDER BY a", null);
            try {
                assertTrue("move first", c.moveToFirst());
                assertTrue("is first", c.isFirst());
                assertEquals("position 0", 0L, (long) c.getPosition());
                assertTrue("move next", c.moveToNext());
                assertTrue("is last", c.isLast());
                assertFalse("move next past end", c.moveToNext());
                assertTrue("after last", c.isAfterLast());
                assertTrue("move to position 0", c.moveToPosition(0));
                assertEquals("value at 0", 1L, c.getLong(0));
                assertTrue("move to last", c.moveToLast());
                assertEquals("value at last", 2L, c.getLong(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testGetColumnIndexOrThrowForUnknownColumnThrows() {
        final MatrixCursor mc = new MatrixCursor(new String[] { "a" });
        assertThrows("unknown column", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                mc.getColumnIndexOrThrow("zz");
            }
        });
    }

    // ---------------------------------------------------------------
    // Cursor value conversion and types
    // ---------------------------------------------------------------

    public void testGetTypeForExpressionColumns() {
        SQLiteDatabase db = open();
        try {
            Cursor c = db.rawQuery("SELECT 1, 'x', 1.5, NULL, x'0102'", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertEquals("integer type", (long) Cursor.FIELD_TYPE_INTEGER, (long) c.getType(0));
                assertEquals("string type", (long) Cursor.FIELD_TYPE_STRING, (long) c.getType(1));
                assertEquals("float type", (long) Cursor.FIELD_TYPE_FLOAT, (long) c.getType(2));
                assertEquals("null type", (long) Cursor.FIELD_TYPE_NULL, (long) c.getType(3));
                assertEquals("blob type", (long) Cursor.FIELD_TYPE_BLOB, (long) c.getType(4));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testGetTypeVariesPerRow() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            db.execSQL("INSERT INTO t (a) VALUES (NULL)");
            Cursor c = db.rawQuery("SELECT a FROM t ORDER BY a", null);
            try {
                assertTrue("first row", c.moveToFirst());
                assertEquals("null row first", (long) Cursor.FIELD_TYPE_NULL, (long) c.getType(0));
                assertTrue("second row", c.moveToNext());
                assertEquals("integer row second", (long) Cursor.FIELD_TYPE_INTEGER,
                        (long) c.getType(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testIsNullPerColumn() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, NULL)");
            Cursor c = db.rawQuery("SELECT a, b FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertFalse("non null column", c.isNull(0));
                assertTrue("null column", c.isNull(1));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testGetStringOnIntegerColumnReturnsText() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (42)");
            Cursor c = db.rawQuery("SELECT a FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertEquals("integer as text", "42", c.getString(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testGetShortAndFloatConversions() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (7)");
            Cursor c = db.rawQuery("SELECT a, 1.5 FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertEquals("short value", (long) 7, (long) c.getShort(0));
                assertEquals("float value", 1.5, (double) c.getFloat(1), 1e-6);
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testBlobRoundTripThroughTable() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            byte[] data = new byte[] { 0, 1, 2, 127, -1, -128 };
            ContentValues cv = new ContentValues();
            cv.put("b", data);
            db.insert("t", null, cv);
            Cursor c = db.rawQuery("SELECT b FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertEquals("blob type", (long) Cursor.FIELD_TYPE_BLOB, (long) c.getType(0));
                assertTrue("blob bytes survive", Arrays.equals(data, c.getBlob(0)));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testEmptyTextIsNotNull() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (b) VALUES ('')");
            Cursor c = db.rawQuery("SELECT b FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertFalse("empty text is not null", c.isNull(0));
                assertEquals("empty text", "", c.getString(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    // ---------------------------------------------------------------
    // Transactions
    // ---------------------------------------------------------------

    public void testTransactionCommits() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.beginTransaction();
            try {
                db.execSQL("INSERT INTO t (a) VALUES (1)");
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            assertEquals("row committed", 1L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testTransactionRollsBackWithoutSuccess() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.beginTransaction();
            try {
                db.execSQL("INSERT INTO t (a) VALUES (1)");
            } finally {
                db.endTransaction();
            }
            assertEquals("row rolled back", 0L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testRowVisibleInsideTransactionThenGoneAfterRollback() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.beginTransaction();
            try {
                db.execSQL("INSERT INTO t (a) VALUES (1)");
                assertEquals("visible inside transaction", 1L, count(db, "t"));
            } finally {
                db.endTransaction();
            }
            assertEquals("gone after rollback", 0L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testInTransactionFlag() {
        SQLiteDatabase db = open();
        try {
            assertFalse("not in transaction initially", db.inTransaction());
            db.beginTransaction();
            assertTrue("in transaction after begin", db.inTransaction());
            db.setTransactionSuccessful();
            db.endTransaction();
            assertFalse("not in transaction after end", db.inTransaction());
        } finally {
            db.close();
        }
    }

    public void testNestedTransactionInnerSuccessOuterRollback() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.beginTransaction();
            try {
                db.beginTransaction();
                try {
                    db.execSQL("INSERT INTO t (a) VALUES (1)");
                    db.setTransactionSuccessful();
                } finally {
                    db.endTransaction();
                }
                assertTrue("still in outer transaction", db.inTransaction());
            } finally {
                db.endTransaction();
            }
            assertEquals("outer rollback discards inner work", 0L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testNestedTransactionBothSuccessfulCommits() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.beginTransaction();
            try {
                db.beginTransaction();
                try {
                    db.execSQL("INSERT INTO t (a) VALUES (1)");
                    db.setTransactionSuccessful();
                } finally {
                    db.endTransaction();
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            assertEquals("both successful commits", 1L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testTransactionNonExclusiveCommits() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.beginTransactionNonExclusive();
            try {
                db.execSQL("INSERT INTO t (a) VALUES (1)");
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            assertEquals("row committed", 1L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testSetTransactionSuccessfulOutsideTransactionThrows() {
        final SQLiteDatabase db = open();
        try {
            assertThrows("setTransactionSuccessful without transaction",
                    IllegalStateException.class, new Block() {
                        public void run() throws Throwable {
                            db.setTransactionSuccessful();
                        }
                    });
        } finally {
            db.close();
        }
    }

    public void testEndTransactionOutsideTransactionThrows() {
        final SQLiteDatabase db = open();
        try {
            assertThrows("endTransaction without transaction",
                    IllegalStateException.class, new Block() {
                        public void run() throws Throwable {
                            db.endTransaction();
                        }
                    });
        } finally {
            db.close();
        }
    }

    // ---------------------------------------------------------------
    // Compiled statements
    // ---------------------------------------------------------------

    public void testCompileStatementInsertAndQuery() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            SQLiteStatement st = db.compileStatement("INSERT INTO t (a, b) VALUES (?, ?)");
            try {
                st.bindLong(1, 42);
                st.bindString(2, "x");
                assertTrue("insert id", st.executeInsert() > 0);
            } finally {
                st.close();
            }
            assertEquals("row count", 1L, count(db, "t"));
            assertEquals("stored value", 42L, scalarLong(db, "SELECT a FROM t"));
        } finally {
            db.close();
        }
    }

    public void testCompileStatementExecuteUpdateDelete() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            SQLiteStatement st = db.compileStatement("UPDATE t SET a = ? WHERE a = ?");
            try {
                st.bindLong(1, 9);
                st.bindLong(2, 1);
                assertEquals("updated rows", 1L, (long) st.executeUpdateDelete());
            } finally {
                st.close();
            }
            assertEquals("new value", 9L, scalarLong(db, "SELECT a FROM t"));
        } finally {
            db.close();
        }
    }

    public void testCompileStatementExecute() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            SQLiteStatement st = db.compileStatement("INSERT INTO t (a) VALUES (?)");
            try {
                st.bindLong(1, 3);
                st.execute();
            } finally {
                st.close();
            }
            assertEquals("row inserted", 1L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testCompileStatementClearBindingsLeavesNull() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            SQLiteStatement st = db.compileStatement("INSERT INTO t (a) VALUES (?)");
            try {
                st.bindLong(1, 5);
                st.clearBindings();
                st.executeInsert();
            } finally {
                st.close();
            }
            Cursor c = db.rawQuery("SELECT a FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertTrue("cleared binding is null", c.isNull(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testCompileStatementSimpleQueryForLong() {
        SQLiteDatabase db = open();
        try {
            SQLiteStatement st = db.compileStatement("SELECT 42");
            try {
                assertEquals("long value", 42L, st.simpleQueryForLong());
            } finally {
                st.close();
            }
        } finally {
            db.close();
        }
    }

    public void testCompileStatementSimpleQueryForStringNull() {
        SQLiteDatabase db = open();
        try {
            SQLiteStatement st = db.compileStatement("SELECT NULL");
            try {
                assertNull("null string result", st.simpleQueryForString());
            } finally {
                st.close();
            }
        } finally {
            db.close();
        }
    }

    public void testCompileStatementInvalidSqlThrows() {
        assertThrows("invalid SQL", SQLiteException.class, new Block() {
            public void run() throws Throwable {
                SQLiteDatabase db = open();
                try {
                    db.compileStatement("THIS IS NOT SQL");
                } finally {
                    db.close();
                }
            }
        });
    }

    // ---------------------------------------------------------------
    // On-disk database
    // ---------------------------------------------------------------

    public void testFileDatabasePersistsAcrossReopen() {
        File f = new File("/data/local/tmp/jbrtest-sqlite-" + System.nanoTime() + ".db");
        SQLiteDatabase db = null;
        try {
            db = SQLiteDatabase.openOrCreateDatabase(f.getPath(), null);
            assertEquals("getPath returns path", f.getPath(), db.getPath());
            db.execSQL("CREATE TABLE t (a INTEGER)");
            db.execSQL("INSERT INTO t (a) VALUES (7)");
            db.close();
            db = SQLiteDatabase.openOrCreateDatabase(f.getPath(), null);
            Cursor c = db.rawQuery("SELECT a FROM t", null);
            try {
                assertTrue("row present after reopen", c.moveToFirst());
                assertEquals("value after reopen", 7L, c.getLong(0));
            } finally {
                c.close();
            }
        } finally {
            if (db != null) {
                db.close();
            }
            f.delete();
            new File(f.getPath() + "-journal").delete();
        }
    }

    public void testFileDatabaseRollbackLeavesNoRows() {
        File f = new File("/data/local/tmp/jbrtest-sqlite-" + System.nanoTime() + ".db");
        SQLiteDatabase db = null;
        try {
            db = SQLiteDatabase.openOrCreateDatabase(f.getPath(), null);
            db.execSQL("CREATE TABLE t (a INTEGER)");
            db.beginTransaction();
            try {
                db.execSQL("INSERT INTO t (a) VALUES (1)");
            } finally {
                db.endTransaction();
            }
            assertEquals("rolled back row", 0L, count(db, "t"));
        } finally {
            if (db != null) {
                db.close();
            }
            f.delete();
            new File(f.getPath() + "-journal").delete();
        }
    }

    // ---------------------------------------------------------------
    // DatabaseUtils
    // ---------------------------------------------------------------

    public void testSqlEscapeStringQuotesPlainString() {
        assertEquals("plain string quoted", "'abc'", DatabaseUtils.sqlEscapeString("abc"));
    }

    public void testSqlEscapeStringDoublesSingleQuotes() {
        assertEquals("quote doubled", "'a''b'", DatabaseUtils.sqlEscapeString("a'b"));
    }

    public void testSqlEscapeStringEmpty() {
        assertEquals("empty string", "''", DatabaseUtils.sqlEscapeString(""));
    }

    public void testSqlEscapeStringOnlyQuote() {
        assertEquals("single quote", "''''", DatabaseUtils.sqlEscapeString("'"));
    }

    public void testAppendEscapedSQLStringAppendsToExisting() {
        StringBuilder sb = new StringBuilder("x");
        DatabaseUtils.appendEscapedSQLString(sb, "a'b");
        assertEquals("appended escaped", "x'a''b'", sb.toString());
    }

    public void testAppendValueToSqlNull() {
        StringBuilder sb = new StringBuilder();
        DatabaseUtils.appendValueToSql(sb, null);
        assertEquals("null literal", "NULL", sb.toString());
    }

    public void testAppendValueToSqlBooleans() {
        StringBuilder sb = new StringBuilder();
        DatabaseUtils.appendValueToSql(sb, Boolean.TRUE);
        sb.append(',');
        DatabaseUtils.appendValueToSql(sb, Boolean.FALSE);
        assertEquals("booleans as 1 and 0", "1,0", sb.toString());
    }

    public void testAppendValueToSqlString() {
        StringBuilder sb = new StringBuilder();
        DatabaseUtils.appendValueToSql(sb, "a'b");
        assertEquals("string escaped", "'a''b'", sb.toString());
    }

    public void testAppendValueToSqlNumberIsQuoted() {
        StringBuilder sb = new StringBuilder();
        DatabaseUtils.appendValueToSql(sb, Integer.valueOf(5));
        assertEquals("number quoted as text", "'5'", sb.toString());
    }

    public void testConcatenateWhereBothNull() {
        assertNull("both null", DatabaseUtils.concatenateWhere(null, null));
    }

    public void testConcatenateWhereOneSideEmpty() {
        assertEquals("null left", "b", DatabaseUtils.concatenateWhere(null, "b"));
        assertEquals("empty left", "b", DatabaseUtils.concatenateWhere("", "b"));
        assertEquals("null right", "a", DatabaseUtils.concatenateWhere("a", null));
        assertEquals("empty right", "a", DatabaseUtils.concatenateWhere("a", ""));
    }

    public void testConcatenateWhereBothPresent() {
        assertEquals("parenthesised and", "(a) AND (b)",
                DatabaseUtils.concatenateWhere("a", "b"));
    }

    public void testGetSqlStatementTypeSelect() {
        assertEquals("select", (long) DatabaseUtils.STATEMENT_SELECT,
                (long) DatabaseUtils.getSqlStatementType("SELECT * FROM t"));
    }

    public void testGetSqlStatementTypeTrimsAndIgnoresCase() {
        assertEquals("lowercase with spaces", (long) DatabaseUtils.STATEMENT_SELECT,
                (long) DatabaseUtils.getSqlStatementType("   select 1"));
    }

    public void testGetSqlStatementTypeUpdates() {
        assertEquals("insert", (long) DatabaseUtils.STATEMENT_UPDATE,
                (long) DatabaseUtils.getSqlStatementType("INSERT INTO t VALUES (1)"));
        assertEquals("update", (long) DatabaseUtils.STATEMENT_UPDATE,
                (long) DatabaseUtils.getSqlStatementType("UPDATE t SET a = 1"));
        assertEquals("replace", (long) DatabaseUtils.STATEMENT_UPDATE,
                (long) DatabaseUtils.getSqlStatementType("REPLACE INTO t VALUES (1)"));
        assertEquals("delete", (long) DatabaseUtils.STATEMENT_UPDATE,
                (long) DatabaseUtils.getSqlStatementType("DELETE FROM t"));
    }

    public void testGetSqlStatementTypeAttach() {
        assertEquals("attach", (long) DatabaseUtils.STATEMENT_ATTACH,
                (long) DatabaseUtils.getSqlStatementType("ATTACH DATABASE 'x' AS y"));
    }

    public void testGetSqlStatementTypeCommitAndEnd() {
        assertEquals("commit", (long) DatabaseUtils.STATEMENT_COMMIT,
                (long) DatabaseUtils.getSqlStatementType("COMMIT"));
        assertEquals("end", (long) DatabaseUtils.STATEMENT_COMMIT,
                (long) DatabaseUtils.getSqlStatementType("END TRANSACTION"));
    }

    public void testGetSqlStatementTypeRollback() {
        assertEquals("rollback", (long) DatabaseUtils.STATEMENT_ABORT,
                (long) DatabaseUtils.getSqlStatementType("ROLLBACK"));
    }

    public void testGetSqlStatementTypeBegin() {
        assertEquals("begin", (long) DatabaseUtils.STATEMENT_BEGIN,
                (long) DatabaseUtils.getSqlStatementType("BEGIN TRANSACTION"));
    }

    public void testGetSqlStatementTypePragma() {
        assertEquals("pragma", (long) DatabaseUtils.STATEMENT_PRAGMA,
                (long) DatabaseUtils.getSqlStatementType("PRAGMA user_version"));
    }

    public void testGetSqlStatementTypeDdl() {
        assertEquals("create", (long) DatabaseUtils.STATEMENT_DDL,
                (long) DatabaseUtils.getSqlStatementType("CREATE TABLE t (a)"));
        assertEquals("drop", (long) DatabaseUtils.STATEMENT_DDL,
                (long) DatabaseUtils.getSqlStatementType("DROP TABLE t"));
        assertEquals("alter", (long) DatabaseUtils.STATEMENT_DDL,
                (long) DatabaseUtils.getSqlStatementType("ALTER TABLE t ADD b"));
    }

    public void testGetSqlStatementTypeUnprepared() {
        assertEquals("analyze", (long) DatabaseUtils.STATEMENT_UNPREPARED,
                (long) DatabaseUtils.getSqlStatementType("ANALYZE"));
        assertEquals("detach", (long) DatabaseUtils.STATEMENT_UNPREPARED,
                (long) DatabaseUtils.getSqlStatementType("DETACH DATABASE y"));
    }

    public void testGetSqlStatementTypeShortAndUnknown() {
        assertEquals("empty", (long) DatabaseUtils.STATEMENT_OTHER,
                (long) DatabaseUtils.getSqlStatementType(""));
        assertEquals("too short", (long) DatabaseUtils.STATEMENT_OTHER,
                (long) DatabaseUtils.getSqlStatementType("ab"));
        assertEquals("with clause", (long) DatabaseUtils.STATEMENT_OTHER,
                (long) DatabaseUtils.getSqlStatementType("WITH x AS (SELECT 1) SELECT * FROM x"));
    }

    public void testAppendSelectionArgsNullOriginal() {
        String[] added = new String[] { "a" };
        assertSame("null original returns new array",
                added, DatabaseUtils.appendSelectionArgs(null, added));
    }

    public void testAppendSelectionArgsEmptyOriginal() {
        String[] added = new String[] { "a" };
        assertSame("empty original returns new array",
                added, DatabaseUtils.appendSelectionArgs(new String[0], added));
    }

    public void testAppendSelectionArgsConcatenates() {
        String[] r = DatabaseUtils.appendSelectionArgs(
                new String[] { "a", "b" }, new String[] { "c" });
        assertEquals("length", 3L, (long) r.length);
        assertEquals("first", "a", r[0]);
        assertEquals("second", "b", r[1]);
        assertEquals("third", "c", r[2]);
    }

    public void testQueryNumEntries() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            db.execSQL("INSERT INTO t (a) VALUES (2)");
            assertEquals("all entries", 2L, DatabaseUtils.queryNumEntries(db, "t"));
            assertEquals("filtered", 1L, DatabaseUtils.queryNumEntries(db, "t", "a = 2"));
            assertEquals("filtered with args", 1L,
                    DatabaseUtils.queryNumEntries(db, "t", "a = ?", new String[] { "1" }));
        } finally {
            db.close();
        }
    }

    public void testLongForQuery() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            assertEquals("constant", 5L, DatabaseUtils.longForQuery(db, "SELECT 5", null));
            assertEquals("bound arg", 7L,
                    DatabaseUtils.longForQuery(db, "SELECT ?", new String[] { "7" }));
        } finally {
            db.close();
        }
    }

    public void testStringForQuery() {
        SQLiteDatabase db = open();
        try {
            assertEquals("literal", "abc",
                    DatabaseUtils.stringForQuery(db, "SELECT 'abc'", null));
            assertEquals("bound arg", "xyz",
                    DatabaseUtils.stringForQuery(db, "SELECT ?", new String[] { "xyz" }));
        } finally {
            db.close();
        }
    }

    public void testCursorRowToContentValues() {
        SQLiteDatabase db = open();
        try {
            db.execSQL("CREATE TABLE r (s TEXT, i INTEGER, bl BLOB)");
            db.execSQL("INSERT INTO r VALUES ('txt', 5, x'0102')");
            Cursor c = db.rawQuery("SELECT s, i, bl FROM r", null);
            try {
                assertTrue("row present", c.moveToFirst());
                ContentValues cv = new ContentValues();
                DatabaseUtils.cursorRowToContentValues(c, cv);
                assertEquals("text column", "txt", cv.getAsString("s"));
                assertEquals("integer column as text", "5", cv.getAsString("i"));
                assertTrue("blob column is byte[]", cv.get("bl") instanceof byte[]);
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testCursorRowToContentValuesNullColumn() {
        SQLiteDatabase db = open();
        try {
            db.execSQL("CREATE TABLE r (s TEXT)");
            db.execSQL("INSERT INTO r (s) VALUES (NULL)");
            Cursor c = db.rawQuery("SELECT s FROM r", null);
            try {
                assertTrue("row present", c.moveToFirst());
                ContentValues cv = new ContentValues();
                DatabaseUtils.cursorRowToContentValues(c, cv);
                assertNull("null value kept", cv.get("s"));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testCursorStringToContentValues() {
        MatrixCursor mc = new MatrixCursor(new String[] { "s" });
        mc.addRow(new Object[] { "txt" });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorStringToContentValues(mc, "s", cv);
        assertEquals("mapped with same key", "txt", cv.getAsString("s"));
        DatabaseUtils.cursorStringToContentValues(mc, "s", cv, "k");
        assertEquals("mapped with custom key", "txt", cv.getAsString("k"));
    }

    public void testCursorStringToContentValuesMissingColumnThrows() {
        final MatrixCursor mc = new MatrixCursor(new String[] { "s" });
        mc.addRow(new Object[] { "txt" });
        mc.moveToFirst();
        assertThrows("missing column", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                DatabaseUtils.cursorStringToContentValues(mc, "nope", new ContentValues());
            }
        });
    }

    public void testCursorIntToContentValues() {
        MatrixCursor mc = new MatrixCursor(new String[] { "i" });
        mc.addRow(new Object[] { Integer.valueOf(5) });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorIntToContentValues(mc, "i", cv);
        assertEquals("integer mapped", Integer.valueOf(5), cv.get("i"));
        DatabaseUtils.cursorIntToContentValues(mc, "i", cv, "k");
        assertEquals("integer mapped to key", Integer.valueOf(5), cv.get("k"));
    }

    public void testCursorIntToContentValuesNullColumn() {
        MatrixCursor mc = new MatrixCursor(new String[] { "i" });
        mc.addRow(new Object[] { null });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorIntToContentValues(mc, "i", cv);
        assertTrue("key present", cv.containsKey("i"));
        assertNull("null value", cv.get("i"));
    }

    public void testCursorLongToContentValues() {
        MatrixCursor mc = new MatrixCursor(new String[] { "l" });
        mc.addRow(new Object[] { Long.valueOf(9L) });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorLongToContentValues(mc, "l", cv);
        assertEquals("long mapped", Long.valueOf(9L), cv.get("l"));
    }

    public void testCursorDoubleToContentValues() {
        MatrixCursor mc = new MatrixCursor(new String[] { "d" });
        mc.addRow(new Object[] { Double.valueOf(1.5) });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorDoubleToCursorValues(mc, "d", cv);
        assertEquals("double mapped", Double.valueOf(1.5), cv.get("d"));
    }

    public void testCursorStringToContentValuesIfPresent() {
        MatrixCursor mc = new MatrixCursor(new String[] { "s" });
        mc.addRow(new Object[] { "txt" });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorStringToContentValuesIfPresent(mc, cv, "s");
        assertEquals("present value added", "txt", cv.getAsString("s"));
    }

    public void testCursorStringToContentValuesIfPresentMissingColumn() {
        MatrixCursor mc = new MatrixCursor(new String[] { "s" });
        mc.addRow(new Object[] { "txt" });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorStringToContentValuesIfPresent(mc, cv, "nope");
        assertEquals("nothing added", 0L, (long) cv.size());
    }

    public void testCursorStringToContentValuesIfPresentNullValue() {
        MatrixCursor mc = new MatrixCursor(new String[] { "s" });
        mc.addRow(new Object[] { null });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorStringToContentValuesIfPresent(mc, cv, "s");
        assertEquals("null not added", 0L, (long) cv.size());
    }

    public void testCursorLongToContentValuesIfPresent() {
        MatrixCursor mc = new MatrixCursor(new String[] { "l" });
        mc.addRow(new Object[] { Long.valueOf(4L) });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorLongToContentValuesIfPresent(mc, cv, "l");
        assertEquals("long added", Long.valueOf(4L), cv.get("l"));
    }

    public void testCursorIntToContentValuesIfPresent() {
        MatrixCursor mc = new MatrixCursor(new String[] { "i" });
        mc.addRow(new Object[] { Integer.valueOf(4) });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorIntToContentValuesIfPresent(mc, cv, "i");
        assertEquals("int added", Integer.valueOf(4), cv.get("i"));
    }

    public void testCursorShortToContentValuesIfPresent() {
        MatrixCursor mc = new MatrixCursor(new String[] { "s" });
        mc.addRow(new Object[] { Short.valueOf((short) 3) });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorShortToContentValuesIfPresent(mc, cv, "s");
        assertEquals("short added", Short.valueOf((short) 3), cv.get("s"));
    }

    public void testCursorFloatToContentValuesIfPresent() {
        MatrixCursor mc = new MatrixCursor(new String[] { "f" });
        mc.addRow(new Object[] { Float.valueOf(1.5f) });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorFloatToContentValuesIfPresent(mc, cv, "f");
        assertEquals("float added", Float.valueOf(1.5f), cv.get("f"));
    }

    public void testCursorDoubleToContentValuesIfPresent() {
        MatrixCursor mc = new MatrixCursor(new String[] { "d" });
        mc.addRow(new Object[] { Double.valueOf(2.5) });
        assertTrue("row present", mc.moveToFirst());
        ContentValues cv = new ContentValues();
        DatabaseUtils.cursorDoubleToContentValuesIfPresent(mc, cv, "d");
        assertEquals("double added", Double.valueOf(2.5), cv.get("d"));
    }

    public void testGetCollationKeyIsDeterministic() {
        String first = DatabaseUtils.getCollationKey("abc");
        String second = DatabaseUtils.getCollationKey("abc");
        assertNotNull("collation key", first);
        assertEquals("same input same key", first, second);
    }

    public void testGetCollationKeyDiffersForDifferentInput() {
        assertFalse("different input different key",
                DatabaseUtils.getCollationKey("a").equals(DatabaseUtils.getCollationKey("b")));
    }

    public void testGetHexCollationKeyIsHex() {
        String hex = DatabaseUtils.getHexCollationKey("abc");
        assertNotNull("hex key", hex);
        assertTrue("non empty", hex.length() > 0);
        for (int i = 0; i < hex.length(); i++) {
            char ch = hex.charAt(i);
            boolean isHex = (ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'f')
                    || (ch >= 'A' && ch <= 'F');
            assertTrue("hex digit at " + i, isHex);
        }
    }

    public void testDumpCursorToStringContainsMarkersAndValues() {
        MatrixCursor mc = new MatrixCursor(new String[] { "s" });
        mc.addRow(new Object[] { "txt" });
        String dump = DatabaseUtils.dumpCursorToString(mc);
        assertTrue("start marker", dump.contains(">>>>>"));
        assertTrue("end marker", dump.contains("<<<<<"));
        assertTrue("column name", dump.contains("s=txt"));
    }

    public void testDumpCursorRestoresPosition() {
        MatrixCursor mc = new MatrixCursor(new String[] { "s" });
        mc.addRow(new Object[] { "one" });
        mc.addRow(new Object[] { "two" });
        assertTrue("row present", mc.moveToNext());
        assertEquals("position before dump", 0L, (long) mc.getPosition());
        DatabaseUtils.dumpCursorToString(mc);
        assertEquals("position restored", 0L, (long) mc.getPosition());
    }

    public void testDumpCurrentRowToString() {
        MatrixCursor mc = new MatrixCursor(new String[] { "s" });
        mc.addRow(new Object[] { "txt" });
        assertTrue("row present", mc.moveToFirst());
        String dump = DatabaseUtils.dumpCurrentRowToString(mc);
        assertTrue("contains column", dump.contains("s=txt"));
        assertTrue("contains braces", dump.contains("}"));
    }

    // ---------------------------------------------------------------
    // ContentValues
    // ---------------------------------------------------------------

    public void testContentValuesPutAndGetEachType() {
        ContentValues cv = new ContentValues();
        cv.put("s", "x");
        cv.put("i", 1);
        cv.put("l", 2L);
        cv.put("f", 1.5f);
        cv.put("d", 2.5);
        cv.put("b", true);
        cv.put("sh", (short) 3);
        cv.put("by", (byte) 4);
        byte[] blob = new byte[] { 9, 8 };
        cv.put("bl", blob);
        assertEquals("string", "x", cv.get("s"));
        assertEquals("integer", Integer.valueOf(1), cv.get("i"));
        assertEquals("long", Long.valueOf(2L), cv.get("l"));
        assertEquals("float", Float.valueOf(1.5f), cv.get("f"));
        assertEquals("double", Double.valueOf(2.5), cv.get("d"));
        assertEquals("boolean", Boolean.TRUE, cv.get("b"));
        assertEquals("short", Short.valueOf((short) 3), cv.get("sh"));
        assertEquals("byte", Byte.valueOf((byte) 4), cv.get("by"));
        assertSame("blob same reference", blob, cv.get("bl"));
    }

    public void testContentValuesPutOverwrites() {
        ContentValues cv = new ContentValues();
        cv.put("k", "first");
        cv.put("k", "second");
        assertEquals("overwritten", "second", cv.getAsString("k"));
        assertEquals("single entry", 1L, (long) cv.size());
    }

    public void testContentValuesPutNull() {
        ContentValues cv = new ContentValues();
        cv.putNull("n");
        assertTrue("key present", cv.containsKey("n"));
        assertNull("value null", cv.get("n"));
        assertEquals("size", 1L, (long) cv.size());
    }

    public void testContentValuesRemove() {
        ContentValues cv = new ContentValues();
        cv.put("a", 1);
        cv.remove("a");
        assertFalse("removed", cv.containsKey("a"));
        assertEquals("empty", 0L, (long) cv.size());
    }

    public void testContentValuesClear() {
        ContentValues cv = new ContentValues();
        cv.put("a", 1);
        cv.put("b", 2);
        assertEquals("size", 2L, (long) cv.size());
        cv.clear();
        assertEquals("cleared", 0L, (long) cv.size());
    }

    public void testContentValuesKeySet() {
        ContentValues cv = new ContentValues();
        cv.put("a", 1);
        cv.put("b", 2);
        Set<String> keys = cv.keySet();
        assertTrue("has a", keys.contains("a"));
        assertTrue("has b", keys.contains("b"));
    }

    public void testContentValuesValueSet() {
        ContentValues cv = new ContentValues();
        cv.put("a", 1);
        boolean found = false;
        for (Map.Entry<String, Object> e : cv.valueSet()) {
            if ("a".equals(e.getKey()) && Integer.valueOf(1).equals(e.getValue())) {
                found = true;
            }
        }
        assertTrue("entry present", found);
    }

    public void testContentValuesEqualsAndHashCode() {
        ContentValues a = new ContentValues();
        a.put("x", "y");
        ContentValues b = new ContentValues();
        b.put("x", "y");
        assertEquals("equal content", a, b);
        assertEquals("equal hash", (long) a.hashCode(), (long) b.hashCode());
        b.put("x", "z");
        assertFalse("not equal after change", a.equals(b));
    }

    public void testContentValuesGetAsStringConversions() {
        ContentValues cv = new ContentValues();
        cv.put("i", 5);
        assertEquals("integer to string", "5", cv.getAsString("i"));
        cv.put("l", 5L);
        assertEquals("long to string", "5", cv.getAsString("l"));
        cv.put("d", 1.5);
        assertEquals("double to string", "1.5", cv.getAsString("d"));
        cv.put("s", "abc");
        assertEquals("string unchanged", "abc", cv.getAsString("s"));
        assertNull("missing key", cv.getAsString("nope"));
    }

    public void testContentValuesParcelRoundTrip() {
        ContentValues cv = new ContentValues();
        cv.put("s", "x");
        cv.put("i", 3);
        cv.put("l", 4L);
        cv.put("d", 1.5);
        cv.put("b", true);
        cv.put("bl", new byte[] { 1, 2 });
        cv.putNull("n");
        Parcel p = Parcel.obtain();
        try {
            cv.writeToParcel(p, 0);
            p.setDataPosition(0);
            ContentValues out = ContentValues.CREATOR.createFromParcel(p);
            assertEquals("string survives", "x", out.getAsString("s"));
            assertEquals("integer survives", Integer.valueOf(3), out.get("i"));
            assertEquals("long survives", Long.valueOf(4L), out.get("l"));
            assertEquals("double survives", Double.valueOf(1.5), out.get("d"));
            assertEquals("boolean survives", Boolean.TRUE, out.get("b"));
            assertTrue("blob survives",
                    Arrays.equals(new byte[] { 1, 2 }, (byte[]) out.get("bl")));
            assertNull("null survives", out.get("n"));
        } finally {
            p.recycle();
        }
    }

    // ---------------------------------------------------------------
    // MatrixCursor / MergeCursor / CursorWrapper
    // ---------------------------------------------------------------

    public void testMatrixCursorCountAndColumns() {
        MatrixCursor mc = new MatrixCursor(new String[] { "a", "b" });
        assertEquals("empty count", 0L, (long) mc.getCount());
        mc.addRow(new Object[] { "x", Integer.valueOf(1) });
        assertEquals("count after addRow", 1L, (long) mc.getCount());
        assertEquals("column count", 2L, (long) mc.getColumnCount());
        assertEquals("column name", "a", mc.getColumnName(0));
        assertEquals("column index", 1L, (long) mc.getColumnIndex("b"));
        assertEquals("missing column", -1L, (long) mc.getColumnIndex("zz"));
    }

    public void testMatrixCursorNewRowBuilder() {
        MatrixCursor mc = new MatrixCursor(new String[] { "a", "b" });
        mc.newRow().add("x").add(Integer.valueOf(2));
        assertEquals("row added", 1L, (long) mc.getCount());
        assertTrue("row present", mc.moveToFirst());
        assertEquals("value a", "x", mc.getString(0));
        assertEquals("value b", 2L, (long) mc.getInt(1));
    }

    public void testMatrixCursorTypedGetters() {
        MatrixCursor mc = new MatrixCursor(new String[] { "l", "d", "f", "s" });
        mc.addRow(new Object[] { Long.valueOf(1234567890123L), Double.valueOf(1.5),
                Float.valueOf(2.5f), Short.valueOf((short) 7) });
        assertTrue("row present", mc.moveToFirst());
        assertEquals("long value", 1234567890123L, mc.getLong(0));
        assertEquals("double value", 1.5, mc.getDouble(1), 1e-9);
        assertEquals("float value", 2.5, (double) mc.getFloat(2), 1e-6);
        assertEquals("short value", (long) 7, (long) mc.getShort(3));
    }

    public void testMatrixCursorGetBlob() {
        byte[] blob = new byte[] { 1, 2, 3 };
        MatrixCursor mc = new MatrixCursor(new String[] { "b" });
        mc.addRow(new Object[] { blob });
        assertTrue("row present", mc.moveToFirst());
        assertTrue("blob equal", Arrays.equals(blob, mc.getBlob(0)));
    }

    public void testMatrixCursorNavigation() {
        MatrixCursor mc = new MatrixCursor(new String[] { "a" });
        mc.addRow(new Object[] { Integer.valueOf(1) });
        mc.addRow(new Object[] { Integer.valueOf(2) });
        assertTrue("before first", mc.isBeforeFirst());
        assertTrue("move first", mc.moveToFirst());
        assertTrue("is first", mc.isFirst());
        assertEquals("position 0", 0L, (long) mc.getPosition());
        assertTrue("move next", mc.moveToNext());
        assertTrue("is last", mc.isLast());
        assertFalse("move next past end", mc.moveToNext());
        assertTrue("after last", mc.isAfterLast());
        assertTrue("move to position 0", mc.moveToPosition(0));
        assertEquals("value at 0", 1L, (long) mc.getInt(0));
        assertTrue("move to last", mc.moveToLast());
        assertEquals("value at last", 2L, (long) mc.getInt(0));
    }

    public void testMatrixCursorClose() {
        MatrixCursor mc = new MatrixCursor(new String[] { "a" });
        assertFalse("open", mc.isClosed());
        mc.close();
        assertTrue("closed", mc.isClosed());
    }

    public void testMergeCursorCountAndColumns() {
        MatrixCursor a = new MatrixCursor(new String[] { "v" });
        a.addRow(new Object[] { Integer.valueOf(1) });
        a.addRow(new Object[] { Integer.valueOf(2) });
        MatrixCursor b = new MatrixCursor(new String[] { "v" });
        b.addRow(new Object[] { Integer.valueOf(3) });
        MergeCursor mc = new MergeCursor(new Cursor[] { a, b });
        try {
            assertEquals("merged count", 3L, (long) mc.getCount());
            assertEquals("column count", 1L, (long) mc.getColumnCount());
            assertEquals("column name", "v", mc.getColumnName(0));
        } finally {
            mc.close();
        }
    }

    public void testMergeCursorMoveToFirstUsesFirstCursor() {
        MatrixCursor a = new MatrixCursor(new String[] { "v" });
        a.addRow(new Object[] { Integer.valueOf(1) });
        MatrixCursor b = new MatrixCursor(new String[] { "v" });
        b.addRow(new Object[] { Integer.valueOf(2) });
        MergeCursor mc = new MergeCursor(new Cursor[] { a, b });
        try {
            assertTrue("move to first", mc.moveToFirst());
            assertEquals("first value", 1L, (long) mc.getInt(0));
        } finally {
            mc.close();
        }
    }

    public void testMergeCursorCloseClosesChildren() {
        MatrixCursor a = new MatrixCursor(new String[] { "v" });
        MatrixCursor b = new MatrixCursor(new String[] { "v" });
        MergeCursor mc = new MergeCursor(new Cursor[] { a, b });
        mc.close();
        assertTrue("first closed", a.isClosed());
        assertTrue("second closed", b.isClosed());
    }

    public void testCursorWrapperDelegates() {
        MatrixCursor mc = new MatrixCursor(new String[] { "a" });
        mc.addRow(new Object[] { Integer.valueOf(5) });
        CursorWrapper cw = new CursorWrapper(mc);
        try {
            assertEquals("count", 1L, (long) cw.getCount());
            assertEquals("column count", 1L, (long) cw.getColumnCount());
            assertEquals("column name", "a", cw.getColumnName(0));
            assertTrue("move to first", cw.moveToFirst());
            assertEquals("int value", 5L, (long) cw.getInt(0));
            assertFalse("not closed", cw.isClosed());
        } finally {
            cw.close();
        }
    }

    public void testCursorWrapperGetWrappedCursor() {
        MatrixCursor mc = new MatrixCursor(new String[] { "a" });
        CursorWrapper cw = new CursorWrapper(mc);
        try {
            assertSame("same wrapped cursor", mc, cw.getWrappedCursor());
        } finally {
            cw.close();
        }
    }

    public void testCursorWrapperCloseClosesUnderlying() {
        MatrixCursor mc = new MatrixCursor(new String[] { "a" });
        CursorWrapper cw = new CursorWrapper(mc);
        cw.close();
        assertTrue("underlying closed", mc.isClosed());
        assertTrue("wrapper closed", cw.isClosed());
    }

    public void testCursorWrapperGetNotificationUriNullWhenNoneSet() {
        MatrixCursor mc = new MatrixCursor(new String[] { "a" });
        CursorWrapper cw = new CursorWrapper(mc);
        try {
            assertNull("no notification uri", cw.getNotificationUri());
        } finally {
            cw.close();
        }
    }

    public void testCursorWrapperSetExtrasDoesNotThrow() {
        MatrixCursor mc = new MatrixCursor(new String[] { "a" });
        CursorWrapper cw = new CursorWrapper(mc);
        try {
            cw.setExtras(new Bundle());
            assertFalse("still open", cw.isClosed());
        } finally {
            cw.close();
        }
    }

    // ---------------------------------------------------------------
    // SQLiteQueryBuilder
    // ---------------------------------------------------------------

    public void testQueryBuilderDefaults() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        assertEquals("default tables", "", qb.getTables());
        assertFalse("default distinct", qb.isDistinct());
        assertFalse("default strict", qb.isStrict());
        assertNull("default projection map", qb.getProjectionMap());
        assertNull("default cursor factory", qb.getCursorFactory());
    }

    public void testQueryBuilderSetTables() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables("t");
        assertEquals("tables stored", "t", qb.getTables());
    }

    public void testQueryBuilderSetDistinct() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setDistinct(true);
        assertTrue("distinct set", qb.isDistinct());
        qb.setDistinct(false);
        assertFalse("distinct cleared", qb.isDistinct());
    }

    public void testQueryBuilderSetStrict() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setStrict(true);
        assertTrue("strict set", qb.isStrict());
    }

    public void testQueryBuilderSetProjectionMap() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        Map<String, String> m = map("a", "t.a");
        qb.setProjectionMap(m);
        assertSame("projection map stored", m, qb.getProjectionMap());
    }

    public void testQueryBuilderSetCursorFactory() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        SQLiteDatabase.CursorFactory f = new SQLiteDatabase.CursorFactory() {
            public Cursor newCursor(SQLiteDatabase db, SQLiteCursorDriver masterQuery,
                    String editTable, SQLiteQuery query) {
                return null;
            }
        };
        qb.setCursorFactory(f);
        assertSame("factory stored", f, qb.getCursorFactory());
    }

    public void testBuildQueryStringSimple() {
        assertEquals("select all", "SELECT * FROM t",
                SQLiteQueryBuilder.buildQueryString(false, "t", null, null, null, null, null, null));
    }

    public void testBuildQueryStringFull() {
        String q = SQLiteQueryBuilder.buildQueryString(true, "t", new String[] { "a", "b" },
                "a > 1", "a", "count(*) > 1", "a DESC", "10");
        assertEquals("full query",
                "SELECT DISTINCT a, b FROM t WHERE a > 1 GROUP BY a HAVING count(*) > 1"
                        + " ORDER BY a DESC LIMIT 10", q);
    }

    public void testBuildQueryStringEmptyColumns() {
        assertEquals("empty projection", "SELECT * FROM t",
                SQLiteQueryBuilder.buildQueryString(false, "t", new String[0], null, null, null,
                        null, null));
    }

    public void testBuildQueryStringHavingWithoutGroupByThrows() {
        assertThrows("having without group by", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                SQLiteQueryBuilder.buildQueryString(false, "t", null, null, null, "x", null, null);
            }
        });
    }

    public void testBuildQueryStringInvalidLimitThrows() {
        assertThrows("invalid limit", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                SQLiteQueryBuilder.buildQueryString(false, "t", null, null, null, null, null, "abc");
            }
        });
    }

    public void testBuildQueryStringAcceptsLimitForms() {
        assertNotNull("plain limit", SQLiteQueryBuilder.buildQueryString(false, "t", null, null,
                null, null, null, "1"));
        assertNotNull("limit with offset", SQLiteQueryBuilder.buildQueryString(false, "t", null,
                null, null, null, null, "1, 2"));
        assertNotNull("padded limit", SQLiteQueryBuilder.buildQueryString(false, "t", null, null,
                null, null, null, " 5 "));
    }

    public void testAppendColumnsSkipsNulls() {
        StringBuilder sb = new StringBuilder();
        SQLiteQueryBuilder.appendColumns(sb, new String[] { "a", null, "b" });
        assertEquals("null column skipped", "a, b ", sb.toString());
    }

    public void testAppendWhereCombinesWithSelection() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables("t");
        qb.appendWhere("a = 1");
        String q = qb.buildQuery(null, "b = 2", null, null, null, null);
        assertTrue("appended where", q.contains("(a = 1)"));
        assertTrue("selection", q.contains("(b = 2)"));
    }

    public void testAppendWhereTwiceConcatenates() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables("t");
        qb.appendWhere("a = 1");
        qb.appendWhere(" AND b = 2");
        String q = qb.buildQuery(null, null, null, null, null, null);
        assertTrue("combined chunk", q.contains("(a = 1 AND b = 2)"));
    }

    public void testAppendWhereEscapeStringEscapesQuotes() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables("t");
        qb.appendWhereEscapeString("a'b");
        String q = qb.buildQuery(null, null, null, null, null, null);
        assertTrue("escaped chunk", q.contains("('a''b')"));
    }

    public void testAppendWhereStandaloneCombines() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables("t");
        qb.appendWhereStandalone("a = 1");
        qb.appendWhereStandalone("b = 2");
        String q = qb.buildQuery(null, null, null, null, null, null);
        assertTrue("standalone chunks ANDed", q.contains("(a = 1) AND (b = 2)"));
    }

    public void testAppendWhereFiltersQuery() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'x')");
            db.execSQL("INSERT INTO t (a, b) VALUES (2, 'y')");
            SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("t");
            qb.appendWhere("a = 1");
            Cursor c = qb.query(db, new String[] { "b" }, "b = 'x'", null, null, null, null);
            try {
                assertEquals("filtered rows", 1L, (long) c.getCount());
                assertTrue("row present", c.moveToFirst());
                assertEquals("value", "x", c.getString(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testBuildQueryUsesProjectionMap() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables("t");
        qb.setProjectionMap(map("a", "t.a"));
        String q = qb.buildQuery(new String[] { "a" }, null, null, null, null, null);
        assertTrue("mapped column", q.contains("t.a"));
    }

    public void testBuildQueryProjectionMapOmitsCount() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables("t");
        qb.setProjectionMap(map("a", "t.a", "_count", "COUNT(*)"));
        String q = qb.buildQuery(null, null, null, null, null, null);
        assertTrue("mapped column", q.contains("t.a"));
        assertFalse("count column omitted", q.contains("COUNT(*)"));
    }

    public void testProjectionMapStrictRejectsUnknownColumn() {
        assertThrows("strict rejects unknown column", IllegalArgumentException.class,
                new Block() {
                    public void run() throws Throwable {
                        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
                        qb.setTables("t");
                        qb.setStrict(true);
                        qb.setProjectionMap(map("a", "t.a"));
                        qb.buildQuery(new String[] { "zz" }, null, null, null, null, null);
                    }
                });
    }

    public void testProjectionMapNonStrictAllowsAlias() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables("t");
        qb.setProjectionMap(map("a", "t.a"));
        String q = qb.buildQuery(new String[] { "a AS x" }, null, null, null, null, null);
        assertTrue("alias kept", q.contains("a AS x"));
    }

    public void testProjectionMapStrictRejectsAlias() {
        assertThrows("strict rejects alias", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
                qb.setTables("t");
                qb.setStrict(true);
                qb.setProjectionMap(map("a", "t.a"));
                qb.buildQuery(new String[] { "a AS x" }, null, null, null, null, null);
            }
        });
    }

    public void testQueryBuilderQueryReturnsCursor() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'x')");
            SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("t");
            Cursor c = qb.query(db, new String[] { "a" }, null, null, null, null, null);
            try {
                assertEquals("one row", 1L, (long) c.getCount());
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryBuilderQueryWithSelectionArgs() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'x')");
            db.execSQL("INSERT INTO t (a, b) VALUES (2, 'y')");
            SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("t");
            Cursor c = qb.query(db, new String[] { "b" }, "a = ?", new String[] { "1" },
                    null, null, null);
            try {
                assertEquals("one row", 1L, (long) c.getCount());
                assertTrue("row present", c.moveToFirst());
                assertEquals("value", "x", c.getString(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryBuilderQueryWithLimit() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            db.execSQL("INSERT INTO t (a) VALUES (2)");
            SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("t");
            Cursor c = qb.query(db, new String[] { "a" }, null, null, null, null, "a", "1");
            try {
                assertEquals("limited rows", 1L, (long) c.getCount());
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryBuilderQueryDistinct() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("t");
            qb.setDistinct(true);
            Cursor c = qb.query(db, new String[] { "a" }, null, null, null, null, null);
            try {
                assertEquals("distinct rows", 1L, (long) c.getCount());
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryBuilderQueryNullTablesReturnsNull() {
        SQLiteDatabase db = open();
        try {
            SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables(null);
            assertNull("null cursor when tables null",
                    qb.query(db, null, null, null, null, null, null));
        } finally {
            db.close();
        }
    }

    public void testQueryBuilderStrictRejectsInvalidSelection() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            final SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("t");
            qb.setStrict(true);
            final SQLiteDatabase fdb = db;
            assertThrows("invalid selection", SQLiteException.class, new Block() {
                public void run() throws Throwable {
                    qb.query(fdb, null, "a = ", null, null, null, null);
                }
            });
        } finally {
            db.close();
        }
    }

    public void testQueryBuilderDeleteWithSelection() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'x')");
            db.execSQL("INSERT INTO t (a, b) VALUES (2, 'y')");
            SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("t");
            assertEquals("one row deleted", 1L, (long) qb.delete(db, "b = 'x'", null));
            assertEquals("remaining", 1L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testQueryBuilderDeleteAllWithNullSelection() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a) VALUES (1)");
            db.execSQL("INSERT INTO t (a) VALUES (2)");
            SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("t");
            assertEquals("all rows deleted", 2L, (long) qb.delete(db, null, null));
            assertEquals("table empty", 0L, count(db, "t"));
        } finally {
            db.close();
        }
    }

    public void testQueryBuilderDeleteWithoutTablesThrows() {
        assertThrows("no tables set", IllegalStateException.class, new Block() {
            public void run() throws Throwable {
                SQLiteDatabase db = open();
                try {
                    new SQLiteQueryBuilder().delete(db, null, null);
                } finally {
                    db.close();
                }
            }
        });
    }

    public void testQueryBuilderUpdateWithSelection() {
        SQLiteDatabase db = open();
        try {
            createTable(db);
            db.execSQL("INSERT INTO t (a, b) VALUES (1, 'x')");
            SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("t");
            ContentValues cv = new ContentValues();
            cv.put("b", "z");
            assertEquals("one row updated", 1L, (long) qb.update(db, cv, "a = 1", null));
            Cursor c = db.rawQuery("SELECT b FROM t", null);
            try {
                assertTrue("row present", c.moveToFirst());
                assertEquals("updated", "z", c.getString(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryBuilderUpdateWithoutTablesThrows() {
        assertThrows("no tables set", IllegalStateException.class, new Block() {
            public void run() throws Throwable {
                SQLiteDatabase db = open();
                try {
                    new SQLiteQueryBuilder().update(db, new ContentValues(), null, null);
                } finally {
                    db.close();
                }
            }
        });
    }

    public void testBuildUnionSubQueryProjection() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables("t");
        Set<String> present = new HashSet<String>(Arrays.asList("name"));
        String q = qb.buildUnionSubQuery("kind", new String[] { "_id", "kind", "name", "extra" },
                present, 0, "person", null, null, null);
        assertTrue("type discriminator", q.contains("'person' AS kind"));
        assertTrue("computed column", q.contains("_id"));
        assertTrue("present column", q.contains("name"));
        assertTrue("missing column as null", q.contains("NULL AS extra"));
    }

    public void testBuildUnionQueryUsesUnionAllByDefault() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        assertEquals("union all", "SELECT 1 UNION ALL SELECT 2",
                qb.buildUnionQuery(new String[] { "SELECT 1", "SELECT 2" }, null, null));
    }

    public void testBuildUnionQueryDistinctWithSortAndLimit() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setDistinct(true);
        assertEquals("union distinct", "SELECT 1 UNION SELECT 2 ORDER BY 1 LIMIT 5",
                qb.buildUnionQuery(new String[] { "SELECT 1", "SELECT 2" }, "1", "5"));
    }

    // ---------------------------------------------------------------
    // FTS3 (skipped when the module is not compiled in)
    // ---------------------------------------------------------------

    public void testFts3MatchQuery() {
        SQLiteDatabase db = open();
        try {
            try {
                db.execSQL("CREATE VIRTUAL TABLE docs USING fts3(body TEXT)");
            } catch (SQLiteException e) {
                skip("fts3 module not available");
                return;
            }
            db.execSQL("INSERT INTO docs (body) VALUES ('hello world')");
            db.execSQL("INSERT INTO docs (body) VALUES ('goodbye world')");
            Cursor c = db.rawQuery("SELECT body FROM docs WHERE docs MATCH 'hello'", null);
            try {
                assertEquals("fts match count", 1L, (long) c.getCount());
                assertTrue("match present", c.moveToFirst());
                assertEquals("match value", "hello world", c.getString(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }
}
