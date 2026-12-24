package com.jbr.selftest.tests;

import android.content.res.AssetManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.util.DisplayMetrics;

import static com.jbr.selftest.JbrCheck.*;

/** An installed split without resources.arsc moved the string blocks of the splits after it (Gemini crashed). */
public class SplitResourcesTests {
    public void testPathWithoutResourceTable() throws Exception {
        AssetManager assets = AssetManager.class.newInstance();
        assertTrue("path added", assets.addAssetPath("/system/framework/android.policy.jar") != 0);    // no resources.arsc
        assertTrue("path added", assets.addAssetPath("/system/app/Settings.apk") != 0);
        DisplayMetrics metrics = new DisplayMetrics();
        metrics.setToDefaults();
        Resources res = new Resources(assets, metrics, new Configuration());
        int id = res.getIdentifier("screen_timeout_entries", "array", "com.android.settings");
        assertTrue("array found", id != 0);
        String[] expected = res.getStringArray(id);
        TypedArray array = res.obtainTypedArray(id);
        assertEquals(expected.length, array.length());
        for (int i = 0; i < expected.length; i++) assertEquals(expected[i], array.getString(i));
        array.recycle();
    }
}
