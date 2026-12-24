package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import static com.jbr.selftest.tests.Round12IcuTests.*;

import android.content.ComponentName;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RemoteViews;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.ArrayList;

/**
 * jbr round 12 (r12-2..5, f1): services every app may ask for, opt-in features left off, and the members corpus apps use.
 * Nothing here changes a setting, shows UI, places a call or starts a thread.
 */
public class Round12Tests {
    private static Context sContext;

    private static Context ctx() throws Exception {
        if (sContext == null) {
            if (Looper.getMainLooper() == null) Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            sContext = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return sContext;
    }

    private static Object service(String name) throws Exception { return ctx().getSystemService(name); }

    // ---- getSystemService ----

    public void testNewManagersExist() throws Exception {
        assertNotNull("telecom", service("telecom"));
        assertEquals("no autofill service", false, on(service("autofill"), "isEnabled"));
        assertEquals("no eSIM", false, on(service("euicc"), "isEnabled"));
    }

    public void testAbsentHardwareServicesAreNull() throws Exception {
        String[] services = { "wifiaware", "wifirtt", "tv_input" };
        String[] features = { "android.hardware.wifi.aware", "android.hardware.wifi.rtt", "android.software.live_tv" };
        for (int i = 0; i < services.length; i++) {
            if (ctx().getPackageManager().hasSystemFeature(features[i])) continue;   // a port that has it
            assertNull(services[i], service(services[i]));
        }
    }

    // ---- opt-in features left off ----

    public void testDensityUnchangedWithoutDisplaySize() throws Exception {
        String forced = null;
        try {
            forced = Settings.Global.getString(ctx().getContentResolver(), "display_density_forced");
        } catch (SecurityException e) { }   // app_process has no provider access
        if (forced != null && forced.length() > 0) skip("display size set to " + forced);
        int stock = DisplayMetrics.class.getField("DENSITY_DEVICE").getInt(null);
        assertEquals("resources", stock, ctx().getResources().getDisplayMetrics().densityDpi);
        DisplayMetrics m = new DisplayMetrics();
        ((WindowManager) service(Context.WINDOW_SERVICE)).getDefaultDisplay().getMetrics(m);
        assertEquals("display", stock, m.densityDpi);
    }

    public void testCameraIdListStaysEmptyWithoutCamera2OptIn() throws Exception {
        if ("1".equals(on(cls("android.os.SystemProperties"), "get", "persist.jbr.camera2"))) skip("camera2 opted in");
        assertEquals("ids", 0, ((String[]) on(service("camera"), "getCameraIdList")).length);
    }

    // ---- ViewOverlay: View.draw and the no-background path run in every app ----

    private static Bitmap draw(View v) {
        Bitmap b = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b;
    }

    public void testOverlayOnChildWithoutBackground() throws Exception {
        FrameLayout parent = new FrameLayout(ctx());
        View child = new FrameLayout(ctx());   // no background: draw() is skipped for it
        parent.addView(child);
        parent.layout(0, 0, 10, 10);
        child.layout(0, 0, 10, 10);
        child.getOverlay();   // an empty overlay draws nothing
        assertEquals("empty", 0, draw(parent).getPixel(5, 5));
        ColorDrawable d = new ColorDrawable(Color.RED);
        d.setBounds(0, 0, 5, 10);
        child.getOverlay().add(d);
        Bitmap b = draw(parent);
        assertEquals("inside bounds", Color.RED, b.getPixel(2, 5));
        assertEquals("outside bounds", 0, b.getPixel(7, 5));
    }

    // ---- members corpus apps use ----

    public void testThemeRebaseKeepsAppliedStyles() throws Exception {
        Resources.Theme t = ctx().getResources().newTheme();
        t.applyStyle(android.R.style.Theme_Holo, true);
        t.applyStyle(android.R.style.Theme_Holo_Light, true);
        TypedValue before = new TypedValue(), after = new TypedValue();
        assertTrue("resolved", t.resolveAttribute(android.R.attr.colorBackground, before, true));
        on(t, "rebase");
        assertTrue("still resolved", t.resolveAttribute(android.R.attr.colorBackground, after, true));
        assertEquals("color", before.data, after.data);
    }

    public void testTypedArrayGetFontUnsetIsNull() throws Exception {
        android.content.res.TypedArray a = ctx().obtainStyledAttributes(new int[] { android.R.attr.fontFamily });
        try {
            assertNull("unset", on(a, "getFont", 0));
        } finally {
            a.recycle();
        }
    }

    public void testDragAndKeyListenerCallsOnDetachedView() throws Exception {
        View v = new View(ctx());
        on(v, "cancelDragAndDrop");
        on(v, "updateDragShadow", new View.DragShadowBuilder(v));
        Class<?> type = cls("android.view.View$OnUnhandledKeyEventListener");
        Object listener = java.lang.reflect.Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type },
                new java.lang.reflect.InvocationHandler() {
                    public Object invoke(Object p, java.lang.reflect.Method m, Object[] a) { return false; }
                });
        View.class.getMethod("addOnUnhandledKeyEventListener", type).invoke(v, listener);
        View.class.getMethod("removeOnUnhandledKeyEventListener", type).invoke(v, listener);
    }

    public void testEmptyAnimatedVectorStartStop() throws Exception {
        Object d = make("android.graphics.drawable.AnimatedVectorDrawable");
        on(d, "start");
        assertEquals("nothing to run", false, on(d, "isRunning"));
        on(d, "stop");
    }

    public void testRemoteViewsSetImageViewIcon() throws Exception {
        RemoteViews rv = new RemoteViews("android", android.R.layout.activity_list_item);
        Object icon = on(cls("android.graphics.drawable.Icon"), "createWithResource", "android", android.R.drawable.ic_menu_add);
        on(rv, "setImageViewIcon", android.R.id.icon, icon);
        View v = rv.apply(ctx(), new FrameLayout(ctx()));
        assertNotNull("image", ((ImageView) v.findViewById(android.R.id.icon)).getDrawable());
    }

    /** 1x1, two frames of 100 ms */
    private static final String GIF = "47494638396101000100800000000000ffffff"
            + "21f904000a000000" + "2c00000000010001000002024401" + "00"
            + "21f904000a000000" + "2c00000000010001000002024c01" + "00" + "3b";

    public void testAnimatedGifDecodesAndRuns() throws Exception {
        byte[] gif = new byte[GIF.length() / 2];
        for (int i = 0; i < gif.length; i++) gif[i] = (byte) Integer.parseInt(GIF.substring(2 * i, 2 * i + 2), 16);
        Object source = on(cls("android.graphics.ImageDecoder"), "createSource", ByteBuffer.wrap(gif));
        Object d = on(cls("android.graphics.ImageDecoder"), "decodeDrawable", source);
        assertEquals("android.graphics.drawable.AnimatedImageDrawable", d.getClass().getName());
        on(d, "setRepeatCount", 2);
        assertEquals("repeat", 2, on(d, "getRepeatCount"));
        on(d, "start");
        assertEquals("running", true, on(d, "isRunning"));
        on(d, "stop");
        assertEquals("stopped", false, on(d, "isRunning"));
    }

    // ---- media over a MediaDataSource ----

    /** 1 s of 8 kHz mono 16 bit silence */
    private static byte[] wav() {
        ByteBuffer b = ByteBuffer.allocate(44 + 16000).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + 16000).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(8000).putInt(16000).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(16000);
        return b.array();
    }

    private static android.media.MediaDataSource source(final byte[] data) {
        return new android.media.MediaDataSource() {
            public int readAt(long position, byte[] buffer, int offset, int size) {
                if (position >= data.length) return -1;
                int n = (int) Math.min(size, data.length - position);
                System.arraycopy(data, (int) position, buffer, offset, n);
                return n;
            }
            public long getSize() { return data.length; }
            public void close() { }
        };
    }

    public void testMediaDataSourceIsReadByExtractorAndRetriever() throws Exception {
        String tmp = System.getProperty("java.io.tmpdir");
        System.setProperty("java.io.tmpdir", "/data/local/tmp");   // app_process has no app cache dir
        android.media.MediaExtractor x = new android.media.MediaExtractor();
        android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
        try {
            on(x, "setDataSource", source(wav()));
            assertEquals("tracks", 1, x.getTrackCount());
            on(r, "setDataSource", source(wav()));
            String ms = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
            assertEquals("duration ms", 1000.0, Double.parseDouble(ms), 50.0);
        } finally {
            x.release();
            r.release();
            System.setProperty("java.io.tmpdir", tmp);
        }
    }

    // ---- SharedMemory, channels, method handles, crypto, TLS ----

    public void testSharedMemoryRoundTrip() throws Exception {
        Object m = on(cls("android.os.SharedMemory"), "create", "jbrtest", 16);
        try {
            assertEquals("size", 16, on(m, "getSize"));
            ByteBuffer w = (ByteBuffer) on(m, "mapReadWrite"), r = (ByteBuffer) on(m, "mapReadOnly");
            w.putInt(0, 0x12345678);
            assertEquals("seen by the other mapping", 0x12345678, r.getInt(0));
            on(cls("android.os.SharedMemory"), "unmap", w);
            on(cls("android.os.SharedMemory"), "unmap", r);
        } finally {
            on(m, "close");
        }
    }

    public void testSocketChannelShutdownAndRemoteAddress() throws Exception {
        ServerSocketChannel server = ServerSocketChannel.open();
        SocketChannel a = SocketChannel.open(), b = null;
        try {
            on(server, "bind", new InetSocketAddress("127.0.0.1", 0));
            InetSocketAddress at = new InetSocketAddress("127.0.0.1", server.socket().getLocalPort());
            a.connect(at);
            b = server.accept();
            assertEquals("remote", at, on(a, "getRemoteAddress"));
            on(a, "shutdownOutput");
            assertEquals("peer sees EOF", -1, b.read(ByteBuffer.allocate(1)));
            on(a, "shutdownInput");
            assertEquals("own reads end", -1, a.read(ByteBuffer.allocate(1)));
        } finally {
            a.close();
            if (b != null) b.close();
            server.close();
        }
    }

    public void testDatagramChannelBind() throws Exception {
        DatagramChannel c = DatagramChannel.open();
        try {
            on(c, "bind", new InetSocketAddress("127.0.0.1", 0));
            assertTrue("bound", c.socket().getLocalPort() > 0);
            assertNull("not connected", on(c, "getRemoteAddress"));
        } finally {
            c.close();
        }
    }

    public void testMethodHandles() throws Exception {
        Object lookup = on(cls("java.lang.invoke.MethodHandles"), "lookup");
        Class<?> types = cls("java.lang.invoke.MethodType");
        Object concat = on(lookup, "findVirtual", String.class, "concat", on(types, "methodType", String.class, String.class));
        Object bound = on(concat, "bindTo", "a");
        assertEquals("ab", on(bound, "invokeWithArguments", (Object) new Object[] { "b" }));
        assertEquals(on(types, "methodType", String.class, String.class), on(bound, "type"));
        Object max = on(lookup, "findStatic", Math.class, "max", on(types, "methodType", int.class, new Class<?>[] { int.class, int.class }));
        assertEquals("max", 7, on(max, "invokeWithArguments", (Object) new Object[] { 3, 7 }));
    }

    public void testPbeParameterSpecKeepsNestedSpec() throws Exception {
        javax.crypto.spec.IvParameterSpec iv = new javax.crypto.spec.IvParameterSpec(new byte[16]);
        assertSame("nested", iv, on(make("javax.crypto.spec.PBEParameterSpec", new byte[8], 1, iv), "getParameterSpec"));
        assertNull("2-arg", on(make("javax.crypto.spec.PBEParameterSpec", new byte[8], 1), "getParameterSpec"));
    }

    public void testSslCipherSuiteOrderFlag() throws Exception {
        Object p = make("javax.net.ssl.SSLParameters");
        assertEquals("default", false, on(p, "getUseCipherSuitesOrder"));
        on(p, "setUseCipherSuitesOrder", true);
        assertEquals("set", true, on(p, "getUseCipherSuitesOrder"));
    }

    // ---- camera2 configuration objects ----

    public void testSessionAndOutputConfiguration() throws Exception {
        android.graphics.SurfaceTexture texture = new android.graphics.SurfaceTexture(0);
        android.view.Surface surface = new android.view.Surface(texture);
        try {
            String p = "android.hardware.camera2.params.";
            Object out = make(p + "OutputConfiguration", surface);
            assertSame("surface", surface, on(out, "getSurface"));
            assertEquals("group", -1, on(out, "getSurfaceGroupId"));
            assertEquals("shared max", 4, on(out, "getMaxSharedSurfaceCount"));
            ArrayList<Object> outputs = new ArrayList<Object>();
            outputs.add(out);
            Object session = make(p + "SessionConfiguration", 0, outputs, null, null);
            assertEquals("type", 0, on(session, "getSessionType"));
            assertEquals(outputs, on(session, "getOutputConfigurations"));
            assertNull("input", on(session, "getInputConfiguration"));
            Object in = make("android.hardware.camera2.params.InputConfiguration", 640, 480, 35);
            assertEquals("width", 640, on(in, "getWidth"));
            assertEquals("format", 35, on(in, "getFormat"));
        } finally {
            surface.release();
            texture.release();
        }
    }

    // ---- telecom (read-only and value classes) ----

    public void testTelecomReadOnlyQueries() throws Exception {
        Object t = service("telecom");
        for (Object handle : (java.util.List<?>) on(t, "getCallCapablePhoneAccounts")) {
            assertNotNull("account of a listed handle", on(t, "getPhoneAccount", handle));
        }
        if (ctx().getPackageManager().hasSystemFeature("android.hardware.telephony")) {
            assertNotNull("dialer", on(t, "getDefaultDialerPackage"));
        }
    }

    public void testTelecomValueClasses() throws Exception {
        Object handle = make("android.telecom.PhoneAccountHandle", new ComponentName("p", "C"), "id1");
        assertEquals("id1", on(handle, "getId"));
        assertEquals(handle, make("android.telecom.PhoneAccountHandle", new ComponentName("p", "C"), "id1"));
        Object account = on(on(cls("android.telecom.PhoneAccount"), "builder", handle, "label"), "build");
        assertEquals("tel by default", true, on(account, "supportsUriScheme", "tel"));
        assertEquals("label", on(account, "getLabel").toString());
        assertEquals("code", 2, on(make("android.telecom.DisconnectCause", 2), "getCode"));
        assertEquals("ACTIVE", on(cls("android.telecom.Connection"), "stateToString", 4));
    }
}
