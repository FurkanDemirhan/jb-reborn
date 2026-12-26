package com.jbr.selftest.tests;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Path;
import android.media.midi.MidiDevice;
import android.media.midi.MidiDeviceInfo;
import android.media.midi.MidiDeviceStatus;
import android.media.midi.MidiInputPort;
import android.media.midi.MidiManager;
import android.media.midi.MidiOutputPort;
import android.media.midi.MidiReceiver;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.DisplayCutout;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.lang.reflect.Method;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.skip;

/**
 * jbr [AC237]: MIDI (virtual devices need tests/midiecho installed; the USB path needs a USB MIDI device, or in the
 * simulator a looped FIFO: mkfifo, chmod 666, setprop debug.jbr.midi.fake PATH before the first MIDI call; libamidi needs
 * /data/local/tmp/libmiditest.so) and the cutout rules on short edges.
 */
public class Ac237Tests {
    private static Context context() throws Exception {
        if (android.os.Looper.myLooper() == null) android.os.Looper.prepare();
        Class<?> at = Class.forName("android.app.ActivityThread");
        return (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
    }

    private static Handler handler() {
        HandlerThread thread = new HandlerThread("miditest");
        thread.start();
        return new Handler(thread.getLooper());
    }

    private static MidiManager manager() throws Exception {
        MidiManager m = (MidiManager) context().getSystemService(Context.MIDI_SERVICE);
        assertNotNull("MidiManager", m);
        return m;
    }

    private static MidiDeviceInfo find(MidiManager m, int type, String name) {
        for (MidiDeviceInfo info : m.getDevices()) {
            if (info.getType() == type
                    && (name == null || name.equals(info.getProperties().getString(MidiDeviceInfo.PROPERTY_NAME)))) {
                return info;
            }
        }
        return null;
    }

    private static MidiDevice open(MidiManager m, MidiDeviceInfo info) throws Exception {
        final LinkedBlockingQueue<Object> q = new LinkedBlockingQueue<Object>();
        m.openDevice(info, new MidiManager.OnDeviceOpenedListener() {
            public void onDeviceOpened(MidiDevice device) {
                q.add(device != null ? device : "failed");
            }
        }, handler());
        Object o = q.poll(20, TimeUnit.SECONDS);
        assertTrue("device opened", o instanceof MidiDevice);
        return (MidiDevice) o;
    }

    /** collects what an output port delivers */
    private static final class Sink extends MidiReceiver {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        long timestamp;

        @Override
        public synchronized void onSend(byte[] msg, int offset, int count, long time) {
            bytes.write(msg, offset, count);
            timestamp = time;
            notifyAll();
        }

        synchronized byte[] await(int length) throws InterruptedException {
            long end = System.currentTimeMillis() + 10000;
            while (bytes.size() < length && System.currentTimeMillis() < end) wait(100);
            byte[] r = bytes.toByteArray();
            bytes.reset();
            return r;
        }
    }

    public void testServiceAndFeature() throws Exception {
        assertTrue("android.software.midi", context().getPackageManager().hasSystemFeature(PackageManager.FEATURE_MIDI));
        assertNotNull("devices", manager().getDevices());
    }

    public void testVirtualDevice() throws Exception {
        MidiManager m = manager();
        MidiDeviceInfo info = find(m, MidiDeviceInfo.TYPE_VIRTUAL, "JbrEcho");
        if (info == null) skip("tests/midiecho not installed");
        assertEquals("input ports", 1, info.getInputPortCount());
        assertEquals("output ports", 1, info.getOutputPortCount());
        assertEquals("port name", "in", info.getPorts()[0].getName());
        final LinkedBlockingQueue<MidiDeviceStatus> statuses = new LinkedBlockingQueue<MidiDeviceStatus>();
        MidiManager.DeviceCallback callback = new MidiManager.DeviceCallback() {
            @Override
            public void onDeviceStatusChanged(MidiDeviceStatus status) {
                statuses.add(status);
            }
        };
        m.registerDeviceCallback(callback, handler());
        MidiDevice device = open(m, info);
        MidiOutputPort out = device.openOutputPort(0);
        MidiInputPort in = device.openInputPort(0);
        assertNotNull("output port", out);
        assertNotNull("input port", in);
        assertNull("input ports have one writer", device.openInputPort(0));
        Sink sink = new Sink();
        out.connect(sink);
        byte[] note = { (byte) 0x90, 60, 127 };
        in.send(note, 0, note.length, 1234);
        assertEquals("echo", note, sink.await(3));
        assertEquals("timestamp", 1234L, sink.timestamp);
        byte[] big = new byte[3000];
        for (int i = 0; i < big.length; i++) big[i] = (byte) (i & 0x7f);
        in.send(big, 0, big.length);
        assertEquals("long message in packets", big, sink.await(big.length));
        MidiDeviceStatus last = null, next;
        while ((next = statuses.poll(1, TimeUnit.SECONDS)) != null) last = next;
        assertNotNull("status callback", last);
        assertTrue("input open in status", last.isInputPortOpen(0));
        assertEquals("output open count", 1, last.getOutputPortOpenCount(0));
        String amidi = "/data/local/tmp/libmiditest.so";
        in.close();
        if (new File(amidi).exists()) {
            System.load(amidi);
            assertEquals("libamidi echo", "ok", amidiEcho(device));
        } else {
            System.out.println("note: " + amidi + " not there, libamidi not tested");
        }
        out.close();
        m.unregisterDeviceCallback(callback);
        device.close();
    }

    private static native String amidiEcho(MidiDevice device);

    public void testUsbLoopback() throws Exception {
        MidiManager m = manager();
        MidiDeviceInfo info = find(m, MidiDeviceInfo.TYPE_USB, null);
        if (info == null) skip("no USB MIDI device");
        if (!"jbrqemu".equals(android.os.SystemProperties.get("ro.hardware"))) skip("needs a loopback cable");
        for (int round = 0; round < 2; round++) {   // ports must close and open again
            MidiDevice device = open(m, info);
            MidiOutputPort out = device.openOutputPort(0);
            MidiInputPort in = device.openInputPort(0);
            Sink sink = new Sink();
            out.connect(sink);
            byte[] note = { (byte) 0x80, 60, (byte) round };
            long start = System.nanoTime();
            in.send(note, 0, note.length, start + 300000000L);
            assertEquals("loop", note, sink.await(3));
            assertTrue("sent at its timestamp", System.nanoTime() - start >= 290000000L);
            in.close();
            out.close();
            device.close();
            Thread.sleep(300);
        }
    }

    private static int[] insets(String spec, int w, int h, int rotation) throws Exception {
        Method parse = DisplayCutout.class.getDeclaredMethod("jbrParse", String.class, int.class, int.class, int.class,
                float.class, Path.class);
        parse.setAccessible(true);
        DisplayCutout c = (DisplayCutout) parse.invoke(null, spec, w, h, rotation, 1.0f, new Path());
        return new int[] { c.getSafeInsetLeft(), c.getSafeInsetTop(), c.getSafeInsetRight(), c.getSafeInsetBottom(),
                c.getBoundingRects().size() };
    }

    public void testCutoutShortEdges() throws Exception {
        String notch = "M -40,0 L -40,30 L 40,30 L 40,0 Z";
        String corner = "M 0,0 L -48,0 L -48,48 L 0,48 Z @right";
        // portrait phone
        assertEquals("top", new int[] { 0, 30, 0, 0, 1 }, insets(notch, 480, 800, 0));
        assertEquals("turned left", new int[] { 30, 0, 0, 0, 1 }, insets(notch, 480, 800, 1));
        assertEquals("upside down", new int[] { 0, 0, 0, 30, 1 }, insets(notch, 480, 800, 2));
        assertEquals("turned right", new int[] { 0, 0, 30, 0, 1 }, insets(notch, 480, 800, 3));
        // naturally landscape: a top notch is on a long edge, no inset (Android 10)
        assertEquals("tablet notch", new int[] { 0, 0, 0, 0, 1 }, insets(notch, 1280, 800, 0));
        assertEquals("tablet notch, portrait", new int[] { 0, 0, 0, 0, 1 }, insets(notch, 1280, 800, 1));
        assertEquals("tablet corner", new int[] { 0, 0, 48, 0, 1 }, insets(corner, 1280, 800, 0));
    }
}
