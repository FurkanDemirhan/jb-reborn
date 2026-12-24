/* Hand-edited copy of the generated stub (overlay/jbr-compat-src wins). Licensed under the Apache License, Version 2.0. */

package android.telephony;

/**
 * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).
 * @hide
 */
public class SubscriptionManager {
    public static final String ACTION_DEFAULT_SMS_SUBSCRIPTION_CHANGED = "android.telephony.action.DEFAULT_SMS_SUBSCRIPTION_CHANGED";
    public static final String ACTION_DEFAULT_SUBSCRIPTION_CHANGED = "android.telephony.action.DEFAULT_SUBSCRIPTION_CHANGED";
    public static final String ACTION_MANAGE_SUBSCRIPTION_PLANS = "android.telephony.action.MANAGE_SUBSCRIPTION_PLANS";
    public static final String ACTION_REFRESH_SUBSCRIPTION_PLANS = "android.telephony.action.REFRESH_SUBSCRIPTION_PLANS";
    public static final int DATA_ROAMING_DISABLE = 0;
    public static final int DATA_ROAMING_ENABLE = 1;
    public static final int DEFAULT_SUBSCRIPTION_ID = 2147483647;
    public static final String EXTRA_SUBSCRIPTION_INDEX = "android.telephony.extra.SUBSCRIPTION_INDEX";
    public static final int INVALID_SIM_SLOT_INDEX = -1;
    public static final int INVALID_SUBSCRIPTION_ID = -1;
    public static final int SUBSCRIPTION_TYPE_LOCAL_SIM = 0;
    public static final int SUBSCRIPTION_TYPE_REMOTE_SIM = 1;
    public void addOnOpportunisticSubscriptionsChangedListener(java.util.concurrent.Executor p0, android.telephony.SubscriptionManager.OnOpportunisticSubscriptionsChangedListener p1) {  }
    // jbr [AC199]: the SIM cannot change while running, so only Android 10's initial callback exists
    public void addOnSubscriptionsChangedListener(final android.telephony.SubscriptionManager.OnSubscriptionsChangedListener listener) {
        android.os.Looper main = android.os.Looper.getMainLooper();
        if (listener != null && main != null) {
            new android.os.Handler(main).postAtTime(new Runnable() {
                public void run() {
                    listener.onSubscriptionsChanged();
                }
            }, listener, android.os.SystemClock.uptimeMillis());
        }
    }
    public void addSubscriptionsIntoGroup(java.util.List<java.lang.Integer> p0, android.os.ParcelUuid p1) { throw new SecurityException("addSubscriptionsIntoGroup requires carrier privileges or a system permission"); }   // jbr [compat API 29]: what Android 10 does for an ordinary app
    public boolean canManageSubscription(android.telephony.SubscriptionInfo p0) { if (!p0.isEmbedded()) throw new IllegalArgumentException("Not an embedded subscription"); return false; }   // jbr [compat API 28]
    public android.os.ParcelUuid createSubscriptionGroup(java.util.List<java.lang.Integer> p0) { throw new SecurityException("createSubscriptionGroup requires carrier privileges or a system permission"); }   // jbr [compat API 29]: what Android 10 does for an ordinary app
    public static android.telephony.SubscriptionManager from(android.content.Context p0) { return new android.telephony.SubscriptionManager(); }   // jbr: callers (e.g. Dialer apps) null-assert the result
    public java.util.List<android.telephony.SubscriptionInfo> getAccessibleSubscriptionInfoList() { return java.util.Collections.emptyList(); }
    public android.telephony.SubscriptionInfo getActiveSubscriptionInfo(int subId) { return subId == 0 ? jbrSim() : null; }
    public int getActiveSubscriptionInfoCount() { return jbrSim() == null ? 0 : 1; }
    public int getActiveSubscriptionInfoCountMax() { return 1; }
    public android.telephony.SubscriptionInfo getActiveSubscriptionInfoForSimSlotIndex(int slot) { return slot == 0 ? jbrSim() : null; }
    public java.util.List<android.telephony.SubscriptionInfo> getActiveSubscriptionInfoList() {
        java.util.ArrayList<android.telephony.SubscriptionInfo> list = new java.util.ArrayList<android.telephony.SubscriptionInfo>();
        android.telephony.SubscriptionInfo sim = jbrSim();
        if (sim != null) {
            list.add(sim);
        }
        return list;
    }
    // jbr [AC199]: subscription 0 is the one SIM; null when there is none or READ_PHONE_STATE is missing (lenient: no throw)
    private static android.telephony.SubscriptionInfo jbrSim() {
        android.telephony.TelephonyManager tm = android.telephony.TelephonyManager.getDefault();
        if (tm.getSimState() != android.telephony.TelephonyManager.SIM_STATE_READY) {
            return null;
        }
        try {
            String iccId = tm.getSimSerialNumber();   // the server checks READ_PHONE_STATE
            String operator = tm.getSimOperator();
            boolean known = operator != null && operator.length() > 3;
            String name = tm.getSimOperatorName();
            return new android.telephony.SubscriptionInfo(0, iccId, 0,
                    name == null || name.length() == 0 ? "SIM 1" : name, tm.getNetworkOperatorName(), 0,
                    tm.getLine1Number(), DATA_ROAMING_DISABLE, null, known ? operator.substring(0, 3) : null,
                    known ? operator.substring(3) : null, tm.getSimCountryIso());
        } catch (SecurityException e) {
            return null;
        }
    }
    public static int getDefaultDataSubscriptionId() { return jbrDefaultId(); }
    public static int getDefaultSmsSubscriptionId() { return jbrDefaultId(); }
    public static int getDefaultSubscriptionId() { return jbrDefaultId(); }
    public static int getDefaultVoiceSubscriptionId() { return jbrDefaultId(); }
    private static int jbrDefaultId() {   // jbr [compat API 24]: no SIM, no default subscription
        return android.telephony.TelephonyManager.getDefault().getSimState()
                == android.telephony.TelephonyManager.SIM_STATE_ABSENT ? INVALID_SUBSCRIPTION_ID : 0;
    }
    public java.util.List<android.telephony.SubscriptionInfo> getOpportunisticSubscriptions() { return java.util.Collections.emptyList(); }
    public static int getSlotIndex(int p0) { return isValidSubscriptionId(p0) ? 0 : INVALID_SIM_SLOT_INDEX; }
    public int[] getSubscriptionIds(int p0) { return p0 == 0 ? new int[] { 0 } : new int[0]; }
    public java.util.List<android.telephony.SubscriptionPlan> getSubscriptionPlans(int p0) { return java.util.Collections.emptyList(); }
    public java.util.List<android.telephony.SubscriptionInfo> getSubscriptionsInGroup(android.os.ParcelUuid p0) { return java.util.Collections.emptyList(); }
    public boolean isActiveSubscriptionId(int p0) { return p0 == 0; }
    public boolean isNetworkRoaming(int p0) {
        return p0 == 0 && android.telephony.TelephonyManager.getDefault().isNetworkRoaming();
    }
    public static boolean isUsableSubscriptionId(int p0) { return isValidSubscriptionId(p0); }
    public static boolean isValidSubscriptionId(int p0) { return p0 > INVALID_SUBSCRIPTION_ID && p0 != DEFAULT_SUBSCRIPTION_ID; }
    public void removeOnOpportunisticSubscriptionsChangedListener(android.telephony.SubscriptionManager.OnOpportunisticSubscriptionsChangedListener p0) {  }
    public void removeOnSubscriptionsChangedListener(android.telephony.SubscriptionManager.OnSubscriptionsChangedListener listener) {
        android.os.Looper main = android.os.Looper.getMainLooper();
        if (listener != null && main != null) {
            new android.os.Handler(main).removeCallbacksAndMessages(listener);
        }
    }
    public void removeSubscriptionsFromGroup(java.util.List<java.lang.Integer> p0, android.os.ParcelUuid p1) { throw new SecurityException("removeSubscriptionsFromGroup requires carrier privileges or a system permission"); }   // jbr [compat API 29]: what Android 10 does for an ordinary app
    public boolean setOpportunistic(boolean p0, int p1) { throw new SecurityException("setOpportunistic requires carrier privileges or a system permission"); }   // jbr [compat API 29]: what Android 10 does for an ordinary app
    public void setSubscriptionOverrideCongested(int p0, boolean p1, long p2) { throw new SecurityException("setSubscriptionOverrideCongested requires carrier privileges or a system permission"); }   // jbr [compat API 29]: what Android 10 does for an ordinary app
    public void setSubscriptionOverrideUnmetered(int p0, boolean p1, long p2) { throw new SecurityException("setSubscriptionOverrideUnmetered requires carrier privileges or a system permission"); }   // jbr [compat API 29]: what Android 10 does for an ordinary app
    public void setSubscriptionPlans(int p0, java.util.List<android.telephony.SubscriptionPlan> p1) { throw new SecurityException("setSubscriptionPlans requires carrier privileges or a system permission"); }   // jbr [compat API 29]: what Android 10 does for an ordinary app
    public void switchToSubscription(int p0, android.app.PendingIntent p1) {   // jbr [compat API 28]: no eSIM, report the error
        try {
            if (p1 != null) p1.send(2);   // EMBEDDED_SUBSCRIPTION_RESULT_ERROR
        } catch (android.app.PendingIntent.CanceledException e) {
            // nobody is waiting for the result
        }
    }
    /**
     * jbr [compat stub]. @hide
     */
    public static class OnOpportunisticSubscriptionsChangedListener {
        public OnOpportunisticSubscriptionsChangedListener() { }
        public void onOpportunisticSubscriptionsChanged() {  }
    }
    /**
     * jbr [compat stub]. @hide
     */
    public static class OnSubscriptionsChangedListener {
        public OnSubscriptionsChangedListener() { }
        public void onSubscriptionsChanged() {  }
    }
}
