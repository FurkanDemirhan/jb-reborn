/* Hand-edited copy of the generated stub with a real implementation over PackageManager and the shortcut service (overlay/jbr-compat-src wins). Licensed under the Apache License, Version 2.0. */

package android.content.pm;

/**
 * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).
 * @hide
 */
public class LauncherApps {
    private final android.content.Context mContext;
    private final android.content.pm.PackageManager mPm;
    private final java.util.HashMap<Callback, android.content.BroadcastReceiver> mReceivers = new java.util.HashMap<Callback, android.content.BroadcastReceiver>();
    private final java.util.HashMap<Callback, android.os.IBinder> mListeners = new java.util.HashMap<Callback, android.os.IBinder>();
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
    public android.content.pm.LauncherApps.PinItemRequest getPinItemRequest(android.content.Intent intent) {
        return intent == null ? null : (PinItemRequest) intent.getParcelableExtra(EXTRA_PIN_ITEM_REQUEST);
    }
    public java.util.List<android.os.UserHandle> getProfiles() {
        java.util.ArrayList<android.os.UserHandle> l = new java.util.ArrayList<android.os.UserHandle>(); l.add(android.os.Process.myUserHandle()); return l;
    }
    public android.graphics.drawable.Drawable getShortcutBadgedIconDrawable(android.content.pm.ShortcutInfo info, int density) { return getShortcutIconDrawable(info, density); }
    public android.content.IntentSender getShortcutConfigActivityIntent(android.content.pm.LauncherActivityInfo p0) { return null; }
    public java.util.List<android.content.pm.LauncherActivityInfo> getShortcutConfigActivityList(String p0, android.os.UserHandle p1) { return java.util.Collections.emptyList(); }
    // jbr [compat API 25]: shortcuts come from the system service, which allows these calls to the default launcher only
    public android.graphics.drawable.Drawable getShortcutIconDrawable(android.content.pm.ShortcutInfo info, int density) {
        android.graphics.drawable.Icon icon = info.getIcon();   // only set on a shortcut that waits in a pin request
        int res = 0;
        if (icon != null) {
            if (icon.getType() == android.graphics.drawable.Icon.TYPE_RESOURCE) res = icon.getResId();
            else return icon.loadDrawable(mContext);
        } else {
            android.os.Bundle args = shortcutArgs(info.getPackage(), info.getId());
            android.os.Bundle r = call(ShortcutManager.Service.OP_ICON, args);
            if (r == null) return null;
            byte[] png = r.getByteArray(ShortcutManager.Service.ICON);
            if (png != null) {
                android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeByteArray(png, 0, png.length);
                return b == null ? null : new android.graphics.drawable.BitmapDrawable(mContext.getResources(), b);
            }
            res = r.getInt(ShortcutManager.Service.ICON_RES);
        }
        if (res == 0) return null;
        try {
            android.content.res.Resources resources = mPm.getResourcesForApplication(info.getPackage());
            return density != 0 ? resources.getDrawableForDensity(res, density) : resources.getDrawable(res);
        } catch (android.content.pm.PackageManager.NameNotFoundException e) { return null;
        } catch (android.content.res.Resources.NotFoundException e) { return null; }
    }
    public java.util.List<android.content.pm.ShortcutInfo> getShortcuts(android.content.pm.LauncherApps.ShortcutQuery query, android.os.UserHandle user) {
        android.os.Bundle args = new android.os.Bundle();
        args.putInt(ShortcutManager.Service.FLAGS, query.mFlags);
        args.putString(ShortcutManager.Service.PACKAGE, query.mPackage);
        args.putParcelable(ShortcutManager.Service.ACTIVITY, query.mActivity);
        args.putLong(ShortcutManager.Service.SINCE, query.mChangedSince);
        if (query.mIds != null) args.putStringArrayList(ShortcutManager.Service.IDS, new java.util.ArrayList<String>(query.mIds));
        android.os.Bundle r = call(ShortcutManager.Service.OP_QUERY, args);
        java.util.ArrayList<android.content.pm.ShortcutInfo> l = null;
        if (r != null) l = r.getParcelableArrayList(ShortcutManager.Service.LIST);
        return l != null ? l : new java.util.ArrayList<android.content.pm.ShortcutInfo>();
    }
    private android.os.Bundle call(int op, android.os.Bundle args) {
        return ShortcutManager.Service.call(android.os.ServiceManager.getService(ShortcutManager.Service.NAME), op, mContext.getPackageName(), args);
    }
    private static android.os.Bundle shortcutArgs(String packageName, String id) {
        android.os.Bundle args = new android.os.Bundle();
        args.putString(ShortcutManager.Service.PACKAGE, packageName);
        args.putString(ShortcutManager.Service.ID, id);
        return args;
    }
    public android.os.Bundle getSuspendedPackageLauncherExtras(String p0, android.os.UserHandle p1) { return null; }
    public boolean hasShortcutHostPermission() {
        android.os.Bundle r = call(ShortcutManager.Service.OP_HAS_HOST_PERMISSION, new android.os.Bundle());
        return r != null && r.getBoolean(ShortcutManager.Service.OK);
    }
    public boolean isActivityEnabled(android.content.ComponentName component, android.os.UserHandle user) {
        try { android.content.pm.ActivityInfo ai = mPm.getActivityInfo(component, 0); return ai.enabled && ai.applicationInfo.enabled; } catch (android.content.pm.PackageManager.NameNotFoundException e) { return false; }
    }
    public boolean isPackageEnabled(String packageName, android.os.UserHandle user) {
        try { return mPm.getApplicationInfo(packageName, 0).enabled; } catch (android.content.pm.PackageManager.NameNotFoundException e) { return false; }
    }
    public void pinShortcuts(String packageName, java.util.List<java.lang.String> ids, android.os.UserHandle user) {
        android.os.Bundle args = shortcutArgs(packageName, null);
        args.putStringArrayList(ShortcutManager.Service.IDS, new java.util.ArrayList<String>(ids));
        call(ShortcutManager.Service.OP_PIN, args);
    }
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
            listenForShortcuts(callback, handler != null ? handler : new android.os.Handler(android.os.Looper.getMainLooper()));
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
    public void startShortcut(String packageName, String id, android.graphics.Rect sourceBounds, android.os.Bundle options, android.os.UserHandle user) {
        android.os.Bundle args = shortcutArgs(packageName, id);   // only the names go over: the intent is the stored one
        args.putParcelable(ShortcutManager.Service.BOUNDS, sourceBounds);
        args.putBundle(ShortcutManager.Service.OPTIONS, options);
        android.os.Bundle r = call(ShortcutManager.Service.OP_START, args);
        if (r == null || !r.getBoolean(ShortcutManager.Service.OK)) throw new android.content.ActivityNotFoundException("Shortcut could not be started");
    }
    public void startShortcut(android.content.pm.ShortcutInfo info, android.graphics.Rect sourceBounds, android.os.Bundle options) {
        startShortcut(info.getPackage(), info.getId(), sourceBounds, options, info.getUserHandle());
    }
    private void listenForShortcuts(final Callback callback, final android.os.Handler handler) {
        android.os.Binder listener = new android.os.Binder() {
            @Override protected boolean onTransact(int code, android.os.Parcel data, android.os.Parcel reply, int flags) throws android.os.RemoteException {
                if (code != ShortcutManager.Service.TRANSACT_CHANGED || android.os.Binder.getCallingUid() != android.os.Process.SYSTEM_UID) {
                    return super.onTransact(code, data, reply, flags);
                }
                data.enforceInterface(ShortcutManager.Service.DESCRIPTOR);
                final String pkg = data.readString();
                final java.util.ArrayList<ShortcutInfo> list = data.createTypedArrayList(ShortcutInfo.CREATOR);
                handler.post(new Runnable() {
                    public void run() { callback.onShortcutsChanged(pkg, list, android.os.Process.myUserHandle()); }
                });
                return true;
            }
        };
        android.os.Bundle args = new android.os.Bundle();
        args.putIBinder(ShortcutManager.Service.LISTENER, listener);
        try {
            call(ShortcutManager.Service.OP_LISTEN, args);
            mListeners.put(callback, listener);
        } catch (SecurityException e) {
            // a context whose package is not ours: package callbacks still work, as before
            android.util.Log.w("LauncherApps", "No shortcut callbacks", e);
        }
    }
    public void unregisterCallback(android.content.pm.LauncherApps.Callback callback) {
        synchronized (mReceivers) {
            android.content.BroadcastReceiver r = mReceivers.remove(callback); if (r != null) mContext.unregisterReceiver(r);
            android.os.IBinder listener = mListeners.remove(callback);
            if (listener != null) {
                android.os.Bundle args = new android.os.Bundle();
                args.putIBinder(ShortcutManager.Service.LISTENER, listener);
                call(ShortcutManager.Service.OP_UNLISTEN, args);
            }
        }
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
     * jbr [compat API 26]: what the launcher's confirm activity gets. accept() works once, through a binder that the
     * system service keeps for this request.
     * @hide
     */
    public static final class PinItemRequest implements android.os.Parcelable {
        public static final android.os.Parcelable.Creator<android.content.pm.LauncherApps.PinItemRequest> CREATOR =
                new android.os.Parcelable.Creator<android.content.pm.LauncherApps.PinItemRequest>() {
            public android.content.pm.LauncherApps.PinItemRequest createFromParcel(android.os.Parcel in) {
                return new PinItemRequest(in.readInt(), (ShortcutInfo) in.readParcelable(null),
                        (android.content.ComponentName) in.readParcelable(null), in.readBundle(), in.readStrongBinder());
            }
            public android.content.pm.LauncherApps.PinItemRequest[] newArray(int size) { return new android.content.pm.LauncherApps.PinItemRequest[size]; }
        };
        public static final int REQUEST_TYPE_APPWIDGET = 2;
        public static final int REQUEST_TYPE_SHORTCUT = 1;
        /** @hide transactions on the request binder */
        public static final int TRANSACT_ACCEPT = android.os.IBinder.FIRST_CALL_TRANSACTION, TRANSACT_IS_VALID = TRANSACT_ACCEPT + 1;
        /** @hide */
        public static final String DESCRIPTOR = "jbr.IPinItemRequest";
        private final int mType;
        private final ShortcutInfo mShortcut;
        private final android.content.ComponentName mProvider;
        private final android.os.Bundle mExtras;
        private final android.os.IBinder mRequest;
        /** @hide */
        public PinItemRequest(int type, ShortcutInfo shortcut, android.content.ComponentName provider, android.os.Bundle extras, android.os.IBinder request) {
            mType = type; mShortcut = shortcut; mProvider = provider; mExtras = extras; mRequest = request;
        }
        public boolean accept(android.os.Bundle options) { return transact(TRANSACT_ACCEPT, options); }
        public boolean accept() { return accept(null); }
        public int describeContents() { return 0; }
        public android.appwidget.AppWidgetProviderInfo getAppWidgetProviderInfo(android.content.Context context) {
            if (mProvider == null) return null;
            for (android.appwidget.AppWidgetProviderInfo i : android.appwidget.AppWidgetManager.getInstance(context).getInstalledProviders()) {
                if (mProvider.equals(i.provider)) return i;
            }
            return null;
        }
        public android.os.Bundle getExtras() { return mExtras; }
        public int getRequestType() { return mType; }
        public android.content.pm.ShortcutInfo getShortcutInfo() { return mShortcut; }
        public boolean isValid() { return transact(TRANSACT_IS_VALID, null); }
        public void writeToParcel(android.os.Parcel dest, int flags) {
            dest.writeInt(mType); dest.writeParcelable(mShortcut, flags); dest.writeParcelable(mProvider, flags);
            dest.writeBundle(mExtras); dest.writeStrongBinder(mRequest);
        }
        private boolean transact(int code, android.os.Bundle options) {
            android.os.Parcel data = android.os.Parcel.obtain();
            android.os.Parcel reply = android.os.Parcel.obtain();
            try {
                data.writeInterfaceToken(DESCRIPTOR);
                data.writeBundle(options);
                if (!mRequest.transact(code, data, reply, 0)) return false;
                reply.readException();
                return reply.readInt() != 0;
            } catch (android.os.RemoteException e) {
                return false;
            } finally {
                data.recycle();
                reply.recycle();
            }
        }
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
        int mFlags;
        String mPackage;
        android.content.ComponentName mActivity;
        long mChangedSince;
        java.util.List<java.lang.String> mIds;
        public ShortcutQuery() { }
        public android.content.pm.LauncherApps.ShortcutQuery setActivity(android.content.ComponentName activity) { mActivity = activity; return this; }
        public android.content.pm.LauncherApps.ShortcutQuery setChangedSince(long changedSince) { mChangedSince = changedSince; return this; }
        public android.content.pm.LauncherApps.ShortcutQuery setPackage(String packageName) { mPackage = packageName; return this; }
        public android.content.pm.LauncherApps.ShortcutQuery setQueryFlags(int queryFlags) { mFlags = queryFlags; return this; }
        public android.content.pm.LauncherApps.ShortcutQuery setShortcutIds(java.util.List<java.lang.String> ids) { mIds = ids; return this; }
    }
}
