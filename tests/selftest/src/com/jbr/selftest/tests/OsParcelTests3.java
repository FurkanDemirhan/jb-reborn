package com.jbr.selftest.tests;

import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.os.UserHandle;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static com.jbr.selftest.JbrCheck.*;

/** Self-tests for UserHandle, SystemClock, Build, ParcelFileDescriptor, Looper/Handler. */
public class OsParcelTests3 {

    // --------------------------------------------------------------- UserHandle

    public void testGetUserId() {
        assertEquals("UserHandle.getUserId(0)", 0, UserHandle.getUserId(0));
        assertEquals("UserHandle.getUserId(100000)", 1, UserHandle.getUserId(100000));
        assertEquals("UserHandle.getUserId(199999)", 1, UserHandle.getUserId(199999));
        assertEquals("UserHandle.getUserId(200000)", 2, UserHandle.getUserId(200000));
    }

    public void testGetAppId() {
        assertEquals("UserHandle.getAppId(10123)", 10123, UserHandle.getAppId(10123));
        assertEquals("UserHandle.getAppId(100123)", 123, UserHandle.getAppId(100123));
        assertEquals("UserHandle.getAppId(200123)", 123, UserHandle.getAppId(200123));
    }

    public void testGetUid() {
        assertEquals("UserHandle.getUid(1, 10045)", 110045, UserHandle.getUid(1, 10045));
        assertEquals("UserHandle.getUid(0, 10045)", 10045, UserHandle.getUid(0, 10045));
    }

    public void testGetUserHandleForUid() {
        assertEquals("getUserHandleForUid(0)", 0, UserHandle.getUserHandleForUid(0).getIdentifier());
        assertEquals("getUserHandleForUid(1012345)", 10, UserHandle.getUserHandleForUid(1012345).getIdentifier());
    }

    public void testIsSameUser() {
        assertTrue("isSameUser same user", UserHandle.isSameUser(1000123, 1000456));
        assertFalse("isSameUser different user", UserHandle.isSameUser(1000123, 2000123));
    }

    public void testIsSameApp() {
        assertTrue("isSameApp same app in different users", UserHandle.isSameApp(1000123, 2000123));
        assertFalse("isSameApp different apps", UserHandle.isSameApp(1000123, 1000456));
    }

    public void testIsApp() {
        assertTrue("isApp(10000)", UserHandle.isApp(10000));
        assertTrue("isApp(19999)", UserHandle.isApp(19999));
        assertFalse("isApp(9999)", UserHandle.isApp(9999));
        assertFalse("isApp(20000)", UserHandle.isApp(20000));
        assertFalse("isApp(0)", UserHandle.isApp(0));
    }

    public void testEqualsAndHashCode() {
        UserHandle a = new UserHandle(5);
        UserHandle b = new UserHandle(5);
        assertTrue("UserHandle.equals for the same id", a.equals(b));
        assertFalse("UserHandle.equals for a different id", a.equals(new UserHandle(6)));
        assertFalse("UserHandle.equals(null)", a.equals(null));
        assertFalse("UserHandle.equals(String)", a.equals("5"));
        assertEquals("UserHandle.hashCode", 5, a.hashCode());
    }

    public void testOwnerHandle() {
        assertEquals("UserHandle.OWNER identifier", 0, UserHandle.OWNER.getIdentifier());
        assertTrue("new UserHandle(0) equals OWNER", new UserHandle(0).equals(UserHandle.OWNER));
    }

    public void testMyUserId() {
        assertEquals("UserHandle.myUserId matches getUserId(Process.myUid())",
                UserHandle.getUserId(android.os.Process.myUid()), UserHandle.myUserId());
    }

    public void testToStringMentionsId() {
        String s = new UserHandle(42).toString();
        assertNotNull("UserHandle.toString", s);
        assertTrue("UserHandle.toString mentions the id", s.contains("42"));
    }

