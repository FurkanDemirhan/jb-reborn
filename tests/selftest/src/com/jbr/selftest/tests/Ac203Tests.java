package com.jbr.selftest.tests;

import android.content.Context;
import android.content.pm.CrossProfileApps;
import android.graphics.Color;
import android.graphics.HardwareRenderer;
import android.graphics.PixelFormat;
import android.graphics.RenderNode;
import android.hardware.HardwareBuffer;
import android.media.ExifInterface;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaController2;
import android.media.MediaSession2;
import android.media.MediaSync;
import android.media.Session2Command;
import android.media.Session2CommandGroup;
import android.media.Session2Token;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.os.Parcel;
import android.os.TestLooperManager;
import android.os.storage.StorageManager;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.concurrent.Executor;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC203]: second round on the API gap. No sound, no camera. */
public class Ac203Tests {
    private static Context sContext;

    private static Context context() throws Exception {
        if (sContext == null) {
            if (android.os.Looper.myLooper() == null) {
                android.os.Looper.prepare();
            }
            Class<?> at = Class.forName("android.app.ActivityThread");
            sContext = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return sContext;
    }

    private static final Executor DIRECT = new Executor() {
        public void execute(Runnable r) { r.run(); }
    };

    /** session and controller of one process: every binder call is a direct call, so no looper is needed */
    public void testMediaSession2() throws Exception {
        final ArrayList<String> log = new ArrayList<String>();
        final Session2Command play = new Session2Command("play", null);
        MediaSession2 session = new MediaSession2.Builder(context()).setId("ac203")
                .setSessionCallback(DIRECT, new MediaSession2.SessionCallback() {
                    @Override
                    public Session2CommandGroup onConnect(MediaSession2 s, MediaSession2.ControllerInfo c) {
                        log.add("onConnect " + c.getConnectionHints().getString("k"));
                        return new Session2CommandGroup.Builder().addCommand(play).build();
                    }
                    @Override
                    public Session2Command.Result onSessionCommand(MediaSession2 s,
                            MediaSession2.ControllerInfo c, Session2Command command, Bundle args) {
                        log.add("command " + command.getCustomAction() + " " + args.getInt("n"));
                        return null;
                    }
                    @Override
                    public void onDisconnected(MediaSession2 s, MediaSession2.ControllerInfo c) {
                        log.add("session disconnected");
                    }
                }).build();
        try {
            assertThrows("duplicate id", IllegalStateException.class, new Block() {
                public void run() throws Throwable {
                    new MediaSession2.Builder(context()).setId("ac203").build();
                }
            });
            session.setPlaybackActive(true);
            Bundle hints = new Bundle();
            hints.putString("k", "v");
            MediaController2 controller = new MediaController2.Builder(context(), session.getToken())
                    .setConnectionHints(hints)
                    .setControllerCallback(DIRECT, new MediaController2.ControllerCallback() {
                        @Override
                        public void onConnected(MediaController2 c, Session2CommandGroup allowed) {
                            log.add("connected " + allowed.hasCommand(play));
                        }
                        @Override
                        public void onPlaybackActiveChanged(MediaController2 c, boolean active) {
                            log.add("active " + active);
                        }
                    }).build();
            assertEquals("connect", "[onConnect v, connected true]", log.toString());
            assertTrue("state at connect", controller.isPlaybackActive());
            assertEquals("controllers", 1, session.getConnectedControllers().size());
            assertTrue("connected token", controller.getConnectedToken() != null);
            log.clear();
            Bundle args = new Bundle();
            args.putInt("n", 7);
            assertNotNull("command token", controller.sendSessionCommand(play, args));
            session.setPlaybackActive(false);
            controller.close();
            assertEquals("traffic", "[command play 7, active false, session disconnected]", log.toString());
        } finally {
            session.close();
        }
    }

    public void testSession2TokenParcel() {
        Session2CommandGroup group = new Session2CommandGroup.Builder()
                .addCommand(new Session2Command("a", null)).build();
        Parcel p = Parcel.obtain();
        group.writeToParcel(p, 0);
        p.setDataPosition(0);
        Session2CommandGroup back = Session2CommandGroup.CREATOR.createFromParcel(p);
        p.recycle();
        assertTrue("command survives", back.hasCommand(new Session2Command("a", null)));
    }

    public void testTestLooperManager() {
        HandlerThread thread = new HandlerThread("ac203");
        thread.start();
        final ArrayList<String> log = new ArrayList<String>();
        final Handler handler = new Handler(thread.getLooper()) {
            @Override
            public void handleMessage(Message m) {
                log.add(m.what + " " + Thread.currentThread().getName());
            }
        };
        TestLooperManager manager = new TestLooperManager(thread.getLooper());
        try {
            handler.sendEmptyMessage(5);
            Message m = manager.next();
            assertEquals("not dispatched yet", 0, log.size());
            manager.execute(m);
            manager.recycle(m);
            assertEquals("dispatched on the looper", "[5 ac203]", log.toString());
        } finally {
            manager.release();
            thread.quit();
        }
    }

    public void testXattrAndCacheBehavior() throws Exception {
        final File dir = new File(System.getProperty("java.io.tmpdir"), "ac203-" + android.os.Process.myPid());
        assertTrue("mkdir", dir.mkdirs() || dir.isDirectory());
        final StorageManager storage = (StorageManager) context().getSystemService("storage");
        try {
            String path = dir.getPath();
            assertFalse("default", storage.isCacheBehaviorGroup(dir));
            assertFalse("default tombstone", storage.isCacheBehaviorTombstone(dir));
            try {
                storage.setCacheBehaviorGroup(dir, true);
            } catch (java.io.IOException e) {   // jbr [AC207]: /data without user_xattr
                if (e.getMessage() != null && e.getMessage().contains("NOTSUP")) com.jbr.selftest.JbrCheck.skip("no user xattr");
                throw e;
            }
            assertTrue("set", storage.isCacheBehaviorGroup(dir));
            assertFalse("other flag", storage.isCacheBehaviorTombstone(dir));
            assertEquals("value", new byte[] {'1'}, android.system.Os.getxattr(path, "user.cache_group"));
            assertTrue("listed", java.util.Arrays.asList(android.system.Os.listxattr(path))
                    .contains("user.cache_group"));
            storage.setCacheBehaviorGroup(dir, false);
            storage.setCacheBehaviorGroup(dir, false);   // clearing twice is no error
            assertFalse("cleared", storage.isCacheBehaviorGroup(dir));
            assertThrows("no attribute", android.system.ErrnoException.class, new Block() {
                public void run() throws Throwable {
                    android.system.Os.getxattr(dir.getPath(), "user.none");
                }
            });
        } finally {
            dir.delete();
        }
    }

    public void testHonestFailures() throws Exception {
        assertThrows("no gralloc consumer", IllegalArgumentException.class, new Block() {
            public void run() { HardwareBuffer.create(4, 4, HardwareBuffer.RGBA_8888, 1, 0); }
        });
        assertThrows("no jvmti", java.io.IOException.class, new Block() {
            public void run() throws Throwable { android.os.Debug.attachJvmtiAgent("x.so", null, null); }
        });
        final CrossProfileApps apps = (CrossProfileApps) context().getSystemService(CrossProfileApps.class);
        if (apps != null) {
            assertThrows("no other profile", SecurityException.class, new Block() {
                public void run() { apps.getProfileSwitchingLabel(android.os.Process.myUserHandle()); }
            });
        }
    }

    public void testPackageQueries() throws Exception {
        assertNull("nothing from the future", context().getPackageManager().getChangedPackages(Integer.MAX_VALUE));
        String[] names = context().getPackageManager().getSystemSharedLibraryNames();
        assertEquals("shared libraries", names == null ? 0 : names.length,
                context().getPackageManager().getSharedLibraries(0).size());
    }

    public void testHardwareRendererDraws() {
        ImageReader reader = ImageReader.newInstance(8, 8, PixelFormat.RGBA_8888, 2);
        HardwareRenderer renderer = new HardwareRenderer();
        try {
            RenderNode node = new RenderNode("ac203");
            node.setPosition(0, 0, 8, 8);
            node.beginRecording().drawColor(Color.RED);
            node.endRecording();
            assertEquals("no surface", HardwareRenderer.SYNC_LOST_SURFACE_REWARD_IF_FOUND
                    | HardwareRenderer.SYNC_FRAME_DROPPED, renderer.createRenderRequest().syncAndDraw());
            renderer.setContentRoot(node);
            renderer.setSurface(reader.getSurface());
            final boolean[] committed = new boolean[1];
            assertEquals("drawn", HardwareRenderer.SYNC_OK, renderer.createRenderRequest()
                    .setFrameCommitCallback(DIRECT, new Runnable() {
                        public void run() { committed[0] = true; }
                    }).syncAndDraw());
            assertTrue("commit callback", committed[0]);
            Image image = reader.acquireLatestImage();
            assertNotNull("frame", image);
            ByteBuffer pixel = image.getPlanes()[0].getBuffer();
            assertEquals("red", 255, pixel.get(0) & 0xff);
            assertEquals("green", 0, pixel.get(1) & 0xff);
            image.close();
        } finally {
            renderer.destroy();
            reader.close();
        }
    }

    /** the video path needs GLES 2 and a decoder; only the state rules here */
    public void testMediaSyncStates() {
        final MediaSync sync = new MediaSync();
        assertNull("no anchor", sync.getTimestamp());
        assertEquals("starts paused", 0.0, sync.getPlaybackParams().getSpeed(), 0);
        assertThrows("input before output", IllegalStateException.class, new Block() {
            public void run() { sync.createInputSurface(); }
        });
        assertThrows("audio without a track", IllegalStateException.class, new Block() {
            public void run() { sync.queueAudio(ByteBuffer.allocate(4), 0, 0); }
        });
        sync.release();
    }

    public void testExifThumbnailRange() throws Exception {
        byte[] thumbnail = {(byte) 0xff, (byte) 0xd8, (byte) 0xff, (byte) 0xd9};
        ByteBuffer tiff = ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN);
        tiff.put((byte) 'I').put((byte) 'I').putShort((short) 42).putInt(8);
        tiff.putShort((short) 0).putInt(14);                                  // IFD0: empty
        tiff.putShort((short) 2);                                             // IFD1
        tiff.putShort((short) 0x0201).putShort((short) 4).putInt(1).putInt(44);
        tiff.putShort((short) 0x0202).putShort((short) 4).putInt(1).putInt(4);
        tiff.putInt(0).put(thumbnail);
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        jpeg.write(new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff, (byte) 0xe1, 0, 56, 'E', 'x', 'i', 'f', 0, 0});
        jpeg.write(tiff.array());
        // jbr [AC207]: jhead only accepts a JPEG with a scan, as every real one has
        jpeg.write(new byte[] {(byte) 0xff, (byte) 0xda, 0, 2, (byte) 0xff, (byte) 0xd9});
        File file = File.createTempFile("ac203", ".jpg");
        try {
            FileOutputStream out = new FileOutputStream(file);
            out.write(jpeg.toByteArray());
            out.close();
            ExifInterface exif = new ExifInterface(file.getPath());
            assertTrue("jhead sees the thumbnail", exif.hasThumbnail());
            long[] range = exif.getThumbnailRange();
            assertEquals("range", new long[] {56, 4}, range);
            byte[] read = new byte[4];
            RandomAccessFile in = new RandomAccessFile(file, "r");
            in.seek(range[0]);
            in.readFully(read);
            in.close();
            assertEquals("bytes at the range", thumbnail, read);
        } finally {
            file.delete();
        }
    }
}
