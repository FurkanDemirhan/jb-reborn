/* jbr hand-written override of a generated class. Licensed under the Apache License, Version 2.0. */

package android.app.usage;

import android.net.ConnectivityManager;
import android.net.INetworkStatsService;
import android.net.INetworkStatsSession;
import android.net.NetworkStatsHistory;
import android.net.NetworkTemplate;
import android.os.RemoteException;
import android.os.ServiceManager;

/**
 * jbr [compat API 23]: network usage from the 4.2 statistics service. What a caller may see is decided by the service:
 * only its own uid, unless it has usage access (then every app and the device totals).
 * shortcut: no usage callbacks; metered/roaming are not recorded by 4.2 and always read as ALL.
 * @hide
 */
public class NetworkStatsManager {
    public android.app.usage.NetworkStats queryDetails(int networkType, String subscriberId, long startTime, long endTime)
            throws android.os.RemoteException, java.lang.SecurityException {
        final NetworkTemplate template = templateOrNull(networkType, subscriberId);
        if (template == null) return null;
        final INetworkStatsSession session = open();
        try {
            // the service only lists the uids this caller may see
            final int[] uids = session.getSummaryForAllUid(template, startTime, endTime, false).getUniqueUids();
            final NetworkStatsHistory[] histories = new NetworkStatsHistory[uids.length];
            for (int i = 0; i < uids.length; i++) {
                histories[i] = session.getHistoryForUid(template, uids[i], android.net.NetworkStats.SET_ALL,
                        android.net.NetworkStats.TAG_NONE, NetworkStatsHistory.FIELD_ALL);
            }
            return new android.app.usage.NetworkStats(uids, histories, NetworkStats.Bucket.TAG_NONE,
                    NetworkStats.Bucket.STATE_ALL, startTime, endTime);
        } finally {
            session.close();
        }
    }

    public android.app.usage.NetworkStats queryDetailsForUid(int networkType, String subscriberId, long startTime,
            long endTime, int uid) throws java.lang.SecurityException {
        return queryDetailsForUidTagState(networkType, subscriberId, startTime, endTime, uid,
                NetworkStats.Bucket.TAG_NONE, NetworkStats.Bucket.STATE_ALL);
    }

    public android.app.usage.NetworkStats queryDetailsForUidTag(int networkType, String subscriberId, long startTime,
            long endTime, int uid, int tag) throws java.lang.SecurityException {
        return queryDetailsForUidTagState(networkType, subscriberId, startTime, endTime, uid, tag,
                NetworkStats.Bucket.STATE_ALL);
    }

    public android.app.usage.NetworkStats queryDetailsForUidTagState(int networkType, String subscriberId,
            long startTime, long endTime, int uid, int tag, int state) throws java.lang.SecurityException {
        final NetworkTemplate template = createTemplate(networkType, subscriberId);
        final int set = state == NetworkStats.Bucket.STATE_DEFAULT ? android.net.NetworkStats.SET_DEFAULT
                : state == NetworkStats.Bucket.STATE_FOREGROUND ? android.net.NetworkStats.SET_FOREGROUND
                : android.net.NetworkStats.SET_ALL;
        try {
            final INetworkStatsSession session = open();
            try {
                return new android.app.usage.NetworkStats(new int[] { uid }, new NetworkStatsHistory[] {
                        session.getHistoryForUid(template, uid, set, tag, NetworkStatsHistory.FIELD_ALL) },
                        tag, state, startTime, endTime);
            } finally {
                session.close();
            }
        } catch (RemoteException e) {
            return null;
        }
    }

    public android.app.usage.NetworkStats querySummary(int networkType, String subscriberId, long startTime, long endTime)
            throws android.os.RemoteException, java.lang.SecurityException {
        final NetworkTemplate template = templateOrNull(networkType, subscriberId);
        if (template == null) return null;
        return new android.app.usage.NetworkStats(summary(template, startTime, endTime), startTime, endTime);
    }

    public android.app.usage.NetworkStats.Bucket querySummaryForDevice(int networkType, String subscriberId,
            long startTime, long endTime) throws android.os.RemoteException, java.lang.SecurityException {
        final NetworkTemplate template = templateOrNull(networkType, subscriberId);
        if (template == null) return null;
        final INetworkStatsSession session = open();
        try {
            return NetworkStats.total(session.getSummaryForNetwork(template, startTime, endTime), startTime, endTime);
        } finally {
            session.close();
        }
    }

    public android.app.usage.NetworkStats.Bucket querySummaryForUser(int networkType, String subscriberId,
            long startTime, long endTime) throws android.os.RemoteException, java.lang.SecurityException {
        final NetworkTemplate template = templateOrNull(networkType, subscriberId);
        if (template == null) return null;
        return NetworkStats.total(summary(template, startTime, endTime), startTime, endTime);
    }

    private static INetworkStatsSession open() throws RemoteException {
        return INetworkStatsService.Stub.asInterface(ServiceManager.getService("netstats")).openSession();
    }

    private static android.net.NetworkStats summary(NetworkTemplate template, long start, long end)
            throws RemoteException {
        final INetworkStatsSession session = open();
        try {
            return session.getSummaryForAllUid(template, start, end, false);
        } finally {
            session.close();
        }
    }

    private static NetworkTemplate templateOrNull(int networkType, String subscriberId) {
        try {
            return createTemplate(networkType, subscriberId);
        } catch (IllegalArgumentException e) {
            return null;   // as Android 10
        }
    }

    private static NetworkTemplate createTemplate(int networkType, String subscriberId) {
        if (networkType == ConnectivityManager.TYPE_MOBILE) {
            return subscriberId == null ? NetworkTemplate.buildTemplateMobileWildcard()
                    : NetworkTemplate.buildTemplateMobileAll(subscriberId);
        }
        if (networkType == ConnectivityManager.TYPE_WIFI) return NetworkTemplate.buildTemplateWifiWildcard();
        throw new IllegalArgumentException("Cannot create template for network type " + networkType);
    }

    public void registerUsageCallback(int p0, String p1, long p2, android.app.usage.NetworkStatsManager.UsageCallback p3) {  }
    public void registerUsageCallback(int p0, String p1, long p2, android.app.usage.NetworkStatsManager.UsageCallback p3, android.os.Handler p4) {  }
    public void unregisterUsageCallback(android.app.usage.NetworkStatsManager.UsageCallback p0) {  }
    /**
     * jbr [compat stub]. @hide
     */
    public static abstract class UsageCallback {
        public UsageCallback() { }
        public abstract void onThresholdReached(int p0, String p1);
    }
}
