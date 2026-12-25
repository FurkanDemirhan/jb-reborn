/* Licensed under the Apache License, Version 2.0. */

package android.service.notification;

/**
 * jbr: Android 4.3 notification access; the system end is services JbrNotificationListeners (Messenger protocol below).
 * Ranking is derived here from each notification's priority; snoozing, hints and channel lists keep default behaviour.
 * @hide
 */
public abstract class NotificationListenerService extends android.app.Service {
    public static final int HINT_HOST_DISABLE_CALL_EFFECTS = 4;
    public static final int HINT_HOST_DISABLE_EFFECTS = 1;
    public static final int HINT_HOST_DISABLE_NOTIFICATION_EFFECTS = 2;
    public static final int INTERRUPTION_FILTER_ALARMS = 4;
    public static final int INTERRUPTION_FILTER_ALL = 1;
    public static final int INTERRUPTION_FILTER_NONE = 3;
    public static final int INTERRUPTION_FILTER_PRIORITY = 2;
    public static final int INTERRUPTION_FILTER_UNKNOWN = 0;
    public static final int NOTIFICATION_CHANNEL_OR_GROUP_ADDED = 1;
    public static final int NOTIFICATION_CHANNEL_OR_GROUP_DELETED = 3;
    public static final int NOTIFICATION_CHANNEL_OR_GROUP_UPDATED = 2;
    public static final int REASON_APP_CANCEL = 8;
    public static final int REASON_APP_CANCEL_ALL = 9;
    public static final int REASON_CANCEL = 2;
    public static final int REASON_CANCEL_ALL = 3;
    public static final int REASON_CHANNEL_BANNED = 17;
    public static final int REASON_CLICK = 1;
    public static final int REASON_ERROR = 4;
    public static final int REASON_GROUP_OPTIMIZATION = 13;
    public static final int REASON_GROUP_SUMMARY_CANCELED = 12;
    public static final int REASON_LISTENER_CANCEL = 10;
    public static final int REASON_LISTENER_CANCEL_ALL = 11;
    public static final int REASON_PACKAGE_BANNED = 7;
    public static final int REASON_PACKAGE_CHANGED = 5;
    public static final int REASON_PACKAGE_SUSPENDED = 14;
    public static final int REASON_PROFILE_TURNED_OFF = 15;
    public static final int REASON_SNOOZED = 18;
    public static final int REASON_TIMEOUT = 19;
    public static final int REASON_UNAUTOBUNDLED = 16;
    public static final int REASON_USER_STOPPED = 6;
    public static final String SERVICE_INTERFACE = "android.service.notification.NotificationListenerService";
    public static final int SUPPRESSED_EFFECT_SCREEN_OFF = 1;
    public static final int SUPPRESSED_EFFECT_SCREEN_ON = 2;
    /** @hide system to listener */
    public static final int JBR_CONNECTED = 1, JBR_POSTED = 2, JBR_REMOVED = 3;
    /** @hide listener to system */
    public static final int JBR_CANCEL = 1, JBR_CANCEL_ALL = 2;
    /** @hide jbr [AC209] */
    public static final int JBR_UNBIND = 3, JBR_HINTS = 4, JBR_SNOOZE = 5;
    /** @hide jbr [AC209] */
    public static final int JBR_HINTS_CHANGED = 4, JBR_DISCONNECTED = 5;
    private int mJbrHints;   // what all listeners together ask for

    private final java.util.LinkedHashMap<String, android.service.notification.StatusBarNotification> mActive =
            new java.util.LinkedHashMap<String, android.service.notification.StatusBarNotification>();
    private android.os.Messenger mSystem;
    private android.os.Messenger mMessenger;

    public NotificationListenerService() { }

