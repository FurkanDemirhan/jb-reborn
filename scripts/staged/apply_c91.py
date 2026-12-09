#!/usr/bin/env python3
"""C91: Do Not Disturb (Android 5.0 "interruption filter", docs/09 #2). Opt-in; nothing changes until the user (or an app) sets Settings.Global
zen_mode (0 off, 1 priority only, 2 no interruptions, 3 alarms only - the 5.0 numbering).
- NotificationManagerService: while zen_mode != 0 a notification that is not exempt cannot interrupt (no sound/vibration/LED, it is still listed).
  Priority mode lets through category call/msg/event/reminder/alarm, priority MAX and phone/messaging/clock packages; mode 3 only alarms; mode 2 nothing.
  Modes 2 and 3 also silence the ringer (previous ringer mode saved in Settings.System jbr_zen_prev_ringer, restored when DND ends).
- Notification: Builder.setCategory() is real (stored in extras "jbr.category", mirrored to Notification.category) - API 21, was a no-op stub.
- NotificationManager: getCurrentInterruptionFilter()/setInterruptionFilter() real (INTERRUPTION_FILTER_* 0..4, @hide constants), setter
  needs WRITE_SECURE_SETTINGS (silently ignored otherwise).
- SystemUI QuickSettings tile "dnd" (off -> priority -> silence -> off); hidden unless listed in jbr_qs_tiles; JbrSettings row.
Cost: 0 RAM; calls are NOT filtered by contacts (no starred-contact logic). Packages: frameworks/base (core + services + SystemUI), packages/apps/Settings."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
HERE = os.path.dirname(os.path.abspath(__file__))
SRCROOT = os.path.dirname(os.path.dirname(HERE))
FB = R + "/aosp-4.2.2/frameworks/base/"
SU = FB + "packages/SystemUI/"

def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path)); return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))

for f in ("jbr_ic_qs_dnd_off.xml", "jbr_ic_qs_dnd_on.xml"):
    shutil.copy(SRCROOT + "/overlay/jbr-systemui-res/drawable/" + f, SU + "res/drawable/" + f)

patch(FB + "core/java/android/app/Notification.java", [
    ("""    public android.app.Notification.Builder setCategory(String p0) { return this; }""",
     """    public android.app.Notification.Builder setCategory(String p0) {   // jbr [C91]: real (stored in extras, see NotificationManagerService zen filter)
        if (mExtras == null) mExtras = new Bundle();
        mExtras.putString("jbr.category", p0);
        return this;
    }"""),
    ("""            n.extras = mExtras != null ? new Bundle(mExtras) : new Bundle();   // jbr [C56]: never null
""",
     """            n.extras = mExtras != null ? new Bundle(mExtras) : new Bundle();   // jbr [C56]: never null
            n.category = n.extras.getString("jbr.category");   // jbr [C91]
"""),
], "jbr [C91]")

patch(FB + "core/java/android/app/NotificationManager.java", [
    ("""    public int getCurrentInterruptionFilter() { return 0; }""",
     """    public int getCurrentInterruptionFilter() {   // jbr [C91]: real (Settings.Global zen_mode 0..3 -> filter 1..4)
        try {
            int z = android.provider.Settings.Global.getInt(mContext.getContentResolver(), "zen_mode", 0);
            return z >= 0 && z <= 3 ? z + 1 : 0;
        } catch (RuntimeException e) {
            return 0;
        }
    }
    /** @hide jbr [C91] */ public static final int INTERRUPTION_FILTER_UNKNOWN = 0;
    /** @hide jbr [C91] */ public static final int INTERRUPTION_FILTER_ALL = 1;
    /** @hide jbr [C91] */ public static final int INTERRUPTION_FILTER_PRIORITY = 2;
    /** @hide jbr [C91] */ public static final int INTERRUPTION_FILTER_NONE = 3;
    /** @hide jbr [C91] */ public static final int INTERRUPTION_FILTER_ALARMS = 4;"""),
    ("""    public void setInterruptionFilter(int p0) {  }""",
     """    public void setInterruptionFilter(int filter) {   // jbr [C91]: needs WRITE_SECURE_SETTINGS, otherwise ignored
        if (filter < 1 || filter > 4) return;
        try {
            android.provider.Settings.Global.putInt(mContext.getContentResolver(), "zen_mode", filter - 1);
        } catch (RuntimeException e) {
            Log.w(TAG, "setInterruptionFilter ignored: " + e);
        }
    }"""),
], "jbr [C91]")

patch(FB + "services/java/com/android/server/NotificationManagerService.java", [
    ("""        final boolean canInterrupt = (score >= SCORE_INTERRUPTION_THRESHOLD);
""",
     """        final boolean canInterrupt = (score >= SCORE_INTERRUPTION_THRESHOLD) && !jbrZenSuppresses(pkg, notification);   // jbr [C91]
