package jbr.ctxdiff;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;

public class Prov extends ContentProvider {
    public static class Remote extends Prov { }
    String attach = "";

    @Override public void attachInfo(Context c, ProviderInfo i) {
        attach = "authority=" + i.authority + " grant=" + i.grantUriPermissions + " exported=" + i.exported;
        super.attachInfo(c, i);
    }
    @Override public boolean onCreate() { App.order += "provider(appctx=" + (getContext().getApplicationContext() != null) + ") "; return true; }
    @Override public Cursor query(Uri u, String[] p, String sel, String[] args, String order) {
        if (u.getPath().startsWith("/null")) return null;
        if (u.getPath().startsWith("/npe")) throw new IllegalStateException("x");
        MatrixCursor c = new MatrixCursor(new String[] { "_id", "name", "n", "blob", "nul" });
        String pkg;
        try { pkg = String.valueOf(getCallingPackage()); } catch (Throwable e) { pkg = "!" + e.getClass().getSimpleName(); }
        c.addRow(new Object[] { 1, "sel=" + sel + " args=" + L.s(args, 0) + " order=" + order + " proj=" + L.s(p, 0) + " caller=" + pkg, 3000000000L, new byte[] { 1, 2 }, null });
        c.setNotificationUri(getContext().getContentResolver(), u);
        Bundle b = new Bundle(); b.putString("k", "v"); c.setExtras(b);
        return c;
    }
    @Override public Cursor query(Uri u, String[] p, String sel, String[] args, String order, CancellationSignal s) {
        if (s != null) s.throwIfCanceled();
        return query(u, p, sel, args, order);
    }
    @Override public String getType(Uri u) { return "vnd.x/" + u.getLastPathSegment(); }
    @Override public Uri insert(Uri u, ContentValues v) { return v == null || v.size() == 0 ? null : u.buildUpon().appendPath(v.getAsString("k")).build(); }
    @Override public int delete(Uri u, String s, String[] a) { return 2; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 3; }
    @Override public Bundle call(String method, String arg, Bundle extras) {
        if ("throw".equals(method)) throw new IllegalArgumentException("x");
        if ("throwState".equals(method)) throw new UnsupportedOperationException("x");
        if ("nothing".equals(method)) return null;
        Bundle r = new Bundle();
        r.putString("got", method + "/" + arg);
        if (extras != null) {
            extras.setClassLoader(Prov.class.getClassLoader());
            r.putString("extras", L.s(extras, 0));
            r.putAll(extras);
        }
        r.putBoolean("callerIsMe", Binder.getCallingUid() == android.os.Process.myUid());
        r.putString("attach", attach);
        r.putString("callingPkg", String.valueOf(getCallingPackage()));
        r.putString("thread", Thread.currentThread().getName().startsWith("Binder") ? "binder" : "other");
        return r;
    }
    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        if (u.getPath().startsWith("/missing")) throw new FileNotFoundException("x");
        File f = new File(getContext().getCacheDir(), "prov_file");
        if (!f.exists()) try { FileOutputStream o = new FileOutputStream(f); o.write("provider-data".getBytes()); o.close(); } catch (Exception e) { throw new RuntimeException(e); }
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.parseMode(mode));
    }
}
