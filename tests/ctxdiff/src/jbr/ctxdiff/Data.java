package jbr.ctxdiff;

import android.content.*;
import android.database.Cursor;
import android.database.ContentObserver;
import android.database.DatabaseUtils;
import android.database.sqlite.*;
import android.net.Uri;
import android.os.*;
import android.util.Size;
import android.util.SizeF;
import android.util.SparseArray;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

final class Data {
    static String dump(Cursor c) {
        if (c == null) return "null";
        StringBuilder b = new StringBuilder("n=" + c.getCount() + " cols=" + java.util.Arrays.toString(c.getColumnNames()));
        if (c.moveToFirst()) for (int i = 0; i < c.getColumnCount(); i++) {
            int t = c.getType(i);
            b.append(' ').append(t).append(':').append(t == Cursor.FIELD_TYPE_BLOB ? "len" + c.getBlob(i).length : c.getString(i));
        }
        c.close();
        return b.toString();
    }

    static void provider(final Main c) throws Throwable {
        final ContentResolver r = c.getContentResolver();
        for (final String auth : new String[] { "jbr.ctxdiff.p", "jbr.ctxdiff.r" }) {
            final Uri u = Uri.parse("content://" + auth + "/dir/7");
            final String p = auth.endsWith("r") ? "remote." : "local.";
            L.t(p + "query", new L.C() { public Object get() { return dump(r.query(u, new String[] { "a" }, "s=?", new String[] { "1" }, "o")); } });
            L.t(p + "query(bundle)", new L.C() { public Object get() { Bundle q = new Bundle(); q.putString("android:query-arg-sql-selection", "s=?"); q.putStringArray("android:query-arg-sql-selection-args", new String[] { "2" }); q.putStringArray("android:query-arg-sort-columns", new String[] { "a", "b" }); q.putInt("android:query-arg-sort-direction", 1); return dump(r.query(u, null, q, null)); } });
            L.t(p + "query.extras", new L.C() { public Object get() { Cursor x = r.query(u, null, null, null, null); String s = x.getExtras().getString("k") + " uri=" + x.getNotificationUri(); x.close(); return s; } });
            L.t(p + "query(cancelled)", new L.C() { public Object get() { CancellationSignal s = new CancellationSignal(); s.cancel(); return dump(r.query(u, null, null, null, null, s)); } });
            L.t(p + "query(null)", new L.C() { public Object get() { return dump(r.query(Uri.parse("content://" + auth + "/null"), null, null, null, null)); } });
            L.t(p + "query(throws)", new L.C() { public Object get() { return dump(r.query(Uri.parse("content://" + auth + "/npe"), null, null, null, null)); } });
            L.t(p + "getType", new L.C() { public Object get() { return r.getType(u); } });
            L.t(p + "insert", new L.C() { public Object get() { ContentValues v = new ContentValues(); v.put("k", "new"); return r.insert(u, v); } });
            L.t(p + "insert(empty)", new L.C() { public Object get() { return r.insert(u, new ContentValues()); } });
            L.t(p + "update/delete", new L.C() { public Object get() { ContentValues v = new ContentValues(); v.put("k", "x"); return r.update(u, v, null, null) + " " + r.delete(u, null, null); } });
            L.t(p + "bulkInsert", new L.C() { public Object get() { ContentValues v = new ContentValues(); v.put("k", "a"); return r.bulkInsert(u, new ContentValues[] { v, v }); } });
            L.t(p + "applyBatch", new L.C() { public Object get() throws Exception { ArrayList<ContentProviderOperation> o = new ArrayList<ContentProviderOperation>(); o.add(ContentProviderOperation.newInsert(u).withValue("k", "5").build()); o.add(ContentProviderOperation.newUpdate(u).withValue("k", "b").withValueBackReference("z", 0).build()); ContentProviderResult[] x = r.applyBatch(auth, o); return x[0].uri + " " + x[1].count; } });
            L.t(p + "call", new L.C() { public Object get() { Bundle e = new Bundle(); e.putString("s", "v"); e.putParcelable("p", new P(1, "q")); e.putSize("sz", new Size(1, 2)); Bundle x = r.call(u, "m", "a", e); x.setClassLoader(c.getClassLoader()); return x; } });
            L.t(p + "call(authority)", new L.C() { public Object get() { return r.call(auth, "m2", null, null); } });
            L.t(p + "call(null result)", new L.C() { public Object get() { return r.call(u, "nothing", null, null); } });
            L.t(p + "call(IAE)", new L.C() { public Object get() { return r.call(u, "throw", null, null); } });
            L.t(p + "call(UOE)", new L.C() { public Object get() { return r.call(u, "throwState", null, null); } });
            L.t(p + "call(2MB)", new L.C() { public Object get() { Bundle e = new Bundle(); e.putByteArray("b", new byte[2 << 20]); Bundle x = r.call(u, "m", null, e); return x == null ? "null" : x.size(); } });
            L.t(p + "openInputStream", new L.C() { public Object get() throws Exception { return Ctx.line(r.openInputStream(u)); } });
            L.t(p + "openInputStream(missing)", new L.C() { public Object get() throws Exception { return r.openInputStream(Uri.parse("content://" + auth + "/missing")); } });
            L.t(p + "openFileDescriptor(rw)", new L.C() { public Object get() throws Exception { ParcelFileDescriptor f = r.openFileDescriptor(u, "rw"); long n = f.getStatSize(); f.close(); return n; } });
            L.t(p + "openOutputStream(wt)", new L.C() { public Object get() throws Exception { java.io.OutputStream o = r.openOutputStream(u, "wt"); o.write("provider-data".getBytes()); o.close(); return "ok"; } });
            L.t(p + "openAssetFileDescriptor", new L.C() { public Object get() throws Exception { android.content.res.AssetFileDescriptor f = r.openAssetFileDescriptor(u, "r"); long n = f.getLength(); f.close(); return n; } });
            L.t(p + "openTypedAssetFileDescriptor", new L.C() { public Object get() throws Exception { return r.openTypedAssetFileDescriptor(u, "*/*", null).getLength(); } });
            L.t(p + "acquireClient", new L.C() { public Object get() throws Exception { ContentProviderClient x = r.acquireContentProviderClient(auth); String s = x.getType(u) + " local=" + (x.getLocalContentProvider() != null); x.close(); return s; } });
            L.t(p + "acquireUnstableClient", new L.C() { public Object get() throws Exception { ContentProviderClient x = r.acquireUnstableContentProviderClient(auth); String s = dump(x.query(u, null, null, null, null)); x.close(); return s; } });
            L.t(p + "getStreamTypes", new L.C() { public Object get() { return r.getStreamTypes(u, "*/*"); } });
            L.t(p + "canonicalize", new L.C() { public Object get() { return r.canonicalize(u); } });
            L.t(p + "refresh", new L.C() { public Object get() { return r.refresh(u, null, null); } });
        }
        final Uri no = Uri.parse("content://no.such.authority/x");
        L.t("unknown.query", new L.C() { public Object get() { return dump(r.query(no, null, null, null, null)); } });
        L.t("unknown.getType", new L.C() { public Object get() { return r.getType(no); } });
        L.t("unknown.insert", new L.C() { public Object get() { return r.insert(no, new ContentValues()); } });
        L.t("unknown.delete", new L.C() { public Object get() { return r.delete(no, null, null); } });
        L.t("unknown.call", new L.C() { public Object get() { return r.call(no, "m", null, null); } });
        L.t("unknown.openInputStream", new L.C() { public Object get() throws Exception { return r.openInputStream(no); } });
        L.t("unknown.acquireClient", new L.C() { public Object get() { return r.acquireContentProviderClient("no.such.authority"); } });
        L.v("unknown.registerContentObserver", new L.V() { public void run() { ContentObserver o = new ContentObserver(null) { }; r.registerContentObserver(no, true, o); r.unregisterContentObserver(o); } });
        L.v("unknown.notifyChange", new L.V() { public void run() { r.notifyChange(no, null); } });
        L.t("null uri.query", new L.C() { public Object get() { return dump(r.query(null, null, null, null, null)); } });
        L.t("observer", new L.C() { public Object get() throws Exception {
            final CountDownLatch l = new CountDownLatch(1); final StringBuilder b = new StringBuilder();
            HandlerThread h = new HandlerThread("obs"); h.start();
            ContentObserver o = new ContentObserver(new Handler(h.getLooper())) { @Override public void onChange(boolean self, Uri u) { b.append("self=" + self + " uri=" + u); l.countDown(); } };
            Uri base = Uri.parse("content://jbr.ctxdiff.p/dir");
            r.registerContentObserver(base, true, o); r.notifyChange(Uri.withAppendedPath(base, "9"), null);
            boolean ok = l.await(3, TimeUnit.SECONDS); r.unregisterContentObserver(o); h.quit(); return ok + " " + b; } });
        for (final String s : new String[] { "raw/text", "drawable/shape", "xml/paths" }) {
            L.t("android.resource://name/" + s, new L.C() { public Object get() throws Exception { java.io.InputStream in = r.openInputStream(Uri.parse("android.resource://jbr.ctxdiff/" + s)); boolean x = in.read() >= 0; in.close(); return x; } });
        }
        L.t("android.resource://id", new L.C() { public Object get() throws Exception { return Ctx.line(r.openInputStream(Uri.parse("android.resource://jbr.ctxdiff/" + R.raw.text))); } });
        L.t("android.resource.getType", new L.C() { public Object get() { return r.getType(Uri.parse("android.resource://jbr.ctxdiff/raw/text")); } });
        L.t("file uri openInputStream", new L.C() { public Object get() throws Exception { java.io.File f = c.getFileStreamPath("fu"); c.openFileOutput("fu", 0).close(); return r.openInputStream(Uri.fromFile(f)).available() + " " + r.getType(Uri.fromFile(f)); } });
        L.t("persisted perms", new L.C() { public Object get() { return r.getPersistedUriPermissions().size() + " " + r.getOutgoingPersistedUriPermissions().size(); } });
        L.v("takePersistableUriPermission(none)", new L.V() { public void run() { r.takePersistableUriPermission(no, 1); } });
        L.v("grantUriPermission(self)", new L.V() { public void run() { c.grantUriPermission(c.getPackageName(), Uri.parse("content://jbr.ctxdiff.p/a"), 1); c.revokeUriPermission(Uri.parse("content://jbr.ctxdiff.p/a"), 1); } });
        L.t("loadThumbnail(unsupported)", new L.C() { public Object get() throws Exception { return r.loadThumbnail(Uri.parse("content://jbr.ctxdiff.p/missing"), new Size(10, 10), null); } });
    }

