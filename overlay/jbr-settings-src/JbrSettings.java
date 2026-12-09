/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.android.settings;

import android.content.ContentResolver;
import android.os.Bundle;
import android.preference.CheckBoxPreference;
import android.preference.ListPreference;
import android.preference.MultiSelectListPreference;
import android.preference.Preference;
import android.preference.PreferenceCategory;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.provider.Settings;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * jbr [C45]: Settings > JB-Reborn — home of the ROM's opt-in quality-of-life features. Every option is OFF by default
 * (stock 4.2 behaviour). Values live in Settings.System ("jbr_*" keys) and are read by the framework where they apply.
 * shortcut: English-only literal strings; move to res/values/strings.xml when the screen grows / gets translated.
 */
public class JbrSettings extends PreferenceFragment implements Preference.OnPreferenceChangeListener {
    /** Settings.System key, also read by PhoneWindowManager and ViewConfiguration. */
    public static final String KEY_MENU_KEY_RECENTS = "jbr_menu_key_recents";

    private CheckBoxPreference mMenuRecents;

    /** jbr [C105]: Settings.System key read by PhoneWindowManager: 1 = 12dp edge-swipe injects KEYCODE_BACK. */
    public static final String KEY_GESTURE_BACK = "jbr_gesture_back";
    private CheckBoxPreference mGestureBack;

    /** jbr [C106]: Settings.System key read by PhoneWindowManager -> SurfaceFlinger: 1 = force-dark invert pass. */
    public static final String KEY_FORCE_DARK = "jbr_force_dark";
    private CheckBoxPreference mForceDark;

    /** jbr [C107]: Settings.System key read by SystemUI JbrHeadsUp: 1 = floating heads-up banners. */
    public static final String KEY_HEADSUP = "jbr_headsup";
    private CheckBoxPreference mHeadsUp;

    /** jbr [C50]: Settings.System key read by SystemUI QuickSettings: comma list of tile ids in order; unset = all tiles. */
    public static final String KEY_QS_TILES = "jbr_qs_tiles";
    // ids = the names SystemUI gives its tiles (C50), stock order; shortcut: no drag-to-reorder UI, order is the stock one
    // jbr [C69]: + "time" (the clock tile vanished once a list was saved); a picked tile is always shown (SystemUI C69)
    private static final String[] QS_IDS = { "user", "brightness", "time", "settings", "wifi", "rssi", "rotationLock", "battery", "batterysaver",
            "airplane", "flashlight", "dnd", "bluetooth", "alarm", "location", "wifiDisplay", "ime", "bugreport" };
    private static final String[] QS_LABELS = { "User", "Brightness", "Clock", "Settings", "Wi-Fi", "Mobile data", "Auto-rotate",
            "Battery", "Battery saver", "Airplane mode", "Flashlight", "Do not disturb", "Bluetooth", "Alarm", "Location", "Wireless display", "Input method", "Bug report" };
    private MultiSelectListPreference mQsTiles;

    /** jbr [C73]: Settings.System key read by VolumePanel (framework): 1 = volume popup gets the "more" button (media/ringer/alarm). */
    public static final String KEY_VOLUME_EXPAND = "jbr_volume_expand";
    private CheckBoxPreference mVolumeExpand;

    /** jbr [C78]: system-writable property; the device init.rc maps it to adbd's service.adb.tcp.port and restarts adbd. */
    public static final String PROP_ADB_TCP = "persist.sys.jbr_adb_tcp";
    private CheckBoxPreference mAdbTcp;

    /** jbr [C79]: read by SystemUI JbrMemOverlay. */
    public static final String KEY_MEM_OVERLAY = "jbr_mem_overlay";
    private CheckBoxPreference mMemOverlay;

    /** jbr [C96]: read by SystemUI JbrBatterySaver. */
    public static final String KEY_BATTERY_SAVER = "jbr_battery_saver";
    public static final String KEY_BATTERY_SAVER_TRIGGER = "jbr_battery_saver_trigger";
    private CheckBoxPreference mBatterySaver;
    private ListPreference mBatterySaverTrigger;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(getActivity());
        PreferenceCategory buttons = new PreferenceCategory(getActivity());
        buttons.setTitle("Buttons");
        screen.addPreference(buttons);

