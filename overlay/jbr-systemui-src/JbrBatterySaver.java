/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.android.systemui;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.ServiceManager;
import android.provider.Settings;
import android.util.Log;
import android.view.IWindowManager;

/**
 * jbr [C96]: opt-in battery saver (Android 5.0 "battery saver", reduced to what 4.2.2 can do without touching the kernel):
 * while on, window/transition/animator scales are at most 0.5, automatic sync is off, a manual screen brightness is capped at 80/255 and the
 * screen timeout at 30 s, with an ongoing notification (tap = turn off). Everything it changes is remembered in Settings.System
 * jbr_battery_saver_prev and put back when it ends, but only where the user did not change the value in the meantime.
 * Switch: Settings.System jbr_battery_saver (0/1); automatic start: jbr_battery_saver_trigger = battery percent (0 = never, default),
 * it then ends by itself when the phone is plugged in or the charge is 5 points above the trigger.
 * Not done (shortcut): CPU governor / frequency cap (device specific), background-data restriction, location changes.
 */
public class JbrBatterySaver extends SystemUI {
    private static final String TAG = "JbrBatterySaver";
    public static final String KEY_ON = "jbr_battery_saver";
    public static final String KEY_TRIGGER = "jbr_battery_saver_trigger";
    private static final String KEY_AUTO = "jbr_battery_saver_auto";   // 1 = the current "on" was started by the trigger
    private static final String KEY_PREV = "jbr_battery_saver_prev";
    private static final String ACTION_OFF = "com.android.systemui.jbr.BATTERY_SAVER_OFF";
    private static final int NOTIF_ID = 0x4a425331;
    private static final float ANIM_MAX = 0.5f;
    private static final int BRIGHTNESS_CAP = 80;
    private static final int TIMEOUT_CAP_MS = 30000;

    private ContentResolver mCr;
    private Handler mHandler;
    private boolean mBatteryRegistered;