    private void jbrHandle(android.os.Message m) {
        mSystem = m.replyTo;
        if (m.what == JBR_HINTS_CHANGED) {
            if (mJbrHints != m.arg1) onListenerHintsChanged(mJbrHints = m.arg1);
            return;
        }
        if (m.what == JBR_DISCONNECTED) {
            onListenerDisconnected();
            return;
        }
        if (m.what == JBR_CONNECTED) {
            onListenerConnected();
            return;
        }
        android.os.Bundle data = m.getData();
        data.setClassLoader(android.service.notification.StatusBarNotification.class.getClassLoader());
        android.service.notification.StatusBarNotification n = data.getParcelable("n");
        if (n == null) return;
        if (m.what == JBR_POSTED) {
            mActive.put(n.getKey(), n);
            if (m.arg1 == 0) onNotificationPosted(n, getCurrentRanking());
        } else if (m.what == JBR_REMOVED) {
            mActive.remove(n.getKey());
            onNotificationRemoved(n, getCurrentRanking(), REASON_CANCEL);
        }
    }

    private void jbrSend(int what, String pkg, String tag, int id) {
        if (mSystem == null) return;
        android.os.Message m = android.os.Message.obtain(null, what, id, 0);
        android.os.Bundle data = new android.os.Bundle();
        data.putString("pkg", pkg);
        data.putString("tag", tag);
        m.setData(data);
        try {
            mSystem.send(m);
        } catch (android.os.RemoteException e) {
            android.util.Log.w("NotificationListener", "system is gone", e);
        }
    }

    public void cancelAllNotifications() { jbrSend(JBR_CANCEL_ALL, null, null, 0); }
    public void cancelNotification(String p0, String p1, int p2) { jbrSend(JBR_CANCEL, p0, p1, p2); }
    public void cancelNotification(String p0) {
        android.service.notification.StatusBarNotification n = mActive.get(p0);
        if (n != null) cancelNotification(n.getPackageName(), n.getTag(), n.getId());
    }
    public void cancelNotifications(String[] p0) {
        if (p0 == null) cancelAllNotifications();
        else for (String key : p0) cancelNotification(key);
    }
    public void clearRequestedListenerHints() { jbrSend(JBR_HINTS, null, null, 0); }
    public android.service.notification.StatusBarNotification[] getActiveNotifications() {
        return mActive.values().toArray(new android.service.notification.StatusBarNotification[mActive.size()]);
    }
    public android.service.notification.StatusBarNotification[] getActiveNotifications(String[] p0) {
        if (p0 == null) return getActiveNotifications();
        java.util.ArrayList<android.service.notification.StatusBarNotification> found =
                new java.util.ArrayList<android.service.notification.StatusBarNotification>();
        for (String key : p0) if (mActive.containsKey(key)) found.add(mActive.get(key));
        return found.toArray(new android.service.notification.StatusBarNotification[found.size()]);
    }
    public int getCurrentInterruptionFilter() {   // jbr [compat API 21]: the same answer NotificationManager gives
        android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        return nm != null ? nm.getCurrentInterruptionFilter() : 0;
    }
    public int getCurrentListenerHints() { return mJbrHints; }
    public android.service.notification.NotificationListenerService.RankingMap getCurrentRanking() {
        // jbr [compat API 24]: rank by importance, newest first; importance is the legacy one from the priority
        java.util.ArrayList<android.service.notification.StatusBarNotification> sorted =
                new java.util.ArrayList<android.service.notification.StatusBarNotification>(mActive.values());
        java.util.Collections.sort(sorted, new java.util.Comparator<android.service.notification.StatusBarNotification>() {
            public int compare(android.service.notification.StatusBarNotification a,
                    android.service.notification.StatusBarNotification b) {
                int d = jbrImportance(b) - jbrImportance(a);
                if (d != 0) return d;
                return a.getPostTime() < b.getPostTime() ? 1 : a.getPostTime() > b.getPostTime() ? -1 : 0;
            }
        });
        String[] keys = new String[sorted.size()];
        int[] importance = new int[keys.length];
        String[] channels = new String[keys.length];
        for (int i = 0; i < keys.length; i++) {
            keys[i] = sorted.get(i).getKey();
            importance[i] = jbrImportance(sorted.get(i));
            channels[i] = sorted.get(i).getNotification().getChannelId();
        }
        return new RankingMap(keys, importance, channels);
    }

