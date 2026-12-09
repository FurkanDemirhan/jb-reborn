#!/usr/bin/env python3
"""C90: Flashlight Quick Settings tile (docs/09 #1; user ask 2026-12-06 "backport android features from new versions").
SystemUI: JbrTorch (camera HAL1 torch recipe, 15 min auto-off), tile id "flashlight" in QuickSettings (after airplane mode), icons
jbr_ic_qs_torch_{on,off}, CAMERA + FLASHLIGHT permissions in the SystemUI manifest. OPT-IN (D-012): the tile is hidden unless "flashlight" is in
Settings.System jbr_qs_tiles (JbrSettings > Quick Settings gets a "Flashlight" row). Camera is busy while the torch is on.
Packages: frameworks/base/packages/SystemUI, packages/apps/Settings (JbrSettings copy). Apply when no build runs (after C69/C79)."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
HERE = os.path.dirname(os.path.abspath(__file__))
SRCROOT = os.path.dirname(os.path.dirname(HERE))
SU = R + "/aosp-4.2.2/frameworks/base/packages/SystemUI/"
shutil.copy(SRCROOT + "/overlay/jbr-systemui-src/JbrTorch.java", SU + "src/com/android/systemui/JbrTorch.java")
for f in ("jbr_ic_qs_torch_off.xml", "jbr_ic_qs_torch_on.xml"):
    shutil.copy(SRCROOT + "/overlay/jbr-systemui-res/drawable/" + f, SU + "res/drawable/" + f)
print("copied JbrTorch.java + 2 drawables")

def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path)); return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:60], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))

patch(SU + "AndroidManifest.xml", [(
    '    <uses-permission android:name="android.permission.WAKE_LOCK" />\n',
    '    <uses-permission android:name="android.permission.WAKE_LOCK" />\n'
    '    <!-- jbr [C90]: flashlight tile -->\n'
    '    <uses-permission android:name="android.permission.CAMERA" />\n'
    '    <uses-permission android:name="android.permission.FLASHLIGHT" />\n')], "jbr [C90]")

QS = SU + "src/com/android/systemui/statusbar/phone/QuickSettings.java"
patch(QS, [(
    """        jbrAdd(parent, airplaneTile, "airplane");
""",
    """        jbrAdd(parent, airplaneTile, "airplane");

        // jbr [C90]: Flashlight (opt-in: hidden unless "flashlight" is in jbr_qs_tiles)
        final QuickSettingsTileView torchTile = (QuickSettingsTileView)
                inflater.inflate(R.layout.quick_settings_tile, parent, false);
        torchTile.setContent(R.layout.quick_settings_tile_airplane, inflater);
        final TextView torchTv = (TextView) torchTile.findViewById(R.id.airplane_mode_textview);
        final Runnable torchRefresh = new Runnable() {
            public void run() {
                boolean on = com.android.systemui.JbrTorch.isOn();
                torchTv.setCompoundDrawablesWithIntrinsicBounds(0,
                        on ? R.drawable.jbr_ic_qs_torch_on : R.drawable.jbr_ic_qs_torch_off, 0, 0);
                torchTv.setText("Flashlight");
                torchTile.setContentDescription("Flashlight " + (on ? "on" : "off"));
            }
        };
        torchRefresh.run();
        com.android.systemui.JbrTorch.addListener(new com.android.systemui.JbrTorch.Listener() {
            public void onTorchChanged(boolean on) { torchRefresh.run(); }
        });
        torchTile.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                com.android.systemui.JbrTorch.set(!com.android.systemui.JbrTorch.isOn());
                torchRefresh.run();
            }
        });
        torchTile.setVisibility(View.GONE);   // shown by jbrApplyTiles() when listed
        jbrAdd(parent, torchTile, "flashlight");
""")], "jbr [C90]")

JS = R + "/aosp-4.2.2/packages/apps/Settings/src/com/android/settings/JbrSettings.java"
shutil.copy(SRCROOT + "/overlay/jbr-settings-src/JbrSettings.java", JS)
print("copied JbrSettings.java (+C90)")
