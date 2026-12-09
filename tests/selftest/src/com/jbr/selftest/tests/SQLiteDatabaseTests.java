package com.jbr.selftest.tests;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteStatement;

import java.io.File;
import java.util.Arrays;

import static com.jbr.selftest.JbrCheck.*;

public class SQLiteDatabaseTests {

    private static final String DIR = "/data/local/tmp";

    private static File file(String name) {
        return new File(DIR, "jbrtest-db-" + name + ".db");
    }

    private static SQLiteDatabase open(String name) {
        File f = file(name);
        if (f.exists()) {
            f.delete();
        }
        return SQLiteDatabase.openOrCreateDatabase(f, null);
    }

    private static void close(SQLiteDatabase db, String name) {
        if (db != null) {
            db.close();
        }
        file(name).delete();
    }

    private static long count(SQLiteDatabase db, String table) {
        Cursor c = db.rawQuery("SELECT count(*) FROM " + table, null);
        try {
            c.moveToFirst();
            return c.getLong(0);
        } finally {
            c.close();
        }
    }

    public void testOpenCreatesWritableDatabase() {
        SQLiteDatabase db = open("open");
        try {
            assertTrue("database open", db.isOpen());
            assertFalse("database writable", db.isReadOnly());
            assertEquals("path", file("open").getPath(), db.getPath());
        } finally {
            close(db, "open");
        }
        assertFalse("file removed", file("open").exists());
    }

    public void testOpenReadOnlyDatabase() {
        SQLiteDatabase db = open("ro");
        db.execSQL("CREATE TABLE t (v TEXT)");
        db.execSQL("INSERT INTO t VALUES ('a')");
        db.close();
        final SQLiteDatabase ro = SQLiteDatabase.openDatabase(file("ro").getPath(), null,
                SQLiteDatabase.OPEN_READONLY);
        try {
            assertTrue("read only", ro.isReadOnly());
            Cursor c = ro.rawQuery("SELECT v FROM t", null);
            try {
                assertEquals("row readable", 1, c.getCount());
            } finally {
                c.close();
            }
            assertThrows("write on read-only database", SQLiteException.class, new Block() {
                public void run() throws Throwable {
                    ro.execSQL("INSERT INTO t VALUES ('b')");
                }
            });
        } finally {
            ro.close();
            file("ro").delete();
        }
    }

