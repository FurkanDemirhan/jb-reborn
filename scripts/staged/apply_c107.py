#!/usr/bin/env python3
"""C107 (docs/04 AC88, docs/09 #4): Opt-in floating heads-up notifications
(Settings.System jbr_headsup, default 0).
- Registers JbrHeadsUp in SystemUIService (only a ContentObserver when off; zero
  overlay windows when off or idle).
- Hooks PhoneStatusBar.addNotification / updateNotification / removeNotification
  and exposes PhoneWindowManager.mTopIsFullscreen via async sys.jbr_fullscreen.
- Floats banners for priority >= HIGH or fullScreenIntent while screen is on and
  not in a fullscreen app, honoring C91 DND (zen_mode). Supports tap-to-open,
  horizontal/upward swipe-to-dismiss, and 5 s auto-hide.
- Adds Settings > JB-Reborn > Notifications > Heads-up notifications toggle.
Apply when no build runs; commit on jbr-dev in frameworks/base and packages/apps/Settings."""
import os

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
FB = R + "/aosp-4.2.2/frameworks/base/"
ST = R + "/aosp-4.2.2/packages/apps/Settings/"

JBR_HEADSUP_JAVA = r'''/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.android.systemui;

import android.app.ActivityManagerNative;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.android.internal.statusbar.IStatusBarService;
import com.android.internal.statusbar.StatusBarNotification;

/**
 * jbr [C107] (docs/04 AC88, docs/09 #4): Opt-in floating heads-up notifications
 * (Settings.System jbr_headsup, default 0).
 *
 * Shows a floating top overlay banner for notifications with priority >= HIGH
 * (1/2) or a non-null fullScreenIntent while the screen is on and no fullscreen
 * app is active, honoring DND rules from C91 (zen_mode). Supports tap-to-open,
 * horizontal/up swipe-to-dismiss, and ~5 s auto-hide. Zero windows or timers
 * allocated when disabled or idle.
 */
public class JbrHeadsUp extends SystemUI {
    private static final String TAG = "JbrHeadsUp";
    public static final String KEY = "jbr_headsup";
    private static final long AUTO_HIDE_MS = 5000L;

    private static JbrHeadsUp sInstance;
    private static IStatusBarService sBarService;

    private ContentResolver mCr;
    private Handler mHandler;
    private WindowManager mWm;
    private PowerManager mPm;
    private boolean mEnabled;
    private float mDensity;
    private int mTouchSlop;

    private FrameLayout mRoot;
    private View mCard;
    private IBinder mActiveKey;
    private StatusBarNotification mActiveSbn;

    private final Runnable mAutoHide = new Runnable() {
        @Override
        public void run() {
            hideBanner();
        }
    };

    @Override
    public void start() {
        sInstance = this;
        mCr = mContext.getContentResolver();
        mHandler = new Handler();
        mWm = (WindowManager) mContext.getSystemService(Context.WINDOW_SERVICE);
        mPm = (PowerManager) mContext.getSystemService(Context.POWER_SERVICE);
        mDensity = mContext.getResources().getDisplayMetrics().density;
        mTouchSlop = ViewConfiguration.get(mContext).getScaledTouchSlop();

        mCr.registerContentObserver(Settings.System.getUriFor(KEY), false,
                new ContentObserver(mHandler) {
                    @Override
                    public void onChange(boolean selfChange) {
                        syncSetting();
                    }
                });
        syncSetting();
    }

    private void syncSetting() {
        mEnabled = Settings.System.getInt(mCr, KEY, 0) == 1;
        if (!mEnabled) {
            hideBanner();
        }
    }

    public static void setBarService(IStatusBarService barService) {
        sBarService = barService;
    }

    public static void notifyPosted(final IBinder key, final StatusBarNotification sbn,
            final boolean isUpdate, final boolean statusBarSuppressed) {
        final JbrHeadsUp inst = sInstance;
        if (inst == null || !inst.mEnabled || key == null || sbn == null) {
            return;
        }
        inst.mHandler.post(new Runnable() {
            @Override
            public void run() {
                inst.handlePosted(key, sbn, isUpdate, statusBarSuppressed);
            }
        });
    }

    public static void notifyRemoved(final IBinder key) {
        final JbrHeadsUp inst = sInstance;
        if (inst == null || key == null) {
            return;
        }
        inst.mHandler.post(new Runnable() {
            @Override
            public void run() {
                if (inst.mActiveKey == key) {
                    inst.hideBanner();
                }
            }
        });
    }

    private void handlePosted(IBinder key, StatusBarNotification sbn,
            boolean isUpdate, boolean statusBarSuppressed) {
        if (!mEnabled || mPm == null || !mPm.isScreenOn()) {
            return;
        }
        final Notification n = sbn.notification;
        if (n == null) {
            return;
        }
        if (isUpdate && key != mActiveKey && (n.flags & Notification.FLAG_ONLY_ALERT_ONCE) != 0) {
            return;
        }
        if (statusBarSuppressed || SystemProperties.getBoolean("sys.jbr_fullscreen", false)) {
            return;
        }
        final boolean qualifies = (n.priority >= Notification.PRIORITY_HIGH)
                || (n.fullScreenIntent != null);
        if (!qualifies) {
            return;
        }
        if ((n.flags & Notification.FLAG_ONGOING_EVENT) != 0 && n.fullScreenIntent == null) {
            return;
        }
        if (jbrZenSuppresses(sbn.pkg, n)) {
            return;
        }
        showBanner(key, sbn);
    }

    // Mirrors C91 NotificationManagerService.jbrZenSuppresses rules.
    private boolean jbrZenSuppresses(String pkg, Notification n) {
        int z = Settings.Global.getInt(mCr, "zen_mode", 0);
        if (z == 0) return false;
        String cat = n.category;
        if (cat == null && n.extras != null) cat = n.extras.getString("jbr.category");
        boolean alarm = "alarm".equals(cat) || "com.android.deskclock".equals(pkg);
        if (z == 2) return true;
        if (z == 3) return !alarm;
        if (alarm || n.priority >= Notification.PRIORITY_MAX) return false;
        if ("call".equals(cat) || "msg".equals(cat) || "event".equals(cat) || "reminder".equals(cat)) {
            return false;
        }
        return !("com.android.phone".equals(pkg) || "com.android.mms".equals(pkg) || "android".equals(pkg));
    }

    private void showBanner(IBinder key, StatusBarNotification sbn) {
        hideBanner();

        final int pad = Math.round(8 * mDensity);
        FrameLayout root = new FrameLayout(mContext);
        root.setPadding(pad, Math.round(6 * mDensity), pad, pad);

        LinearLayout card = new LinearLayout(mContext);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF0181A1D);
        bg.setCornerRadius(6 * mDensity);
        bg.setStroke(Math.max(1, Math.round(1.5f * mDensity)), 0xFF33B5E5);
        card.setBackgroundDrawable(bg);

        View body = null;
        if (sbn.notification.contentView != null) {
            try {
                body = sbn.notification.contentView.apply(mContext, card);
            } catch (RuntimeException e) {
                Log.w(TAG, "contentView.apply failed for " + sbn.pkg, e);
            }
        }
        if (body == null) {
            TextView tv = new TextView(mContext);
            int tp = Math.round(12 * mDensity);
            tv.setPadding(tp, tp, tp, tp);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(14);
            tv.setMaxLines(2);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            CharSequence fallback = sbn.notification.tickerText;
            if (fallback == null) fallback = sbn.pkg;
            tv.setText(fallback);
            body = tv;
        }
        card.addView(body, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(card, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        mRoot = root;
        mCard = card;
        mActiveKey = key;
        mActiveSbn = sbn;
        attachTouchHandler(card, sbn);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.FILL_HORIZONTAL;
        lp.y = Math.round(25 * mDensity);
        lp.setTitle("JbrHeadsUp");

        try {
            mWm.addView(root, lp);
        } catch (RuntimeException e) {
            Log.w(TAG, "addView failed", e);
            mRoot = null;
            mCard = null;
            mActiveKey = null;
            mActiveSbn = null;
            return;
        }

        mHandler.removeCallbacks(mAutoHide);
        mHandler.postDelayed(mAutoHide, AUTO_HIDE_MS);
    }

    private void attachTouchHandler(final View card, final StatusBarNotification sbn) {
        card.setOnTouchListener(new View.OnTouchListener() {
            private float mDownX;
            private float mDownY;
            private int mMode; // 0=none, 1=horiz, 2=up

            @Override
            public boolean onTouch(View v, MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        mDownX = ev.getRawX();
                        mDownY = ev.getRawY();
                        mMode = 0;
                        mHandler.removeCallbacks(mAutoHide);
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = ev.getRawX() - mDownX;
                        float dy = ev.getRawY() - mDownY;
                        if (mMode == 0) {
                            if (Math.abs(dx) > mTouchSlop && Math.abs(dx) >= Math.abs(dy)) {
                                mMode = 1;
                            } else if (dy < -mTouchSlop) {
                                mMode = 2;
                            }
                        }
                        if (mMode == 1) {
                            card.setTranslationX(dx);
                            float w = Math.max(240 * mDensity, card.getWidth());
                            card.setAlpha(Math.max(0.25f, 1.0f - Math.abs(dx) / w));
                        } else if (mMode == 2) {
                            card.setTranslationY(Math.min(0f, dy));
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP: {
                        float dx = ev.getRawX() - mDownX;
                        float dy = ev.getRawY() - mDownY;
                        float dismissDx = Math.max(56 * mDensity, card.getWidth() * 0.25f);
                        if (mMode == 1 && Math.abs(dx) >= dismissDx) {
                            boolean clearable = (sbn.notification.flags
                                    & (Notification.FLAG_ONGOING_EVENT | Notification.FLAG_NO_CLEAR)) == 0;
                            hideBanner();
                            if (clearable && sBarService != null) {
                                try {
                                    sBarService.onNotificationClear(sbn.pkg, sbn.tag, sbn.id);
                                } catch (RemoteException ignored) {
                                }
                            }
                        } else if (mMode == 2 && dy <= -32 * mDensity) {
                            hideBanner();
                        } else if (Math.abs(dx) <= mTouchSlop && Math.abs(dy) <= mTouchSlop) {
                            openNotification(sbn);
                        } else {
                            card.setTranslationX(0f);
                            card.setTranslationY(0f);
                            card.setAlpha(1.0f);
                            mHandler.postDelayed(mAutoHide, AUTO_HIDE_MS);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_CANCEL:
                        card.setTranslationX(0f);
                        card.setTranslationY(0f);
                        card.setAlpha(1.0f);
                        mHandler.postDelayed(mAutoHide, AUTO_HIDE_MS);
                        return true;
                }
                return false;
            }
        });
    }

    private void openNotification(StatusBarNotification sbn) {
        hideBanner();
        PendingIntent pi = sbn.notification.contentIntent;
        if (pi != null) {
            try {
                if (pi.isActivity()) {
                    ActivityManagerNative.getDefault().resumeAppSwitches();
                    ActivityManagerNative.getDefault().dismissKeyguardOnNextActivity();
                }
            } catch (RemoteException ignored) {
            }
            try {
                pi.send();
            } catch (PendingIntent.CanceledException ignored) {
            }
        }
        if (sBarService != null) {
            try {
                sBarService.onNotificationClick(sbn.pkg, sbn.tag, sbn.id);
            } catch (RemoteException ignored) {
            }
        }
    }

    private void hideBanner() {
        if (mHandler != null) {
            mHandler.removeCallbacks(mAutoHide);
        }
        if (mRoot != null && mWm != null) {
            try {
                mWm.removeViewImmediate(mRoot);
            } catch (RuntimeException ignored) {
            }
        }
        mRoot = null;
        mCard = null;
        mActiveKey = null;
        mActiveSbn = null;
    }
}
'''