    @Override
    public void start() {
        mCr = mContext.getContentResolver();
        mHandler = new Handler();
        ContentObserver obs = new ContentObserver(mHandler) {
            @Override public void onChange(boolean selfChange) { sync(); }
        };
        mCr.registerContentObserver(Settings.System.getUriFor(KEY_ON), false, obs);
        mCr.registerContentObserver(Settings.System.getUriFor(KEY_TRIGGER), false, obs);
        mContext.registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) { Settings.System.putInt(mCr, KEY_ON, 0); Settings.System.putInt(mCr, KEY_AUTO, 0); }
        }, new IntentFilter(ACTION_OFF));
        sync();
    }

    private void sync() {
        if (Settings.System.getInt(mCr, KEY_TRIGGER, 0) > 0 && !mBatteryRegistered) {
            mBatteryRegistered = true;
            mContext.registerReceiver(mBattery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        }
        apply(Settings.System.getInt(mCr, KEY_ON, 0) == 1);
    }

    private final BroadcastReceiver mBattery = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            int trigger = Settings.System.getInt(mCr, KEY_TRIGGER, 0);
            if (trigger <= 0) return;
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 100);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int pct = scale > 0 ? level * 100 / scale : level;
            boolean plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            boolean on = Settings.System.getInt(mCr, KEY_ON, 0) == 1;
            if (!on && !plugged && pct <= trigger) {
                Settings.System.putInt(mCr, KEY_AUTO, 1);
                Settings.System.putInt(mCr, KEY_ON, 1);
            } else if (on && Settings.System.getInt(mCr, KEY_AUTO, 0) == 1 && (plugged || pct >= trigger + 5)) {
                Settings.System.putInt(mCr, KEY_AUTO, 0);
                Settings.System.putInt(mCr, KEY_ON, 0);
            }
        }
    };

    /** prev format: a0,a1,a2|sync|bright|timeout  (each part: "-" = not touched; applied values follow after ';' for the unchanged check) */
    private void apply(boolean on) {
        String prev = Settings.System.getString(mCr, KEY_PREV);
        NotificationManager nm = (NotificationManager) mContext.getSystemService(Context.NOTIFICATION_SERVICE);
        if (on && prev == null) {
            try {
                StringBuilder sb = new StringBuilder();
                IWindowManager wm = IWindowManager.Stub.asInterface(ServiceManager.getService(Context.WINDOW_SERVICE));
                float[] a = wm.getAnimationScales();
                float[] n = new float[a.length];
                for (int k = 0; k < a.length; k++) { n[k] = Math.min(a[k], ANIM_MAX); sb.append(k == 0 ? "" : ",").append(a[k]); }
                wm.setAnimationScales(n);
                sb.append('|').append(ContentResolver.getMasterSyncAutomatically() ? 1 : 0);
                ContentResolver.setMasterSyncAutomatically(false);
                int bm = Settings.System.getInt(mCr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
                int br = Settings.System.getInt(mCr, Settings.System.SCREEN_BRIGHTNESS, 128);
                if (bm == 0 && br > BRIGHTNESS_CAP) {
                    sb.append('|').append(br);
                    Settings.System.putInt(mCr, Settings.System.SCREEN_BRIGHTNESS, BRIGHTNESS_CAP);
                } else sb.append("|-");
                int to = Settings.System.getInt(mCr, Settings.System.SCREEN_OFF_TIMEOUT, 60000);
                if (to > TIMEOUT_CAP_MS) {
                    sb.append('|').append(to);
                    Settings.System.putInt(mCr, Settings.System.SCREEN_OFF_TIMEOUT, TIMEOUT_CAP_MS);
                } else sb.append("|-");
                Settings.System.putString(mCr, KEY_PREV, sb.toString());
                Notification.Builder b = new Notification.Builder(mContext)
                        .setSmallIcon(android.R.drawable.ic_lock_idle_low_battery)
                        .setContentTitle("Battery saver is on")
                        .setContentText("Tap to turn it off")
                        .setOngoing(true)
                        .setContentIntent(PendingIntent.getBroadcast(mContext, 0, new Intent(ACTION_OFF), PendingIntent.FLAG_UPDATE_CURRENT));
                nm.notify(NOTIF_ID, b.build());
            } catch (Exception e) {
                Log.w(TAG, "turning on failed", e);
            }
        } else if (!on && prev != null) {
            try {
                String[] p = prev.split("\\|", -1);
                IWindowManager wm = IWindowManager.Stub.asInterface(ServiceManager.getService(Context.WINDOW_SERVICE));
                String[] a = p[0].split(",");
                float[] cur = wm.getAnimationScales();
                float[] old = new float[cur.length];
                for (int k = 0; k < cur.length; k++) {
                    old[k] = k < a.length ? Float.parseFloat(a[k]) : cur[k];
                    // keep a scale the user changed in the meantime (only restore if it is still what we set)
                    if (Math.abs(cur[k] - Math.min(old[k], ANIM_MAX)) > 0.001f) old[k] = cur[k];
                }
                wm.setAnimationScales(old);
                if ("1".equals(p[1])) ContentResolver.setMasterSyncAutomatically(true);
                if (p.length > 2 && !"-".equals(p[2]) && Settings.System.getInt(mCr, Settings.System.SCREEN_BRIGHTNESS, 0) == BRIGHTNESS_CAP) {
                    Settings.System.putInt(mCr, Settings.System.SCREEN_BRIGHTNESS, Integer.parseInt(p[2]));
                }
                if (p.length > 3 && !"-".equals(p[3]) && Settings.System.getInt(mCr, Settings.System.SCREEN_OFF_TIMEOUT, 0) == TIMEOUT_CAP_MS) {
                    Settings.System.putInt(mCr, Settings.System.SCREEN_OFF_TIMEOUT, Integer.parseInt(p[3]));
                }
            } catch (Exception e) {
                Log.w(TAG, "restore failed", e);
            }
            Settings.System.putString(mCr, KEY_PREV, null);
            nm.cancel(NOTIF_ID);
        }
    }
}
