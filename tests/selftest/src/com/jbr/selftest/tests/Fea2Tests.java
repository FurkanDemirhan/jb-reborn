package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.app.JbrKeyboardShortcuts;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LevelListDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.KeyEvent;
import android.view.KeyboardShortcutGroup;
import android.view.KeyboardShortcutInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Auto mirrored drawables, keyboard shortcut list, game rotation vector (batch sFEA2). */
public class Fea2Tests {
    private static final int RED = 0xFFFF0000;
    private static final int BLUE = 0xFF0000FF;

    private static BitmapDrawable redBlue() {
        Bitmap bitmap = Bitmap.createBitmap(new int[] { RED, BLUE }, 2, 1, Bitmap.Config.ARGB_8888);
        return new BitmapDrawable(null, bitmap);
    }

    private static int leftPixel(Drawable d, boolean rtl) throws Exception {
        Drawable.class.getMethod("setLayoutDirection", int.class).invoke(d, rtl ? 1 : 0);
        Bitmap out = Bitmap.createBitmap(2, 1, Bitmap.Config.ARGB_8888);
        d.setBounds(0, 0, 2, 1);
        d.draw(new Canvas(out));
        return out.getPixel(0, 0);
    }

    public void testBitmapAutoMirrored() throws Exception {
        BitmapDrawable d = redBlue();
        assertEquals("not asked, right to left", RED, leftPixel(d, true));
        d.setAutoMirrored(true);
        assertTrue("flag", d.isAutoMirrored());
        assertEquals("mirrored", BLUE, leftPixel(d, true));
        assertEquals("left to right", RED, leftPixel(d, false));
        assertTrue("copies keep it", d.getConstantState().newDrawable().isAutoMirrored());
    }

    public void testWrappersPassDirection() throws Exception {
        BitmapDrawable a = redBlue();
        a.setAutoMirrored(true);
        assertEquals("inset", BLUE, leftPixel(new InsetDrawable(a, 0), true));
        BitmapDrawable b = redBlue();
        b.setAutoMirrored(true);
        LevelListDrawable list = new LevelListDrawable();
        list.addLevel(0, 0, b);
        list.setLevel(0);
        assertEquals("level list", BLUE, leftPixel(list, true));
    }

    public void testShortcutText() {
        List<KeyboardShortcutGroup> groups = new ArrayList<KeyboardShortcutGroup>();
        groups.add(new KeyboardShortcutGroup("Empty"));
        KeyboardShortcutGroup group = new KeyboardShortcutGroup("Notes");
        group.addItem(new KeyboardShortcutInfo("New", 'n', KeyEvent.META_CTRL_ON));
        group.addItem(new KeyboardShortcutInfo("Search", KeyEvent.KEYCODE_F, KeyEvent.META_META_ON | KeyEvent.META_SHIFT_ON));
        groups.add(group);
        assertEquals("Notes\nCtrl+N    New\nMeta+Shift+F    Search", JbrKeyboardShortcuts.describe(groups));
        assertEquals("", JbrKeyboardShortcuts.describe(new ArrayList<KeyboardShortcutGroup>()));
    }

    /** Device only (needs the gyroscope): lay the phone still. */
    public void testGameRotationVector() throws Exception {
        SensorManager manager = (SensorManager) RoundSDevice.ctx().getSystemService(Context.SENSOR_SERVICE);
        if (manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) == null) return;   // QEMU
        Sensor sensor = manager.getDefaultSensor(15);
        assertTrue("sensor listed", sensor != null);
        // the first version shared its handle with the gravity sensor, and one replaced the other in SensorService
        java.util.HashSet<Integer> handles = new java.util.HashSet<Integer>();
        java.lang.reflect.Method handle = Sensor.class.getDeclaredMethod("getHandle");
        handle.setAccessible(true);
        for (Sensor each : manager.getSensorList(Sensor.TYPE_ALL)) {
            assertTrue("own handle: " + each.getName(), handles.add((Integer) handle.invoke(each)));
        }
        final float[][] got = new float[1][];
        final CountDownLatch latch = new CountDownLatch(1);
        SensorEventListener listener = new SensorEventListener() {
            public void onSensorChanged(SensorEvent event) {
                got[0] = event.values.clone();
                latch.countDown();
            }

            public void onAccuracyChanged(Sensor s, int accuracy) {
            }
        };
        HandlerThread thread = new HandlerThread("grv");
        thread.start();
        try {
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME, new Handler(thread.getLooper()));
            assertTrue("an event within 5 s", latch.await(5, TimeUnit.SECONDS));
        } finally {
            manager.unregisterListener(listener);
            thread.quit();
        }
        assertEquals("four values", 4, got[0].length);
        float norm = 0;
        for (float v : got[0]) norm += v * v;
        assertTrue("unit quaternion " + norm, Math.abs(norm - 1) < 0.01f);
    }
}