        mMenuRecents = new CheckBoxPreference(getActivity());
        mMenuRecents.setKey(KEY_MENU_KEY_RECENTS);
        mMenuRecents.setTitle("Menu button opens recent apps");
        mMenuRecents.setSummary("Like Android 4.4 and later. Apps then show their own three-dot menu button; "
                + "already open apps pick this up after they restart.");
        mMenuRecents.setPersistent(false);
        mMenuRecents.setOnPreferenceChangeListener(this);
        buttons.addPreference(mMenuRecents);

        mGestureBack = new CheckBoxPreference(getActivity());
        mGestureBack.setKey(KEY_GESTURE_BACK);
        mGestureBack.setTitle("Edge-swipe back gesture");
        mGestureBack.setSummary("Swipe inward from the left or right screen edge (12 dp) to press Back.");
        mGestureBack.setPersistent(false);
        mGestureBack.setOnPreferenceChangeListener(this);
        buttons.addPreference(mGestureBack);

        PreferenceCategory display = new PreferenceCategory(getActivity());   // jbr [C106]
        display.setTitle("Display");
        screen.addPreference(display);
        mForceDark = new CheckBoxPreference(getActivity());
        mForceDark.setKey(KEY_FORCE_DARK);
        mForceDark.setTitle("Force dark theme (invert)");
        mForceDark.setSummary("Inverts light screens at the compositor for apps without a dark theme.");
        mForceDark.setPersistent(false);
        mForceDark.setOnPreferenceChangeListener(this);
        display.addPreference(mForceDark);

        PreferenceCategory qs = new PreferenceCategory(getActivity());
        qs.setTitle("Quick Settings");
        screen.addPreference(qs);
        mQsTiles = new MultiSelectListPreference(getActivity());
        mQsTiles.setKey(KEY_QS_TILES);
        mQsTiles.setTitle("Quick Settings tiles");
        mQsTiles.setSummary("Choose which tiles the Quick Settings panel shows. Not set: stock panel "
                + "(alarm, location, wireless display and bug report appear only when active)");
        mQsTiles.setDialogTitle("Quick Settings tiles");
        mQsTiles.setEntries(QS_LABELS);
        mQsTiles.setEntryValues(QS_IDS);
        mQsTiles.setPersistent(false);
        mQsTiles.setOnPreferenceChangeListener(this);
        qs.addPreference(mQsTiles);

        PreferenceCategory notifs = new PreferenceCategory(getActivity());   // jbr [C107]
        notifs.setTitle("Notifications");
        screen.addPreference(notifs);
        mHeadsUp = new CheckBoxPreference(getActivity());
        mHeadsUp.setKey(KEY_HEADSUP);
        mHeadsUp.setTitle("Heads-up notifications");
        mHeadsUp.setSummary("Show a floating top banner for high-priority notifications while the screen is on "
                + "and not in a full-screen app (tap opens, swipe dismisses, hides after 5 s).");
        mHeadsUp.setPersistent(false);
        mHeadsUp.setOnPreferenceChangeListener(this);
        notifs.addPreference(mHeadsUp);

        PreferenceCategory sound = new PreferenceCategory(getActivity());
        sound.setTitle("Sound");
        screen.addPreference(sound);
        mVolumeExpand = new CheckBoxPreference(getActivity());
        mVolumeExpand.setKey(KEY_VOLUME_EXPAND);
        mVolumeExpand.setTitle("Expandable volume panel");
        mVolumeExpand.setSummary("Adds the \"more\" button to the volume popup so media, ringer and alarm "
                + "volume can be set from it (like tablets and Android 5+).");
        mVolumeExpand.setPersistent(false);
        mVolumeExpand.setOnPreferenceChangeListener(this);
        sound.addPreference(mVolumeExpand);