    public void testParcelRoundTrip() {
        Parcel p = Parcel.obtain();
        try {
            UserHandle.writeToParcel(new UserHandle(7), p);
            UserHandle.writeToParcel(null, p);
            p.setDataPosition(0);
            UserHandle first = UserHandle.readFromParcel(p);
            UserHandle second = UserHandle.readFromParcel(p);
            assertNotNull("UserHandle.readFromParcel", first);
            assertEquals("UserHandle.readFromParcel id", 7, first.getIdentifier());
            assertNull("UserHandle.readFromParcel of null", second);
        } finally {
            p.recycle();
        }
    }

    public void testCreator() {
        Parcel p = Parcel.obtain();
        try {
            new UserHandle(3).writeToParcel(p, 0);
            p.setDataPosition(0);
            UserHandle h = UserHandle.CREATOR.createFromParcel(p);
            assertEquals("UserHandle.CREATOR.createFromParcel", 3, h.getIdentifier());
            assertEquals("UserHandle.CREATOR.newArray", 2, UserHandle.CREATOR.newArray(2).length);
        } finally {
            p.recycle();
        }
    }

    // --------------------------------------------------------------- SystemClock

    public void testUptimeMillisPositive() {
        assertTrue("SystemClock.uptimeMillis", SystemClock.uptimeMillis() > 0);
    }

    public void testUptimeMillisMonotonic() {
        long a = SystemClock.uptimeMillis();
        long b = SystemClock.uptimeMillis();
        assertTrue("SystemClock.uptimeMillis is monotonic", b >= a);
    }

    public void testElapsedRealtimePositive() {
        assertTrue("SystemClock.elapsedRealtime", SystemClock.elapsedRealtime() > 0);
    }

    public void testElapsedRealtimeNanosPositive() {
        assertTrue("SystemClock.elapsedRealtimeNanos", SystemClock.elapsedRealtimeNanos() > 0);
    }

    public void testCurrentThreadTimeMillisNonNegative() {
        assertTrue("SystemClock.currentThreadTimeMillis", SystemClock.currentThreadTimeMillis() >= 0);
    }

    public void testSleepWaits() {
        long before = SystemClock.uptimeMillis();
        SystemClock.sleep(60);
        long after = SystemClock.uptimeMillis();
        assertTrue("SystemClock.sleep(60) waited at least 50ms", after - before >= 50);
    }

    // -------------------------------------------------------------------- Build

    public void testBuildIdentityConstantsNotNull() {
        assertNotNull("Build.MANUFACTURER", Build.MANUFACTURER);
        assertNotNull("Build.MODEL", Build.MODEL);
        assertNotNull("Build.DEVICE", Build.DEVICE);
        assertNotNull("Build.BRAND", Build.BRAND);
        assertNotNull("Build.PRODUCT", Build.PRODUCT);
    }

    public void testBuildFingerprintNotNull() {
        assertNotNull("Build.FINGERPRINT", Build.FINGERPRINT);
        assertNotNull("Build.TYPE", Build.TYPE);
        assertNotNull("Build.ID", Build.ID);
    }

    public void testBuildVersionStringsNotNull() {
        assertNotNull("Build.VERSION.RELEASE", Build.VERSION.RELEASE);
        assertNotNull("Build.VERSION.CODENAME", Build.VERSION.CODENAME);
        assertNotNull("Build.VERSION.INCREMENTAL", Build.VERSION.INCREMENTAL);
    }

    // ------------------------------------------------------ ParcelFileDescriptor

    public void testParseMode() {
        assertEquals("parseMode(\"r\")", ParcelFileDescriptor.MODE_READ_ONLY, ParcelFileDescriptor.parseMode("r"));
        assertEquals("parseMode(\"w\")",
                ParcelFileDescriptor.MODE_WRITE_ONLY | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE,
                ParcelFileDescriptor.parseMode("w"));
        assertEquals("parseMode(\"wa\")",
                ParcelFileDescriptor.MODE_WRITE_ONLY | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_APPEND,
                ParcelFileDescriptor.parseMode("wa"));
        assertEquals("parseMode(\"rw\")",
                ParcelFileDescriptor.MODE_READ_WRITE | ParcelFileDescriptor.MODE_CREATE,
                ParcelFileDescriptor.parseMode("rw"));
    }

