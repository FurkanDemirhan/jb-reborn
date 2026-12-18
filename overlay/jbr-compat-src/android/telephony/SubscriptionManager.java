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
    public void addOnSubscriptionsChangedListener(android.telephony.SubscriptionManager.OnSubscriptionsChangedListener p0) {  }
    public void addSubscriptionsIntoGroup(java.util.List<java.lang.Integer> p0, android.os.ParcelUuid p1) {  }
    public boolean canManageSubscription(android.telephony.SubscriptionInfo p0) { return false; }
    public android.os.ParcelUuid createSubscriptionGroup(java.util.List<java.lang.Integer> p0) { return null; }
    public static android.telephony.SubscriptionManager from(android.content.Context p0) { return new android.telephony.SubscriptionManager(); }   // jbr: callers (e.g. Dialer apps) null-assert the result
    public java.util.List<android.telephony.SubscriptionInfo> getAccessibleSubscriptionInfoList() { return java.util.Collections.emptyList(); }
    public android.telephony.SubscriptionInfo getActiveSubscriptionInfo(int p0) { return null; }
    public int getActiveSubscriptionInfoCount() { return 0; }
    public int getActiveSubscriptionInfoCountMax() { return 1; }
    public android.telephony.SubscriptionInfo getActiveSubscriptionInfoForSimSlotIndex(int p0) { return null; }
    public java.util.List<android.telephony.SubscriptionInfo> getActiveSubscriptionInfoList() { return java.util.Collections.emptyList(); }
    public static int getDefaultDataSubscriptionId() { return 0; }
    public static int getDefaultSmsSubscriptionId() { return 0; }
    public static int getDefaultSubscriptionId() { return 0; }
    public static int getDefaultVoiceSubscriptionId() { return 0; }
    public java.util.List<android.telephony.SubscriptionInfo> getOpportunisticSubscriptions() { return java.util.Collections.emptyList(); }
    public static int getSlotIndex(int p0) { return isValidSubscriptionId(p0) ? 0 : INVALID_SIM_SLOT_INDEX; }
    public int[] getSubscriptionIds(int p0) { return p0 == 0 ? new int[] { 0 } : new int[0]; }
    public java.util.List<android.telephony.SubscriptionPlan> getSubscriptionPlans(int p0) { return java.util.Collections.emptyList(); }
    public java.util.List<android.telephony.SubscriptionInfo> getSubscriptionsInGroup(android.os.ParcelUuid p0) { return java.util.Collections.emptyList(); }
    public boolean isActiveSubscriptionId(int p0) { return p0 == 0; }
    public boolean isNetworkRoaming(int p0) { return false; }
    public static boolean isUsableSubscriptionId(int p0) { return isValidSubscriptionId(p0); }
    public static boolean isValidSubscriptionId(int p0) { return p0 > INVALID_SUBSCRIPTION_ID && p0 != DEFAULT_SUBSCRIPTION_ID; }
    public void removeOnOpportunisticSubscriptionsChangedListener(android.telephony.SubscriptionManager.OnOpportunisticSubscriptionsChangedListener p0) {  }
    public void removeOnSubscriptionsChangedListener(android.telephony.SubscriptionManager.OnSubscriptionsChangedListener p0) {  }
    public void removeSubscriptionsFromGroup(java.util.List<java.lang.Integer> p0, android.os.ParcelUuid p1) {  }
    public boolean setOpportunistic(boolean p0, int p1) { return false; }
    public void setSubscriptionOverrideCongested(int p0, boolean p1, long p2) {  }
    public void setSubscriptionOverrideUnmetered(int p0, boolean p1, long p2) {  }
    public void setSubscriptionPlans(int p0, java.util.List<android.telephony.SubscriptionPlan> p1) {  }
    public void switchToSubscription(int p0, android.app.PendingIntent p1) {  }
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
