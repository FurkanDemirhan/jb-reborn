/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.content.pm;

import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * jbr [compat API 25], hand-written. Shortcuts live in the system service (com.android.server.JbrShortcutService), which the
 * default launcher reads through LauncherApps. Without that service they are kept per process, as before. Pin requests go to the
 * default launcher's confirm activity, or else become the legacy INSTALL_SHORTCUT broadcast.
 */
public class ShortcutManager {
    private static final String TAG = "ShortcutManager";
    private static final String ACTION_INSTALL_SHORTCUT = "com.android.launcher.action.INSTALL_SHORTCUT";
    // Android 10's default max_shortcuts (ShortcutService.DEFAULT_MAX_SHORTCUTS_PER_APP)
    private static final int MAX_PER_ACTIVITY = 10;
    private static final LinkedHashMap<String, ShortcutInfo> sDynamic = new LinkedHashMap<String, ShortcutInfo>();
    private static final LinkedHashMap<String, ShortcutInfo> sPinned = new LinkedHashMap<String, ShortcutInfo>();
    private final Context mContext;

    /** @hide */
    public ShortcutManager(Context context) { mContext = context; }

    public boolean setDynamicShortcuts(List<ShortcutInfo> shortcuts) {
        Bundle r = publish(Service.OP_SET, shortcuts);
        if (r != null) return r.getBoolean(Service.OK);
        synchronized (sDynamic) { sDynamic.clear(); for (ShortcutInfo s : shortcuts) { s.mDynamic = true; sDynamic.put(s.getId(), s); } }
        return true;
    }
    public boolean addDynamicShortcuts(List<ShortcutInfo> shortcuts) {
        Bundle r = publish(Service.OP_ADD, shortcuts);
        if (r != null) return r.getBoolean(Service.OK);
        synchronized (sDynamic) { for (ShortcutInfo s : shortcuts) { s.mDynamic = true; sDynamic.put(s.getId(), s); } }
        return true;
    }
    public boolean updateShortcuts(List<ShortcutInfo> shortcuts) {
        Bundle r = publish(Service.OP_UPDATE, shortcuts);
        if (r != null) return r.getBoolean(Service.OK);
        synchronized (sDynamic) {
            for (ShortcutInfo s : shortcuts) {
                if (sDynamic.containsKey(s.getId())) { s.mDynamic = true; sDynamic.put(s.getId(), s); }
                if (sPinned.containsKey(s.getId())) { s.mPinned = true; sPinned.put(s.getId(), s); }
            }
        }
        return true;
    }
    public void removeDynamicShortcuts(List<String> ids) {
        if (sendIds(Service.OP_REMOVE, ids, null)) return;
        synchronized (sDynamic) { for (String id : ids) sDynamic.remove(id); }
    }
    public void removeAllDynamicShortcuts() {
        if (call(Service.OP_REMOVE_ALL, new Bundle()) != null) return;
        synchronized (sDynamic) { sDynamic.clear(); }
    }
    public void removeLongLivedShortcuts(List<String> ids) { removeDynamicShortcuts(ids); }
    public List<ShortcutInfo> getDynamicShortcuts() {
        List<ShortcutInfo> l = fetch(Service.FLAG_DYNAMIC);
        if (l != null) return l;
        synchronized (sDynamic) { return new ArrayList<ShortcutInfo>(sDynamic.values()); }
    }
    public List<ShortcutInfo> getManifestShortcuts() {
        List<ShortcutInfo> l = fetch(Service.FLAG_MANIFEST);
        return l != null ? l : new ArrayList<ShortcutInfo>();
    }
    public List<ShortcutInfo> getPinnedShortcuts() {
        List<ShortcutInfo> l = fetch(Service.FLAG_PINNED);
        if (l != null) return l;
        synchronized (sDynamic) { return new ArrayList<ShortcutInfo>(sPinned.values()); }
    }
    public void disableShortcuts(List<String> ids) { disableShortcuts(ids, null); }
    public void disableShortcuts(List<String> ids, CharSequence disabledMessage) {
        if (!sendIds(Service.OP_DISABLE, ids, disabledMessage)) setEnabled(ids, false);
    }
    public void enableShortcuts(List<String> ids) { if (!sendIds(Service.OP_ENABLE, ids, null)) setEnabled(ids, true); }
    private void setEnabled(List<String> ids, boolean en) {
        synchronized (sDynamic) { for (String id : ids) { ShortcutInfo s = sDynamic.get(id); if (s != null) s.mEnabled = en; s = sPinned.get(id); if (s != null) s.mEnabled = en; } }
    }
    public int getMaxShortcutCountPerActivity() { return MAX_PER_ACTIVITY; }
    public boolean isRateLimitingActive() {
        Bundle r = call(Service.OP_RATE_LIMITED, new Bundle());
        return r != null && r.getBoolean(Service.OK);
    }
    public int getIconMaxWidth() {
        // Android 10: 96dp, 48dp on low-RAM devices
        boolean lowRam = ((android.app.ActivityManager) mContext.getSystemService(Context.ACTIVITY_SERVICE)).isLowRamDevice();
        return (int) ((lowRam ? 48 : 96) * mContext.getResources().getDisplayMetrics().density);
    }
    public int getIconMaxHeight() { return getIconMaxWidth(); }
    public void reportShortcutUsed(String shortcutId) { }
    public boolean isRequestPinShortcutSupported() { return true; }

