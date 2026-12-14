package com.jbr.selftest;

import android.content.res.AssetManager;
import android.content.res.Resources;
import android.util.DisplayMetrics;
import android.util.TypedValue;

/** ResProbe APK [attrName]: how the device's resource loader sees an app's resources.arsc: `app_process /system/bin com.jbr.selftest.ResProbe /data/app/x.apk selectableItemBackgroundBorderless` */
public class ResProbe {
    public static void main(String[] a) throws Exception {
        AssetManager am = AssetManager.class.newInstance();
        int cookie = (Integer) AssetManager.class.getMethod("addAssetPath", String.class).invoke(am, a[0]);
        System.out.println("addAssetPath cookie=" + cookie);
        int sdk = a.length > 3 ? Integer.parseInt(a[3]) : 17;
        // mcc, mnc, locale, orientation, touch, density, keyboard, keyboardHidden, navigation, w, h, smallestWdp, wdp, hdp, screenLayout, uiMode, sdkVersion
        AssetManager.class.getMethod("setConfiguration", int.class, int.class, String.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class)
            .invoke(am, 0, 0, "en", 1, 1, 240, 1, 1, 1, 480, 800, 320, 320, 533, 0x13, 0x11, sdk);
        System.out.println("asset manager sdk=" + sdk);
        Resources r = new Resources(am, new DisplayMetrics(), null);
        String pkg = a.length > 2 ? a[2] : "org.wikipedia";
        String name = a.length > 1 ? a[1] : "selectableItemBackgroundBorderless";
        int id = r.getIdentifier(name, "attr", pkg);
        System.out.println("getIdentifier(" + name + ",attr," + pkg + ") = 0x" + Integer.toHexString(id));
        for (int t : new int[]{0x7f040115, id}) {
            try { System.out.println("getResourceName(0x" + Integer.toHexString(t) + ") = " + r.getResourceName(t)); } catch (Throwable e) { System.out.println("getResourceName(0x" + Integer.toHexString(t) + ") -> " + e); }
        }
        int st = r.getIdentifier("Theme.Light", "style", pkg);
        System.out.println("style Theme.Light = 0x" + Integer.toHexString(st));
        for (String tn : new String[]{"Theme.Light", "Theme.Dark", "Theme.AppCompat.Light", "AppTheme"}) {
            int sid = r.getIdentifier(tn, "style", pkg);
            if (sid == 0) continue;
            Resources.Theme th = r.newTheme(); th.applyStyle(sid, true);
            TypedValue tv = new TypedValue();
            boolean ok2 = th.resolveAttribute(0x7f040115, new TypedValue(), true);
            System.out.println("  resolve(0x7f040115)=" + ok2);
            boolean ok = th.resolveAttribute(id, tv, true);
            System.out.println("theme " + tn + " (0x" + Integer.toHexString(sid) + ") resolve(0x" + Integer.toHexString(id) + ")=" + ok + (ok ? " type=" + tv.type + " data=0x" + Integer.toHexString(tv.data) + " resId=0x" + Integer.toHexString(tv.resourceId) : ""));
        }
    }
}
