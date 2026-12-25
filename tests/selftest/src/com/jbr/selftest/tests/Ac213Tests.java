package com.jbr.selftest.tests;

import android.media.MediaCodec;
import android.media.MediaMetadataRetriever;
import android.media.MediaRecorder;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLExt;
import android.opengl.EGLSurface;
import android.opengl.GLES10;
import android.view.Surface;

import java.io.File;
import java.lang.reflect.Method;
import java.util.Random;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC213]: native audio libraries, output file switching, documented codec failures. No sound, no microphone, no camera. */
public class Ac213Tests {

    public void testNativeAudioLibrariesLoad() {
        System.loadLibrary("aaudio");
        System.loadLibrary("amidi");
    }

    public void testPersistentAndOutputSurfaceFailCleanly() throws Exception {
        final MediaCodec codec = MediaCodec.createDecoderByType("audio/mp4a-latm");
        try {
            assertNull("persistent surface", MediaCodec.createPersistentInputSurface());
            assertThrows("setInputSurface", IllegalArgumentException.class, new Block() {
                public void run() { codec.setInputSurface(null); }
            });
            assertThrows("setOutputSurface(null)", IllegalArgumentException.class, new Block() {
                public void run() { codec.setOutputSurface(null); }
            });
        } finally {
            codec.release();
        }
    }

    private static MediaRecorder recorder(File file, boolean switchable) throws Exception {
        MediaRecorder rec = new MediaRecorder();
        rec.setVideoSource(2 /* SURFACE */);
        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        rec.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        rec.setVideoSize(176, 144);
        rec.setVideoFrameRate(10);
        rec.setVideoEncodingBitRate(1000000);
        rec.setMaxFileSize(300000);
        rec.setOutputFile(file.getPath());
        if (switchable) {   // prepare() does this for apps targeting API 26; this process is not one
            Method set = MediaRecorder.class.getDeclaredMethod("setParameter", String.class);
            set.setAccessible(true);
            set.invoke(rec, "jbr-file-switch=1");
        }
        return rec;
    }

    public void testNextOutputFileWrongState() throws Exception {
        File first = new File("/data/local/tmp/jbr_ac213a.mp4");
        final File next = new File("/data/local/tmp/jbr_ac213b.mp4");
        final MediaRecorder rec = recorder(first, false);
        try {
            assertThrows("before prepare", IllegalStateException.class, new Block() {
                public void run() throws Exception { rec.setNextOutputFile(next); }
            });
            rec.prepare();
            assertThrows("not switchable", java.io.IOException.class, new Block() {
                public void run() throws Exception { rec.setNextOutputFile(next); }
            });
        } finally {
            rec.release();
            first.delete();
            next.delete();
        }
    }

    public void testSwitchToNextOutputFile() throws Exception {
        File first = new File("/data/local/tmp/jbr_ac213c.mp4");
        File next = new File("/data/local/tmp/jbr_ac213d.mp4");
        MediaRecorder rec = recorder(first, true);
        EGLDisplay dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        EGLContext context = null;
        EGLSurface window = null;
        try {
            rec.prepare();
            Surface surface = rec.getSurface();
            int[] version = new int[2];
            assertTrue("eglInitialize", EGL14.eglInitialize(dpy, version, 0, version, 1));
            int[] attribs = {EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT, EGL14.EGL_NONE};
            EGLConfig[] configs = new EGLConfig[1];
            int[] n = new int[1];
            assertTrue("config", EGL14.eglChooseConfig(dpy, attribs, 0, configs, 0, 1, n, 0) && n[0] > 0);
            context = EGL14.eglCreateContext(dpy, configs[0], EGL14.EGL_NO_CONTEXT, new int[] {EGL14.EGL_NONE}, 0);
            window = EGL14.eglCreateWindowSurface(dpy, configs[0], surface, new int[] {EGL14.EGL_NONE}, 0);
            rec.start();
            rec.setNextOutputFile(next);
            assertTrue("eglMakeCurrent", EGL14.eglMakeCurrent(dpy, window, window, context));
            Random random = new Random(1);
            GLES10.glEnable(GLES10.GL_SCISSOR_TEST);
            long t0 = System.nanoTime();
            for (int i = 0; i < 80 && next.length() < 60000; i++) {
                for (int r = 0; r < 200; r++) {     // noise, so that the files grow
                    GLES10.glScissor(random.nextInt(170), random.nextInt(138), 6, 6);
                    GLES10.glClearColor(random.nextFloat(), random.nextFloat(), random.nextFloat(), 1);
                    GLES10.glClear(GLES10.GL_COLOR_BUFFER_BIT);
                }
                EGLExt.eglPresentationTimeANDROID(dpy, window, t0 + i * 100000000L);
                assertTrue("swap", EGL14.eglSwapBuffers(dpy, window));
                Thread.sleep(100);
            }
            Thread.sleep(500);
            rec.stop();
            assertTrue("first file at most a little over the limit, was " + first.length(), first.length() < 450000);
            assertTrue("first file plays", duration(first) > 0);
            assertTrue("second file plays", duration(next) > 0);
        } finally {
            EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
            if (window != null) EGL14.eglDestroySurface(dpy, window);
            if (context != null) EGL14.eglDestroyContext(dpy, context);
            rec.release();
            first.delete();
            next.delete();
        }
    }

    private static long duration(File file) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(file.getPath());
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            return d == null ? 0 : Long.parseLong(d);
        } finally {
            r.release();
        }
    }
}