    public void testExecSQLCreateAndInsert() {
        SQLiteDatabase db = open("exec");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT)");
            db.execSQL("INSERT INTO t (v) VALUES ('a')");
            db.execSQL("INSERT INTO t (v) VALUES ('b')");
            assertEquals("two rows", 2L, count(db, "t"));
        } finally {
            close(db, "exec");
        }
    }



    public void testExecSQLInvalidThrows() {
        SQLiteDatabase db = open("bad");
        try {
            assertThrows("invalid execSQL", SQLiteException.class, new Block() {
                public void run() throws Throwable {
                    db.execSQL("SELECT * FROM does_not_exist");
                }
            });
        } finally {
            close(db, "bad");
        }
    }



    public void testRawQueryEmptyResult() {
        SQLiteDatabase db = open("empty");
        try {
            db.execSQL("CREATE TABLE t (v TEXT)");
            Cursor c = db.rawQuery("SELECT v FROM t", null);
            try {
                assertEquals("empty count", 0, c.getCount());
                assertFalse("no first row", c.moveToFirst());
            } finally {
                c.close();
            }
        } finally {
            close(db, "empty");
        }
    }

    public void testInsertReturnsRowId() {
        SQLiteDatabase db = open("insid");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT)");
            ContentValues cv = new ContentValues();
            cv.put("v", "a");
            assertEquals("first row id", 1L, db.insert("t", null, cv));
            assertEquals("second row id", 2L, db.insert("t", null, cv));
        } finally {
            close(db, "insid");
        }
    }


    public void testInsertConflictReturnsMinusOne() {
        SQLiteDatabase db = open("conflict");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT UNIQUE)");
            ContentValues cv = new ContentValues();
            cv.put("v", "a");
            assertTrue("first insert", db.insert("t", null, cv) > 0);
            assertEquals("conflict returns -1", -1L, db.insert("t", null, cv));
            assertEquals("one row", 1L, count(db, "t"));
        } finally {
            close(db, "conflict");
        }
    }

    public void testInsertOrThrowThrowsConstraint() {
        SQLiteDatabase db = open("orthrow");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT UNIQUE)");
            ContentValues cv = new ContentValues();
            cv.put("v", "a");
            db.insertOrThrow("t", null, cv);
            final ContentValues dup = cv;
            final SQLiteDatabase fdb = db;
            assertThrows("unique constraint", SQLiteConstraintException.class, new Block() {
                public void run() throws Throwable {
                    fdb.insertOrThrow("t", null, dup);
                }
            });
        } finally {
            close(db, "orthrow");
        }
    }



    public void testUpdateReturnsAffectedCount() {
        SQLiteDatabase db = open("upd");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT, n INTEGER)");
            db.execSQL("INSERT INTO t (v, n) VALUES ('a', 1)");
            db.execSQL("INSERT INTO t (v, n) VALUES ('b', 2)");
            db.execSQL("INSERT INTO t (v, n) VALUES ('c', 3)");
            ContentValues cv = new ContentValues();
            cv.put("v", "z");
            assertEquals("two rows updated", 2, db.update("t", cv, "n > 1", null));
        } finally {
            close(db, "upd");
        }
    }

    public void testUpdateNoMatchReturnsZero() {
        SQLiteDatabase db = open("upd0");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT, n INTEGER)");
            db.execSQL("INSERT INTO t (v, n) VALUES ('a', 1)");
            ContentValues cv = new ContentValues();
            cv.put("v", "z");
            assertEquals("no row updated", 0, db.update("t", cv, "n > 5", null));
        } finally {
            close(db, "upd0");
        }
    }

    public void testDeleteReturnsAffectedCount() {
        SQLiteDatabase db = open("del");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, n INTEGER)");
            db.execSQL("INSERT INTO t (n) VALUES (1)");
            db.execSQL("INSERT INTO t (n) VALUES (2)");
            db.execSQL("INSERT INTO t (n) VALUES (3)");
            assertEquals("two rows deleted", 2, db.delete("t", "n > 1", null));
            assertEquals("one row left", 1L, count(db, "t"));
        } finally {
            close(db, "del");
        }
    }

    public void testDeleteAllRows() {
        SQLiteDatabase db = open("delall");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, n INTEGER)");
            db.execSQL("INSERT INTO t (n) VALUES (1)");
            db.execSQL("INSERT INTO t (n) VALUES (2)");
            assertEquals("all rows deleted", 2, db.delete("t", null, null));
            assertEquals("table empty", 0L, count(db, "t"));
        } finally {
            close(db, "delall");
        }
    }

    public void testReplace() {
        SQLiteDatabase db = open("repl");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT)");
            ContentValues cv = new ContentValues();
            cv.put("_id", 1);
            cv.put("v", "a");
            assertEquals("insert", 1L, db.replace("t", null, cv));
            cv.put("v", "b");
            assertEquals("replace keeps id", 1L, db.replace("t", null, cv));
            assertEquals("one row", 1L, count(db, "t"));
        } finally {
            close(db, "repl");
        }
    }


    public void testQueryWithLimit() {
        SQLiteDatabase db = open("qlimit");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT)");
            db.execSQL("INSERT INTO t (v) VALUES ('a')");
            db.execSQL("INSERT INTO t (v) VALUES ('b')");
            db.execSQL("INSERT INTO t (v) VALUES ('c')");
            Cursor c = db.query("t", null, null, null, null, null, "v", "2");
            try {
                assertEquals("limited rows", 2, c.getCount());
            } finally {
                c.close();
            }
        } finally {
            close(db, "qlimit");
        }
    }

    public void testCompileStatementInsert() {
        SQLiteDatabase db = open("stmt");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT)");
            SQLiteStatement st = db.compileStatement("INSERT INTO t (v) VALUES (?)");
            try {
                st.bindString(1, "x");
                assertEquals("row id", 1L, st.executeInsert());
            } finally {
                st.close();
            }
            assertEquals("row inserted", 1L, count(db, "t"));
        } finally {
            close(db, "stmt");
        }
    }


    public void testSimpleQueryForLong() {
        SQLiteDatabase db = open("sqlong");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT)");
            db.execSQL("INSERT INTO t (v) VALUES ('a')");
            db.execSQL("INSERT INTO t (v) VALUES ('b')");
            SQLiteStatement st = db.compileStatement("SELECT count(*) FROM t");
            try {
                assertEquals("count via statement", 2L, st.simpleQueryForLong());
            } finally {
                st.close();
            }
        } finally {
            close(db, "sqlong");
        }
    }

    public void testSimpleQueryForString() {
        SQLiteDatabase db = open("sstring");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT)");
            db.execSQL("INSERT INTO t (v) VALUES ('abc')");
            SQLiteStatement st = db.compileStatement("SELECT v FROM t WHERE _id = 1");
            try {
                assertEquals("string via statement", "abc", st.simpleQueryForString());
            } finally {
                st.close();
            }
        } finally {
            close(db, "sstring");
        }
    }

    public void testStatementExecuteUpdateDelete() {
        SQLiteDatabase db = open("supdate");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, v TEXT)");
            db.execSQL("INSERT INTO t (v) VALUES ('a')");
            db.execSQL("INSERT INTO t (v) VALUES ('b')");
            SQLiteStatement st = db.compileStatement("UPDATE t SET v = 'z'");
            try {
                assertEquals("rows updated", 2, st.executeUpdateDelete());
            } finally {
                st.close();
            }
        } finally {
            close(db, "supdate");
        }
    }

    public void testTransactionCommit() {
        SQLiteDatabase db = open("commit");
        try {
            db.execSQL("CREATE TABLE tx (v TEXT)");
            db.beginTransaction();
            try {
                db.execSQL("INSERT INTO tx VALUES ('a')");
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            assertEquals("committed row", 1L, count(db, "tx"));
        } finally {
            close(db, "commit");
        }
    }

    public void testTransactionRollbackWithoutSuccess() {
        SQLiteDatabase db = open("rollback");
        try {
            db.execSQL("CREATE TABLE tx (v TEXT)");
            db.beginTransaction();
            try {
                db.execSQL("INSERT INTO tx VALUES ('a')");
            } finally {
                db.endTransaction();
            }
            assertEquals("rolled back", 0L, count(db, "tx"));
        } finally {
            close(db, "rollback");
        }
    }

    public void testTransactionRollbackOnException() {
        SQLiteDatabase db = open("rollbackex");
        try {
            db.execSQL("CREATE TABLE tx (v TEXT)");
            db.beginTransaction();
            try {
                db.execSQL("INSERT INTO tx VALUES ('a')");
                throw new RuntimeException("boom");
            } catch (RuntimeException expected) {
                // no setTransactionSuccessful: everything rolls back
            } finally {
                db.endTransaction();
            }
            assertEquals("rolled back after exception", 0L, count(db, "tx"));
        } finally {
            close(db, "rollbackex");
        }
    }

    public void testNestedTransactionOuterRollback() {
        SQLiteDatabase db = open("nestedrb");
        try {
            db.execSQL("CREATE TABLE tx (v TEXT)");
            db.beginTransaction();
            try {
                db.execSQL("INSERT INTO tx VALUES ('outer')");
                db.beginTransaction();
                try {
                    db.execSQL("INSERT INTO tx VALUES ('inner')");
                    db.setTransactionSuccessful();
                } finally {
                    db.endTransaction();
                }
            } finally {
                db.endTransaction();
            }
            assertEquals("outer rollback discards inner", 0L, count(db, "tx"));
        } finally {
            close(db, "nestedrb");
        }
    }

    public void testNestedTransactionBothSuccessful() {
        SQLiteDatabase db = open("nestedok");
        try {
            db.execSQL("CREATE TABLE tx (v TEXT)");
            db.beginTransaction();
            try {
                db.execSQL("INSERT INTO tx VALUES ('outer')");
                db.beginTransaction();
                try {
                    db.execSQL("INSERT INTO tx VALUES ('inner')");
                    db.setTransactionSuccessful();
                } finally {
                    db.endTransaction();
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            assertEquals("both rows committed", 2L, count(db, "tx"));
        } finally {
            close(db, "nestedok");
        }
    }

    public void testBeginTransactionNonExclusive() {
        SQLiteDatabase db = open("nonexcl");
        try {
            db.execSQL("CREATE TABLE tx (v TEXT)");
            db.beginTransactionNonExclusive();
            try {
                assertTrue("in transaction", db.inTransaction());
                db.execSQL("INSERT INTO tx VALUES ('a')");
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            assertEquals("committed", 1L, count(db, "tx"));
        } finally {
            close(db, "nonexcl");
        }
    }

    public void testInTransactionFlag() {
        SQLiteDatabase db = open("intx");
        try {
            assertFalse("not in transaction", db.inTransaction());
            db.beginTransaction();
            assertTrue("in transaction", db.inTransaction());
            db.endTransaction();
            assertFalse("transaction ended", db.inTransaction());
        } finally {
            close(db, "intx");
        }
    }

    public void testGetAndSetVersion() {
        SQLiteDatabase db = open("ver");
        try {
            assertEquals("default version", 0, db.getVersion());
            db.setVersion(5);
            assertEquals("version set", 5, db.getVersion());
        } finally {
            db.close();
        }
        SQLiteDatabase again = SQLiteDatabase.openDatabase(file("ver").getPath(), null,
                SQLiteDatabase.OPEN_READWRITE);
        try {
            assertEquals("version persists", 5, again.getVersion());
        } finally {
            again.close();
            file("ver").delete();
        }
    }




    public void testCursorColumnNames() {
        SQLiteDatabase db = open("cols");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, name TEXT)");
            Cursor c = db.rawQuery("SELECT _id, name FROM t", null);
            try {
                assertEquals("column count", 2, c.getColumnCount());
                assertEquals("first column", "_id", c.getColumnName(0));
                assertEquals("column index", 1, c.getColumnIndex("name"));
                assertEquals("missing column", -1, c.getColumnIndex("zzz"));
            } finally {
                c.close();
            }
        } finally {
            close(db, "cols");
        }
    }

    public void testCursorGetColumnIndexOrThrow() {
        SQLiteDatabase db = open("cols2");
        try {
            db.execSQL("CREATE TABLE t (_id INTEGER PRIMARY KEY, name TEXT)");
            final Cursor c = db.rawQuery("SELECT _id, name FROM t", null);
            try {
                assertThrows("missing column", IllegalArgumentException.class, new Block() {
                    public void run() throws Throwable {
                        c.getColumnIndexOrThrow("zzz");
                    }
                });
            } finally {
                c.close();
            }
        } finally {
            close(db, "cols2");
        }
    }

    public void testReadInsideTransaction() {
        SQLiteDatabase db = open("readtx");
        try {
            db.execSQL("CREATE TABLE tx (v TEXT)");
            db.beginTransaction();
            try {
                db.execSQL("INSERT INTO tx VALUES ('a')");
                assertEquals("uncommitted row visible inside transaction", 1L, count(db, "tx"));
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } finally {
            close(db, "readtx");
        }
    }

    public void testFts3() {
        SQLiteDatabase db = open("fts");
        try {
            try {
                db.execSQL("CREATE VIRTUAL TABLE ft USING fts3(content TEXT)");
            } catch (SQLiteException e) {
                skip("FTS3 not compiled into this SQLite");
                return;
            }
            db.execSQL("INSERT INTO ft (content) VALUES ('hello world')");
            Cursor c = db.rawQuery("SELECT content FROM ft WHERE ft MATCH 'hello'", null);
            try {
                assertEquals("fts3 match", 1, c.getCount());
            } finally {
                c.close();
            }
        } finally {
            close(db, "fts");
        }
    }
}
