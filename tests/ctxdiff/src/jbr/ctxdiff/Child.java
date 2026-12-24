package jbr.ctxdiff;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public class Child extends Activity {
    static volatile Child last;
    static volatile String info = "";
    private void e(String s) { Ev.add("B." + s); }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        e("onCreate" + (b != null ? "(saved)" : ""));
        last = this;
        info = "caller=" + L.s(getCallingActivity(), 0) + " pkg=" + getCallingPackage() + " ref=" + getReferrer() + " parent=" + L.s(getParentActivityIntent() == null ? null : getParentActivityIntent().getComponent(), 0)
                + " label=" + getTitle() + " taskRoot=" + isTaskRoot() + " extras=" + L.s(getIntent().getExtras(), 0);
        if (getIntent().getBooleanExtra("finishNow", false)) { setResult(RESULT_FIRST_USER, new Intent().putExtra("p", new P(3, "r"))); finish(); }
    }
    @Override protected void onStart() { super.onStart(); e("onStart"); }
    @Override protected void onRestart() { super.onRestart(); e("onRestart"); }
    @Override protected void onResume() { super.onResume(); e("onResume"); }
    @Override protected void onPause() { super.onPause(); e("onPause"); }
    @Override protected void onStop() { super.onStop(); e("onStop"); }
    @Override protected void onDestroy() { super.onDestroy(); e("onDestroy"); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); e("onNewIntent"); }
    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); e("onSave"); }
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); e("focus=" + f); }
}
