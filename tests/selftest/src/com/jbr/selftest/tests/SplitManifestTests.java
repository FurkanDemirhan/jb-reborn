package com.jbr.selftest.tests;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Looper;
import android.os.Parcel;
import android.util.DisplayMetrics;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import static com.jbr.selftest.JbrCheck.*;

/**
 * AC181: split manifests in the package manager, category, signingInfo, createContextForSplit, FLAG_IMMUTABLE. New members
 * go through reflection, so the class also builds against older framework jars.
 */
public class SplitManifestTests {
    private static final int GET_SIGNING_CERTIFICATES = 0x08000000;
    private static Context sContext;

    private static Context ctx() throws Exception {
        if (sContext == null) {
            if (Looper.getMainLooper() == null) Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            sContext = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return sContext;
    }

    private static Object call(Object o, String name) throws Exception { return o.getClass().getMethod(name).invoke(o); }

    private static void checkSigningInfo(PackageInfo p, Signature[] expected) throws Exception {
        Object info = PackageInfo.class.getField("signingInfo").get(p);
        assertNotNull("signingInfo", info);
        assertEquals("signers", expected, call(info, "getApkContentsSigners"));
        assertEquals("history", expected, call(info, "getSigningCertificateHistory"));
        assertEquals("multiple", false, call(info, "hasMultipleSigners"));
    }

    public void testSigningInfo() throws Exception {
        PackageManager pm = ctx().getPackageManager();
        Signature[] signatures = pm.getPackageInfo("android", PackageManager.GET_SIGNATURES).signatures;
        PackageInfo p = pm.getPackageInfo("android", GET_SIGNING_CERTIFICATES);
        checkSigningInfo(p, signatures);
        Parcel parcel = Parcel.obtain();
        p.writeToParcel(parcel, 0);
        parcel.setDataPosition(0);
        checkSigningInfo(PackageInfo.CREATOR.createFromParcel(parcel), signatures);
        parcel.recycle();
        assertNull("not asked for", PackageInfo.class.getField("signingInfo").get(pm.getPackageInfo("android", 0)));
        assertEquals("hasSigningCertificate", true, PackageManager.class
                .getMethod("hasSigningCertificate", String.class, byte[].class, int.class)
                .invoke(pm, "android", signatures[0].toByteArray(), 0));
    }

    public void testCategoryUndefinedAndParcel() throws Exception {
        ApplicationInfo ai = ctx().getPackageManager().getApplicationInfo("com.android.settings", 0);
        assertEquals("no appCategory", -1, ApplicationInfo.class.getField("category").getInt(ai));
        ApplicationInfo.class.getField("category").setInt(ai, 7);
        ApplicationInfo.class.getField("appComponentFactory").set(ai, "a.B");
        Parcel parcel = Parcel.obtain();
        ai.writeToParcel(parcel, 0);
        parcel.setDataPosition(0);
        ApplicationInfo copy = ApplicationInfo.CREATOR.createFromParcel(parcel);
        parcel.recycle();
        assertEquals("category", 7, ApplicationInfo.class.getField("category").getInt(copy));
        assertEquals("a.B", ApplicationInfo.class.getField("appComponentFactory").get(copy));
    }

    public void testContextForUnknownSplit() throws Exception {
        assertThrows("unknown split", PackageManager.NameNotFoundException.class, new Block() {
            public void run() throws Throwable {
                try {
                    Context.class.getMethod("createContextForSplit", String.class).invoke(ctx(), "no_such_split");
                } catch (java.lang.reflect.InvocationTargetException e) {
                    throw e.getCause();
                }
            }
        });
    }

    public void testImmutableFlagDeclared() throws Exception {
        assertEquals("FLAG_IMMUTABLE", 1 << 26, android.app.PendingIntent.class.getField("FLAG_IMMUTABLE").getInt(null));
    }

    /** an APK that is no split of the base must leave the parsed base as it was */
    public void testMergeRejectsAndKeepsBase() throws Exception {
        Class<?> parser = Class.forName("android.content.pm.PackageParser");
        Class<?> pkgClass = Class.forName("android.content.pm.PackageParser$Package");
        File apk = new File("/system/app/Settings.apk");
        DisplayMetrics metrics = new DisplayMetrics();
        metrics.setToDefaults();
        Object pp = parser.getConstructor(String.class).newInstance(apk.getPath());
        Object base = parser.getMethod("parsePackage", File.class, String.class, DisplayMetrics.class, int.class)
                .invoke(pp, apk, apk.getPath(), metrics, 0);
        int activities = ((ArrayList<?>) pkgClass.getField("activities").get(base)).size();
        Object name = parser.getMethod("jbrMergeSplit", pkgClass, File.class, Set.class, DisplayMetrics.class, int.class,
                boolean.class).invoke(pp, base, apk, new HashSet<String>(), metrics, 0, true);
        assertNull("the base is not its own split", name);
        assertEquals("activities", activities, ((ArrayList<?>) pkgClass.getField("activities").get(base)).size());
    }

    /** with the ctxdiff app and its splits installed (stage-sSPLT-tests/ctxdiff) */
    public void testInstalledSplitComponents() throws Exception {
        PackageManager pm = ctx().getPackageManager();
        ApplicationInfo ai;
        try {
            ai = pm.getApplicationInfo("jbr.ctxdiff", PackageManager.GET_META_DATA);
        } catch (PackageManager.NameNotFoundException e) {
            skip("jbr.ctxdiff not installed");
            return;
        }
        String feature = "jbr.ctxsplit.Feature";
        pm.getServiceInfo(new ComponentName("jbr.ctxdiff", feature + "Service"), 0);
        pm.getActivityInfo(new ComponentName("jbr.ctxdiff", feature + "Activity"), 0);
        pm.getReceiverInfo(new ComponentName("jbr.ctxdiff", "jbr.ctxdiff.SplitRx"), 0);
        assertNotNull("split provider", pm.resolveContentProvider("jbr.ctxsplit.p", 0));
        assertEquals("split meta-data", 1, ai.metaData.getInt("split.meta"));
        assertEquals("base meta-data", "abc", ai.metaData.getString("m.string"));
    }
}
