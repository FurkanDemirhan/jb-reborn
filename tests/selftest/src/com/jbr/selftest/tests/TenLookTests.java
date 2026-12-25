package com.jbr.selftest.tests;

import android.content.res.AssetManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.util.DisplayMetrics;
import android.util.TypedValue;

import java.lang.reflect.Method;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC222]: the second look. Runs all three looks in one process, each on a new AssetManager, then restores. */
public class TenLookTests {
    private static Class<?> look() throws Exception {
        return Class.forName("android.content.res.JbrLook");
    }

    private static int current() throws Exception {
        return (Integer) look().getMethod("current").invoke(null);
    }

    private static void apply(int l) throws Exception {
        look().getMethod("apply", int.class).invoke(null, l);
    }

    /** colorBackground, textColorPrimary, colorAccent, listPreferredItemHeight of a framework theme in a new table. */
    private static int[] values(int style) throws Exception {
        AssetManager am = AssetManager.class.newInstance();
        DisplayMetrics dm = Resources.getSystem().getDisplayMetrics();
        Resources.Theme t = new Resources(am, dm, new Configuration(Resources.getSystem().getConfiguration())).newTheme();
        t.applyStyle(style, true);
        int[] attrs = { android.R.attr.colorBackground, android.R.attr.textColorPrimary, android.R.attr.colorAccent,
                android.R.attr.listPreferredItemHeight };
        int[] out = new int[attrs.length];
        for (int i = 0; i < attrs.length; i++) {
            TypedArray a = t.obtainStyledAttributes(new int[] { attrs[i] });
            TypedValue v = a.peekValue(0);
            assertNotNull("attribute " + i + " of style " + Integer.toHexString(style), v);
            out[i] = i == 1 ? a.getColorStateList(0).getDefaultColor() : i == 3 ? a.getDimensionPixelSize(0, 0) : a.getColor(0, 0);
            a.recycle();
        }
        return out;
    }

    public void testThemeSelectionByTargetSdkDoesNotChange() throws Exception {
        Method m = Resources.class.getMethod("selectDefaultTheme", int.class, int.class);
        assertEquals("before 11", android.R.style.Theme, ((Integer) m.invoke(null, 0, 10)).intValue());
        assertEquals("11", android.R.style.Theme_Holo, ((Integer) m.invoke(null, 0, 11)).intValue());
        assertEquals("14", android.R.style.Theme_DeviceDefault, ((Integer) m.invoke(null, 0, 14)).intValue());
        assertEquals("29", android.R.style.Theme_DeviceDefault, ((Integer) m.invoke(null, 0, 29)).intValue());
        assertEquals("asked for", android.R.style.Theme_Holo, ((Integer) m.invoke(null, android.R.style.Theme_Holo, 29)).intValue());
        Method s = look().getMethod("sanitize", int.class);
        assertEquals("1", 1, ((Integer) s.invoke(null, 1)).intValue());
        assertEquals("2", 2, ((Integer) s.invoke(null, 2)).intValue());
        assertEquals("junk", 0, ((Integer) s.invoke(null, 7)).intValue());
        assertEquals("negative", 0, ((Integer) s.invoke(null, -1)).intValue());
    }

    public void testValuesInTheThreeLooks() throws Exception {
        int before = current();
        try {
            apply(0);
            int[] holo = values(android.R.style.Theme_Holo);
            int[] holoLight = values(android.R.style.Theme_Holo_Light);
            assertEquals("Holo look: DeviceDefault is Holo", holo, values(android.R.style.Theme_DeviceDefault));
            assertEquals("Holo look: Light is Holo Light", holoLight, values(android.R.style.Theme_DeviceDefault_Light));
            for (int l = 1; l <= 2; l++) {
                apply(l);
                assertEquals("Theme.Holo stays", holo, values(android.R.style.Theme_Holo));
                assertEquals("Theme.Holo.Light stays", holoLight, values(android.R.style.Theme_Holo_Light));
                int[] dark = values(android.R.style.Theme_DeviceDefault);
                assertEquals("dark background", 0xff121212, dark[0]);
                assertEquals("text on dark", 0xffffffff, dark[1]);
                assertEquals("accent", 0xff1a73e8, dark[2]);
                assertEquals("list item height", holo[3], dark[3]);
                int[] light = values(android.R.style.Theme_DeviceDefault_Light);
                assertEquals("light background", 0xffffffff, light[0]);
                assertEquals("text on light", 0xde000000, light[1]);
                assertEquals("Material follows", light, values(android.R.style.Theme_Material_Light));
                assertEquals("DayNight follows the look", l == 1 ? light : dark, values(android.R.style.Theme_DeviceDefault_DayNight));
                assertEquals("dialog surface", 0xff292a2d, values(android.R.style.Theme_DeviceDefault_Dialog)[0]);
                // a theme without its own entry in the look keeps working
                values(android.R.style.Theme_DeviceDefault_InputMethod);
            }
            apply(0);
            assertEquals("back to Holo", holo, values(android.R.style.Theme_DeviceDefault));
        } finally {
            apply(before);
        }
    }
}
