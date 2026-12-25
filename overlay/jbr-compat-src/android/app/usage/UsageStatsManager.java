/* jbr hand-written override of a generated class. Licensed under the Apache License, Version 2.0. */

package android.app.usage;

import android.os.Bundle;
import android.os.RemoteException;
import android.os.ServiceManager;

import com.android.internal.app.IUsageStats;
import com.android.internal.os.PkgUsageStats;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * jbr [r12]: usage of apps, from UsageStatsService. Empty unless the user gave the caller "usage access". Time in the
 * foreground is kept per local day for 8 days, per week for 5 weeks and per month for 7 months (yearly queries answer
 * with the months); last use for all time; events are the last 500 since boot.
 * @hide
 */
public final class UsageStatsManager {
    public static final int INTERVAL_BEST = 4;
    public static final int INTERVAL_DAILY = 0;
    public static final int INTERVAL_MONTHLY = 2;
    public static final int INTERVAL_WEEKLY = 1;
    public static final int INTERVAL_YEARLY = 3;
    public static final int STANDBY_BUCKET_ACTIVE = 10;
    public static final int STANDBY_BUCKET_FREQUENT = 30;
    public static final int STANDBY_BUCKET_RARE = 40;
    public static final int STANDBY_BUCKET_WORKING_SET = 20;

    private static final long DAY = 24 * 60 * 60 * 1000;

    public int getAppStandbyBucket() {   // jbr [AC214]: ACTIVE unless app standby is switched on
        try {
            return service().jbrGetAppBucket();
        } catch (RemoteException e) {
            return STANDBY_BUCKET_ACTIVE;
        }
    }

    /** jbr [AC214]: Android 10's elapsed time thresholds, by the time since the app was last used. @hide */
    public static int jbrBucket(long idleMillis) {
        if (idleMillis < DAY / 2) return STANDBY_BUCKET_ACTIVE;
        if (idleMillis < DAY) return STANDBY_BUCKET_WORKING_SET;
        if (idleMillis < 2 * DAY) return STANDBY_BUCKET_FREQUENT;
        return STANDBY_BUCKET_RARE;
    }
    public boolean isAppInactive(String p0) {
        try {
            return service().jbrIsAppInactive(p0);
        } catch (RemoteException e) {
            return false;
        }
    }
    public java.util.List<android.app.usage.ConfigurationStats> queryConfigurations(int p0, long p1, long p2) { return java.util.Collections.emptyList(); }
    public java.util.List<android.app.usage.EventStats> queryEventStats(int p0, long p1, long p2) { return java.util.Collections.emptyList(); }

    private static IUsageStats service() {
        return IUsageStats.Stub.asInterface(ServiceManager.getService("usagestats"));
    }

    public List<UsageStats> queryUsageStats(int intervalType, long beginTime, long endTime) {
        final List<UsageStats> result = new ArrayList<UsageStats>();
        final long now = System.currentTimeMillis();
        if (beginTime >= endTime) return result;
        try {
            // jbr [compat API 21]: one entry per app and local day, week or month
            final Bundle b = service().jbrQueryEvents(beginTime, endTime);
            if (b == null) return result;   // no usage access
            // the service marks a week row 1 ms and a month row 2 ms past midnight
            final int want = intervalType == INTERVAL_WEEKLY ? 1
                    : intervalType == INTERVAL_MONTHLY || intervalType == INTERVAL_YEARLY ? 2
                    : intervalType == INTERVAL_DAILY || beginTime >= now - 8 * DAY ? 0
                    : beginTime >= now - 35 * DAY ? 1 : 2;
            final long length = want == 0 ? DAY : want == 1 ? 7 * DAY : 31 * DAY;
            final long[] starts = b.getLongArray("dayStarts");
            final String[] packages = b.getStringArray("dayPackages");
            final long[] times = b.getLongArray("dayTimes");
            final long[] lastUsed = b.getLongArray("dayLastUsed");
            final Map<String, UsageStats> byPackage = new HashMap<String, UsageStats>();
            for (int i = 0; i < packages.length; i++) {
                if (starts[i] % 1000 != want) continue;
                final long start = starts[i] - want;
                final UsageStats s = UsageStats.jbrOf(packages[i], start, Math.min(start + length, now),
                        lastUsed[i], times[i]);
                byPackage.put(packages[i], s);
                result.add(s);
            }
            // apps used in the range but longer ago than the days kept: last use only
            final PkgUsageStats[] all = service().getAllPkgUsageStats();
            if (all == null) return result;
            for (PkgUsageStats p : all) {
                if (byPackage.containsKey(p.packageName) || p.componentResumeTimes == null) continue;
                long last = 0;
                for (Long t : p.componentResumeTimes.values()) last = Math.max(last, t);
                if (last >= beginTime && last < endTime) {
                    result.add(UsageStats.jbrOf(p.packageName, last, now, last, 0));
                }
            }
        } catch (SecurityException e) {
            // no usage access
        } catch (RemoteException e) {
            // system is going down
        }
        return result;
    }

    public Map<String, UsageStats> queryAndAggregateUsageStats(long beginTime, long endTime) {
        final Map<String, UsageStats> result = new HashMap<String, UsageStats>();
        for (UsageStats s : queryUsageStats(INTERVAL_BEST, beginTime, endTime)) {
            final UsageStats sum = result.get(s.getPackageName());
            if (sum == null) result.put(s.getPackageName(), s);
            else sum.add(s);
        }
        return result;
    }

    public UsageEvents queryEvents(long beginTime, long endTime) {
        try {
            final Bundle b = service().jbrQueryEvents(beginTime, endTime);
            if (b != null) {
                return new UsageEvents(b.getLongArray("times"), b.getIntArray("types"),
                        b.getStringArray("packages"), b.getStringArray("classes"));
            }
        } catch (RemoteException e) {
            // system is going down
        }
        return new UsageEvents();
    }

    public UsageEvents queryEventsForSelf(long beginTime, long endTime) { return new UsageEvents(); }
}