        PreferenceCategory power = new PreferenceCategory(getActivity());   // jbr [C96]
        power.setTitle("Battery");
        screen.addPreference(power);
        mBatterySaver = new CheckBoxPreference(getActivity());
        mBatterySaver.setKey(KEY_BATTERY_SAVER);
        mBatterySaver.setTitle("Battery saver");
        mBatterySaver.setSummary("Shorter animations, automatic sync off, dimmer screen (manual brightness) and a 30 second screen timeout "
                + "while on. Your own settings are put back when it ends.");
        mBatterySaver.setPersistent(false);
        mBatterySaver.setOnPreferenceChangeListener(this);
        power.addPreference(mBatterySaver);
        mBatterySaverTrigger = new ListPreference(getActivity());
        mBatterySaverTrigger.setKey(KEY_BATTERY_SAVER_TRIGGER);
        mBatterySaverTrigger.setTitle("Turn on automatically");
        mBatterySaverTrigger.setDialogTitle("Turn on automatically");
        mBatterySaverTrigger.setEntries(new CharSequence[] { "Never", "At 10% battery", "At 15% battery", "At 20% battery", "At 30% battery" });
        mBatterySaverTrigger.setEntryValues(new CharSequence[] { "0", "10", "15", "20", "30" });
        mBatterySaverTrigger.setPersistent(false);
        mBatterySaverTrigger.setOnPreferenceChangeListener(this);
        power.addPreference(mBatterySaverTrigger);

        PreferenceCategory dev = new PreferenceCategory(getActivity());
        dev.setTitle("Developer");
        screen.addPreference(dev);
        mAdbTcp = new CheckBoxPreference(getActivity());
        mAdbTcp.setKey(PROP_ADB_TCP);
        mAdbTcp.setTitle("ADB over network");
        mAdbTcp.setPersistent(false);
        mAdbTcp.setOnPreferenceChangeListener(this);
        dev.addPreference(mAdbTcp);

        mMemOverlay = new CheckBoxPreference(getActivity());
        mMemOverlay.setKey(KEY_MEM_OVERLAY);
        mMemOverlay.setTitle("Memory overlay");
        mMemOverlay.setSummary("Shows free/available RAM, swap, low-memory count and the biggest processes in the top-right "
                + "corner, and logs a CSV (SystemUI files/jbr-mem.csv) for memory-optimisation planning.");
        mMemOverlay.setPersistent(false);
        mMemOverlay.setOnPreferenceChangeListener(this);
        dev.addPreference(mMemOverlay);

        // jbr [C84]: visual check of the Emoji 18.0 sprites (smiley, heart+VS16, family ZWJ, skin tone, flags, keycap, rainbow flag, 18.0 sample)
        Preference emojiTest = new Preference(getActivity());
        emojiTest.setTitle("Emoji 18.0 test");
        emojiTest.setSummary("\uD83D\uDE00 \u2764\uFE0F \uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67 \uD83D\uDC4D\uD83C\uDFFD "
                + "\uD83C\uDDE9\uD83C\uDDEA \uD83C\uDDF9\uD83C\uDDF7 1\uFE0F\u20E3 \uD83C\uDFF3\uFE0F\u200D\uD83C\uDF08 "
                + "\uD83E\uDEE0 \uD83E\uDEF6 \u00A9\uFE0F text after");
        emojiTest.setSelectable(false);
        dev.addPreference(emojiTest);