    static void sqlite(final Main c) throws Throwable {
        c.deleteDatabase("t.db");
        final SQLiteDatabase db = c.openOrCreateDatabase("t.db", 0, null);
        L.t("version", new L.C() { public Object get() { return DatabaseUtils.stringForQuery(db, "select sqlite_version()", null).substring(0, 4); } });
        L.t("wal default", new L.C() { public Object get() { return db.isWriteAheadLoggingEnabled() + " " + DatabaseUtils.stringForQuery(db, "pragma journal_mode", null); } });
        L.t("enableWAL", new L.C() { public Object get() { return db.enableWriteAheadLogging() + " " + DatabaseUtils.stringForQuery(db, "pragma journal_mode", null); } });
        for (final String p : new String[] { "foreign_keys", "synchronous", "page_size", "user_version", "secure_delete", "recursive_triggers", "case_sensitive_like", "encoding", "locking_mode" })
            L.t("pragma " + p, new L.C() { public Object get() { return dump(db.rawQuery("pragma " + p, null)); } });
        final String[] sql = { "create table t(_id integer primary key autoincrement, name text unique, n integer, d real, b blob)", "insert into t(name,n,d,b) values('a',1,1.5,x'0102'),('b',null,0.1,null)",
            "create table w(k text primary key, v) without rowid", "create index pi on t(n) where n is not null", "create index ei on t(length(name))", "with recursive c(x) as (select 1 union all select x+1 from c where x<3) select sum(x) from c", "select instr('abc','b'), printf('%03d',5)",
            "insert into w values('a',1) on conflict(k) do update set v=2", "select row_number() over (order by n) from t", "create virtual table f4 using fts4(x, tokenize=unicode61)", "create virtual table f5 using fts5(x)", "create virtual table f3 using fts3(x)", "create virtual table rt using rtree(id,a,b)",
            "select json_extract('{\"a\":1}','$.a')", "select (1,2)<(2,3)", "alter table t rename column d to dd", "select true, false", "select * from t order by n nulls last", "select unicode('a'), char(98)", "select likely(1), group_concat(name) from t", "attach database ':memory:' as m", "vacuum", "select \"nosuchcol\" from t", "select localized from (select 'a' as localized) order by localized collate localized", "select 'a' collate unicode" };
        for (final String s : sql) L.t("sql " + (s.length() > 50 ? s.substring(0, 50) : s), new L.C() { public Object get() { Cursor x = db.rawQuery(s, null); return dump(x); } });
        L.t("query types", new L.C() { public Object get() { return dump(db.query("t", null, "name=?", new String[] { "a" }, null, null, null)); } });
        L.t("getInt(text)/getString(double)/getLong(blob)", new L.C() { public Object get() { Cursor x = db.rawQuery("select name, 1.0, 1e20, 0.1, x'01' from t limit 1", null); x.moveToFirst(); String s = x.getInt(0) + " " + x.getString(1) + " " + x.getString(2) + " " + x.getString(3) + " "; try { s += x.getLong(4); } catch (Exception e) { s += "!" + e.getClass().getSimpleName(); } x.close(); return s; } });
        L.t("getString(blob)", new L.C() { public Object get() { Cursor x = db.rawQuery("select x'0102'", null); x.moveToFirst(); try { return x.getString(0); } finally { x.close(); } } });
        L.t("getColumnIndex", new L.C() { public Object get() { Cursor x = db.rawQuery("select _id, name as \"a.b\", 1 as N from t", null); String s = x.getColumnIndex("_ID") + " " + x.getColumnIndex("a.b") + " " + x.getColumnIndex("b") + " " + x.getColumnIndex("n") + " " + x.getColumnIndex("zz"); x.close(); return s; } });
        L.t("getColumnIndexOrThrow(zz)", new L.C() { public Object get() { Cursor x = db.rawQuery("select 1", null); try { return x.getColumnIndexOrThrow("zz"); } finally { x.close(); } } });
        L.t("read before first", new L.C() { public Object get() { Cursor x = db.rawQuery("select 1", null); try { return x.getInt(0); } finally { x.close(); } } });
        L.t("read bad column", new L.C() { public Object get() { Cursor x = db.rawQuery("select 1", null); try { x.moveToFirst(); return x.getInt(5); } finally { x.close(); } } });
        L.t("read closed", new L.C() { public Object get() { Cursor x = db.rawQuery("select 1", null); x.moveToFirst(); x.close(); return x.getInt(0); } });
        L.t("big window", new L.C() { public Object get() { Cursor x = db.rawQuery("with recursive c(i) as (select 1 union all select i+1 from c where i<3000) select i, hex(zeroblob(1000)) from c", null); try { int n = x.getCount(); x.moveToLast(); return n + " " + x.getInt(0); } finally { x.close(); } } });
        L.t("row too big", new L.C() { public Object get() { Cursor x = db.rawQuery("select zeroblob(3000000)", null); try { x.moveToFirst(); return x.getBlob(0).length; } finally { x.close(); } } });
        L.t("insertWithOnConflict", new L.C() { public Object get() { ContentValues v = new ContentValues(); v.put("name", "a"); return db.insertWithOnConflict("t", null, v, SQLiteDatabase.CONFLICT_IGNORE) + " " + db.insertWithOnConflict("t", null, v, SQLiteDatabase.CONFLICT_REPLACE); } });
        L.t("insert(conflict)", new L.C() { public Object get() { ContentValues v = new ContentValues(); v.put("name", "b"); return db.insert("t", null, v); } });
        L.t("insertOrThrow(conflict)", new L.C() { public Object get() { ContentValues v = new ContentValues(); v.put("name", "b"); return db.insertOrThrow("t", null, v); } });
        L.t("statement", new L.C() { public Object get() { SQLiteStatement s = db.compileStatement("insert into t(name) values(?)"); s.bindString(1, "s"); long i = s.executeInsert(); s = db.compileStatement("update t set n=? where 1"); s.bindLong(1, 2); int u = s.executeUpdateDelete(); s = db.compileStatement("select name from t where 0"); String q; try { q = s.simpleQueryForString(); } catch (SQLiteDoneException e) { q = "done"; } return (i > 0) + " " + u + " " + q; } });
        L.t("bind null arg", new L.C() { public Object get() { return dump(db.rawQuery("select ?", new String[] { null })); } });
        L.v("too many args", new L.V() { public void run() { db.rawQuery("select 1", new String[] { "a" }).close(); } });
        L.v("execSQL(select)", new L.V() { public void run() { db.execSQL("select 1"); } });
        L.t("execSQL multiple", new L.C() { public Object get() { db.execSQL("create table m1(a); create table m2(a)"); return DatabaseUtils.queryNumEntries(db, "sqlite_master", "name in('m1','m2')"); } });
        L.t("transaction rollback", new L.C() { public Object get() { long a = DatabaseUtils.queryNumEntries(db, "t"); db.beginTransaction(); db.execSQL("delete from t"); db.endTransaction(); return a == DatabaseUtils.queryNumEntries(db, "t"); } });
        L.t("nested transaction fail", new L.C() { public Object get() { db.beginTransaction(); db.beginTransaction(); db.endTransaction(); db.setTransactionSuccessful(); db.endTransaction(); return db.inTransaction(); } });
        L.t("nonExclusive/listener", new L.C() { public Object get() { final StringBuilder b = new StringBuilder(); db.beginTransactionWithListenerNonExclusive(new SQLiteTransactionListener() { public void onBegin() { b.append("b"); } public void onCommit() { b.append("c"); } public void onRollback() { b.append("r"); } }); db.setTransactionSuccessful(); db.endTransaction(); return b; } });
        L.t("queryBuilder strict", new L.C() { public Object get() { SQLiteQueryBuilder q = new SQLiteQueryBuilder(); q.setTables("t"); q.setStrict(true); return q.buildQuery(new String[] { "name" }, "n>0", null, null, "name", "1"); } });
        L.t("locale/setLocale", new L.C() { public Object get() { db.setLocale(java.util.Locale.US); return dump(db.rawQuery("select name from android_metadata, (select 'x' as name) limit 1", null)); } });
        L.t("OpenHelper", new L.C() { public Object get() {
            final StringBuilder b = new StringBuilder();
            c.deleteDatabase("h.db");
            class H extends SQLiteOpenHelper {
                H(int v) { super(c, "h.db", null, v); }
                @Override public void onConfigure(SQLiteDatabase d) { b.append("cfg "); }
                @Override public void onCreate(SQLiteDatabase d) { b.append("create "); }
                @Override public void onUpgrade(SQLiteDatabase d, int o, int n) { b.append("up" + o + n + " "); }
                @Override public void onOpen(SQLiteDatabase d) { b.append("open(wal=" + d.isWriteAheadLoggingEnabled() + ") "); }
            }
            H h = new H(1); h.getReadableDatabase(); h.close(); h = new H(2); h.getWritableDatabase(); h.close(); h = new H(1); try { h.getWritableDatabase(); } catch (Exception e) { b.append("!" + e.getClass().getSimpleName()); } return b; } });
        L.t("DatabaseUtils.sqlEscape", new L.C() { public Object get() { return DatabaseUtils.sqlEscapeString("a'b") + DatabaseUtils.getSqlStatementType("  with x as (select 1) select 1"); } });
        L.t("deleteDatabase", new L.C() { public Object get() { db.close(); return c.deleteDatabase("t.db") + " " + java.util.Arrays.asList(c.databaseList()).contains("t.db"); } });
    }