    public void testParseModeBadModeThrows() {
        try {
            ParcelFileDescriptor.parseMode("q");
            fail("parseMode of an unknown mode should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDescribeContents() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            assertEquals("ParcelFileDescriptor.describeContents",
                    android.os.Parcelable.CONTENTS_FILE_DESCRIPTOR, pipe[0].describeContents());
        } finally {
            pipe[0].close();
            pipe[1].close();
        }
    }

    public void testPipeWriteThenRead() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        assertEquals("createPipe returns two descriptors", 2, pipe.length);
        byte[] payload = "pipe-data".getBytes("UTF-8");
        ParcelFileDescriptor.AutoCloseOutputStream out =
                new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]);
        try {
            out.write(payload);
            out.flush();
        } finally {
            out.close();
        }
        ParcelFileDescriptor.AutoCloseInputStream in =
                new ParcelFileDescriptor.AutoCloseInputStream(pipe[0]);
        byte[] buf = new byte[payload.length];
        int total = 0;
        try {
            while (total < buf.length) {
                int n = in.read(buf, total, buf.length - total);
                if (n < 0) {
                    break;
                }
                total += n;
            }
        } finally {
            in.close();
        }
        assertEquals("pipe byte count", payload.length, total);
        assertTrue("pipe payload", Arrays.equals(payload, buf));
    }

    public void testSocketPairWriteRead() throws Exception {
        ParcelFileDescriptor[] pair = ParcelFileDescriptor.createSocketPair();
        assertEquals("createSocketPair returns two descriptors", 2, pair.length);
        ParcelFileDescriptor.AutoCloseOutputStream out =
                new ParcelFileDescriptor.AutoCloseOutputStream(pair[0]);
        ParcelFileDescriptor.AutoCloseInputStream in =
                new ParcelFileDescriptor.AutoCloseInputStream(pair[1]);
        try {
            out.write("sock".getBytes("UTF-8"));
            out.flush();
            byte[] buf = new byte[4];
            int total = 0;
            while (total < buf.length) {
                int n = in.read(buf, total, buf.length - total);
                if (n < 0) {
                    break;
                }
                total += n;
            }
            assertEquals("socket pair byte count", 4, total);
            assertEquals("socket pair payload", "sock", new String(buf, 0, total, "UTF-8"));
        } finally {
            out.close();
            in.close();
        }
    }

    public void testOpenFileWriteThenRead() throws Exception {
        File f = new File("/data/local/tmp/jbrtest-pfd-" + System.nanoTime());
        try {
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(f,
                    ParcelFileDescriptor.MODE_READ_WRITE | ParcelFileDescriptor.MODE_CREATE
                            | ParcelFileDescriptor.MODE_TRUNCATE);
            ParcelFileDescriptor.AutoCloseOutputStream out =
                    new ParcelFileDescriptor.AutoCloseOutputStream(pfd);
            try {
                out.write("file-data".getBytes("UTF-8"));
                out.flush();
            } finally {
                out.close();
            }
            ParcelFileDescriptor rfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            byte[] buf = new byte[9];
            int total = 0;
            ParcelFileDescriptor.AutoCloseInputStream in =
                    new ParcelFileDescriptor.AutoCloseInputStream(rfd);
            try {
                while (total < buf.length) {
                    int n = in.read(buf, total, buf.length - total);
                    if (n < 0) {
                        break;
                    }
                    total += n;
                }
            } finally {
                in.close();
            }
            assertEquals("bytes read from the file", 9, total);
            assertEquals("file content", "file-data", new String(buf, 0, total, "UTF-8"));
        } finally {
            f.delete();
        }
    }

    public void testOpenMissingFileThrows() {
        File missing = new File("/data/local/tmp/jbrtest-missing-" + System.nanoTime());
        try {
            ParcelFileDescriptor.open(missing, ParcelFileDescriptor.MODE_READ_ONLY);
            fail("opening a missing file read-only should throw FileNotFoundException");
        } catch (java.io.FileNotFoundException expected) {
            // expected
        }
    }

    public void testOpenWithoutAccessModeThrows() {
        File f = new File("/data/local/tmp/jbrtest-mode-" + System.nanoTime());
        try {
            ParcelFileDescriptor.open(f, 0);
            fail("open without an access mode should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        } catch (java.io.FileNotFoundException e) {
            fail("unexpected " + e);
        } finally {
            f.delete();
        }
    }

    public void testGetFdAfterCloseThrows() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            pipe[0].close();
            try {
                pipe[0].getFd();
                fail("getFd after close should throw IllegalStateException");
            } catch (IllegalStateException expected) {
                // expected
            }
        } finally {
            pipe[1].close();
        }
    }

    public void testCloseIsIdempotent() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            pipe[0].close();
            pipe[0].close();
            assertTrue("double close did not throw", true);
        } finally {
            pipe[1].close();
        }
    }

    public void testDupGivesAnotherFd() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        ParcelFileDescriptor dup = pipe[1].dup();
        try {
            assertTrue("dup fd is valid", dup.getFd() >= 0);
            assertTrue("dup returns a different fd number", dup.getFd() != pipe[1].getFd());
        } finally {
            dup.close();
            pipe[0].close();
            pipe[1].close();
        }
    }

    public void testDetachFd() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            int fd = pipe[1].detachFd();
            assertTrue("detachFd returns a valid fd", fd >= 0);
            try {
                pipe[1].getFd();
                fail("getFd after detachFd should throw IllegalStateException");
            } catch (IllegalStateException expected) {
                // expected
            }
            ParcelFileDescriptor adopted = ParcelFileDescriptor.adoptFd(fd);
            assertTrue("adoptFd of the detached fd", adopted.getFd() >= 0);
            adopted.close();
        } finally {
            pipe[0].close();
        }
    }

    public void testGetStatSizeOfRegularFile() throws Exception {
        File f = new File("/data/local/tmp/jbrtest-stat-" + System.nanoTime());
        try {
            FileOutputStream out = new FileOutputStream(f);
            try {
                out.write(new byte[] {1, 2, 3, 4, 5});
            } finally {
                out.close();
            }
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            try {
                assertEquals("getStatSize of a 5-byte file", 5, pfd.getStatSize());
            } finally {
                pfd.close();
            }
        } finally {
            f.delete();
        }
    }

    public void testReadBackThroughFileInputStream() throws Exception {
        File f = new File("/data/local/tmp/jbrtest-stream-" + System.nanoTime());
        try {
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(f,
                    ParcelFileDescriptor.MODE_READ_WRITE | ParcelFileDescriptor.MODE_CREATE
                            | ParcelFileDescriptor.MODE_TRUNCATE);
            FileOutputStream out = new FileOutputStream(pfd.getFileDescriptor());
            out.write(new byte[] {9});
            out.flush();
            pfd.close();
            ParcelFileDescriptor rfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            FileInputStream in = new FileInputStream(rfd.getFileDescriptor());
            int value = in.read();
            rfd.close();
            assertEquals("byte read through FileInputStream", 9, value);
        } finally {
            f.delete();
        }
    }

    // ------------------------------------------------------------ Looper/Handler

    public void testMessageObtainDefaults() {
        Message m = Message.obtain();
        try {
            assertNotNull("Message.obtain", m);
            assertEquals("Message.what default", 0, m.what);
            m.what = 7;
            m.arg1 = 3;
            m.arg2 = 4;
            m.obj = "o";
            assertEquals("Message.what", 7, m.what);
            assertEquals("Message.arg1", 3, m.arg1);
            assertEquals("Message.arg2", 4, m.arg2);
            assertEquals("Message.obj", (Object) "o", m.obj);
        } finally {
            m.recycle();
        }
    }

    public void testHandlerThreadPostRuns() throws Exception {
        HandlerThread thread = new HandlerThread("jbrtest-handler");
        thread.start();
        try {
            Handler handler = new Handler(thread.getLooper());
            final CountDownLatch latch = new CountDownLatch(1);
            final List<String> ran = new ArrayList<String>();
            assertTrue("Handler.post returns true", handler.post(new Runnable() {
                @Override
                public void run() {
                    ran.add(Thread.currentThread().getName());
                    latch.countDown();
                }
            }));
            assertTrue("posted runnable ran", latch.await(5, TimeUnit.SECONDS));
            assertEquals("runnable ran once", 1, ran.size());
            assertEquals("runnable ran on the handler thread", "jbrtest-handler", ran.get(0));
        } finally {
            thread.quit();
        }
    }

    public void testHandlerPostDelayedRunsAfterDelay() throws Exception {
        HandlerThread thread = new HandlerThread("jbrtest-delayed");
        thread.start();
        try {
            Handler handler = new Handler(thread.getLooper());
            final CountDownLatch latch = new CountDownLatch(1);
            final long[] ranAt = new long[1];
            final long start = SystemClock.uptimeMillis();
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    ranAt[0] = SystemClock.uptimeMillis();
                    latch.countDown();
                }
            }, 100);
            assertTrue("delayed runnable ran", latch.await(5, TimeUnit.SECONDS));
            assertTrue("delayed runnable ran after the delay", ranAt[0] - start >= 90);
        } finally {
            thread.quit();
        }
    }

    public void testHandlerSendMessageWithCallback() throws Exception {
        HandlerThread thread = new HandlerThread("jbrtest-msg");
        thread.start();
        try {
            final CountDownLatch latch = new CountDownLatch(1);
            Handler handler = new Handler(thread.getLooper(), new Handler.Callback() {
                @Override
                public boolean handleMessage(Message msg) {
                    if (msg.what == 7) {
                        latch.countDown();
                        return true;
                    }
                    return false;
                }
            });
            assertTrue("sendEmptyMessage returns true", handler.sendEmptyMessage(7));
            assertTrue("callback handled the message", latch.await(5, TimeUnit.SECONDS));
        } finally {
            thread.quit();
        }
    }

    public void testHasMessagesAndRemoveCallbacks() throws Exception {
        HandlerThread thread = new HandlerThread("jbrtest-queue");
        thread.start();
        try {
            Handler handler = new Handler(thread.getLooper());
            Runnable r = new Runnable() {
                @Override
                public void run() {
                }
            };
            assertFalse("hasMessages before post", handler.hasMessages(0));
            handler.postDelayed(r, 60000);
            assertTrue("hasMessages after postDelayed", handler.hasMessages(0));
            handler.removeCallbacks(r);
            assertFalse("hasMessages after removeCallbacks", handler.hasMessages(0));
        } finally {
            thread.quit();
        }
    }

    public void testLooperPreparePostAndQuit() {
        Looper.prepare();
        final Looper looper = Looper.myLooper();
        assertNotNull("Looper.myLooper after Looper.prepare", looper);
        assertSame("Looper.prepare prepares the current thread", looper, Looper.myLooper());
        final List<String> order = new ArrayList<String>();
        Handler handler = new Handler();
        assertTrue("Handler.post returns true", handler.post(new Runnable() {
            @Override
            public void run() {
                order.add("first");
            }
        }));
        assertTrue("Handler.post (second) returns true", handler.post(new Runnable() {
            @Override
            public void run() {
                order.add("second");
                Looper.myLooper().quit();
            }
        }));
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                Looper.myLooper().quit();
            }
        }, 5000);
        assertEquals("no runnable ran before Looper.loop", 0, order.size());
        Looper.loop();
        assertEquals("posted runnables ran in order", Arrays.asList("first", "second"), order);
    }
}
