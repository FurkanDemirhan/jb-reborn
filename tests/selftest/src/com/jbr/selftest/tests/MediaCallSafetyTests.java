package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.FileReader;

/**
 * AC211: wrong camera, recorder, player and codec calls must not take mediaserver down.
 * Raw binder transactions, as a hostile app would send them. No sound, no pictures.
 */
public class MediaCallSafetyTests {
    private static final int FIRST = IBinder.FIRST_CALL_TRANSACTION;
    private static final String CAMERA_SERVICE = "android.hardware.ICameraService";
    private static final String CAMERA = "android.hardware.ICamera";
    private static final String PLAYER_SERVICE = "android.media.IMediaPlayerService";
    private static final String RECORDER = "android.media.IMediaRecorder";
    private static final String PLAYER = "android.media.IMediaPlayer";
    private static final String OMX = "android.hardware.IOMX";

    private static int mediaserverPid() {
        for (File p : new File("/proc").listFiles()) {
            try (BufferedReader in = new BufferedReader(new FileReader(new File(p, "cmdline")))) {
                String line = in.readLine();
                if (line != null && line.startsWith("/system/bin/mediaserver")) {
                    return Integer.parseInt(p.getName());
                }
            } catch (Exception e) {
                // not a process, or gone
            }
        }
        return -1;
    }

    private static IBinder service(String name) throws Exception {
        return (IBinder) Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class).invoke(null, name);
    }

    /** One transaction; args are Integer, Long, String, IBinder, FileDescriptor or NONE (null binder). */
    private static final Object NONE = new Object();

    private static Parcel call(IBinder to, String descriptor, int code, Object... args) throws Exception {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeInterfaceToken(descriptor);
        for (Object a : args) {
            if (a == NONE) {
                data.writeStrongBinder(null);
            } else if (a instanceof Integer) {
                data.writeInt((Integer) a);
            } else if (a instanceof Long) {
                data.writeLong((Long) a);
            } else if (a instanceof String) {
                data.writeString((String) a);
            } else if (a instanceof FileDescriptor) {
                Parcel.class.getMethod("writeFileDescriptor", FileDescriptor.class).invoke(data, a);
            } else {
                data.writeStrongBinder((IBinder) a);
            }
        }
        try {
            to.transact(code, data, reply, 0);
        } finally {
            data.recycle();
        }
        return reply;
    }

    private static void alive(int pid, String after) throws Exception {
        Thread.sleep(200);
        assertEquals("mediaserver restarted after " + after, pid, mediaserverPid());
    }

    public void testWrongCameraCalls() throws Exception {
        int pid = mediaserverPid();
        assertTrue("mediaserver found", pid > 0);
        IBinder service = service("media.camera");
        if (call(service, CAMERA_SERVICE, FIRST).readInt() < 1) skip("no camera");

        call(service, CAMERA_SERVICE, FIRST + 2, NONE, 0);
        alive(pid, "connect without a client");
        call(service, CAMERA_SERVICE, FIRST + 2, new Binder(), -1);
        call(service, CAMERA_SERVICE, FIRST + 2, new Binder(), 99);
        alive(pid, "connect to a wrong id");

        Binder client = new Binder();
        IBinder camera = call(service, CAMERA_SERVICE, FIRST + 2, client, 0).readStrongBinder();
        if (camera == null) skip("camera refused (busy or no permission)");
        try {
            call(camera, CAMERA, FIRST + 12, NONE);                  // connect(null)
            alive(pid, "ICamera connect(null)");
            call(camera, CAMERA, FIRST + 19, NONE);                  // releaseRecordingFrame(null)
            call(camera, CAMERA, FIRST + 19, new Binder());          // and of something else
            alive(pid, "releaseRecordingFrame");
            call(camera, CAMERA, FIRST + 9, "preview-size=2000000000x2000000000;video-size=-1x-1");
            call(camera, CAMERA, FIRST + 9, "preview-size");
            alive(pid, "setParameters");
            call(camera, CAMERA, FIRST + 16);                        // record without a surface (stopRecording would beep)
            alive(pid, "startRecording without a surface");
            call(camera, CAMERA, FIRST);                             // disconnect, then go on
            call(camera, CAMERA, FIRST + 14);                        // unlock
            call(camera, CAMERA, FIRST + 4);                         // startPreview
            call(camera, CAMERA, FIRST + 10);                        // getParameters
            call(camera, CAMERA, FIRST + 19, NONE);
            alive(pid, "calls after disconnect");
        } finally {
            call(camera, CAMERA, FIRST);
        }
    }

    public void testWrongRecorderCalls() throws Exception {
        int pid = mediaserverPid();
        IBinder service = service("media.player");
        IBinder rec = call(service, PLAYER_SERVICE, FIRST + 3, android.os.Process.myPid())
                .readStrongBinder();
        assertNotNull("recorder", rec);
        File f = File.createTempFile("jbrcall", ".aac");
        try (FileOutputStream out = new FileOutputStream(f)) {
            call(rec, RECORDER, FIRST + 6);                           // start with nothing set
            alive(pid, "start without a file");
            call(rec, RECORDER, FIRST + 15, out.getFD(), 5L, 7L);     // offset and length
            alive(pid, "setOutputFile with an offset");
            call(rec, RECORDER, FIRST + 11, 6);                       // AAC_ADTS, encoder left at AMR
            call(rec, RECORDER, FIRST + 15, out.getFD(), 0L, 0L);
            call(rec, RECORDER, FIRST + 6);
            alive(pid, "AAC file without an AAC encoder");
            call(rec, RECORDER, FIRST + 20, NONE, NONE);              // setCamera(null, null)
            call(rec, RECORDER, FIRST + 5);
            alive(pid, "setCamera(null)");
        } finally {
            call(rec, RECORDER, FIRST);
            f.delete();
        }
    }

    public void testNextPlayerThatIsNone() throws Exception {
        int pid = mediaserverPid();
        IBinder service = service("media.player");
        IBinder player = call(service, PLAYER_SERVICE, FIRST, android.os.Process.myPid(),
                new Binder(), 0).readStrongBinder();
        assertNotNull("player", player);
        try {
            call(player, PLAYER, FIRST + 26, new Binder());           // setNextPlayer
            alive(pid, "setNextPlayer of a foreign binder");
            call(player, PLAYER, FIRST + 3, NONE);                    // setDataSource(IStreamSource)
            alive(pid, "setDataSource(null stream)");
        } finally {
            call(player, PLAYER, FIRST);
        }
    }

    public void testMadeUpCodecNodes() throws Exception {
        int pid = mediaserverPid();
        IBinder omx = call(service("media.player"), PLAYER_SERVICE, FIRST + 5).readStrongBinder();
        assertNotNull("omx", omx);
        call(omx, OMX, FIRST + 4, 0x7fff0001);                        // freeNode
        call(omx, OMX, FIRST + 5, 0x7fff0001, 0, 2);                  // sendCommand
        call(omx, OMX, FIRST + 10, 0x7fff0001);                       // getState
        call(omx, OMX, FIRST + 18, 0x7fff0001, 0x1234);               // fillBuffer
        alive(pid, "a node that does not exist");
    }
}