def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.relpath(path, R))
        return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.relpath(path, R), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.relpath(path, R))


hu_path = FB + "packages/SystemUI/src/com/android/systemui/JbrHeadsUp.java"
if os.path.exists(hu_path) and open(hu_path).read() == JBR_HEADSUP_JAVA:
    print("already:", os.path.relpath(hu_path, R))
else:
    open(hu_path, "w").write(JBR_HEADSUP_JAVA)
    print("wrote:", os.path.relpath(hu_path, R))

patch(
    FB + "packages/SystemUI/src/com/android/systemui/SystemUIService.java",
    [(
        "            com.android.systemui.JbrBatterySaver.class,   // jbr [C96]",
        "            com.android.systemui.JbrBatterySaver.class,   // jbr [C96]\n"
        "            com.android.systemui.JbrHeadsUp.class,   // jbr [C107]",
    )],
    "jbr [C107]",
)

patch(
    FB + "packages/SystemUI/src/com/android/systemui/statusbar/phone/PhoneStatusBar.java",
    [
        (
            "import com.android.internal.statusbar.StatusBarIcon;\n"
            "import com.android.internal.statusbar.StatusBarNotification;\n"
            "import com.android.systemui.R;",
            "import com.android.internal.statusbar.StatusBarIcon;\n"
            "import com.android.internal.statusbar.StatusBarNotification;\n"
            "import com.android.systemui.JbrHeadsUp;\n"
            "import com.android.systemui.R;",
        ),
        (
            "        super.start(); // calls createAndAddWindows()\n\n"
            "        addNavigationBar();",
            "        super.start(); // calls createAndAddWindows()\n"
            "        JbrHeadsUp.setBarService(mBarService); // jbr [C107]\n\n"
            "        addNavigationBar();",
        ),
        (
            "        // Recalculate the position of the sliding windows and the titles.\n"
            "        setAreThereNotifications();\n"
            "        updateExpandedViewPos(EXPANDED_LEAVE_ALONE);\n"
            "    }\n\n"
            "    public void removeNotification(IBinder key) {\n"
            "        StatusBarNotification old = removeNotificationViews(key);",
            "        // Recalculate the position of the sliding windows and the titles.\n"
            "        setAreThereNotifications();\n"
            "        updateExpandedViewPos(EXPANDED_LEAVE_ALONE);\n"
            "        JbrHeadsUp.notifyPosted(key, notification, false, isHeadsUpSuppressed(immersive));\n"
            "    }\n\n"
            "    @Override\n"
            "    public void updateNotification(IBinder key, StatusBarNotification notification) {\n"
            "        super.updateNotification(key, notification);\n"
            "        boolean immersive = false;\n"
            "        try {\n"
            "            immersive = ActivityManagerNative.getDefault().isTopActivityImmersive();\n"
            "        } catch (RemoteException ex) {\n"
            "        }\n"
            "        JbrHeadsUp.notifyPosted(key, notification, true, isHeadsUpSuppressed(immersive));\n"
            "    }\n\n"
            "    private boolean isHeadsUpSuppressed(boolean immersive) {\n"
            "        return immersive\n"
            "                || mExpandedVisible\n"
            "                || (mDisabled & StatusBarManager.DISABLE_NOTIFICATION_ALERTS) != 0\n"
            "                || (mSystemUiVisibility & (View.SYSTEM_UI_FLAG_FULLSCREEN\n"
            "                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION)) != 0;\n"
            "    }\n\n"
            "    public void removeNotification(IBinder key) {\n"
            "        JbrHeadsUp.notifyRemoved(key);\n"
            "        StatusBarNotification old = removeNotificationViews(key);",
        ),
    ],
    "JbrHeadsUp.notifyPosted",
)

