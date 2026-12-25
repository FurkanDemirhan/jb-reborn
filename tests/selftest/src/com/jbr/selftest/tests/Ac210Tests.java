package com.jbr.selftest.tests;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.Drawable;
import android.provider.MediaStore;

import com.android.internal.content.JbrAssetLinks;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC210]: asset links rules, animated WebP, volume names, companion associations of a package without any. */
public class Ac210Tests {
    private static final String CERT = "AB:CD:00";

    private static String statement(String relation, String pkg, String cert) {
        return "[{\"relation\":[\"" + relation + "\"],\"target\":{\"namespace\":\"android_app\",\"package_name\":\""
                + pkg + "\",\"sha256_cert_fingerprints\":[\"" + cert + "\"]}}]";
    }

    public void testAssetLinks() throws Exception {
        final String all = "delegate_permission/common.handle_all_urls";
        final String[] certs = { "ab:cd:00" };
        assertTrue("match", JbrAssetLinks.grants(statement(all, "a.b", CERT), "a.b", certs));
        assertFalse("package", JbrAssetLinks.grants(statement(all, "a.c", CERT), "a.b", certs));
        assertFalse("cert", JbrAssetLinks.grants(statement(all, "a.b", "00:11"), "a.b", certs));
        assertFalse("relation", JbrAssetLinks.grants(statement("other", "a.b", CERT), "a.b", certs));
        assertFalse("no certs", JbrAssetLinks.grants(statement(all, "a.b", CERT), "a.b", new String[0]));
        assertFalse("not json", JbrAssetLinks.grants("<html>", "a.b", certs));
        final StringBuilder deep = new StringBuilder();
        for (int i = 0; i < 200000; i++) deep.append('[');
        assertFalse("deep", JbrAssetLinks.grants(deep.toString(), "a.b", certs));
        assertEquals("wildcard", "example.com", JbrAssetLinks.rootHost("*.Example.com"));
        assertNull("path", JbrAssetLinks.rootHost("example.com/x"));
        assertNull("port", JbrAssetLinks.rootHost("example.com:81"));
        assertNull("ip", JbrAssetLinks.rootHost("192.168.0.1"));
        assertNull("local", JbrAssetLinks.rootHost("localhost"));
        assertTrue("sub", JbrAssetLinks.covers("*.example.com", "www.example.com"));
        assertFalse("suffix", JbrAssetLinks.covers("*.example.com", "badexample.com"));
        assertFalse("other", JbrAssetLinks.covers("example.com", "www.example.com"));
    }

    private static void le(ByteArrayOutputStream out, int value, int bytes) {
        for (int i = 0; i < bytes; i++) out.write(value >>> (8 * i));
    }

    private static void chunk(ByteArrayOutputStream out, String tag, byte[] body) {
        for (int i = 0; i < 4; i++) out.write(tag.charAt(i));
        le(out, body.length, 4);
        out.write(body, 0, body.length);
        if ((body.length & 1) != 0) out.write(0);
    }

