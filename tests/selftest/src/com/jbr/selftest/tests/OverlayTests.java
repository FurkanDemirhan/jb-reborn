package com.jbr.selftest.tests;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.widget.FrameLayout;

import static com.jbr.selftest.JbrCheck.assertEquals;

/** View.getOverlay() really draws (API 18). */
public class OverlayTests {
    static Context ctx() throws Exception {
        if (android.os.Looper.myLooper() == null) {   // an earlier class may have prepared this thread
            if (android.os.Looper.getMainLooper() == null) android.os.Looper.prepareMainLooper();
            else android.os.Looper.prepare();
        }
        Class<?> at = Class.forName("android.app.ActivityThread");
        return (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
    }

    private static int pixel(View v) {
        v.layout(0, 0, 10, 10);
        Bitmap b = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b.getPixel(5, 5);
    }

    private static ColorDrawable red() {
        ColorDrawable d = new ColorDrawable(Color.RED);
        d.setBounds(0, 0, 10, 10);
        return d;
    }

    public void testViewOverlayDrawsAboveContent() throws Exception {
        View v = new View(ctx());
        v.setBackgroundColor(Color.BLUE);
        ColorDrawable d = red();
        v.getOverlay().add(d);
        assertEquals("added", Color.RED, pixel(v));
        v.getOverlay().remove(d);
        assertEquals("removed", Color.BLUE, pixel(v));
    }

    public void testGroupOverlayDrawsViews() throws Exception {
        Context c = ctx();
        FrameLayout host = new FrameLayout(c);
        View child = new View(c);
        child.setBackgroundColor(Color.GREEN);
        child.layout(0, 0, 10, 10);
        host.getOverlay().add(child);
        assertEquals("view in overlay", Color.GREEN, pixel(host));
        host.getOverlay().clear();
        assertEquals("cleared", 0, pixel(host));
    }
}
