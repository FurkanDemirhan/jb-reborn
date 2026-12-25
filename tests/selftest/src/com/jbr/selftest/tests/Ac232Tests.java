package com.jbr.selftest.tests;

import android.content.Context;
import android.graphics.Path;
import android.graphics.Rect;
import android.hardware.ConsumerIrManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorEventListener2;
import android.hardware.SensorManager;
import android.hardware.SystemSensorManager;
import android.hardware.TriggerEvent;
import android.hardware.TriggerEventListener;
import android.os.HandlerThread;
import android.os.Handler;
import android.os.Parcel;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.view.DisplayCutout;
import android.view.WindowInsets;
import android.view.WindowManager;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.skip;

/**
 * jbr [AC232]: hardware that a device may or may not have. Each test checks what is there: without the part the Android 10
 * answers, with it (the simulator with persist.jbr.fakehal=1 and a framework restart) the data path.
 */
public class Ac232Tests {
    private static Context context() throws Exception {
        if (android.os.Looper.myLooper() == null) android.os.Looper.prepare();
        Class<?> at = Class.forName("android.app.ActivityThread");
        return (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
    }

    private static boolean faked() {
        return "1".equals(SystemProperties.get("persist.jbr.fakehal"));
    }

    // ---- infrared ----

    public void testInfrared() throws Exception {
        final ConsumerIrManager ir = (ConsumerIrManager) context().getSystemService("consumer_ir");
        assertNotNull("manager", ir);
        if (!ir.hasIrEmitter()) {
            assertFalse("fake transmitter expected", faked());
            assertThrows("transmit", UnsupportedOperationException.class, () -> ir.transmit(38000, new int[] { 100 }));
            assertThrows("frequencies", UnsupportedOperationException.class, () -> ir.getCarrierFrequencies());
            return;
        }
        if (android.os.Process.myUid() != 0) {
            assertThrows("TRANSMIT_IR", SecurityException.class, () -> ir.transmit(38000, new int[] { 100 }));
            return;
        }
        assertThrows("zero slice", IllegalArgumentException.class, () -> ir.transmit(38000, new int[] { 100, 0 }));
        assertThrows("over 2 s", IllegalArgumentException.class, () -> ir.transmit(38000, new int[] { 2000000, 1 }));
        assertThrows("overflow", IllegalArgumentException.class,
                () -> ir.transmit(38000, new int[] { Integer.MAX_VALUE, Integer.MAX_VALUE }));
        if (!faked()) return;   // do not send on real hardware
        assertEquals("ranges", 2, ir.getCarrierFrequencies().length);
        assertEquals("first min", 36000, ir.getCarrierFrequencies()[0].getMinFrequency());
        ir.transmit(38000, new int[] { 9000, 4500, 560 });
        assertEquals("reached the HAL", "38000,3,14060", SystemProperties.get("debug.jbr.fake.ir"));
    }

    // ---- sensors ----

    private static final class Events implements SensorEventListener2 {
        final CountDownLatch first = new CountDownLatch(1);
        final CountDownLatch flushed = new CountDownLatch(1);
        volatile long firstAt;
        volatile int count;
        volatile float last = -1;
        volatile boolean backwards;

        public void onSensorChanged(SensorEvent e) {
            if (count++ == 0) firstAt = SystemClock.uptimeMillis();
            if (e.values[0] < last) backwards = true;
            last = e.values[0];
            first.countDown();
        }

        public void onAccuracyChanged(Sensor s, int accuracy) { }

        public void onFlushCompleted(Sensor s) { flushed.countDown(); }
    }

    private static Handler handler() {
        HandlerThread thread = new HandlerThread("ac232");
        thread.start();
        return new Handler(thread.getLooper());
    }

    public void testStepSensorsAbsent() throws Exception {
        SensorManager m = (SensorManager) context().getSystemService(Context.SENSOR_SERVICE);
        if (m.getDefaultSensor(17) != null) skip("this device has motion sensors");
        assertFalse("fake sensor hub expected", faked());
        assertNull("step detector", m.getDefaultSensor(18));
        assertNull("step counter", m.getDefaultSensor(19));
        assertFalse("trigger", m.requestTriggerSensor(new TriggerEventListener() {
            public void onTrigger(TriggerEvent event) { }
        }, null));
    }

    public void testFlushAndLatencyWithoutBatching() throws Exception {
        SensorManager m = new SystemSensorManager(handler().getLooper());
        Sensor s = m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (s == null || s.getFifoMaxEventCount() > 0) skip("no accelerometer without a FIFO");
        Events events = new Events();
        long start = SystemClock.uptimeMillis();
        assertTrue("registered", m.registerListener(events, s, 20000, 5000000, handler()));
        try {
            assertTrue("event", events.first.await(3, TimeUnit.SECONDS));
            assertTrue("no delay", events.firstAt - start < 3000);
            assertTrue("flush", m.flush(events));
            assertTrue("completed", events.flushed.await(3, TimeUnit.SECONDS));
        } finally {
            m.unregisterListener(events);
        }
    }

    public void testBatchedStepCounter() throws Exception {
        SensorManager m = new SystemSensorManager(handler().getLooper());
        Sensor s = m.getDefaultSensor(19);
        if (s == null) skip("no step counter");
        assertEquals("type", "android.sensor.step_counter", s.getStringType());
        if (!faked()) return;
        assertEquals("FIFO", 100, s.getFifoMaxEventCount());
        Events events = new Events();
        long start = SystemClock.uptimeMillis();
        assertTrue("registered", m.registerListener(events, s, 200000, 3000000, handler()));
        try {
            assertFalse("held back", events.first.await(1500, TimeUnit.MILLISECONDS));
            assertTrue("report after the delay", events.first.await(4, TimeUnit.SECONDS));
            assertTrue("after about 3 s", events.firstAt - start > 2500);
            Thread.sleep(200);
            assertTrue("a batch", events.count > 1);
            int before = events.count;
            Thread.sleep(1200);
            assertTrue("flush", m.flush(events));
            assertTrue("completed", events.flushed.await(2, TimeUnit.SECONDS));
            assertTrue("flushed events first", events.count > before);
            assertFalse("counts up", events.backwards);
        } finally {
            m.unregisterListener(events);
        }
    }

    public void testStepDetector() throws Exception {
        SensorManager m = new SystemSensorManager(handler().getLooper());
        Sensor s = m.getDefaultSensor(18);
        if (s == null || !faked()) skip("fake step detector only");
        Events events = new Events();
        assertTrue("registered", m.registerListener(events, s, 0, handler()));
        try {
            assertTrue("step", events.first.await(3, TimeUnit.SECONDS));
            assertEquals("value", 1.0, events.last, 0);
        } finally {
            m.unregisterListener(events);
        }
    }

    public void testSignificantMotion() throws Exception {
        SensorManager m = new SystemSensorManager(handler().getLooper());
        Sensor s = m.getDefaultSensor(17);
        if (s == null || !faked()) skip("fake motion sensor only");
        assertFalse("not a stream", m.registerListener(new Events(), s, 0));
        for (int round = 0; round < 2; round++) {   // it switches itself off and can be asked again
            final CountDownLatch fired = new CountDownLatch(1);
            TriggerEventListener listener = new TriggerEventListener() {
                public void onTrigger(TriggerEvent event) { fired.countDown(); }
            };
            assertTrue("requested", m.requestTriggerSensor(listener, s));
            assertFalse("twice", m.requestTriggerSensor(listener, s));
            assertTrue("fired", fired.await(4, TimeUnit.SECONDS));
            assertFalse("gone", m.cancelTriggerSensor(listener, s));
        }
    }

    // ---- light sensor ----

    public void testAutomaticBrightnessFollowsTheLightSensor() throws Exception {
        Context context = context();
        SensorManager m = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        boolean light = m.getDefaultSensor(Sensor.TYPE_LIGHT) != null;
        if (faked()) assertTrue("fake light sensor", light);
        assertEquals("offered", light, PowerManager.jbrAutoBrightnessAvailable(context));
    }

    // ---- display cutout ----

    public void testCutoutGeometry() {
        if (SystemProperties.get(DisplayCutout.JBR_PROPERTY).length() > 0) skip("a cutout is being simulated");
        if (DisplayCutout.jbrGet(480, 800, 0, 1.5f, null) != null) skip("this screen has a cutout");
        try {
            SystemProperties.set(DisplayCutout.JBR_PROPERTY, "tall");
        } catch (RuntimeException e) {
            skip("cannot set the developer setting: " + e);
        }
        try {
            if (SystemProperties.get(DisplayCutout.JBR_PROPERTY).length() == 0) skip("cannot set the developer setting");
            DisplayCutout c = DisplayCutout.jbrGet(480, 800, 0, 1.5f, new Path());
            assertEquals("portrait top", 72, c.getSafeInsetTop());
            assertEquals("centred", new Rect(168, 0, 312, 72), c.getBoundingRectTop());
            DisplayCutout side = DisplayCutout.jbrGet(480, 800, 1, 1.5f, null);
            assertEquals("landscape left", 72, side.getSafeInsetLeft());
            assertEquals("no top", 0, side.getSafeInsetTop());
            assertEquals("seascape right", 72, DisplayCutout.jbrGet(480, 800, 3, 1.5f, null).getSafeInsetRight());
            assertEquals("full window", 72, c.jbrInWindow(new Rect(0, 0, 480, 800), 480, 800).getSafeInsetTop());
            assertNull("below it", c.jbrInWindow(new Rect(0, 72, 480, 800), 480, 800));
            WindowInsets insets = new WindowInsets.Builder().setDisplayCutout(c).build();
            assertNotNull("carried", new WindowInsets(insets).getDisplayCutout());
            assertNotNull("kept", insets.consumeSystemWindowInsets().getDisplayCutout());
            assertNull("consumed", insets.consumeDisplayCutout().getDisplayCutout());
        } finally {
            SystemProperties.set(DisplayCutout.JBR_PROPERTY, "");
        }
    }

    public void testCutoutModeCrossesTheParcel() {
        WindowManager.LayoutParams a = new WindowManager.LayoutParams();
        a.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        Parcel p = Parcel.obtain();
        a.writeToParcel(p, 0);
        p.setDataPosition(0);
        assertEquals("parcel", 1, WindowManager.LayoutParams.CREATOR.createFromParcel(p).layoutInDisplayCutoutMode);
        p.recycle();
        WindowManager.LayoutParams b = new WindowManager.LayoutParams();
        assertTrue("change noticed", (b.copyFrom(a) & WindowManager.LayoutParams.LAYOUT_CHANGED) != 0);
    }
}