    static void prefs(final Main c) throws Throwable {
        final SharedPreferences p = c.getSharedPreferences("probe", 0);
        p.edit().clear().commit();
        L.t("types", new L.C() { public Object get() { java.util.Set<String> s = new java.util.HashSet<String>(); s.add("x"); p.edit().putString("s", "v").putInt("i", 1).putLong("l", 2).putFloat("f", 3).putBoolean("b", true).putStringSet("set", s).commit(); return p.getAll(); } });
        L.t("wrong type", new L.C() { public Object get() { return p.getInt("s", 0); } });
        L.t("getStringSet copy", new L.C() { public Object get() { return p.getStringSet("set", null) != p.getStringSet("set", null); } });
        L.t("put null removes", new L.C() { public Object get() { p.edit().putString("s", null).commit(); return p.contains("s"); } });
        L.t("apply then read", new L.C() { public Object get() { p.edit().putInt("i", 5).apply(); return p.getInt("i", 0); } });
        L.t("clear then put", new L.C() { public Object get() { p.edit().putInt("z", 9).clear().commit(); return p.getAll(); } });
        L.m("listener(apply)", new L.C() { public Object get() { final ArrayList<String> k = new ArrayList<String>(); SharedPreferences.OnSharedPreferenceChangeListener l = new SharedPreferences.OnSharedPreferenceChangeListener() { public void onSharedPreferenceChanged(SharedPreferences s, String key) { k.add(key); } };
            p.registerOnSharedPreferenceChangeListener(l); p.edit().putInt("a", 1).putInt("b", 2).apply(); p.edit().putInt("a", 1).apply(); p.edit().remove("b").apply(); p.edit().clear().apply(); p.unregisterOnSharedPreferenceChangeListener(l); return k; } });
        L.t("same instance", new L.C() { public Object get() { return c.getSharedPreferences("probe", 0) == p && c.getApplicationContext().getSharedPreferences("probe", 0) == p; } });
        L.t("name with slash", new L.C() { public Object get() { return c.getSharedPreferences("a/b", 0).getAll(); } });
        L.t("name null", new L.C() { public Object get() { return c.getSharedPreferences((String) null, 0).getAll(); } });
        L.t("unicode roundtrip in file", new L.C() { public Object get() { c.getSharedPreferences("uni", 0).edit().putString("k", "a\ud83d\ude00\n\t<&\"").commit(); return Cx.copyRead(c, "uni"); } });
    }

