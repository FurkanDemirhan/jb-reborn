/* jbr hand-written override of a generated class: empty (never null) results, there is no usage accounting on 4.2.2. Licensed under the Apache License, Version 2.0. */

package android.app.usage;

/**
 * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).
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
    public int getAppStandbyBucket() { return STANDBY_BUCKET_ACTIVE; }
    public boolean isAppInactive(String p0) { return false; }
    public java.util.Map<java.lang.String,android.app.usage.UsageStats> queryAndAggregateUsageStats(long p0, long p1) { return java.util.Collections.emptyMap(); }
    public java.util.List<android.app.usage.ConfigurationStats> queryConfigurations(int p0, long p1, long p2) { return java.util.Collections.emptyList(); }
    public java.util.List<android.app.usage.EventStats> queryEventStats(int p0, long p1, long p2) { return java.util.Collections.emptyList(); }
    public android.app.usage.UsageEvents queryEvents(long p0, long p1) { return new android.app.usage.UsageEvents(); }
    public android.app.usage.UsageEvents queryEventsForSelf(long p0, long p1) { return new android.app.usage.UsageEvents(); }
    public java.util.List<android.app.usage.UsageStats> queryUsageStats(int p0, long p1, long p2) { return java.util.Collections.emptyList(); }
}
