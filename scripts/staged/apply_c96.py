#!/usr/bin/env python3
"""C96: opt-in Battery saver (docs/09 #6, docs/04 AC76). SystemUI service JbrBatterySaver (overlay/jbr-systemui-src) added to SystemUIService:
while Settings.System jbr_battery_saver = 1 -> animation scales <= 0.5, automatic sync off, manual brightness capped at 80/255, screen timeout <= 30 s,
ongoing notification (tap = off); previous values restored afterwards unless the user changed them meanwhile. jbr_battery_saver_trigger = percent turns it on
automatically (0 = never, default); it ends by itself when charging or 5 points above the trigger. QS tile "batterysaver" (after "battery"; hidden unless listed in
jbr_qs_tiles), JbrSettings "Battery" category (switch + trigger list). Needs C90 (tile code anchor order is irrelevant, but JbrSettings overlay is shared).
Cost: no process, ~0 RAM; the battery receiver is only registered when a trigger is set. Not done: CPU governor, background data, location.
Packages: frameworks/base/packages/SystemUI, packages/apps/Settings. Apply when no build runs; commit on jbr-dev."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.dirname(os.path.dirname(HERE))
SU = R + "/aosp-4.2.2/frameworks/base/packages/SystemUI/"

def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path)); return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))

shutil.copy(SRC + "/overlay/jbr-systemui-src/JbrBatterySaver.java", SU + "src/com/android/systemui/JbrBatterySaver.java")
for f in ("jbr_ic_qs_saver_off.xml", "jbr_ic_qs_saver_on.xml"):
    shutil.copy(SRC + "/overlay/jbr-systemui-res/drawable/" + f, SU + "res/drawable/" + f)
print("copied JbrBatterySaver.java + 2 drawables")

patch(SU + "src/com/android/systemui/SystemUIService.java", [(
    "            com.android.systemui.JbrMemOverlay.class,   // jbr [C79]\n",
    "            com.android.systemui.JbrMemOverlay.class,   // jbr [C79]\n            com.android.systemui.JbrBatterySaver.class,   // jbr [C96]\n")], "JbrBatterySaver")

patch(SU + "AndroidManifest.xml", [(
    '    <uses-permission android:name="android.permission.WAKE_LOCK" />\n',
    '    <uses-permission android:name="android.permission.WAKE_LOCK" />\n'
    '    <!-- jbr [C96]: battery saver -->\n'
    '    <uses-permission android:name="android.permission.SET_ANIMATION_SCALE" />\n'
    '    <uses-permission android:name="android.permission.READ_SYNC_SETTINGS" />\n'
    '    <uses-permission android:name="android.permission.WRITE_SYNC_SETTINGS" />\n')], "C96")

patch(SU + "src/com/android/systemui/statusbar/phone/QuickSettings.java", [(
    """        jbrAdd(parent, batteryTile, "battery");
""",
    """        jbrAdd(parent, batteryTile, "battery");

        // jbr [C96]: Battery saver (opt-in: hidden unless "batterysaver" is in jbr_qs_tiles)
        final QuickSettingsTileView saverTile = (QuickSettingsTileView)
                inflater.inflate(R.layout.quick_settings_tile, parent, false);
        saverTile.setContent(R.layout.quick_settings_tile_airplane, inflater);
        final TextView saverTv = (TextView) saverTile.findViewById(R.id.airplane_mode_textview);
        final Runnable saverRefresh = new Runnable() {
            public void run() {
                boolean on = Settings.System.getInt(mContext.getContentResolver(), "jbr_battery_saver", 0) == 1;
                saverTv.setCompoundDrawablesWithIntrinsicBounds(0, on ? R.drawable.jbr_ic_qs_saver_on : R.drawable.jbr_ic_qs_saver_off, 0, 0);
                saverTv.setText("Battery saver");
                saverTile.setContentDescription("Battery saver " + (on ? "on" : "off"));
            }
        };
        saverRefresh.run();
        mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("jbr_battery_saver"), false,
                new android.database.ContentObserver(new Handler()) {
                    @Override public void onChange(boolean selfChange) { saverRefresh.run(); }
                });
        saverTile.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                android.content.ContentResolver cr = mContext.getContentResolver();
                boolean on = Settings.System.getInt(cr, "jbr_battery_saver", 0) == 1;
                Settings.System.putInt(cr, "jbr_battery_saver_auto", 0);
                Settings.System.putInt(cr, "jbr_battery_saver", on ? 0 : 1);
            }
        });
        saverTile.setVisibility(View.GONE);   // shown by jbrApplyTiles() when listed
        jbrAdd(parent, saverTile, "batterysaver");
""")], "jbr [C96]")

shutil.copy(SRC + "/overlay/jbr-settings-src/JbrSettings.java", R + "/aosp-4.2.2/packages/apps/Settings/src/com/android/settings/JbrSettings.java")
print("copied JbrSettings.java (+C96)")
