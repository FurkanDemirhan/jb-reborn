package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.opengl.EGL14;
import android.opengl.EGL15;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.opengl.GLES30;
import android.opengl.GLES31;
import android.opengl.GLES31Ext;
import android.opengl.GLES32;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/**
 * GLES 3.x / EGL 1.5 Java bindings. Argument errors and messages are those of Android 10
 * (ref/android-10/frameworks/base/core/jni/android_opengl_GLES30.cpp).
 */
public class RoundSGlesTests {
    private static final int GL_RGBA8 = 0x8058;

    public void testBindingClassesLoad() throws Exception {
        String[] names = { "GLES30", "GLES31", "GLES31Ext", "GLES32", "EGL15", "EGLImage", "EGLSync" };
        for (String n : names) Class.forName("android.opengl." + n);
        assertTrue("GLES32 inherits the ES 3.0 calls", GLES30.class.isAssignableFrom(GLES32.class));
    }

    /** The exception names the function; an UnsatisfiedLinkError here means the natives were never registered. */
    private static void missing(String function, Runnable call) {
        try {
            call.run();
        } catch (UnsupportedOperationException e) {
            assertEquals("message", function, e.getMessage());
            return;
        }
        fail(function + " is in no library of this ROM but did not throw");
    }

    public void testEs31CallThrowsWithItsName() {
        missing("glDispatchCompute", () -> GLES31.glDispatchCompute(1, 1, 1));
    }

    public void testEs32CallsThrowWithTheirNames() {
        missing("glBlendBarrier", () -> GLES32.glBlendBarrier());
        missing("glMinSampleShading", () -> GLES32.glMinSampleShading(1f));
    }

    public void testExtensionCallThrowsWithItsName() {
        missing("glBlendBarrierKHR", () -> GLES31Ext.glBlendBarrierKHR());
    }

    public void testEgl15CallThrowsWithItsName() {
        missing("eglCreateSync", () -> EGL15.eglCreateSync(EGL14.EGL_NO_DISPLAY, EGL15.EGL_SYNC_FENCE,
                new long[] { EGL14.EGL_NONE }, 0));
    }

    private static void illegal(String message, Runnable call) {
        try {
            call.run();
        } catch (IllegalArgumentException e) {
            assertEquals("message", message, e.getMessage());
            return;
        }
        fail("no IllegalArgumentException: " + message);
    }

    public void testNullArraysAndBuffersThrow() {
        illegal("ids == null", () -> GLES30.glGenQueries(1, (int[]) null, 0));
        illegal("ids == null", () -> GLES30.glGenQueries(1, (IntBuffer) null));
        illegal("arrays == null", () -> GLES30.glGenVertexArrays(1, (int[]) null, 0));
        illegal("value == null", () -> GLES30.glClearBufferfv(0x1800 /* GL_COLOR */, 0, (float[]) null, 0));
        illegal("uniformNames == null", () -> GLES30.glGetUniformIndices(0, null, new int[1], 0));
    }

    public void testNegativeOffsetsThrow() {
        illegal("offset < 0", () -> GLES30.glGenQueries(1, new int[1], -1));
        illegal("offset < 0", () -> GLES30.glClearBufferfv(0x1800, 0, new float[4], -1));
        illegal("uniformIndicesOffset < 0", () -> GLES30.glGetUniformIndices(0, new String[] { "a" }, new int[1], -1));
    }

    public void testShortOutputArrayThrows() {
        illegal("not enough space in uniformIndices",
                () -> GLES30.glGetUniformIndices(0, new String[] { "a", "b" }, new int[1], 0));
        illegal("not enough space in uniformIndices",
                () -> GLES30.glGetUniformIndices(0, new String[] { "a" }, new int[1], 1));
    }

    /** Runs the body with an ES 2.0 context on a 4x4 pbuffer, and takes all of it down again. */
    private static void withContext(Runnable body) {
        EGLDisplay dpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        int[] version = new int[2];
        if (dpy == EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(dpy, version, 0, version, 1)) skip("no EGL display");
        EGLContext context = EGL14.EGL_NO_CONTEXT;
        EGLSurface surface = EGL14.EGL_NO_SURFACE;
        try {
            EGLConfig[] configs = new EGLConfig[1];
            int[] count = new int[1];
            int[] want = { EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_NONE };
            if (!EGL14.eglChooseConfig(dpy, want, 0, configs, 0, 1, count, 0) || count[0] == 0) skip("no pbuffer config");
            context = EGL14.eglCreateContext(dpy, configs[0], EGL14.EGL_NO_CONTEXT,
                    new int[] { EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE }, 0);
            surface = EGL14.eglCreatePbufferSurface(dpy, configs[0],
                    new int[] { EGL14.EGL_WIDTH, 4, EGL14.EGL_HEIGHT, 4, EGL14.EGL_NONE }, 0);
            if (!EGL14.eglMakeCurrent(dpy, surface, surface, context)) skip("cannot make an ES 2.0 context current");
            body.run();
        } finally {
            EGL14.eglMakeCurrent(dpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
            if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(dpy, surface);
            if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(dpy, context);
            EGL14.eglTerminate(dpy);
        }
    }

    public void testTexStorage2DNeedsAnEs3Context() {
        withContext(() -> {
            int[] tex = new int[1];
            GLES20.glGenTextures(1, tex, 0);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0]);
            GLES30.glTexStorage2D(GLES20.GL_TEXTURE_2D, 3, GL_RGBA8, 4, 4);
            // the working case needs an app listed for ES 3.0: tests/gles3-host/gles3check
            assertEquals("ES 2.0 context", GLES20.GL_INVALID_OPERATION, GLES20.glGetError());
            GLES20.glDeleteTextures(1, tex, 0);
        });
    }

    /** ES 2.0 has no pixel pack buffer: the offset would be used as an address. */
    public void testReadPixelsOffsetWithoutPixelBufferThrows() {
        withContext(() -> assertThrows("offset without a buffer", UnsupportedOperationException.class,
                () -> GLES30.glReadPixels(0, 0, 1, 1, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, 0)));
    }
}