patch(
    FB + "policy/src/com/android/internal/policy/impl/PhoneWindowManager.java",
    [(
        "        mTopIsFullscreen = topIsFullscreen;",
        "        if (mTopIsFullscreen != topIsFullscreen) { // jbr [C107]: expose fullscreen app state to SystemUI heads-up\n"
        "            final boolean fs = topIsFullscreen;\n"
        "            mHandler.post(new Runnable() {\n"
        "                public void run() { SystemProperties.set(\"sys.jbr_fullscreen\", fs ? \"1\" : \"0\"); }\n"
        "            });\n"
        "        }\n"
        "        mTopIsFullscreen = topIsFullscreen;",
    )],
    "jbr [C107]",
)

patch(
    ST + "src/com/android/settings/JbrSettings.java",
    [
        (
            "    /** jbr [C106]: Settings.System key read by PhoneWindowManager -> SurfaceFlinger: 1 = force-dark invert pass. */\n"
            "    public static final String KEY_FORCE_DARK = \"jbr_force_dark\";\n"
            "    private CheckBoxPreference mForceDark;",
            "    /** jbr [C106]: Settings.System key read by PhoneWindowManager -> SurfaceFlinger: 1 = force-dark invert pass. */\n"
            "    public static final String KEY_FORCE_DARK = \"jbr_force_dark\";\n"
            "    private CheckBoxPreference mForceDark;\n\n"
            "    /** jbr [C107]: Settings.System key read by SystemUI JbrHeadsUp: 1 = floating heads-up banners. */\n"
            "    public static final String KEY_HEADSUP = \"jbr_headsup\";\n"
            "    private CheckBoxPreference mHeadsUp;",
        ),
        (
            "        qs.addPreference(mQsTiles);",
            "        qs.addPreference(mQsTiles);\n\n"
            "        PreferenceCategory notifs = new PreferenceCategory(getActivity());   // jbr [C107]\n"
            "        notifs.setTitle(\"Notifications\");\n"
            "        screen.addPreference(notifs);\n"
            "        mHeadsUp = new CheckBoxPreference(getActivity());\n"
            "        mHeadsUp.setKey(KEY_HEADSUP);\n"
            "        mHeadsUp.setTitle(\"Heads-up notifications\");\n"
            "        mHeadsUp.setSummary(\"Show a floating top banner for high-priority notifications while the screen is on \"\n"
            "                + \"and not in a full-screen app (tap opens, swipe dismisses, hides after 5 s).\");\n"
            "        mHeadsUp.setPersistent(false);\n"
            "        mHeadsUp.setOnPreferenceChangeListener(this);\n"
            "        notifs.addPreference(mHeadsUp);",
        ),
        (
            "        mForceDark.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_FORCE_DARK, 0) == 1);",
            "        mForceDark.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_FORCE_DARK, 0) == 1);\n"
            "        mHeadsUp.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_HEADSUP, 0) == 1);",
        ),
        (
            "        if (preference == mForceDark) {\n"
            "            Settings.System.putInt(cr, KEY_FORCE_DARK, Boolean.TRUE.equals(newValue) ? 1 : 0);\n"
            "            return true;\n"
            "        }",
            "        if (preference == mForceDark) {\n"
            "            Settings.System.putInt(cr, KEY_FORCE_DARK, Boolean.TRUE.equals(newValue) ? 1 : 0);\n"
            "            return true;\n"
            "        }\n"
            "        if (preference == mHeadsUp) {\n"
            "            Settings.System.putInt(cr, KEY_HEADSUP, Boolean.TRUE.equals(newValue) ? 1 : 0);\n"
            "            return true;\n"
            "        }",
        ),
    ],
    "jbr [C107]",
)