    public boolean requestPinShortcut(ShortcutInfo shortcut, IntentSender resultIntent) {
        Bundle args = new Bundle();
        args.putParcelable(Service.INFO, shortcut);
        args.putParcelable(Service.RESULT, resultIntent);
        Bundle r = call(Service.OP_REQUEST_PIN, args);
        boolean stored = r != null;
        if (stored) {
            if (r.getBoolean(Service.OK)) return true;   // the launcher asks the user
            ShortcutInfo known = r.getParcelable(Service.INFO);   // no such launcher: it is stored as pinned, install it the old way
            if (known != null) shortcut = known;
        }
        Intent install = createShortcutResultIntent(shortcut);
        install.setAction(ACTION_INSTALL_SHORTCUT);
        install.putExtra("duplicate", false);
        mContext.sendBroadcast(install);
        if (!stored) {
            shortcut.mPinned = true;
            synchronized (sDynamic) { sPinned.put(shortcut.getId(), shortcut); }
        }
        if (resultIntent != null) {
            try { resultIntent.sendIntent(mContext, 0, null, null, null); } catch (IntentSender.SendIntentException e) { Log.w(TAG, "result intent", e); }
        }
        return true;
    }

    /** The legacy launcher format: EXTRA_SHORTCUT_INTENT / _NAME / _ICON (bitmap) or _ICON_RESOURCE. */
    public Intent createShortcutResultIntent(ShortcutInfo shortcut) {
        Intent r = new Intent();
        r.putExtra(Intent.EXTRA_SHORTCUT_INTENT, shortcut.getIntent());
        r.putExtra(Intent.EXTRA_SHORTCUT_NAME, shortcut.getShortLabel() == null ? shortcut.getId() : shortcut.getShortLabel().toString());
        if (shortcut.getIcon() != null) {
            Drawable d = shortcut.getIcon().loadDrawable(mContext);
            Bitmap b = null;
            if (d instanceof BitmapDrawable) b = ((BitmapDrawable) d).getBitmap();
            else if (d != null) {
                int sz = getIconMaxWidth();
                b = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
                android.graphics.Canvas c = new android.graphics.Canvas(b); d.setBounds(0, 0, sz, sz); d.draw(c);
            }
            if (b != null) r.putExtra(Intent.EXTRA_SHORTCUT_ICON, b);
        } else {
            r.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE, Intent.ShortcutIconResource.fromContext(mContext, mContext.getApplicationInfo().icon));
        }
        return r;
    }

    private Bundle call(int op, Bundle args) {
        return Service.call(ServiceManager.getService(Service.NAME), op, mContext.getPackageName(), args);
    }

    private Bundle publish(int op, List<ShortcutInfo> shortcuts) {
        Bundle args = new Bundle();
        args.putParcelableArrayList(Service.LIST, new ArrayList<ShortcutInfo>(shortcuts));
        return call(op, args);
    }

    private boolean sendIds(int op, List<String> ids, CharSequence message) {
        Bundle args = new Bundle();
        args.putStringArrayList(Service.IDS, new ArrayList<String>(ids));
        if (message != null) args.putString(Service.MESSAGE, message.toString());
        return call(op, args) != null;
    }

    private List<ShortcutInfo> fetch(int flags) {
        Bundle args = new Bundle();
        args.putInt(Service.FLAGS, flags);
        Bundle r = call(Service.OP_GET, args);
        if (r == null) return null;
        ArrayList<ShortcutInfo> l = r.getParcelableArrayList(Service.LIST);
        return l != null ? l : new ArrayList<ShortcutInfo>();
    }

    /**
     * jbr [compat API 25]: the protocol of the system shortcut service. One transaction: op, calling package, arguments;
     * the reply is a Bundle. The service checks on every call that the calling uid owns the package.
     * @hide
     */
    public static final class Service {
        public static final String NAME = "shortcut";
        public static final String DESCRIPTOR = "jbr.IShortcutService";
        public static final int TRANSACT_CALL = IBinder.FIRST_CALL_TRANSACTION;
        /** oneway, system to listener: package name, typed list of ShortcutInfo */
        public static final int TRANSACT_CHANGED = IBinder.FIRST_CALL_TRANSACTION;

        // for the publishing app
        public static final int OP_SET = 1, OP_ADD = 2, OP_UPDATE = 3, OP_REMOVE = 4, OP_REMOVE_ALL = 5, OP_DISABLE = 6,
                OP_ENABLE = 7, OP_GET = 8, OP_RATE_LIMITED = 9, OP_REQUEST_PIN = 10, OP_REQUEST_PIN_WIDGET = 11;
        // for the default launcher
        public static final int OP_HAS_HOST_PERMISSION = 20, OP_QUERY = 21, OP_PIN = 22, OP_ICON = 23, OP_START = 24,
                OP_LISTEN = 25, OP_UNLISTEN = 26;
        // for the system's share menu
        public static final int OP_SHARE_TARGETS = 40;

        /** same values as LauncherApps.ShortcutQuery.FLAG_MATCH_* */
        public static final int FLAG_DYNAMIC = 1, FLAG_PINNED = 2, FLAG_MANIFEST = 8;

        public static final String OK = "ok", LIST = "list", IDS = "ids", ID = "id", INFO = "info", FLAGS = "flags",
                MESSAGE = "message", PACKAGE = "package", ACTIVITY = "activity", SINCE = "since", RESULT = "result",
                BOUNDS = "bounds", OPTIONS = "options", LISTENER = "listener", ICON = "icon", ICON_RES = "iconRes",
                ADAPTIVE = "adaptive";

        private Service() { }

        /**
         * For AppWidgetManager: with a null provider only answers whether the default launcher takes widget pin requests.
         */
        public static boolean requestPinAppWidget(Context context, android.content.ComponentName provider, Bundle extras,
                android.app.PendingIntent success) {
            Bundle args = new Bundle();
            android.content.ComponentName asked = provider != null ? provider
                    : new android.content.ComponentName(context.getPackageName(), "-");
            args.putParcelable(ACTIVITY, asked);
            args.putBoolean(OK, provider != null);
            args.putBundle(OPTIONS, extras);
            args.putParcelable(RESULT, success == null ? null : success.getIntentSender());
            Bundle r = call(ServiceManager.getService(NAME), OP_REQUEST_PIN_WIDGET, context.getPackageName(), args);
            return r != null && r.getBoolean(OK);
        }

        /** Returns null if the service is absent; throws what the service threw. */
        public static Bundle call(IBinder service, int op, String callingPackage, Bundle args) {
            if (service == null) return null;
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            try {
                data.writeInterfaceToken(DESCRIPTOR);
                data.writeInt(op);
                data.writeString(callingPackage);
                data.writeBundle(args);
                if (!service.transact(TRANSACT_CALL, data, reply, 0)) return null;
                reply.readException();
                Bundle r = reply.readBundle();
                return r != null ? r : new Bundle();
            } catch (RemoteException e) {
                Log.w(TAG, "shortcut service", e);
                return null;
            } finally {
                data.recycle();
                reply.recycle();
            }
        }
    }
}
