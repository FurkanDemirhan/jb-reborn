package com.jbr.selftest.tests;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.SurfaceTexture;
import android.media.Image;
import android.media.ImageReader;
import android.media.ImageWriter;
import android.media.MediaMetadataRetriever;
import android.media.MediaRecorder;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLExt;
import android.opengl.EGLSurface;
import android.opengl.GLES10;
import android.telephony.SignalStrength;
import android.telephony.SubscriptionManager;
import android.view.Surface;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.ByteBuffer;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC199]: members that needed native or system-side code. No sound, no camera. */
public class NativeApiTests {

    /** A GLES 1 context (the QEMU renderer has no more), current on a 1x1 pbuffer. */
    private static final class Gl {
        final EGLDisplay dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        final EGLConfig config;
        final EGLContext context;
        final EGLSurface pbuffer;

        Gl() {
            int[] version = new int[2];
            assertTrue("eglInitialize", EGL14.eglInitialize(dpy, version, 0, version, 1));
            int[] attribs = {EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT | EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE};
            EGLConfig[] configs = new EGLConfig[1];
            int[] n = new int[1];
            assertTrue("config", EGL14.eglChooseConfig(dpy, attribs, 0, configs, 0, 1, n, 0) && n[0] > 0);
            config = configs[0];
            context = EGL14.eglCreateContext(dpy, config, EGL14.EGL_NO_CONTEXT, new int[] {EGL14.EGL_NONE}, 0);
            pbuffer = EGL14.eglCreatePbufferSurface(dpy, config,
                    new int[] {EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE}, 0);
            current(pbuffer);
        }

        EGLSurface window(Object surface) {
            EGLSurface s = EGL14.eglCreateWindowSurface(dpy, config, surface, new int[] {EGL14.EGL_NONE}, 0);
            assertTrue("window surface", s != null && s != EGL14.EGL_NO_SURFACE);
            return s;
        }

        void current(EGLSurface s) {
            assertTrue("eglMakeCurrent", EGL14.eglMakeCurrent(dpy, s, s, context));
        }

        void release() {
            EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
            EGL14.eglDestroySurface(dpy, pbuffer);
            EGL14.eglDestroyContext(dpy, context);
        }
    }