    /** An ANMF chunk from a still image of the platform's encoder. */
    private static byte[] frame(int size, int color, int millis) {
        final Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(color);
        final ByteArrayOutputStream still = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.WEBP, 100, still);
        final byte[] data = still.toByteArray();
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        le(out, 0, 3);
        le(out, 0, 3);
        le(out, size - 1, 3);
        le(out, size - 1, 3);
        le(out, millis, 3);
        out.write(2);   // replace, do not blend
        for (int at = 12; at + 8 <= data.length; ) {
            final int length = (data[at + 4] & 0xff) | (data[at + 5] & 0xff) << 8 | (data[at + 6] & 0xff) << 16;
            final String tag = new String(data, at, 4);
            if (tag.equals("VP8 ") || tag.equals("VP8L") || tag.equals("ALPH")) {
                final byte[] body = new byte[length];
                System.arraycopy(data, at + 8, body, 0, length);
                chunk(out, tag, body);
            }
            at += 8 + length + (length & 1);
        }
        return out.toByteArray();
    }

    private static byte[] animation() {
        final ByteArrayOutputStream body = new ByteArrayOutputStream();
        for (int i = 0; i < 4; i++) body.write("WEBP".charAt(i));
        final ByteArrayOutputStream header = new ByteArrayOutputStream();
        le(header, 2, 4);
        le(header, 31, 3);
        le(header, 31, 3);
        chunk(body, "VP8X", header.toByteArray());
        chunk(body, "ANIM", new byte[] { 0, 0, 0, 0, 1, 0 });   // play once
        chunk(body, "ANMF", frame(32, 0xffff0000, 50));
        chunk(body, "ANMF", frame(16, 0xff0000ff, 50));
        final ByteArrayOutputStream file = new ByteArrayOutputStream();
        chunk(file, "RIFF", body.toByteArray());
        return file.toByteArray();
    }

    private static int pixel(Drawable drawable, int x, int y) {
        final Bitmap bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
        drawable.setBounds(0, 0, 32, 32);
        drawable.draw(new Canvas(bitmap));
        return bitmap.getPixel(x, y);
    }

    private static boolean reddish(int c) { return ((c >> 16) & 0xff) > 200 && (c & 0xff) < 60; }
    private static boolean bluish(int c) { return (c & 0xff) > 200 && ((c >> 16) & 0xff) < 60; }

    public void testAnimatedWebp() throws Exception {
        final byte[] data = animation();
        final Drawable drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(data)));
        assertTrue("animated", drawable instanceof AnimatedImageDrawable);
        final AnimatedImageDrawable animation = (AnimatedImageDrawable) drawable;
        assertEquals("width", 32, animation.getIntrinsicWidth());
        assertEquals("plays once", 0, animation.getRepeatCount());
        assertTrue("first frame", reddish(pixel(animation, 4, 4)));
        animation.start();
        assertTrue("running", animation.isRunning());
        Thread.sleep(80);
        assertTrue("second frame", bluish(pixel(animation, 4, 4)));
        assertTrue("rest of first", reddish(pixel(animation, 24, 24)));
        Thread.sleep(80);
        pixel(animation, 4, 4);
        assertFalse("finished", animation.isRunning());
        assertTrue("still image", reddish(ImageDecoder.decodeBitmap(
                ImageDecoder.createSource(ByteBuffer.wrap(data))).getPixel(4, 4)));
    }

    public void testBrokenWebpDoesNotCrash() throws Exception {
        final byte[] data = animation();
        for (int length = 31; length < data.length; length += 7) {
            final byte[] cut = new byte[length];
            System.arraycopy(data, 0, cut, 0, length);
            final AnimatedImageDrawable.JbrWebp webp = AnimatedImageDrawable.JbrWebp.parse(cut);
            if (webp != null) assertNotNull("frame", webp.frame(webp.frameCount() - 1));
        }
        data[24] = data[25] = data[26] = -1;   // 16 million pixels wide
        assertNull("too large", AnimatedImageDrawable.JbrWebp.parse(data));
    }

    private static Context sContext;

    private static Context context() throws Exception {
        if (sContext == null) {
            if (android.os.Looper.myLooper() == null) android.os.Looper.prepare();
            final Class<?> at = Class.forName("android.app.ActivityThread");
            sContext = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return sContext;
    }

    private static int rows(android.view.View view) throws Exception {
        final int id = context().getResources().getIdentifier("jbr_messages", "id", "android");
        assertTrue("messaging layout", id != 0);
        return ((android.view.ViewGroup) view.findViewById(id)).getChildCount();
    }

    public void testMessagingRows() throws Exception {
        final android.app.Person ada = new android.app.Person.Builder().setName("Ada").setIcon(
                android.graphics.drawable.Icon.createWithBitmap(Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)))
                .build();
        final android.app.Notification n = new android.app.Notification.Builder(context())
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setStyle(new android.app.Notification.MessagingStyle("Me")
                        .addMessage("one", 1, ada).addMessage("two", 2, (android.app.Person) null)
                        .addMessage("three", 3, ada))
                .build();
        assertNotNull("big view", n.bigContentView);
        android.view.View view = null;
        try {
            view = n.bigContentView.apply(context(), new android.widget.FrameLayout(context()));
        } catch (android.widget.RemoteViews.ActionException e) {   // the time view registers a receiver
            com.jbr.selftest.JbrCheck.skip("needs an app process");
        }
        assertEquals("rows", 3, rows(view));
        n.bigContentView.reapply(context(), view);   // an update must not append rows
        assertEquals("rows after reapply", 3, rows(view));
        assertEquals("collapsed text of a one to one chat", "three",
                String.valueOf(n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)));
    }

    public void testCompanionCallers() throws Exception {
        final int uid = android.os.Process.myUid();
        if (uid == 0 || uid == 1000) com.jbr.selftest.JbrCheck.skip("needs an unprivileged uid");
        final android.content.pm.IPackageManager pm = android.app.AppGlobals.getPackageManager();
        com.jbr.selftest.JbrCheck.assertThrows("others' associations", SecurityException.class,
                new com.jbr.selftest.JbrCheck.Block() {
                    public void run() throws Throwable { pm.jbrGetAssociations("com.android.settings", 0); }
                });
        com.jbr.selftest.JbrCheck.assertThrows("associate without the chooser", SecurityException.class,
                new com.jbr.selftest.JbrCheck.Block() {
                    public void run() throws Throwable { pm.jbrAssociate("com.android.settings", "00:11:22:33:44:55", 0); }
                });
        com.jbr.selftest.JbrCheck.assertThrows("app link switch", SecurityException.class,
                new com.jbr.selftest.JbrCheck.Block() {
                    public void run() throws Throwable { pm.jbrSetAppLinksEnabled(true); }
                });
    }

    public void testVolumeNames() throws Exception {
        assertEquals("[external_primary]", MediaStore.getExternalVolumeNames((Context) null).toString());
    }
}