        setPreferenceScreen(screen);
    }

    @Override
    public void onResume() {
        super.onResume();
        mMenuRecents.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_MENU_KEY_RECENTS, 0) == 1);
        mGestureBack.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_GESTURE_BACK, 0) == 1);
        mForceDark.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_FORCE_DARK, 0) == 1);
        mHeadsUp.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_HEADSUP, 0) == 1);
        boolean adbSecure = "1".equals(android.os.SystemProperties.get("ro.adb.secure", "0"));
        mAdbTcp.setEnabled(adbSecure);
        mAdbTcp.setChecked(adbSecure && android.os.SystemProperties.getInt(PROP_ADB_TCP, 0) > 0);
        mAdbTcp.setSummary(adbSecure
                ? "Lets adb connect over Wi-Fi (adb connect <phone-ip>:5555). Each computer must be approved on the phone first."
                : "Unavailable: this build does not require approval of ADB computers (ro.adb.secure=0), so anyone on the "
                  + "network could get a shell. Needs a build with secure ADB.");
        mBatterySaver.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_BATTERY_SAVER, 0) == 1);   // jbr [C96]
        String trig = Integer.toString(Settings.System.getInt(getActivity().getContentResolver(), KEY_BATTERY_SAVER_TRIGGER, 0));
        mBatterySaverTrigger.setValue(trig);
        mBatterySaverTrigger.setSummary("0".equals(trig) ? "Never" : "At " + trig + "% battery");
        mMemOverlay.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_MEM_OVERLAY, 0) == 1);
        mVolumeExpand.setChecked(Settings.System.getInt(getActivity().getContentResolver(), KEY_VOLUME_EXPAND, 0) == 1);
        String tiles = Settings.System.getString(getActivity().getContentResolver(), KEY_QS_TILES);
        mQsTiles.setValues(new HashSet<String>(Arrays.asList(tiles == null || tiles.trim().length() == 0 ? QS_IDS : tiles.split(","))));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        ContentResolver cr = getActivity().getContentResolver();
        if (preference == mMenuRecents) {
            Settings.System.putInt(cr, KEY_MENU_KEY_RECENTS, Boolean.TRUE.equals(newValue) ? 1 : 0);
            return true;
        }
        if (preference == mGestureBack) {
            Settings.System.putInt(cr, KEY_GESTURE_BACK, Boolean.TRUE.equals(newValue) ? 1 : 0);
            return true;
        }
        if (preference == mForceDark) {
            Settings.System.putInt(cr, KEY_FORCE_DARK, Boolean.TRUE.equals(newValue) ? 1 : 0);
            return true;
        }
        if (preference == mHeadsUp) {
            Settings.System.putInt(cr, KEY_HEADSUP, Boolean.TRUE.equals(newValue) ? 1 : 0);
            return true;
        }
        if (preference == mAdbTcp) {
            if (!"1".equals(android.os.SystemProperties.get("ro.adb.secure", "0"))) return false;   // never open an unauthenticated adbd
            android.os.SystemProperties.set(PROP_ADB_TCP, Boolean.TRUE.equals(newValue) ? "5555" : "0");
            return true;
        }
        if (preference == mBatterySaver) {   // jbr [C96]
            Settings.System.putInt(cr, KEY_BATTERY_SAVER, Boolean.TRUE.equals(newValue) ? 1 : 0);
            Settings.System.putInt(cr, "jbr_battery_saver_auto", 0);
            return true;
        }
        if (preference == mBatterySaverTrigger) {
            Settings.System.putInt(cr, KEY_BATTERY_SAVER_TRIGGER, Integer.parseInt(String.valueOf(newValue)));
            mBatterySaverTrigger.setSummary("0".equals(String.valueOf(newValue)) ? "Never" : "At " + newValue + "% battery");
            return true;
        }
        if (preference == mMemOverlay) {
            Settings.System.putInt(cr, KEY_MEM_OVERLAY, Boolean.TRUE.equals(newValue) ? 1 : 0);
            return true;
        }
        if (preference == mVolumeExpand) {
            Settings.System.putInt(cr, KEY_VOLUME_EXPAND, Boolean.TRUE.equals(newValue) ? 1 : 0);
            return true;
        }
        if (preference == mQsTiles) {
            @SuppressWarnings("unchecked") Set<String> chosen = (Set<String>) newValue;
            if (chosen.isEmpty()) return false;   // an empty panel is never wanted; keep the old choice
            StringBuilder sb = new StringBuilder();
            for (String id : QS_IDS) if (chosen.contains(id)) sb.append(sb.length() == 0 ? "" : ",").append(id);
            Settings.System.putString(cr, KEY_QS_TILES, sb.toString());
            return true;
        }
        return false;
    }
}
