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
import android.util.Log;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * jbr [compat API 25], hand-written. 4.2 launchers have no shortcut service: dynamic shortcuts are kept per process (accepted, not
 * shown — no long-press menus on 4.2 launchers), pin requests become the launcher's legacy INSTALL_SHORTCUT broadcast, which the stock
 * Launcher2 (and most third-party launchers) turn into a real home-screen shortcut.
 */
public class ShortcutManager {
    private static final String TAG = "ShortcutManager";
    private static final String ACTION_INSTALL_SHORTCUT = "com.android.launcher.action.INSTALL_SHORTCUT";
    private static final int MAX_PER_ACTIVITY = 4;
    private static final LinkedHashMap<String, ShortcutInfo> sDynamic = new LinkedHashMap<String, ShortcutInfo>();
    private static final LinkedHashMap<String, ShortcutInfo> sPinned = new LinkedHashMap<String, ShortcutInfo>();
    private final Context mContext;

    /** @hide */
    public ShortcutManager(Context context) { mContext = context; }

    public boolean setDynamicShortcuts(List<ShortcutInfo> shortcuts) {
        synchronized (sDynamic) { sDynamic.clear(); for (ShortcutInfo s : shortcuts) { s.mDynamic = true; sDynamic.put(s.getId(), s); } }
        return true;
    }
    public boolean addDynamicShortcuts(List<ShortcutInfo> shortcuts) {
        synchronized (sDynamic) { for (ShortcutInfo s : shortcuts) { s.mDynamic = true; sDynamic.put(s.getId(), s); } }
        return true;
    }
    public boolean updateShortcuts(List<ShortcutInfo> shortcuts) {
        synchronized (sDynamic) {
            for (ShortcutInfo s : shortcuts) {
                if (sDynamic.containsKey(s.getId())) { s.mDynamic = true; sDynamic.put(s.getId(), s); }
                if (sPinned.containsKey(s.getId())) { s.mPinned = true; sPinned.put(s.getId(), s); }
            }
        }
        return true;
    }
    public void removeDynamicShortcuts(List<String> ids) { synchronized (sDynamic) { for (String id : ids) sDynamic.remove(id); } }
    public void removeAllDynamicShortcuts() { synchronized (sDynamic) { sDynamic.clear(); } }
    public void removeLongLivedShortcuts(List<String> ids) { removeDynamicShortcuts(ids); }
    public List<ShortcutInfo> getDynamicShortcuts() { synchronized (sDynamic) { return new ArrayList<ShortcutInfo>(sDynamic.values()); } }
    public List<ShortcutInfo> getManifestShortcuts() { return new ArrayList<ShortcutInfo>(); }
    public List<ShortcutInfo> getPinnedShortcuts() { synchronized (sDynamic) { return new ArrayList<ShortcutInfo>(sPinned.values()); } }
    public void disableShortcuts(List<String> ids) { setEnabled(ids, false); }
    public void disableShortcuts(List<String> ids, CharSequence disabledMessage) { setEnabled(ids, false); }
    public void enableShortcuts(List<String> ids) { setEnabled(ids, true); }
    private void setEnabled(List<String> ids, boolean en) {
        synchronized (sDynamic) { for (String id : ids) { ShortcutInfo s = sDynamic.get(id); if (s != null) s.mEnabled = en; s = sPinned.get(id); if (s != null) s.mEnabled = en; } }
    }
    public int getMaxShortcutCountPerActivity() { return MAX_PER_ACTIVITY; }
    public boolean isRateLimitingActive() { return false; }
    public int getIconMaxWidth() { return (int) (48 * mContext.getResources().getDisplayMetrics().density); }
    public int getIconMaxHeight() { return getIconMaxWidth(); }
    public void reportShortcutUsed(String shortcutId) { }
    public boolean isRequestPinShortcutSupported() { return true; }

    public boolean requestPinShortcut(ShortcutInfo shortcut, IntentSender resultIntent) {
        Intent install = createShortcutResultIntent(shortcut);
        install.setAction(ACTION_INSTALL_SHORTCUT);
        install.putExtra("duplicate", false);
        mContext.sendBroadcast(install);
        shortcut.mPinned = true;
        synchronized (sDynamic) { sPinned.put(shortcut.getId(), shortcut); }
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
}