    static void handler(final Main c) throws Throwable {
        final HandlerThread h = new HandlerThread("probe-h"); h.start();
        final Handler x = new Handler(h.getLooper());
        L.t("order", new L.C() { public Object get() throws Exception {
            final StringBuilder b = new StringBuilder(); final CountDownLatch l = new CountDownLatch(1);
            x.post(new Runnable() { public void run() {
                x.postDelayed(new Runnable() { public void run() { b.append("d "); l.countDown(); } }, 30);
                x.post(new Runnable() { public void run() { b.append("2 "); } });
                x.postAtFrontOfQueue(new Runnable() { public void run() { b.append("front "); } });
                Message.obtain(x, new Runnable() { public void run() { b.append("3 "); } }).sendToTarget();
                b.append("1 "); } });
            l.await(3, TimeUnit.SECONDS); return b; } });
        L.t("send same message twice", new L.C() { public Object get() { Message m = x.obtainMessage(1); x.sendMessageDelayed(m, 10000); try { x.sendMessage(m); return "sent"; } finally { x.removeMessages(1); } } });
        L.t("recycle in use", new L.C() { public Object get() { Message m = x.obtainMessage(2); x.sendMessageDelayed(m, 10000); try { m.recycle(); return "ok"; } finally { x.removeMessages(2); } } });
        L.t("sendMessageDelayed(-1)/atTime(-1)", new L.C() { public Object get() { boolean r = x.sendMessageDelayed(x.obtainMessage(3), -1) && x.sendMessageAtTime(x.obtainMessage(3), 0); x.removeMessages(3); return r; } });
        L.t("hasMessages/Callbacks/token", new L.C() { public Object get() { Runnable r = new Runnable() { public void run() { } }; Object tok = new Object(); x.postAtTime(r, tok, SystemClock.uptimeMillis() + 10000); boolean a = x.hasCallbacks(r); x.sendMessageDelayed(x.obtainMessage(4, tok), 10000); boolean b = x.hasMessages(4, tok); x.removeCallbacksAndMessages(tok); return a + " " + b + " " + x.hasCallbacks(r) + " " + x.hasMessages(4); } });
        L.t("createAsync/isAsync", new L.C() { public Object get() { Message m = Message.obtain(); m.setAsynchronous(true); return Handler.createAsync(h.getLooper()) != null && m.isAsynchronous(); } });
        L.t("new Handler() without looper", new L.C() { public Object get() { new Handler(); return "ok"; } });
        L.t("Looper main", new L.C() { public Object get() { return Looper.getMainLooper().isCurrentThread() + " " + h.getLooper().getThread().getName(); } });
        L.v("main looper quit", new L.V() { public void run() { Looper.getMainLooper().quit(); } });
        L.t("IdleHandler", new L.C() { public Object get() throws Exception { final CountDownLatch l = new CountDownLatch(1); h.getLooper().getQueue().addIdleHandler(new MessageQueue.IdleHandler() { public boolean queueIdle() { l.countDown(); return false; } }); x.post(new Runnable() { public void run() { } }); return l.await(2, TimeUnit.SECONDS); } });
        L.t("fd listener", new L.C() { public Object get() throws Exception { final ParcelFileDescriptor[] p = ParcelFileDescriptor.createPipe(); final CountDownLatch l = new CountDownLatch(1);
            h.getLooper().getQueue().addOnFileDescriptorEventListener(p[0].getFileDescriptor(), MessageQueue.OnFileDescriptorEventListener.EVENT_INPUT, new MessageQueue.OnFileDescriptorEventListener() { public int onFileDescriptorEvents(java.io.FileDescriptor fd, int ev) { l.countDown(); return 0; } });
            new ParcelFileDescriptor.AutoCloseOutputStream(p[1]).write(1); boolean r = l.await(2, TimeUnit.SECONDS); p[0].close(); return r; } });
        L.t("quitSafely", new L.C() { public Object get() throws Exception { HandlerThread t = new HandlerThread("q"); t.start(); Handler y = new Handler(t.getLooper()); final StringBuilder b = new StringBuilder(); final CountDownLatch gate = new CountDownLatch(1);
            y.post(new Runnable() { public void run() { try { gate.await(); } catch (InterruptedException e) { } } }); y.post(new Runnable() { public void run() { b.append("due "); } }); y.postDelayed(new Runnable() { public void run() { b.append("later "); } }, 5000);
            t.quitSafely(); gate.countDown(); t.join(3000); return b + "alive=" + t.isAlive() + " post=" + y.post(new Runnable() { public void run() { } }) + " looper=" + t.getLooper(); } });
        L.t("Messenger.getBinder", new L.C() { public Object get() { return new Messenger(x).getBinder() != null; } });
        L.t("AsyncTask serial", new L.C() { public Object get() throws Throwable { final CountDownLatch l = new CountDownLatch(1); final StringBuilder b = new StringBuilder();
            L.onMain(new L.C() { public Object get() { new android.os.AsyncTask<Void, Integer, String>() { @Override protected void onPreExecute() { b.append("pre "); } protected String doInBackground(Void... v) { publishProgress(1); return "r"; } @Override protected void onProgressUpdate(Integer... p) { b.append("prog "); } @Override protected void onPostExecute(String s) { b.append("post=" + s); l.countDown(); } }.execute(); return null; } });
            l.await(3, TimeUnit.SECONDS); return b; } });
        L.t("CountDownTimer off main", new L.C() { public Object get() { new android.os.CountDownTimer(10, 5) { public void onTick(long m) { } public void onFinish() { } }.start(); return "ok"; } });
        h.quit();
    }