"""),
    ("""            resolver.registerContentObserver(Settings.System.getUriFor(
                    Settings.System.NOTIFICATION_LIGHT_PULSE), false, this);
            update();""",
     """            resolver.registerContentObserver(Settings.System.getUriFor(
                    Settings.System.NOTIFICATION_LIGHT_PULSE), false, this);
            resolver.registerContentObserver(Settings.Global.getUriFor("zen_mode"), false, this);   // jbr [C91]
            update();"""),
    ("""            if (mNotificationPulseEnabled != pulseEnabled) {
                mNotificationPulseEnabled = pulseEnabled;
                updateNotificationPulse();
            }
        }
    }
""",
     """            if (mNotificationPulseEnabled != pulseEnabled) {
                mNotificationPulseEnabled = pulseEnabled;
                updateNotificationPulse();
            }
            jbrZenChanged();   // jbr [C91]
        }
    }

    // jbr [C91]: Do Not Disturb. Settings.Global zen_mode: 0 off, 1 priority only, 2 no interruptions, 3 alarms only (Android 5.0 numbering).
    private boolean jbrZenSuppresses(String pkg, Notification n) {
        int z = Settings.Global.getInt(mContext.getContentResolver(), "zen_mode", 0);
        if (z == 0) return false;
        String cat = n.category;
        if (cat == null && n.extras != null) cat = n.extras.getString("jbr.category");
        boolean alarm = "alarm".equals(cat) || "com.android.deskclock".equals(pkg);
        if (z == 2) return true;
        if (z == 3) return !alarm;
        if (alarm || n.priority >= Notification.PRIORITY_MAX) return false;
        if ("call".equals(cat) || "msg".equals(cat) || "event".equals(cat) || "reminder".equals(cat)) return false;
        return !("com.android.phone".equals(pkg) || "com.android.mms".equals(pkg) || "android".equals(pkg));
    }

    // modes 2 and 3 silence the ringer; the previous ringer mode (+1, 0 = none saved) is kept in Settings.System jbr_zen_prev_ringer
    private void jbrZenChanged() {
        try {
            ContentResolver cr = mContext.getContentResolver();
            int z = Settings.Global.getInt(cr, "zen_mode", 0);
            int prev = Settings.System.getInt(cr, "jbr_zen_prev_ringer", 0);
            AudioManager am = (AudioManager) mContext.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            boolean quiet = (z == 2 || z == 3);
            if (quiet && prev == 0) {
                Settings.System.putInt(cr, "jbr_zen_prev_ringer", 1 + am.getRingerMode());
                am.setRingerMode(AudioManager.RINGER_MODE_SILENT);
            } else if (!quiet && prev != 0) {
                Settings.System.putInt(cr, "jbr_zen_prev_ringer", 0);
                am.setRingerMode(prev - 1);
            }
        } catch (RuntimeException e) {
            Slog.w(TAG, "jbrZenChanged", e);
        }
    }
"""),
], "jbr [C91]")

patch(SU + "src/com/android/systemui/statusbar/phone/QuickSettings.java", [(
    """        jbrAdd(parent, torchTile, "flashlight");
""",
    """        jbrAdd(parent, torchTile, "flashlight");

        // jbr [C91]: Do Not Disturb (opt-in: hidden unless "dnd" is in jbr_qs_tiles); off -> priority only -> silence -> off
        final QuickSettingsTileView dndTile = (QuickSettingsTileView)
                inflater.inflate(R.layout.quick_settings_tile, parent, false);
        dndTile.setContent(R.layout.quick_settings_tile_airplane, inflater);
        final TextView dndTv = (TextView) dndTile.findViewById(R.id.airplane_mode_textview);
        final Runnable dndRefresh = new Runnable() {
            public void run() {
                int z = Settings.Global.getInt(mContext.getContentResolver(), "zen_mode", 0);
                dndTv.setCompoundDrawablesWithIntrinsicBounds(0, z != 0 ? R.drawable.jbr_ic_qs_dnd_on : R.drawable.jbr_ic_qs_dnd_off, 0, 0);
                String label = z == 1 ? "Priority only" : z == 2 ? "Silence" : z == 3 ? "Alarms only" : "Do not disturb";
                dndTv.setText(label);
                dndTile.setContentDescription(label);
            }
        };
        dndRefresh.run();
        mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor("zen_mode"), false,
                new android.database.ContentObserver(new Handler()) {
                    @Override public void onChange(boolean selfChange) { dndRefresh.run(); }
                });
        dndTile.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                int z = Settings.Global.getInt(mContext.getContentResolver(), "zen_mode", 0);
                Settings.Global.putInt(mContext.getContentResolver(), "zen_mode", z == 0 ? 1 : z == 1 ? 2 : 0);
                dndRefresh.run();
            }
        });
        dndTile.setVisibility(View.GONE);   // shown by jbrApplyTiles() when listed
        jbrAdd(parent, dndTile, "dnd");
""")], "jbr [C91]")
shutil.copy(SRCROOT + "/overlay/jbr-settings-src/JbrSettings.java", R + "/aosp-4.2.2/packages/apps/Settings/src/com/android/settings/JbrSettings.java")
print("copied JbrSettings.java (+C91)")
