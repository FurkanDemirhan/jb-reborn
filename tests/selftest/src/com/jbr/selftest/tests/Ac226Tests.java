package com.jbr.selftest.tests;

import android.app.WallpaperColors;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Parcel;
import android.os.PowerManager;

import java.util.Arrays;
import java.util.concurrent.Executor;

import static com.jbr.selftest.JbrCheck.assertEquals;

/** jbr [AC226]: thermal status, roundIcon in the parcel, wallpaper hints. */
public class Ac226Tests {
    public void testThermalLevelsAndHysteresis() {
        assertEquals("idle", 0, PowerManager.jbrThermalStatus(80000, 0));
        assertEquals("light", 1, PowerManager.jbrThermalStatus(82500, 0));
        assertEquals("light ends", 0, PowerManager.jbrThermalStatus(80000, 1));
        assertEquals("moderate", 2, PowerManager.jbrThermalStatus(87500, 1));
        assertEquals("kept one step down", 2, PowerManager.jbrThermalStatus(85000, 2));
        assertEquals("left two steps down", 1, PowerManager.jbrThermalStatus(82500, 2));
        assertEquals("severe below the 95 C trip", 3, PowerManager.jbrThermalStatus(92500, 0));
        assertEquals("never shutdown", 5, PowerManager.jbrThermalStatus(120000, 0));
    }

    public void testNewThermalListenerHearsTheStatus() throws Exception {
        if (android.os.Looper.myLooper() == null) android.os.Looper.prepare();
        Class<?> at = Class.forName("android.app.ActivityThread");
        Context context = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        final int[] heard = { -1 };
        PowerManager.OnThermalStatusChangedListener listener = new PowerManager.OnThermalStatusChangedListener() {
            @Override
            public void onThermalStatusChanged(int status) {
                heard[0] = status;
            }
        };
        pm.addThermalStatusListener(new Executor() {
            @Override
            public void execute(Runnable r) {
                r.run();
            }
        }, listener);
        pm.removeThermalStatusListener(listener);
        assertEquals("first call", pm.getCurrentThermalStatus(), heard[0]);
    }

    public void testRoundIconSurvivesTheParcel() {
        ActivityInfo info = new ActivityInfo();
        info.packageName = "a.b";
        info.name = "a.b.C";
        info.applicationInfo = new android.content.pm.ApplicationInfo();
        info.icon = 1;
        info.roundIconRes = 2;
        Parcel p = Parcel.obtain();
        new ActivityInfo(info).writeToParcel(p, 0);
        p.setDataPosition(0);
        ActivityInfo read = ActivityInfo.CREATOR.createFromParcel(p);
        p.recycle();
        assertEquals("icon", 1, read.icon);
        assertEquals("round icon", 2, read.roundIconRes);
    }

    private static int hints(int color, int dots) {
        int[] pixels = new int[1000];
        Arrays.fill(pixels, color);
        Arrays.fill(pixels, 0, dots, Color.BLACK);
        return WallpaperColors.jbrHints(pixels);
    }

    public void testWallpaperHints() {
        assertEquals("white", WallpaperColors.HINT_SUPPORTS_DARK_TEXT, hints(Color.WHITE, 0));
        assertEquals("white with dark spots", 0, hints(Color.WHITE, 100));
        assertEquals("black", WallpaperColors.HINT_SUPPORTS_DARK_THEME, hints(Color.BLACK, 0));
        assertEquals("grey", 0, hints(Color.GRAY, 0));
        Bitmap b = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.WHITE);
        assertEquals("from a bitmap", 1, WallpaperColors.fromBitmap(b).getColorHints());
        b.recycle();
    }
}
