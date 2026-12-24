package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.skip;

import android.app.ActivityManagerNative;
import android.app.IActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.IContentProvider;
import android.content.Intent;
import android.os.Binder;
import android.os.Looper;
import android.os.Process;

import java.util.HashMap;
import java.util.Map;

/** Shared by the RoundS*Tests classes (not a test class itself: the name does not end in Tests). */
final class RoundSDevice {
    private static Context sContext;

    static Context ctx() throws Exception {
        if (sContext == null) {
            if (Looper.getMainLooper() == null) Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            sContext = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return sContext;
    }

    /** A package of this uid, one with a launcher activity if there is one. Root owns none. */
    static String ownPackage() throws Exception {
        String[] names = ctx().getPackageManager().getPackagesForUid(Process.myUid());
        if (names == null || names.length == 0) {
            skip("uid " + Process.myUid() + " owns no package: run this class under 'su 1000'");
        }
        for (String name : names) {
            if (hasLauncherActivity(name)) return name;
        }
        return names[0];
    }

    static boolean hasLauncherActivity(String pkg) throws Exception {
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg);
        return !ctx().getPackageManager().queryIntentActivities(main, 0).isEmpty();
    }

    /**
     * app_process is not an application the activity manager knows, so the normal resolver is refused. This one takes
     * providers the way /system/bin/content does (root, shell and system may). The references end with the process.
     */
    static final class Resolver extends ContentResolver {
        private final Map<String, IContentProvider> mProviders = new HashMap<>();

        Resolver(Context context) { super(context); }

        @Override
        protected IContentProvider acquireProvider(Context c, String name) {
            IContentProvider p = mProviders.get(name);
            if (p == null) {
                try {
                    IActivityManager.ContentProviderHolder h =
                            ActivityManagerNative.getDefault().getContentProviderExternal(name, 0, new Binder());
                    if (h != null && h.provider != null) mProviders.put(name, p = h.provider);
                } catch (android.os.RemoteException e) {
                    throw new RuntimeException(e);
                }
            }
            return p;
        }

        @Override protected IContentProvider acquireUnstableProvider(Context c, String name) { return acquireProvider(c, name); }
        @Override public boolean releaseProvider(IContentProvider icp) { return true; }
        @Override public boolean releaseUnstableProvider(IContentProvider icp) { return true; }
        @Override public void unstableProviderDied(IContentProvider icp) { mProviders.values().remove(icp); }
    }

    private static Context sWithProviders;

    /** The system context with a working content resolver. */
    static Context providerContext() throws Exception {
        if (sWithProviders == null) {
            final Resolver r = new Resolver(ctx());
            sWithProviders = new ContextWrapper(ctx()) {
                @Override public ContentResolver getContentResolver() { return r; }
            };
        }
        return sWithProviders;
    }
}