    private static int jbrImportance(android.service.notification.StatusBarNotification n) {
        // priority -2..2 -> IMPORTANCE_MIN(1)..HIGH(4)
        return Math.max(1, Math.min(4, n.getNotification().priority + 3));
    }
    public java.util.List<android.app.NotificationChannelGroup> getNotificationChannelGroups(String p0, android.os.UserHandle p1) { return java.util.Collections.emptyList(); }
    public java.util.List<android.app.NotificationChannel> getNotificationChannels(String p0, android.os.UserHandle p1) { return java.util.Collections.emptyList(); }
    public android.service.notification.StatusBarNotification[] getSnoozedNotifications() { return new android.service.notification.StatusBarNotification[0]; }
    public android.os.IBinder onBind(android.content.Intent p0) {
        if (p0 == null || !SERVICE_INTERFACE.equals(p0.getAction())) return null;
        if (mMessenger == null) {
            mMessenger = new android.os.Messenger(new android.os.Handler(android.os.Looper.getMainLooper()) {
                @Override
                public void handleMessage(android.os.Message m) { jbrHandle(m); }
            });
        }
        return mMessenger.getBinder();
    }
    public void onInterruptionFilterChanged(int p0) {  }
    public void onListenerConnected() {  }
    public void onListenerDisconnected() {  }
    public void onListenerHintsChanged(int p0) {  }
    public void onNotificationChannelGroupModified(String p0, android.os.UserHandle p1, android.app.NotificationChannelGroup p2, int p3) {  }
    public void onNotificationChannelModified(String p0, android.os.UserHandle p1, android.app.NotificationChannel p2, int p3) {  }
    public void onNotificationPosted(android.service.notification.StatusBarNotification p0) {  }
    public void onNotificationPosted(android.service.notification.StatusBarNotification p0, android.service.notification.NotificationListenerService.RankingMap p1) { onNotificationPosted(p0); }
    public void onNotificationRankingUpdate(android.service.notification.NotificationListenerService.RankingMap p0) {  }
    public void onNotificationRemoved(android.service.notification.StatusBarNotification p0) {  }
    public void onNotificationRemoved(android.service.notification.StatusBarNotification p0, android.service.notification.NotificationListenerService.RankingMap p1) { onNotificationRemoved(p0); }
    public void onNotificationRemoved(android.service.notification.StatusBarNotification p0, android.service.notification.NotificationListenerService.RankingMap p1, int p2) { onNotificationRemoved(p0, p1); }
    public void onSilentStatusBarIconsVisibilityChanged(boolean p0) {  }
    public void requestInterruptionFilter(int p0) {  }
    public void requestListenerHints(int p0) { jbrSend(JBR_HINTS, null, null, p0); }   // jbr [AC209]
    public static void requestRebind(android.content.ComponentName p0) {
        // jbr [AC209]: undoes requestUnbind(); only for the caller's own package
        if (p0 == null) return;
        android.os.Bundle arg = new android.os.Bundle();
        arg.putParcelable("component", p0);
        try {
            android.app.INotificationManager.Stub.asInterface(android.os.ServiceManager.getService("notification"))
                    .jbrChannels(p0.getPackageName(), android.os.UserHandle.myUserId(),
                            android.app.NotificationManager.JBR_LISTENER_REBIND, arg);
        } catch (android.os.RemoteException e) {
            android.util.Log.w("NotificationListener", "system is gone", e);
        }
    }
    public void requestUnbind() { jbrSend(JBR_UNBIND, null, null, 0); }   // jbr [AC209]
    public void setNotificationsShown(String[] p0) {  }
    public void snoozeNotification(String p0, long p1) {
        // jbr [AC209]: the system takes it away and posts it again after p1 ms
        android.service.notification.StatusBarNotification n = mActive.get(p0);
        if (n == null || p1 <= 0 || mSystem == null) return;
        android.os.Message m = android.os.Message.obtain(null, JBR_SNOOZE, n.getId(), 0);
        android.os.Bundle data = new android.os.Bundle();
        data.putString("pkg", n.getPackageName());
        data.putString("tag", n.getTag());
        data.putLong("ms", p1);
        m.setData(data);
        try {
            mSystem.send(m);
        } catch (android.os.RemoteException e) {
            android.util.Log.w("NotificationListener", "system is gone", e);
        }
    }
    public void updateNotificationChannel(String p0, android.os.UserHandle p1, android.app.NotificationChannel p2) {  }
    /**
     * jbr [compat API 24]: filled by RankingMap.getRanking; the constants are what a device without
     * do-not-disturb, bubbles, suspension or a notification assistant reports.
     * @hide
     */
    public static class Ranking {
        public static final int USER_SENTIMENT_NEGATIVE = -1;
        public static final int USER_SENTIMENT_NEUTRAL = 0;
        public static final int USER_SENTIMENT_POSITIVE = 1;
        private String mKey;
        private int mRank = -1;
        private int mImportance = -1000;   // IMPORTANCE_UNSPECIFIED
        private android.app.NotificationChannel mChannel;
        public Ranking() { }
        public boolean canBubble() { return false; }
        public boolean canShowBadge() { return mKey != null; }
        public android.app.NotificationChannel getChannel() { return mChannel; }
        public int getImportance() { return mImportance; }
        public CharSequence getImportanceExplanation() { return null; }
        public String getKey() { return mKey; }
        public long getLastAudiblyAlertedMillis() { return 0; }
        public String getOverrideGroupKey() { return null; }
        public int getRank() { return mRank; }
        public java.util.List<java.lang.CharSequence> getSmartReplies() { return java.util.Collections.emptyList(); }
        public int getSuppressedVisualEffects() { return 0; }
        public int getUserSentiment() { return 0; }
        public boolean isAmbient() { return mKey != null && mImportance < 2; }
        public boolean isSuspended() { return false; }
        public java.util.List<android.app.Notification.Action> getSmartActions() {
            return java.util.Collections.emptyList();
        }
        public boolean matchesInterruptionFilter() { return true; }   // jbr: no do-not-disturb, nothing is filtered
    }
    /**
     * jbr [compat stub]. @hide
     */
    public static class RankingMap implements android.os.Parcelable {
        public static final android.os.Parcelable.Creator<android.service.notification.NotificationListenerService.RankingMap> CREATOR =
                new android.os.Parcelable.Creator<android.service.notification.NotificationListenerService.RankingMap>() {
            public android.service.notification.NotificationListenerService.RankingMap createFromParcel(android.os.Parcel in) {
                return new RankingMap(in.createStringArray(), in.createIntArray(), in.createStringArray());
            }
            public android.service.notification.NotificationListenerService.RankingMap[] newArray(int size) { return new android.service.notification.NotificationListenerService.RankingMap[size]; }
        };
        private final String[] mKeys;
        private final int[] mImportance;
        private final String[] mChannels;
        public RankingMap() { this(new String[0], new int[0], new String[0]); }
        RankingMap(String[] keys, int[] importance, String[] channels) { mKeys = keys; mImportance = importance; mChannels = channels; }
        public int describeContents() { return 0; }
        public String[] getOrderedKeys() { return mKeys.clone(); }
        public boolean getRanking(String p0, android.service.notification.NotificationListenerService.Ranking p1) {
            for (int i = 0; i < mKeys.length; i++) {
                if (!mKeys[i].equals(p0)) continue;
                p1.mKey = mKeys[i];
                p1.mRank = i;
                p1.mImportance = mImportance[i];
                // the app's channel names stay in its own process: the id and importance are real, the name is the id
                String id = mChannels[i] != null ? mChannels[i] : "miscellaneous";
                p1.mChannel = new android.app.NotificationChannel(id,
                        "miscellaneous".equals(id) ? "Uncategorized" : id, mImportance[i]);
                return true;
            }
            return false;
        }
        public void writeToParcel(android.os.Parcel p0, int p1) {
            p0.writeStringArray(mKeys);
            p0.writeIntArray(mImportance);
            p0.writeStringArray(mChannels);
        }
    }
}
