#!/usr/bin/env python3
"""C69: Quick Settings tiles picked in JB-Reborn settings did not show (user report via device agent, 2026-12-06).
C50 only chose which tiles the panel holds; alarm/location/wireless display/bug report kept stock visibility (GONE unless
active), the IME tile was never built (SHOW_IME_TILE = false), and the clock tile ("time") was not in the settings list,
so it vanished as soon as a list was saved.
- SystemUI QuickSettings: a tile listed in Settings.System jbr_qs_tiles is always VISIBLE; unset list = stock behaviour.
  IME tile always built, shown only when listed (stock: never). Alarm tile opens com.android.deskclock (AOSP clock),
  not com.google.android.deskclock (missing here, tap did nothing).
- Settings JbrSettings (overlay/jbr-settings-src, re-copied): + "Clock" ("time"), labels without "(when ...)".
Apply when no build runs (after C50); commit on jbr-dev in frameworks/base and packages/apps/Settings."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = R + "/aosp-4.2.2/frameworks/base/packages/SystemUI/src/com/android/systemui/statusbar/phone/QuickSettings.java"
s = open(p).read()
if "jbr [C69]" in s:
    print("already: QuickSettings.java")
else:
    pairs = [
        ("""    private void jbrApplyTiles() {
        String list = Settings.System.getString(mContext.getContentResolver(), "jbr_qs_tiles");""",
         """    // jbr [C69]: a tile the user picked is always shown; with no list the stock visibility rules apply
    private String mJbrList;

    private int jbrVis(String id, boolean enabled) {
        if (enabled) return View.VISIBLE;
        if (mJbrList != null) for (String s : mJbrList.split(",")) if (s.trim().equals(id)) return View.VISIBLE;
        return View.GONE;
    }

    private void jbrApplyTiles() {
        String list = Settings.System.getString(mContext.getContentResolver(), "jbr_qs_tiles");
        mJbrList = list != null && list.trim().length() > 0 ? list : null;   // jbr [C69]
        for (int i = 0; i < mJbrTiles.size(); i++) {
            if (jbrVis(mJbrTileIds.get(i), false) == View.VISIBLE) mJbrTiles.get(i).setVisibility(View.VISIBLE);
        }"""),
        ("""                        "com.google.android.deskclock",""",
         """                        "com.android.deskclock",   // jbr [C69]: AOSP DeskClock"""),
        ("""                view.setVisibility(alarmState.enabled ? View.VISIBLE : View.GONE);""",
         """                view.setVisibility(jbrVis("alarm", alarmState.enabled));"""),
        ("""                tv.setText(state.label);
                view.setVisibility(state.enabled ? View.VISIBLE : View.GONE);
            }
        });
        jbrAdd(parent, locationTile, "location");""",
         """                tv.setText(state.label);
                view.setVisibility(jbrVis("location", state.enabled));
            }
        });
        jbrAdd(parent, locationTile, "location");"""),
        ("""                tv.setCompoundDrawablesWithIntrinsicBounds(0, state.iconId, 0, 0);
                view.setVisibility(state.enabled ? View.VISIBLE : View.GONE);""",
         """                tv.setCompoundDrawablesWithIntrinsicBounds(0, state.iconId, 0, 0);
                view.setVisibility(jbrVis("wifiDisplay", state.enabled));"""),
        ("""        if (SHOW_IME_TILE) {
            // IME""",
         """        if (true) {   // jbr [C69]: always built; visible only when listed in jbr_qs_tiles (stock: SHOW_IME_TILE)
            // IME"""),
        ("""                    view.setVisibility(state.enabled ? View.VISIBLE : View.GONE);
                }
            });
            jbrAdd(parent, imeTile, "ime");""",
         """                    view.setVisibility(jbrVis("ime", SHOW_IME_TILE && state.enabled));
                }
            });
            jbrAdd(parent, imeTile, "ime");"""),
        ("""            public void refreshView(QuickSettingsTileView view, State state) {
                view.setVisibility(state.enabled ? View.VISIBLE : View.GONE);
            }
        });
        jbrAdd(parent, bugreportTile, "bugreport");""",
         """            public void refreshView(QuickSettingsTileView view, State state) {
                view.setVisibility(jbrVis("bugreport", state.enabled));
            }
        });
        jbrAdd(parent, bugreportTile, "bugreport");"""),
    ]
    for old, new in pairs:
        assert s.count(old) == 1, (old[:70], s.count(old))
        s = s.replace(old, new)
    open(p, "w").write(s)
    print("patched: QuickSettings.java")
dst = R + "/aosp-4.2.2/packages/apps/Settings/src/com/android/settings/JbrSettings.java"
shutil.copy(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../overlay/jbr-settings-src/JbrSettings.java"), dst)
print("copied JbrSettings.java (C45+C50+C69)")