    public void testPresentationTimeAndReleaseTexImage() {
        final Gl gl = new Gl();
        int[] tex = new int[1];
        GLES10.glGenTextures(1, tex, 0);
        final SurfaceTexture st = new SurfaceTexture(tex[0]);
        st.setDefaultBufferSize(16, 16);
        Surface surface = new Surface(st);
        EGLSurface window = gl.window(surface);
        gl.current(window);
        assertFalse("pbuffer has no timestamp", EGLExt.eglPresentationTimeANDROID(gl.dpy, gl.pbuffer, 1L));
        assertEquals("error", EGL14.EGL_BAD_SURFACE, EGL14.eglGetError());
        for (int round = 1; round <= 2; round++) {
            long time = 123456789L * round;
            assertTrue("set time", EGLExt.eglPresentationTimeANDROID(gl.dpy, window, time));
            GLES10.glClear(GLES10.GL_COLOR_BUFFER_BIT);
            assertTrue("swap", EGL14.eglSwapBuffers(gl.dpy, window));
            st.updateTexImage();
            assertEquals("timestamp reaches the consumer", time, st.getTimestamp());
            st.releaseTexImage();
            assertEquals("released", 0L, st.getTimestamp());
            st.releaseTexImage();   // nothing to release: no error
        }
        EGL14.eglMakeCurrent(gl.dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
        assertThrows("no context", IllegalStateException.class, new Block() {
            public void run() {
                st.releaseTexImage();
            }
        });
        EGL14.eglDestroySurface(gl.dpy, window);
        surface.release();
        st.release();
        gl.release();
    }

    public void testImageWriterToImageReader() throws Exception {
        ImageReader reader = ImageReader.newInstance(32, 16, PixelFormat.RGBA_8888, 2);
        final ImageWriter writer = ImageWriter.newInstance(reader.getSurface(), 2);
        assertEquals("max", 2, writer.getMaxImages());
        assertEquals("format", PixelFormat.RGBA_8888, writer.getFormat());
        final Image image = writer.dequeueInputImage();
        assertEquals("width", 32, image.getWidth());
        assertEquals("height", 16, image.getHeight());
        Image.Plane plane = image.getPlanes()[0];
        ByteBuffer out = plane.getBuffer();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 32 * 4; x++) {
                out.put(y * plane.getRowStride() + x, (byte) (x + y));
            }
        }
        image.setTimestamp(42000L);
        writer.queueInputImage(image);
        assertThrows("gone after queue", IllegalStateException.class, new Block() {
            public void run() {
                image.getPlanes();
            }
        });
        Image got = null;
        for (int i = 0; i < 100 && got == null; i++) {
            got = reader.acquireNextImage();
            if (got == null) {
                Thread.sleep(10);
            }
        }
        assertNotNull("arrived", got);
        assertEquals("timestamp", 42000L, got.getTimestamp());
        Image.Plane in = got.getPlanes()[0];
        ByteBuffer pixels = in.getBuffer();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 32 * 4; x++) {
                assertEquals("byte " + x + "," + y, (byte) (x + y), pixels.get(y * in.getRowStride() + x));
            }
        }
        got.close();

        Image first = writer.dequeueInputImage();
        Image second = writer.dequeueInputImage();
        assertThrows("too many", IllegalStateException.class, new Block() {
            public void run() {
                writer.dequeueInputImage();
            }
        });
        first.close();
        second.close();
        writer.dequeueInputImage().close();
        writer.close();
        assertThrows("closed", IllegalStateException.class, new Block() {
            public void run() {
                writer.dequeueInputImage();
            }
        });
        reader.close();
    }

    public void testBitmapStraightAlpha() {
        Bitmap b = Bitmap.createBitmap(2, 1, Bitmap.Config.ARGB_8888);
        b.setPremultiplied(false);
        assertFalse("flag", b.isPremultiplied());
        b.setPixel(0, 0, 0x40ff8040);
        b.setPixels(new int[] {0x00123456}, 0, 1, 1, 0, 1, 1);
        assertEquals("exact", 0x40ff8040, b.getPixel(0, 0));
        int[] both = new int[2];
        b.getPixels(both, 0, 2, 0, 0, 2, 1);
        assertEquals("colour under zero alpha survives", 0x00123456, both[1]);
        ByteBuffer raw = ByteBuffer.allocate(8);
        b.copyPixelsToBuffer(raw);
        assertEquals("red byte not premultiplied", (byte) 0xff, raw.get(0));
        assertEquals("copy keeps it", 0x40ff8040, b.copy(Bitmap.Config.ARGB_8888, true).getPixel(0, 0));

        ByteArrayOutputStream png = new ByteArrayOutputStream();
        assertTrue("compress", b.compress(Bitmap.CompressFormat.PNG, 100, png));
        int c = BitmapFactory.decodeByteArray(png.toByteArray(), 0, png.size()).getPixel(0, 0);
        assertEquals("alpha", 0x40, Color.alpha(c));
        assertTrue("red", Math.abs(Color.red(c) - 0xff) <= 4);
        assertTrue("green not brightened", Math.abs(Color.green(c) - 0x80) <= 4);
    }

    /** VideoSource.SURFACE recording of ten red shades, then frames by index. */
    public void testSurfaceRecordingAndFrameAtIndex() throws Exception {
        final MediaRecorder rec = new MediaRecorder();
        File file = new File("/data/local/tmp/jbr_ac199.mp4");
        rec.setVideoSource(2 /* SURFACE */);
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        rec.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        rec.setVideoSize(176, 144);
        rec.setVideoFrameRate(10);
        rec.setVideoEncodingBitRate(1000000);
        rec.setOutputFile(file.getPath());
        assertThrows("surface before prepare", IllegalStateException.class, new Block() {
            public void run() {
                rec.getSurface();
            }
        });
        rec.prepare();
        Surface surface = rec.getSurface();
        Gl gl = new Gl();
        EGLSurface window = gl.window(surface);   // connected before start(), as apps do
        rec.start();
        gl.current(window);
        long t0 = System.nanoTime();
        for (int i = 0; i < 10; i++) {
            GLES10.glClearColor(i / 10f, 0, 0, 1);
            GLES10.glClear(GLES10.GL_COLOR_BUFFER_BIT);
            EGLExt.eglPresentationTimeANDROID(gl.dpy, window, t0 + i * 100000000L);
            assertTrue("swap", EGL14.eglSwapBuffers(gl.dpy, window));
            Thread.sleep(100);
        }
        Thread.sleep(500);
        rec.stop();
        gl.current(gl.pbuffer);
        EGL14.eglDestroySurface(gl.dpy, window);
        gl.release();
        rec.release();

        final MediaMetadataRetriever r = new MediaMetadataRetriever();
        r.setDataSource(file.getPath());
        int low = Color.red(r.getFrameAtIndex(1).getPixel(80, 70));
        int high = Color.red(r.getFrameAtIndex(7).getPixel(80, 70));
        assertTrue("frame 7 (" + high + ") is redder than frame 1 (" + low + ")", high > low + 80);
        assertThrows("index out of range", IllegalArgumentException.class, new Block() {
            public void run() {
                r.getFrameAtIndex(1000);
            }
        });
        r.release();
        file.delete();
    }

    public void testSubscriptionInfoMatchesSim() {
        SubscriptionManager sm = SubscriptionManager.from(null);
        int count = sm.getActiveSubscriptionInfoCount();
        assertEquals("list", count, sm.getActiveSubscriptionInfoList().size());
        assertEquals("by slot", count == 1, sm.getActiveSubscriptionInfoForSimSlotIndex(0) != null);
        assertEquals("by id", count == 1, sm.getActiveSubscriptionInfo(0) != null);
        assertNull("no second slot", sm.getActiveSubscriptionInfoForSimSlotIndex(1));
    }

    public void testCellSignalStrengths() {
        // GSM asu 20, no LTE
        SignalStrength gsm = new SignalStrength(20, 0, -1, -1, -1, -1, -1, 99, Integer.MAX_VALUE,
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, true);
        assertEquals("one cell", 1, gsm.getCellSignalStrengths().size());
        assertEquals("asu", 20, gsm.getCellSignalStrengths().get(0).getAsuLevel());
        SignalStrength none = new SignalStrength(99, -1, -1, -1, -1, -1, -1, 99, Integer.MAX_VALUE,
                Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, true);
        assertEquals("unknown", 0, none.getCellSignalStrengths().size());
    }
}
