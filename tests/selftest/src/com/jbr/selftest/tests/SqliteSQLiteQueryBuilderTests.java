package com.jbr.selftest.tests;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteCursorDriver;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteQuery;
import android.database.sqlite.SQLiteQueryBuilder;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static com.jbr.selftest.JbrCheck.*;

public class SqliteSQLiteQueryBuilderTests {

    private static SQLiteDatabase newDb() {
        SQLiteDatabase db = SQLiteDatabase.create(null);
        db.execSQL("CREATE TABLE people (_id INTEGER PRIMARY KEY, name TEXT, age INTEGER, city TEXT)");
        db.execSQL("INSERT INTO people VALUES (1, 'Alice', 30, 'Rome')");
        db.execSQL("INSERT INTO people VALUES (2, 'Bob', 25, 'Paris')");
        db.execSQL("INSERT INTO people VALUES (3, 'Cara', 30, 'Rome')");
        db.execSQL("INSERT INTO people VALUES (4, 'Dan', 40, 'Oslo')");
        return db;
    }

    private static SQLiteQueryBuilder builderOn(String table) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(table);
        return qb;
    }

    private static int countRows(Cursor c) {
        try {
            return c.getCount();
        } finally {
            c.close();
        }
    }

    private static String firstString(Cursor c, String column) {
        try {
            assertTrue("cursor has a row", c.moveToFirst());
            return c.getString(c.getColumnIndexOrThrow(column));
        } finally {
            c.close();
        }
    }

    public void testDistinctDefaultsToFalse() {
        assertEquals("isDistinct default", false, new SQLiteQueryBuilder().isDistinct());
    }

    public void testSetDistinctTrue() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setDistinct(true);
        assertEquals("isDistinct true", true, qb.isDistinct());
    }

    public void testSetDistinctFalseAgain() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setDistinct(true);
        qb.setDistinct(false);
        assertEquals("isDistinct false", false, qb.isDistinct());
    }

    public void testStrictDefaultsToFalse() {
        assertEquals("isStrict default", false, new SQLiteQueryBuilder().isStrict());
    }

    public void testSetStrictTrue() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setStrict(true);
        assertEquals("isStrict true", true, qb.isStrict());
    }

    public void testTablesDefaultToEmpty() {
        assertEquals("tables default", "", new SQLiteQueryBuilder().getTables());
    }

    public void testSetTablesRoundTrip() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables("people");
        assertEquals("tables", "people", qb.getTables());
    }

    public void testQueryWithNullTablesReturnsNull() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables(null);
            assertEquals("null tables query", null,
                    qb.query(db, null, null, null, null, null, null));
        } finally {
            db.close();
        }
    }

    public void testProjectionMapDefaultsToNull() {
        assertEquals("projection map default", null,
                new SQLiteQueryBuilder().getProjectionMap());
    }

    public void testProjectionMapRoundTripSameInstance() {
        Map<String, String> map = new HashMap<String, String>();
        map.put("name", "people.name");
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setProjectionMap(map);
        assertSame("projection map identity", map, qb.getProjectionMap());
    }

    public void testCursorFactoryDefaultsToNull() {
        assertEquals("cursor factory default", null,
                new SQLiteQueryBuilder().getCursorFactory());
    }

    public void testCursorFactoryRoundTripSameInstance() {
        SQLiteDatabase.CursorFactory factory = new SQLiteDatabase.CursorFactory() {
            public Cursor newCursor(SQLiteDatabase db, SQLiteCursorDriver masterQuery,
                    String editTable, SQLiteQuery query) {
                return null;
            }
        };
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setCursorFactory(factory);
        assertSame("cursor factory identity", factory, qb.getCursorFactory());
    }

    public void testQueryNullProjectionReturnsAllRows() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Cursor c = builderOn("people").query(db, null, null, null, null, null, "_id");
            assertEquals("all rows", 4, countRows(c));
        } finally {
            db.close();
        }
    }

    public void testQueryProjectionSubset() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Cursor c = builderOn("people").query(db, new String[]{"name"},
                    null, null, null, null, "_id");
            try {
                assertTrue("has row", c.moveToFirst());
                assertEquals("column count", 1, c.getColumnCount());
                assertEquals("column name", "name", c.getColumnName(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQuerySelectionWithArgs() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Cursor c = builderOn("people").query(db, null, "age > ?",
                    new String[]{"28"}, null, null, "_id");
            assertEquals("age > 28", 3, countRows(c));
        } finally {
            db.close();
        }
    }

    public void testQueryAppendWhereSingleChunk() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            qb.appendWhere("age >= 30");
            assertEquals("appended where", 3, countRows(
                    qb.query(db, null, null, null, null, null, "_id")));
        } finally {
            db.close();
        }
    }

    public void testQueryAppendWhereCombinesWithSelection() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            qb.appendWhere("age >= 30");
            assertEquals("appended and selected", 2, countRows(
                    qb.query(db, null, "city = ?", new String[]{"Rome"},
                            null, null, "_id")));
        } finally {
            db.close();
        }
    }

    public void testQueryAppendWhereStandaloneMultipleChunks() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            qb.appendWhereStandalone("age >= 30");
            qb.appendWhereStandalone("city = 'Rome'");
            assertEquals("standalone chunks", 2, countRows(
                    qb.query(db, null, null, null, null, null, "_id")));
        } finally {
            db.close();
        }
    }

    public void testQueryAppendWhereStandaloneCombinesWithSelection() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            qb.appendWhereStandalone("city = 'Rome'");
            assertEquals("standalone and selected", 1, countRows(
                    qb.query(db, null, "name = ?", new String[]{"Cara"},
                            null, null, "_id")));
        } finally {
            db.close();
        }
    }

    public void testQueryDistinctCollapsesDuplicateCities() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            qb.setDistinct(true);
            Cursor c = qb.query(db, new String[]{"city"}, null, null, null, null, null);
            assertEquals("distinct cities", 3, countRows(c));
        } finally {
            db.close();
        }
    }

    public void testQueryGroupByAndHaving() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Cursor c = builderOn("people").query(db,
                    new String[]{"city", "COUNT(*) AS n"}, null, null,
                    "city", "COUNT(*) > 1", "city");
            assertEquals("only duplicated city", 1, countRows(c));
        } finally {
            db.close();
        }
    }

    public void testQueryOrderBy() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Cursor c = builderOn("people").query(db, new String[]{"name"},
                    null, null, null, null, "name DESC");
            assertEquals("first by descending name", "Dan", firstString(c, "name"));
        } finally {
            db.close();
        }
    }

    public void testQueryLimit() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Cursor c = builderOn("people").query(db, null, null, null,
                    null, null, "_id", "2");
            assertEquals("limited rows", 2, countRows(c));
        } finally {
            db.close();
        }
    }

    public void testQueryLimitZero() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Cursor c = builderOn("people").query(db, null, null, null,
                    null, null, "_id", "0");
            assertEquals("zero rows", 0, countRows(c));
        } finally {
            db.close();
        }
    }

    public void testQueryCancellationSignalNull() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Cursor c = builderOn("people").query(db, null, null, null,
                    null, null, "_id", null, null);
            assertEquals("null cancellation signal", 4, countRows(c));
        } finally {
            db.close();
        }
    }

    public void testQueryProjectionMapRenamesColumn() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Map<String, String> map = new HashMap<String, String>();
            map.put("n", "name");
            SQLiteQueryBuilder qb = builderOn("people");
            qb.setProjectionMap(map);
            Cursor c = qb.query(db, new String[]{"n"}, null, null, null, null, "_id");
            try {
                assertTrue("has row", c.moveToFirst());
                assertEquals("mapped column name", "name", c.getColumnName(0));
                assertEquals("mapped value", "Alice", c.getString(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryProjectionMapAllColumnsExcludesCount() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Map<String, String> map = new LinkedHashMap<String, String>();
            map.put("name", "name");
            map.put("age", "age");
            map.put("_count", "COUNT(*) AS _count");
            SQLiteQueryBuilder qb = builderOn("people");
            qb.setProjectionMap(map);
            Cursor c = qb.query(db, null, null, null, null, null, "_id");
            try {
                assertEquals("mapped columns", 2, c.getColumnCount());
                assertEquals("first mapped column", "name", c.getColumnName(0));
                assertEquals("second mapped column", "age", c.getColumnName(1));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryProjectionMapStrictUnknownColumnThrows() throws Exception {
        final SQLiteDatabase db = newDb();
        try {
            Map<String, String> map = new HashMap<String, String>();
            map.put("name", "name");
            final SQLiteQueryBuilder qb = builderOn("people");
            qb.setProjectionMap(map);
            qb.setStrict(true);
            assertThrows("strict unknown projection", IllegalArgumentException.class,
                    new Block() {
                        public void run() throws Throwable {
                            qb.query(db, new String[]{"bogus"}, null, null, null, null, null);
                        }
                    });
        } finally {
            db.close();
        }
    }

    public void testQueryProjectionMapStrictAliasThrows() throws Exception {
        final SQLiteDatabase db = newDb();
        try {
            Map<String, String> map = new HashMap<String, String>();
            map.put("name", "name");
            final SQLiteQueryBuilder qb = builderOn("people");
            qb.setProjectionMap(map);
            qb.setStrict(true);
            assertThrows("strict alias", IllegalArgumentException.class,
                    new Block() {
                        public void run() throws Throwable {
                            qb.query(db, new String[]{"name AS n"}, null, null, null, null, null);
                        }
                    });
        } finally {
            db.close();
        }
    }

    public void testQueryProjectionMapNonStrictAliasAllowed() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            Map<String, String> map = new HashMap<String, String>();
            map.put("name", "name");
            SQLiteQueryBuilder qb = builderOn("people");
            qb.setProjectionMap(map);
            Cursor c = qb.query(db, new String[]{"name AS n"}, null, null, null, null, "_id");
            try {
                assertTrue("has row", c.moveToFirst());
                assertEquals("alias column", "n", c.getColumnName(0));
            } finally {
                c.close();
            }
        } finally {
            db.close();
        }
    }

    public void testQueryStrictValidSelectionWorks() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            qb.setStrict(true);
            assertEquals("strict valid selection", 4, countRows(
                    qb.query(db, null, "age > 20", null, null, null, "_id")));
        } finally {
            db.close();
        }
    }

    public void testQueryStrictInvalidSelectionThrows() throws Exception {
        final SQLiteDatabase db = newDb();
        try {
            final SQLiteQueryBuilder qb = builderOn("people");
            qb.setStrict(true);
            assertThrows("strict invalid selection", SQLiteException.class,
                    new Block() {
                        public void run() throws Throwable {
                            qb.query(db, null, "age =", null, null, null, null);
                        }
                    });
        } finally {
            db.close();
        }
    }

    public void testQueryStrictEmptySelectionWorks() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            qb.setStrict(true);
            assertEquals("strict empty selection", 4, countRows(
                    qb.query(db, null, "", null, null, null, "_id")));
        } finally {
            db.close();
        }
    }

    public void testDeleteAll() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            assertEquals("deleted all", 4, qb.delete(db, null, null));
            assertEquals("remaining", 0, countRows(db.rawQuery("SELECT * FROM people", null)));
        } finally {
            db.close();
        }
    }

    public void testDeleteWithSelection() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            assertEquals("deleted Rome", 2, qb.delete(db, "city = 'Rome'", null));
            assertEquals("remaining", 2, countRows(db.rawQuery("SELECT * FROM people", null)));
        } finally {
            db.close();
        }
    }

    public void testDeleteWithSelectionArgs() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            assertEquals("deleted by arg", 1,
                    qb.delete(db, "name = ?", new String[]{"Bob"}));
        } finally {
            db.close();
        }
    }

    public void testDeleteCombinesAppendWhereAndSelection() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            SQLiteQueryBuilder qb = builderOn("people");
            qb.appendWhere("age >= 30");
            assertEquals("deleted old Romans", 2,
                    qb.delete(db, "city = ?", new String[]{"Rome"}));
            assertEquals("remaining", 2, countRows(db.rawQuery("SELECT * FROM people", null)));
        } finally {
            db.close();
        }
    }

    public void testDeleteWithoutTablesThrows() throws Exception {
        final SQLiteDatabase db = newDb();
        try {
            final SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            assertThrows("delete without tables", IllegalStateException.class,
                    new Block() {
                        public void run() throws Throwable {
                            qb.delete(db, null, null);
                        }
                    });
        } finally {
            db.close();
        }
    }

    public void testDeleteWithEmptyTablesThrows() throws Exception {
        final SQLiteDatabase db = newDb();
        try {
            final SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("");
            assertThrows("delete empty tables", IllegalStateException.class,
                    new Block() {
                        public void run() throws Throwable {
                            qb.delete(db, null, null);
                        }
                    });
        } finally {
            db.close();
        }
    }

    public void testUpdateAll() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            ContentValues values = new ContentValues();
            values.put("city", "X");
            SQLiteQueryBuilder qb = builderOn("people");
            assertEquals("updated all", 4, qb.update(db, values, null, null));
            assertEquals("changed rows", 4, countRows(
                    db.rawQuery("SELECT * FROM people WHERE city = 'X'", null)));
        } finally {
            db.close();
        }
    }

    public void testUpdateWithSelection() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            ContentValues values = new ContentValues();
            values.put("age", 99);
            SQLiteQueryBuilder qb = builderOn("people");
            assertEquals("updated Bob", 1, qb.update(db, values, "name = 'Bob'", null));
            assertEquals("new age row count", 1, countRows(
                    db.rawQuery("SELECT * FROM people WHERE age = 99", null)));
        } finally {
            db.close();
        }
    }

    public void testUpdateWithSelectionArgs() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            ContentValues values = new ContentValues();
            values.put("city", "Y");
            SQLiteQueryBuilder qb = builderOn("people");
            assertEquals("updated Romans", 2,
                    qb.update(db, values, "city = ?", new String[]{"Rome"}));
        } finally {
            db.close();
        }
    }

    public void testUpdateCombinesAppendWhereAndSelection() throws Exception {
        SQLiteDatabase db = newDb();
        try {
            ContentValues values = new ContentValues();
            values.put("city", "Z");
            SQLiteQueryBuilder qb = builderOn("people");
            qb.appendWhere("age >= 30");
            assertEquals("updated old Romans", 2,
                    qb.update(db, values, "city = ?", new String[]{"Rome"}));
        } finally {
            db.close();
        }
    }

    public void testUpdateWithoutTablesThrows() throws Exception {
        final SQLiteDatabase db = newDb();
        try {
            final SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            final ContentValues values = new ContentValues();
            values.put("city", "X");
            assertThrows("update without tables", IllegalStateException.class,
                    new Block() {
                        public void run() throws Throwable {
                            qb.update(db, values, null, null);
                        }
                    });
        } finally {
            db.close();
        }
    }

    public void testUpdateWithEmptyTablesThrows() throws Exception {
        final SQLiteDatabase db = newDb();
        try {
            final SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
            qb.setTables("");
            final ContentValues values = new ContentValues();
            values.put("city", "X");
            assertThrows("update empty tables", IllegalStateException.class,
                    new Block() {
                        public void run() throws Throwable {
                            qb.update(db, values, null, null);
                        }
                    });
        } finally {
            db.close();
        }
    }

    public void testBuildQueryStringBasic() {
        assertEquals("basic select", "SELECT * FROM t",
                SQLiteQueryBuilder.buildQueryString(false, "t", null,
                        null, null, null, null, null));
    }

    public void testBuildQueryStringDistinct() {
        assertEquals("distinct select", "SELECT DISTINCT * FROM t",
                SQLiteQueryBuilder.buildQueryString(true, "t", null,
                        null, null, null, null, null));
    }

    public void testBuildQueryStringColumns() {
        assertEquals("column select", "SELECT _id, name FROM t",
                SQLiteQueryBuilder.buildQueryString(false, "t",
                        new String[]{"_id", "name"}, null, null, null, null, null));
    }

    public void testBuildQueryStringAllClauses() {
        assertEquals("all clauses",
                "SELECT DISTINCT a FROM t WHERE x=1 GROUP BY a HAVING COUNT(*)>1 ORDER BY a LIMIT 5",
                SQLiteQueryBuilder.buildQueryString(true, "t", new String[]{"a"},
                        "x=1", "a", "COUNT(*)>1", "a", "5"));
    }

    public void testBuildQueryStringHavingWithoutGroupThrows() {
        assertThrows("having needs group", IllegalArgumentException.class,
                new Block() {
                    public void run() throws Throwable {
                        SQLiteQueryBuilder.buildQueryString(false, "t", null,
                                null, null, "x", null, null);
                    }
                });
    }

    public void testBuildQueryStringInvalidLimitThrows() {
        assertThrows("bad limit", IllegalArgumentException.class,
                new Block() {
                    public void run() throws Throwable {
                        SQLiteQueryBuilder.buildQueryString(false, "t", null,
                                null, null, null, null, "abc");
                    }
                });
    }

    public void testBuildQueryStringValidLimits() {
        assertEquals("single limit", "SELECT * FROM t LIMIT 10",
                SQLiteQueryBuilder.buildQueryString(false, "t", null,
                        null, null, null, null, "10"));
        assertEquals("offset limit", "SELECT * FROM t LIMIT 10, 20",
                SQLiteQueryBuilder.buildQueryString(false, "t", null,
                        null, null, null, null, "10, 20"));
    }

    public void testBuildQueryStringEmptyClausesIgnored() {
        assertEquals("empty clauses", "SELECT * FROM t",
                SQLiteQueryBuilder.buildQueryString(false, "t", null,
                        "", "", "", "", ""));
    }

    public void testAppendColumnsSkipsNull() {
        StringBuilder s = new StringBuilder();
        SQLiteQueryBuilder.appendColumns(s, new String[]{"a", null, "b"});
        assertEquals("appended columns", "a, b ", s.toString());
    }

    public void testBuildQueryBasic() {
        SQLiteQueryBuilder qb = builderOn("t");
        assertEquals("basic build", "SELECT * FROM t",
                qb.buildQuery(null, null, null, null, null, null));
    }

    public void testBuildQueryProjection() {
        SQLiteQueryBuilder qb = builderOn("t");
        assertEquals("projection build", "SELECT a, b FROM t",
                qb.buildQuery(new String[]{"a", "b"}, null, null, null, null, null));
    }

    public void testBuildQueryAppendWhere() {
        SQLiteQueryBuilder qb = builderOn("t");
        qb.appendWhere("a=1");
        assertEquals("append where build", "SELECT * FROM t WHERE (a=1)",
                qb.buildQuery(null, null, null, null, null, null));
    }

    public void testBuildQueryAppendWhereMultipleChunks() {
        SQLiteQueryBuilder qb = builderOn("t");
        qb.appendWhere("a=1");
        qb.appendWhere(" AND b=2");
        assertEquals("multiple where chunks", "SELECT * FROM t WHERE (a=1 AND b=2)",
                qb.buildQuery(null, null, null, null, null, null));
    }

    public void testBuildQueryAppendWhereEscapeString() {
        SQLiteQueryBuilder qb = builderOn("t");
        qb.appendWhereEscapeString("x'y");
        assertEquals("escaped where", "SELECT * FROM t WHERE ('x''y')",
                qb.buildQuery(null, null, null, null, null, null));
    }

    public void testBuildQuerySelection() {
        SQLiteQueryBuilder qb = builderOn("t");
        assertEquals("selection build", "SELECT * FROM t WHERE (b=2)",
                qb.buildQuery(null, "b=2", null, null, null, null));
    }

    public void testBuildQueryWhereAndSelection() {
        SQLiteQueryBuilder qb = builderOn("t");
        qb.appendWhere("a=1");
        assertEquals("where and selection", "SELECT * FROM t WHERE (a=1) AND (b=2)",
                qb.buildQuery(null, "b=2", null, null, null, null));
    }

    public void testBuildQueryDistinct() {
        SQLiteQueryBuilder qb = builderOn("t");
        qb.setDistinct(true);
        assertEquals("distinct build", "SELECT DISTINCT * FROM t",
                qb.buildQuery(null, null, null, null, null, null));
    }

    public void testBuildUnionQueryUnionAll() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        assertEquals("union all", "SELECT 1 UNION ALL SELECT 2",
                qb.buildUnionQuery(new String[]{"SELECT 1", "SELECT 2"}, null, null));
    }

    public void testBuildUnionQueryUnion() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setDistinct(true);
        assertEquals("union", "SELECT 1 UNION SELECT 2",
                qb.buildUnionQuery(new String[]{"SELECT 1", "SELECT 2"}, null, null));
    }

    public void testBuildUnionQueryOrderAndLimit() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        assertEquals("union ordered", "SELECT 1 UNION ALL SELECT 2 ORDER BY 1 LIMIT 3",
                qb.buildUnionQuery(new String[]{"SELECT 1", "SELECT 2"}, "1", "3"));
    }

    public void testBuildUnionSubQueryTypeDiscriminator() {
        SQLiteQueryBuilder qb = builderOn("t");
        Set<String> present = new HashSet<String>();
        present.add("_id");
        String sql = qb.buildUnionSubQuery("type", new String[]{"type", "_id", "name"},
                present, 0, "foo", null, null, null);
        assertEquals("type discriminator",
                "SELECT 'foo' AS type, _id, NULL AS name FROM t", sql);
    }

    public void testBuildUnionSubQueryNullForMissingColumn() {
        SQLiteQueryBuilder qb = builderOn("t");
        Set<String> present = new HashSet<String>();
        String sql = qb.buildUnionSubQuery("type", new String[]{"name", "age"},
                present, 0, "x", null, null, null);
        assertEquals("missing columns", "SELECT NULL AS name, NULL AS age FROM t", sql);
    }

    public void testBuildUnionSubQueryComputedOffset() {
        SQLiteQueryBuilder qb = builderOn("t");
        Set<String> present = new HashSet<String>();
        String sql = qb.buildUnionSubQuery("type", new String[]{"_id", "name", "extra"},
                present, 1, "x", null, null, null);
        assertEquals("computed offset", "SELECT _id, name, NULL AS extra FROM t", sql);
    }

    public void testDeprecatedBuildQueryIgnoresSelectionArgs() {
        SQLiteQueryBuilder qb = builderOn("t");
        String sql = qb.buildQuery(new String[]{"_id"}, "age > ?",
                new String[]{"20"}, null, null, null, null);
        assertEquals("deprecated build query", "SELECT _id FROM t WHERE (age > ?)", sql);
    }

    public void testDeprecatedBuildUnionSubQueryIgnoresSelectionArgs() {
        SQLiteQueryBuilder qb = builderOn("t");
        Set<String> present = new HashSet<String>();
        String withArgs = qb.buildUnionSubQuery("type", new String[]{"_id", "name"},
                present, 0, "x", "age > ?", new String[]{"20"}, null, null);
        String withoutArgs = qb.buildUnionSubQuery("type", new String[]{"_id", "name"},
                present, 0, "x", "age > ?", null, null);
        assertEquals("deprecated union subquery", withoutArgs, withArgs);
    }
}
