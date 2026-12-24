package jbr.ctxdiff;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

public class App extends Application {
    static String order = "";
    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(base); order += "attach,appctx=" + (getApplicationContext() != null) + " "; }
    @Override public void onCreate() {
        super.onCreate();
        order += "appCreate ";
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            private String n(Activity a) { return a.getClass().getSimpleName(); }
            public void onActivityPreCreated(Activity a, Bundle b) { Ev.add(n(a) + ".cbPreCreated"); }
            public void onActivityCreated(Activity a, Bundle b) { Ev.add(n(a) + ".cbCreated"); }
            public void onActivityPostCreated(Activity a, Bundle b) { Ev.add(n(a) + ".cbPostCreated"); }
            public void onActivityStarted(Activity a) { Ev.add(n(a) + ".cbStarted"); }
            public void onActivityResumed(Activity a) { Ev.add(n(a) + ".cbResumed"); }
            public void onActivityPostResumed(Activity a) { Ev.add(n(a) + ".cbPostResumed"); }
            public void onActivityPaused(Activity a) { Ev.add(n(a) + ".cbPaused"); }
            public void onActivityStopped(Activity a) { Ev.add(n(a) + ".cbStopped"); }
            public void onActivitySaveInstanceState(Activity a, Bundle b) { Ev.add(n(a) + ".cbSave"); }
            public void onActivityPreStarted(Activity a) { }
            public void onActivityPostStarted(Activity a) { }
            public void onActivityPreResumed(Activity a) { }
            public void onActivityPrePaused(Activity a) { }
            public void onActivityPostPaused(Activity a) { }
            public void onActivityPreStopped(Activity a) { }
            public void onActivityPostStopped(Activity a) { }
            public void onActivityPreSaveInstanceState(Activity a, Bundle b) { }
            public void onActivityPostSaveInstanceState(Activity a, Bundle b) { }
            public void onActivityPreDestroyed(Activity a) { }
            public void onActivityPostDestroyed(Activity a) { }
            public void onActivityDestroyed(Activity a) { Ev.add(n(a) + ".cbDestroyed"); }
        });
    }
}
