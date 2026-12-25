package com.jbr.selftest.tests;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.os.Looper;
import android.os.Parcel;

import java.util.List;

import static com.jbr.selftest.JbrCheck.*;

/** AC231: package queries whose reply is larger than the 1 MB binder limit (microG with meta-data is enough). */
public class PackageQueryTests {
    private static final int ALL = PackageManager.GET_ACTIVITIES | PackageManager.GET_RECEIVERS
            | PackageManager.GET_SERVICES | PackageManager.GET_PROVIDERS | PackageManager.GET_INSTRUMENTATION
            | PackageManager.GET_PERMISSIONS | PackageManager.GET_SIGNATURES | PackageManager.GET_GIDS
            | PackageManager.GET_CONFIGURATIONS | PackageManager.GET_META_DATA
            | PackageManager.GET_SHARED_LIBRARY_FILES | PackageManager.GET_URI_PERMISSION_PATTERNS
            | PackageManager.GET_DISABLED_COMPONENTS;
    private static PackageManager sPm;

    private static PackageManager pm() throws Exception {
        if (sPm == null) {
            if (Looper.myLooper() == null) Looper.prepareMainLooper();   // one thread runs all tests
            Class<?> at = Class.forName("android.app.ActivityThread");
            sPm = ((Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null)))
                    .getPackageManager();
        }
        return sPm;
    }

    private static byte[] bytes(PackageInfo p) {
        Parcel parcel = Parcel.obtain();
        p.writeToParcel(parcel, 0);
        byte[] b = parcel.marshall();
        parcel.recycle();
        return b;
    }

    private static void checkOneApplicationInfo(PackageInfo p) {
        for (ComponentInfo[] all : new ComponentInfo[][] { p.activities, p.receivers, p.services, p.providers }) {
            if (all == null) continue;
            for (ComponentInfo c : all) assertSame(c.name, p.applicationInfo, c.applicationInfo);
        }
    }

    public void testAllPackagesWithAllFlags() throws Exception {
        List<PackageInfo> list = pm().getInstalledPackages(ALL);
        assertEquals("packages", pm().getInstalledPackages(0).size(), list.size());
        for (PackageInfo p : list) {
            PackageInfo one = pm().getPackageInfo(p.packageName, ALL);
            assertEquals(p.packageName, bytes(one), bytes(p));
            checkOneApplicationInfo(p);
            checkOneApplicationInfo(one);
        }
    }

    public void testIntentQueriesWithMetaData() throws Exception {
        final int meta = PackageManager.GET_META_DATA;
        for (PackageInfo p : pm().getInstalledPackages(0)) {
            Intent i = new Intent().setPackage(p.packageName);
            String n = p.packageName;
            assertEquals(n + " activities", pm().queryIntentActivities(i, 0).size(), pm().queryIntentActivities(i, meta).size());
            assertEquals(n + " receivers", pm().queryBroadcastReceivers(i, 0).size(), pm().queryBroadcastReceivers(i, meta).size());
            assertEquals(n + " services", pm().queryIntentServices(i, 0).size(), pm().queryIntentServices(i, meta).size());
        }
    }

    public void testEmptyProviderQueryEnds() throws Exception {
        final PackageManager pm = pm();
        final Object[] result = { "not returned" };
        Thread t = new Thread() {
            public void run() {
                List<ProviderInfo> l = pm.queryContentProviders("jbr.no.such.process", 99999, 0);
                result[0] = l;
            }
        };
        t.setDaemon(true);
        t.start();
        t.join(10000);
        assertFalse("query still running", t.isAlive());
        assertNull("no providers", result[0]);
    }
}
