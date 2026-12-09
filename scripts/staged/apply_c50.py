#!/usr/bin/env python3
"""C50 (user request): Quick Settings tiles can be added/removed (and ordered) -- Settings > JB-Reborn > "Quick Settings tiles".
Settings.System "jbr_qs_tiles" = comma list of tile ids in display order; unset = stock (all tiles, stock order).
SystemUI QuickSettings tags each tile with its id at creation, then re-fills the container from the list (live, ContentObserver).
Tiles not listed are simply not attached; their model callbacks still update the detached views (harmless).
Apply when no build uses the tree; commit on jbr-dev in frameworks/base and packages/apps/Settings."""
import os, re, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = R + "/aosp-4.2.2/frameworks/base/packages/SystemUI/src/com/android/systemui/statusbar/phone/QuickSettings.java"
s = open(p).read()
if "jbr [C50]" not in s:
    s, n = re.subn(r"parent\.addView\((\w+)Tile\);", r'jbrAdd(parent, \1Tile, "\1");', s)
    assert n == 17, n  # 14 live + 3 inside stock commented-out blocks (time, media, ime#2)
    old = """        addTemporaryTiles(mContainerView, inflater);
"""
    assert s.count(old) == 1
    s = s.replace(old, old + """        jbrApplyTiles();   // jbr [C50]
        mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("jbr_qs_tiles"), false,
                new android.database.ContentObserver(mHandler) {
                    @Override public void onChange(boolean selfChange) { jbrApplyTiles(); }
                });
""")
    old = "    private void startSettingsActivity(String action) {"
    assert s.count(old) == 1
    s = s.replace(old, """    // jbr [C50]: every tile with its id, in stock order; the container shows the ones listed in Settings.System "jbr_qs_tiles"
    private final ArrayList<View> mJbrTiles = new ArrayList<View>();
    private final ArrayList<String> mJbrTileIds = new ArrayList<String>();

    private void jbrAdd(ViewGroup parent, View tile, String id) {
        parent.addView(tile);
        mJbrTiles.add(tile);
        mJbrTileIds.add(id);
    }

    private void jbrApplyTiles() {
        String list = Settings.System.getString(mContext.getContentResolver(), "jbr_qs_tiles");
        mContainerView.removeAllViews();
        if (list == null || list.trim().length() == 0) {
            for (View v : mJbrTiles) mContainerView.addView(v);
            return;
        }
        for (String id : list.split(",")) {
            for (int i = 0; i < mJbrTiles.size(); i++) {
                View v = mJbrTiles.get(i);
                if (mJbrTileIds.get(i).equals(id.trim()) && v.getParent() == null) mContainerView.addView(v);
            }
        }
    }

""" + old)
    open(p, "w").write(s); print("C50 SystemUI applied")
else:
    print("C50 SystemUI already applied")
dst = R + "/aosp-4.2.2/packages/apps/Settings/src/com/android/settings/JbrSettings.java"
shutil.copy(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../overlay/jbr-settings-src/JbrSettings.java"), dst); print("copied JbrSettings.java (C45+C50)")