    static void parcel(final Main c) throws Throwable {
        L.t("roundtrip", new L.C() { public Object get() {
            Bundle b = new Bundle(); b.putString("s", "v"); b.putInt("i", 1); b.putLong("l", 2); ArrayList<String> a = new ArrayList<String>(); a.add("x"); b.putStringArrayList("a", a); b.putParcelable("p", new P(1, "q")); b.putSize("sz", new Size(1, 2)); b.putSizeF("sf", new SizeF(1, 2)); b.putCharSequence("cs", new android.text.SpannableString("sp"));
            SparseArray<Parcelable> sa = new SparseArray<Parcelable>(); sa.put(5, new P(2, "w")); b.putSparseParcelableArray("sa", sa); Bundle n = new Bundle(); n.putByte("y", (byte) 1); b.putBundle("n", n); b.putSerializable("ser", new java.util.Date(0).getTime()); b.putParcelableArray("pa", new P[] { new P(3, "e") });
            Parcel p = Parcel.obtain(); p.writeBundle(b); p.setDataPosition(0); Bundle r = p.readBundle(P.class.getClassLoader()); String s = L.s(r, 0); p.recycle(); return s; } });
        L.t("custom parcelable without loader", new L.C() { public Object get() { Bundle b = new Bundle(); b.putParcelable("p", new P(1, "q")); Parcel p = Parcel.obtain(); p.writeBundle(b); p.setDataPosition(0); Bundle r = p.readBundle(null); try { return r.get("p"); } finally { p.recycle(); } } });
        L.t("readParcelableArray type", new L.C() { public Object get() { Bundle b = new Bundle(); b.putParcelableArray("pa", new P[] { new P(3, "e") }); Parcel p = Parcel.obtain(); p.writeBundle(b); p.setDataPosition(0); Bundle r = p.readBundle(P.class.getClassLoader()); return r.getParcelableArray("pa").getClass().getSimpleName(); } });
        L.t("typed objects", new L.C() { public Object get() { Parcel p = Parcel.obtain(); p.writeTypedObject(new P(1, "a"), 0); p.writeTypedObject(null, 0); ArrayList<P> l = new ArrayList<P>(); l.add(new P(2, "b")); p.writeTypedList(l); p.writeByteArray(new byte[] { 1 }); p.writeStringList(null); p.writeBoolean(true); p.writeSize(new Size(2, 3));
            p.setDataPosition(0); return p.readTypedObject(P.CREATOR) + " " + p.readTypedObject(P.CREATOR) + " " + p.createTypedArrayList(P.CREATOR) + " " + p.createByteArray().length + " " + p.createStringArrayList() + " " + p.readBoolean() + " " + p.readSize(); } });
        L.t("marshall", new L.C() { public Object get() { Parcel p = Parcel.obtain(); p.writeString("abc"); p.writeInt(7); byte[] m = p.marshall(); Parcel q = Parcel.obtain(); q.unmarshall(m, 0, m.length); q.setDataPosition(0); return m.length + " " + q.readString() + q.readInt() + " " + p.dataSize(); } });
        L.t("strongBinder+fd", new L.C() { public Object get() throws Exception { Parcel p = Parcel.obtain(); android.os.Binder b = new android.os.Binder(); p.writeStrongBinder(b); p.writeFileDescriptor(java.io.FileDescriptor.in); p.setDataPosition(0); boolean same = p.readStrongBinder() == b; ParcelFileDescriptor f = p.readFileDescriptor(); return same + " " + (f != null) + " " + p.hasFileDescriptors(); } });
        L.t("Binder.local", new L.C() { public Object get() throws Exception { android.os.Binder b = new android.os.Binder(); b.attachInterface(null, "d"); return b.getInterfaceDescriptor() + " " + b.pingBinder() + " " + b.isBinderAlive() + " uid=" + (android.os.Binder.getCallingUid() == android.os.Process.myUid()) + " user=" + android.os.Binder.getCallingUserHandle().equals(android.os.Process.myUserHandle()); } });
        L.t("Bundle mismatched type", new L.C() { public Object get() { Bundle b = new Bundle(); b.putString("k", "1"); return b.getInt("k", 9) + " " + b.getString("zz") + " " + b.getBoolean("k"); } });
        L.t("Intent filterEquals/toUri", new L.C() { public Object get() throws Exception { Intent i = new Intent("a.b").setData(Uri.parse("x:y")).putExtra("e", 1); String u = i.toUri(Intent.URI_INTENT_SCHEME); return u + " " + i.filterEquals(Intent.parseUri(u, Intent.URI_INTENT_SCHEME)); } });
        L.t("BadParcelable class missing", new L.C() { public Object get() { Parcel p = Parcel.obtain(); p.writeString("no.such.Clazz"); p.setDataPosition(0); return p.readParcelable(null); } });
        L.t("readException roundtrip", new L.C() { public Object get() { Parcel p = Parcel.obtain(); p.writeException(new IllegalStateException("m")); p.setDataPosition(0); p.readException(); return "none"; } });
    }
}
