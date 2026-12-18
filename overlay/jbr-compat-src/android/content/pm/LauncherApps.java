/* Hand-edited copy of the generated stub with a real implementation over PackageManager (overlay/jbr-compat-src wins). Licensed under the Apache License, Version 2.0. */

package android.content.pm;

/**
 * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).
 * @hide
 */
public class LauncherApps {
    private final android.content.Context mContext;
    private final android.content.pm.PackageManager mPm;
    private final java.util.HashMap<Callback, android.content.BroadcastReceiver> mReceivers = new java.util.HashMap<Callback, android.content.BroadcastReceiver>();
    /** @hide */
    public LauncherApps(android.content.Context context) { mContext = context; mPm = context.getPackageManager(); }
    public static final String ACTION_CONFIRM_PIN_APPWIDGET = "android.content.pm.action.CONFIRM_PIN_APPWIDGET";
    public static final String ACTION_CONFIRM_PIN_SHORTCUT = "android.content.pm.action.CONFIRM_PIN_SHORTCUT";
    public static final String EXTRA_PIN_ITEM_REQUEST = "android.content.pm.extra.PIN_ITEM_REQUEST";
    public java.util.List<android.content.pm.LauncherActivityInfo> getActivityList(String packageName, android.os.UserHandle user) {
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_MAIN, null).addCategory(android.content.Intent.CATEGORY_LAUNCHER);
        if (packageName != null) i.setPackage(packageName);
        java.util.ArrayList<android.content.pm.LauncherActivityInfo> out = new java.util.ArrayList<android.content.pm.LauncherActivityInfo>();
        for (android.content.pm.ResolveInfo ri : mPm.queryIntentActivities(i, 0)) out.add(new android.content.pm.LauncherActivityInfo(mContext, ri));
        return out;
    }
    public java.util.List<android.content.pm.PackageInstaller.SessionInfo> getAllPackageInstallerSessions() { return java.util.Collections.emptyList(); }
    public android.content.pm.ApplicationInfo getApplicationInfo(String packageName, int flags, android.os.UserHandle user) throws android.content.pm.PackageManager.NameNotFoundException {
        return mPm.getApplicationInfo(packageName, flags);
    }
    public android.content.pm.LauncherApps.PinItemRequest getPinItemRequest(android.content.Intent p0) { return null; }
    public java.util.List<android.os.UserHandle> getProfiles() {
        java.util.ArrayList<android.os.UserHandle> l = new java.util.ArrayList<android.os.UserHandle>(); l.add(android.os.Process.myUserHandle()); return l;
    }
    public android.graphics.drawable.Drawable getShortcutBadgedIconDrawable(android.content.pm.ShortcutInfo p0, int p1) { return null; }
    public android.content.IntentSender getShortcutConfigActivityIntent(android.content.pm.LauncherActivityInfo p0) { return null; }
    public java.util.List<android.content.pm.LauncherActivityInfo> getShortcutConfigActivityList(String p0, android.os.UserHandle p1) { return java.util.Collections.emptyList(); }
    public android.graphics.drawable.Drawable getShortcutIconDrawable(android.content.pm.ShortcutInfo p0, int p1) { return null; }
    public java.util.List<android.content.pm.ShortcutInfo> getShortcuts(android.content.pm.LauncherApps.ShortcutQuery p0, android.os.UserHandle p1) { return java.util.Collections.emptyList(); }
    public android.os.Bundle getSuspendedPackageLauncherExtras(String p0, android.os.UserHandle p1) { return null; }
    public boolean hasShortcutHostPermission() { return false; }
    public boolean isActivityEnabled(android.content.ComponentName component, android.os.UserHandle user) {
        try { android.content.pm.ActivityInfo ai = mPm.getActivityInfo(component, 0); return ai.enabled && ai.applicationInfo.enabled; } catch (android.content.pm.PackageManager.NameNotFoundException e) { return false; }
    }
    public boolean isPackageEnabled(String packageName, android.os.UserHandle user) {
        try { return mPm.getApplicationInfo(packageName, 0).enabled; } catch (android.content.pm.PackageManager.NameNotFoundException e) { return false; }
    }
    public void pinShortcuts(String p0, java.util.List<java.lang.String> p1, android.os.UserHandle p2) {  }
    public void registerCallback(android.content.pm.LauncherApps.Callback callback) { registerCallback(callback, null); }
    public void registerCallback(final android.content.pm.LauncherApps.Callback callback, android.os.Handler handler) {
        if (callback == null) return;
        synchronized (mReceivers) {
            if (mReceivers.containsKey(callback)) return;
            android.content.BroadcastReceiver r = new android.content.BroadcastReceiver() {
                @Override public void onReceive(android.content.Context c, android.content.Intent intent) {
                    android.net.Uri d = intent.getData(); String pkg = d != null ? d.getSchemeSpecificPart() : null; if (pkg == null) return;
                    boolean replacing = intent.getBooleanExtra(android.content.Intent.EXTRA_REPLACING, false);
                    android.os.UserHandle u = android.os.Process.myUserHandle(); String a = intent.getAction();
                    if (android.content.Intent.ACTION_PACKAGE_ADDED.equals(a)) { if (replacing) callback.onPackageChanged(pkg, u); else callback.onPackageAdded(pkg, u); }
                    else if (android.content.Intent.ACTION_PACKAGE_REMOVED.equals(a)) { if (!replacing) callback.onPackageRemoved(pkg, u); }
                    else if (android.content.Intent.ACTION_PACKAGE_CHANGED.equals(a)) callback.onPackageChanged(pkg, u);
                }
            };
            android.content.IntentFilter f = new android.content.IntentFilter();
            f.addAction(android.content.Intent.ACTION_PACKAGE_ADDED); f.addAction(android.content.Intent.ACTION_PACKAGE_REMOVED); f.addAction(android.content.Intent.ACTION_PACKAGE_CHANGED); f.addDataScheme("package");
            mContext.registerReceiver(r, f, null, handler);
            mReceivers.put(callback, r);
        }
    }
    public void registerPackageInstallerSessionCallback(java.util.concurrent.Executor p0, android.content.pm.PackageInstaller.SessionCallback p1) {  }
    public android.content.pm.LauncherActivityInfo resolveActivity(android.content.Intent intent, android.os.UserHandle user) {
        android.content.pm.ResolveInfo ri = mPm.resolveActivity(intent, 0);
        return ri != null && ri.activityInfo != null ? new android.content.pm.LauncherActivityInfo(mContext, ri) : null;
    }
    public boolean shouldHideFromSuggestions(String p0, android.os.UserHandle p1) { return false; }
    public void startAppDetailsActivity(android.content.ComponentName component, android.os.UserHandle user, android.graphics.Rect sourceBounds, android.os.Bundle opts) {
        android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", component.getPackageName(), null))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        mContext.startActivity(i, opts);
    }
    public void startMainActivity(android.content.ComponentName component, android.os.UserHandle user, android.graphics.Rect sourceBounds, android.os.Bundle opts) {
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setComponent(component)
                .setFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        if (sourceBounds != null) i.setSourceBounds(sourceBounds);
        mContext.startActivity(i, opts);
    }
    public void startPackageInstallerSessionDetailsActivity(android.content.pm.PackageInstaller.SessionInfo p0, android.graphics.Rect p1, android.os.Bundle p2) {  }
    public void startShortcut(String p0, String p1, android.graphics.Rect p2, android.os.Bundle p3, android.os.UserHandle p4) {  }
    public void startShortcut(android.content.pm.ShortcutInfo p0, android.graphics.Rect p1, android.os.Bundle p2) {  }
    public void unregisterCallback(android.content.pm.LauncherApps.Callback callback) {
        synchronized (mReceivers) { android.content.BroadcastReceiver r = mReceivers.remove(callback); if (r != null) mContext.unregisterReceiver(r); }
    }
    public void unregisterPackageInstallerSessionCallback(android.content.pm.PackageInstaller.SessionCallback p0) {  }
    /**
     * jbr [compat stub]. @hide
     */
    public static abstract class Callback {
        public Callback() { }
        public abstract void onPackageAdded(String p0, android.os.UserHandle p1);
        public abstract void onPackageChanged(String p0, android.os.UserHandle p1);
        public abstract void onPackageRemoved(String p0, android.os.UserHandle p1);
        public abstract void onPackagesAvailable(String[] p0, android.os.UserHandle p1, boolean p2);
        public void onPackagesSuspended(String[] p0, android.os.UserHandle p1) {  }
        public void onPackagesSuspended(String[] p0, android.os.UserHandle p1, android.os.Bundle p2) {  }
        public abstract void onPackagesUnavailable(String[] p0, android.os.UserHandle p1, boolean p2);
        public void onPackagesUnsuspended(String[] p0, android.os.UserHandle p1) {  }
        public void onShortcutsChanged(String p0, java.util.List<android.content.pm.ShortcutInfo> p1, android.os.UserHandle p2) {  }
    }
    /**
     * jbr [compat stub]. @hide
     */
    public static final class PinItemRequest implements android.os.Parcelable {
        public static final android.os.Parcelable.Creator<android.content.pm.LauncherApps.PinItemRequest> CREATOR =
                new android.os.Parcelable.Creator<android.content.pm.LauncherApps.PinItemRequest>() {
            public android.content.pm.LauncherApps.PinItemRequest createFromParcel(android.os.Parcel in) { return new PinItemRequest(); }
            public android.content.pm.LauncherApps.PinItemRequest[] newArray(int size) { return new android.content.pm.LauncherApps.PinItemRequest[size]; }
        };
        public static final int REQUEST_TYPE_APPWIDGET = 2;
        public static final int REQUEST_TYPE_SHORTCUT = 1;
        public boolean accept(android.os.Bundle p0) { return false; }
        public boolean accept() { return false; }
        public int describeContents() { return 0; }
        public android.appwidget.AppWidgetProviderInfo getAppWidgetProviderInfo(android.content.Context p0) { return null; }
        public android.os.Bundle getExtras() { return null; }
        public int getRequestType() { return 0; }
        public android.content.pm.ShortcutInfo getShortcutInfo() { return null; }
        public boolean isValid() { return false; }
        public void writeToParcel(android.os.Parcel p0, int p1) {  }
    }
    /**
     * jbr [compat stub]. @hide
     */
    public static class ShortcutQuery {
        public static final int FLAG_GET_KEY_FIELDS_ONLY = 4;
        public static final int FLAG_MATCH_DYNAMIC = 1;
        public static final int FLAG_MATCH_MANIFEST = 8;
        public static final int FLAG_MATCH_PINNED = 2;
        public static final int FLAG_MATCH_PINNED_BY_ANY_LAUNCHER = 1024;
        public ShortcutQuery() { }
        public android.content.pm.LauncherApps.ShortcutQuery setActivity(android.content.ComponentName p0) { return this; }
        public android.content.pm.LauncherApps.ShortcutQuery setChangedSince(long p0) { return this; }
        public android.content.pm.LauncherApps.ShortcutQuery setPackage(String p0) { return this; }
        public android.content.pm.LauncherApps.ShortcutQuery setQueryFlags(int p0) { return this; }
        public android.content.pm.LauncherApps.ShortcutQuery setShortcutIds(java.util.List<java.lang.String> p0) { return this; }
    }
}
