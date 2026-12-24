package jbr.ctxdiff;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.io.PrintWriter;

/** am start -n jbr.ctxdiff/.Main [--es areas res,pm] -> files/ctxdiff.tsv */
public class Main extends Activity {
    static Main self;
    static boolean started;

    private void e(String s) { Ev.add("A." + s); }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        self = this;
        if (started) return;
        started = true;
        L.main = new Handler(Looper.getMainLooper());
        String early = App.order;
        try {
            L.out = new PrintWriter(new File(getFilesDir(), "ctxdiff.tsv"), "UTF-8");
        } catch (Exception x) { throw new RuntimeException(x); }
        substitutions();
        L.area = "app";
        L.res("startOrder", early);
        final String only = getIntent().getStringExtra("areas");
        new Thread(new Runnable() { public void run() { probes(only); } }, "probes").start();
    }

    private void substitutions() {
        android.content.pm.ApplicationInfo ai = getApplicationInfo();
        add(ai.nativeLibraryDir, "<libdir>");
        add(ai.sourceDir, "<apk>");
        add(new File(ai.sourceDir).getParent(), "<apkdir>");
        add(ai.dataDir, "<data>");
        add("/data/user/0/" + getPackageName(), "<data>");
        add("/data/data/" + getPackageName(), "<data>");
        add("/data/user_de/0/" + getPackageName(), "<dedata>");
        String sd = Environment.getExternalStorageDirectory().getPath();
        add(sd, "<sd>");
        add("/storage/emulated/0", "<sd>");
        add("uid=" + android.os.Process.myUid(), "uid=<uid>");
    }
    private static void add(String from, String to) { if (from != null && from.length() > 4) L.subst.add(new String[] { from, to }); }

    private void probes(String only) {
        Object[][] areas = {
            { "ctx", new L.V() { public void run() throws Throwable { Ctx.context(Main.this); } } },
            { "res", new L.V() { public void run() throws Throwable { Ctx.resources(Main.this); } } },
            { "theme", new L.V() { public void run() throws Throwable { Ctx.themes(Main.this); } } },
            { "config", new L.V() { public void run() throws Throwable { Ctx.configuration(Main.this); } } },
            { "split", new L.V() { public void run() throws Throwable { Ctx.splits(Main.this); } } },
            { "pm", new L.V() { public void run() throws Throwable { Pm.all(Main.this); } } },
            { "loader", new L.V() { public void run() throws Throwable { Misc.loader(Main.this); } } },
            { "files", new L.V() { public void run() throws Throwable { Misc.files(Main.this); } } },
            { "locale", new L.V() { public void run() throws Throwable { Misc.locale(Main.this); } } },
            { "system", new L.V() { public void run() throws Throwable { Misc.system(Main.this); } } },
            { "provider", new L.V() { public void run() throws Throwable { Data.provider(Main.this); } } },
            { "sqlite", new L.V() { public void run() throws Throwable { Data.sqlite(Main.this); } } },
            { "prefs", new L.V() { public void run() throws Throwable { Data.prefs(Main.this); } } },
            { "handler", new L.V() { public void run() throws Throwable { Data.handler(Main.this); } } },
            { "parcel", new L.V() { public void run() throws Throwable { Data.parcel(Main.this); } } },
            { "view", new L.V() { public void run() throws Throwable { Ui.views(Main.this); } } },
            { "text", new L.V() { public void run() throws Throwable { Ui.text(Main.this); } } },
            { "webview", new L.V() { public void run() throws Throwable { Ui.webview(Main.this); } } },
            { "component", new L.V() { public void run() throws Throwable { Comp.all(Main.this); } } },
            { "activity", new L.V() { public void run() throws Throwable { Comp.activity(Main.this); } } },
        };
        android.os.SystemClock.sleep(2000);
        L.area = "app";
        L.res("startEvents", Ev.take());
        Ev.on = false;
        for (Object[] a : areas) {
            if (only != null && !("," + only + ",").contains("," + a[0] + ",")) continue;
            L.area = (String) a[0];
            try { ((L.V) a[1]).run(); } catch (Throwable x) {
                L.res("AREA-ABORTED", "!" + x);
                android.util.Log.e("CTXDIFF", "area " + a[0], x);
            }
        }
        L.raw("END");
    }

    @Override protected void onStart() { super.onStart(); e("onStart"); }
    @Override protected void onRestart() { super.onRestart(); e("onRestart"); }
    @Override protected void onResume() { super.onResume(); e("onResume"); }
    @Override protected void onPostResume() { super.onPostResume(); e("onPostResume"); }
    @Override protected void onPause() { super.onPause(); e("onPause"); }
    @Override protected void onStop() { super.onStop(); e("onStop"); }
    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); e("onSave"); }
    @Override public void onTopResumedActivityChanged(boolean f) { e("topResumed=" + f); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); e("focus=" + f); }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        String x = "onActivityResult(" + req + "," + res;
        if (data != null) {
            try { x += "," + L.s(data.getExtras() == null ? null : data.getExtras().get("p"), 0); } catch (Throwable t) { x += ",!" + t.getClass().getSimpleName(); }
        }
        e(x + ")");
    }
    @Override public void onRequestPermissionsResult(int req, String[] p, int[] r) { e("permResult(" + req + "," + L.s(p, 0) + "," + L.s(r, 0) + ")"); }
}
