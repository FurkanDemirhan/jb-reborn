package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.Parcelable;

import java.io.Closeable;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class OsParcelParcelFileDescriptorTests {
    private static final String TMP_DIR = "/data/local/tmp";

    private static File newTempFile() throws IOException {
        File dir = new File(TMP_DIR);
        if (!dir.isDirectory()) {
            dir.mkdirs();
        }
        return File.createTempFile("jbrtest-", ".tmp", dir);
    }

    private static void writeFile(File f, String s) throws IOException {
        FileOutputStream out = new FileOutputStream(f);
        try {
            out.write(s.getBytes("UTF-8"));
        } finally {
            out.close();
        }
    }

    private static String readFile(File f) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            return new String(readFully(in, (int) f.length()), "UTF-8");
        } finally {
            in.close();
        }
    }

    private static byte[] readFully(InputStream in, int len) throws IOException {
        byte[] b = new byte[len];
        int off = 0;
        while (off < len) {
            int n = in.read(b, off, len - off);
            if (n < 0) {
                throw new IOException("unexpected EOF at " + off);
            }
            off += n;
        }
        return b;
    }

    private static void assertBytes(String msg, byte[] expected, byte[] actual) {
        assertEquals(msg + " length", expected.length, actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(msg + " [" + i + "]", expected[i], actual[i]);
        }
    }

    private static void closeQuietly(Closeable c) {
        if (c != null) {
            try {
                c.close();
            } catch (IOException ignored) {
            }
        }
    }

    // ---- parseMode -------------------------------------------------------

    public void testParseModeRead() {
        assertEquals("parseMode r", ParcelFileDescriptor.MODE_READ_ONLY,
                ParcelFileDescriptor.parseMode("r"));
    }

    public void testParseModeWrite() {
        assertEquals("parseMode w", ParcelFileDescriptor.MODE_WRITE_ONLY
                | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE,
                ParcelFileDescriptor.parseMode("w"));
        assertEquals("parseMode wt", ParcelFileDescriptor.parseMode("w"),
                ParcelFileDescriptor.parseMode("wt"));
    }

    public void testParseModeWriteTruncate() {
        assertEquals("parseMode wt truncates", ParcelFileDescriptor.MODE_TRUNCATE,
                ParcelFileDescriptor.parseMode("wt") & ParcelFileDescriptor.MODE_TRUNCATE);
    }

    public void testParseModeAppend() {
        assertEquals("parseMode wa", ParcelFileDescriptor.MODE_WRITE_ONLY
                | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_APPEND,
                ParcelFileDescriptor.parseMode("wa"));
    }

    public void testParseModeReadWrite() {
        assertEquals("parseMode rw", ParcelFileDescriptor.MODE_READ_WRITE
                | ParcelFileDescriptor.MODE_CREATE, ParcelFileDescriptor.parseMode("rw"));
    }

    public void testParseModeReadWriteTruncate() {
        assertEquals("parseMode rwt", ParcelFileDescriptor.MODE_READ_WRITE
                | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE,
                ParcelFileDescriptor.parseMode("rwt"));
    }

    public void testParseModeRejectsUnknown() {
        assertThrows("parseMode bad mode", IllegalArgumentException.class,
                () -> ParcelFileDescriptor.parseMode("q"));
    }

    // ---- open ------------------------------------------------------------

    public void testOpenReadOnlyReadsExistingFile() throws Exception {
        File f = newTempFile();
        try {
            writeFile(f, "abc");
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(
                    f, ParcelFileDescriptor.MODE_READ_ONLY);
            try {
                ParcelFileDescriptor.AutoCloseInputStream in =
                        new ParcelFileDescriptor.AutoCloseInputStream(pfd);
                assertBytes("read-only bytes", "abc".getBytes("UTF-8"), readFully(in, 3));
                in.close();
            } finally {
                closeQuietly(pfd);
            }
        } finally {
            f.delete();
        }
    }

    public void testOpenWriteOnlyCreateTruncateWritesFile() throws Exception {
        File f = newTempFile();
        try {
            writeFile(f, "old");
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(f,
                    ParcelFileDescriptor.MODE_WRITE_ONLY
                            | ParcelFileDescriptor.MODE_CREATE
                            | ParcelFileDescriptor.MODE_TRUNCATE);
            try {
                ParcelFileDescriptor.AutoCloseOutputStream out =
                        new ParcelFileDescriptor.AutoCloseOutputStream(pfd);
                out.write("new".getBytes("UTF-8"));
                out.close();
            } finally {
                closeQuietly(pfd);
            }
            assertEquals("truncated content", "new", readFile(f));
        } finally {
            f.delete();
        }
    }

    public void testOpenReadWriteCanWriteAndRead() throws Exception {
        File f = newTempFile();
        try {
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(f,
                    ParcelFileDescriptor.MODE_READ_WRITE
                            | ParcelFileDescriptor.MODE_CREATE
                            | ParcelFileDescriptor.MODE_TRUNCATE);
            try {
                ParcelFileDescriptor.AutoCloseOutputStream out =
                        new ParcelFileDescriptor.AutoCloseOutputStream(pfd);
                out.write("hello".getBytes("UTF-8"));
                out.close();
            } finally {
                closeQuietly(pfd);
            }
            assertEquals("read-write content", "hello", readFile(f));
        } finally {
            f.delete();
        }
    }

    public void testOpenAppendPreservesExistingData() throws Exception {
        File f = newTempFile();
        try {
            writeFile(f, "abc");
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(f,
                    ParcelFileDescriptor.MODE_WRITE_ONLY
                            | ParcelFileDescriptor.MODE_CREATE
                            | ParcelFileDescriptor.MODE_APPEND);
            try {
                ParcelFileDescriptor.AutoCloseOutputStream out =
                        new ParcelFileDescriptor.AutoCloseOutputStream(pfd);
                out.write("def".getBytes("UTF-8"));
                out.close();
            } finally {
                closeQuietly(pfd);
            }
            assertEquals("appended content", "abcdef", readFile(f));
        } finally {
            f.delete();
        }
    }

    public void testOpenInvalidModeThrows() throws Exception {
        File f = newTempFile();
        try {
            assertThrows("open mode 0", IllegalArgumentException.class,
                    () -> ParcelFileDescriptor.open(f, 0));
        } finally {
            f.delete();
        }
    }

    public void testOpenMissingFileThrows() throws Exception {
        File f = newTempFile();
        assertTrue("temp file removed", f.delete());
        assertThrows("open missing file", FileNotFoundException.class,
                () -> ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY));
    }

    public void testOpenCreateMakesFile() throws Exception {
        File f = newTempFile();
        assertTrue("temp file removed", f.delete());
        try {
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(f,
                    ParcelFileDescriptor.MODE_WRITE_ONLY
                            | ParcelFileDescriptor.MODE_CREATE);
            pfd.close();
            assertTrue("file created", f.exists());
        } finally {
            f.delete();
        }
    }

    // ---- stat / seek -----------------------------------------------------

    public void testGetStatSizeRegularFile() throws Exception {
        File f = newTempFile();
        try {
            writeFile(f, "12345");
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(
                    f, ParcelFileDescriptor.MODE_READ_ONLY);
            try {
                assertEquals("stat size", 5L, pfd.getStatSize());
            } finally {
                pfd.close();
            }
        } finally {
            f.delete();
        }
    }

    public void testGetStatSizeEmptyFile() throws Exception {
        File f = newTempFile();
        try {
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(
                    f, ParcelFileDescriptor.MODE_READ_ONLY);
            try {
                assertEquals("empty stat size", 0L, pfd.getStatSize());
            } finally {
                pfd.close();
            }
        } finally {
            f.delete();
        }
    }

    public void testSeekToRegularFile() throws Exception {
        File f = newTempFile();
        try {
            writeFile(f, "abcdef");
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(
                    f, ParcelFileDescriptor.MODE_READ_WRITE);
            try {
                assertEquals("seek position", 3L, pfd.seekTo(3));
                FileInputStream in = new FileInputStream(pfd.getFileDescriptor());
                assertEquals("byte after seek", (int) 'd', in.read());
            } finally {
                pfd.close();
            }
        } finally {
            f.delete();
        }
    }

    // ---- lifecycle -------------------------------------------------------

    public void testGetFdAfterCloseThrows() throws Exception {
        File f = newTempFile();
        try {
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(
                    f, ParcelFileDescriptor.MODE_READ_ONLY);
            pfd.close();
            assertThrows("getFd after close", IllegalStateException.class, () -> pfd.getFd());
        } finally {
            f.delete();
        }
    }

    public void testCloseIsIdempotent() throws Exception {
        File f = newTempFile();
        try {
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(
                    f, ParcelFileDescriptor.MODE_READ_ONLY);
            pfd.close();
            pfd.close();
        } finally {
            f.delete();
        }
    }

    public void testDetachFdInvalidatesDescriptor() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            int fd = pipe[1].detachFd();
            assertTrue("detached fd", fd >= 0);
            assertThrows("getFd after detach", IllegalStateException.class,
                    () -> pipe[1].getFd());
            ParcelFileDescriptor adopted = ParcelFileDescriptor.adoptFd(fd);
            adopted.close();
        } finally {
            closeQuietly(pipe[0]);
            closeQuietly(pipe[1]);
        }
    }

    public void testDetachFdCanBeAdopted() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            ParcelFileDescriptor adopted = ParcelFileDescriptor.adoptFd(pipe[1].detachFd());
            adopted.close();
            FileInputStream in = new FileInputStream(pipe[0].getFileDescriptor());
            assertEquals("eof after adopted close", -1, in.read());
        } finally {
            closeQuietly(pipe[0]);
            closeQuietly(pipe[1]);
        }
    }

    public void testDupSharesOffset() throws Exception {
        File f = newTempFile();
        ParcelFileDescriptor pfd = null;
        ParcelFileDescriptor dup = null;
        try {
            writeFile(f, "abcdef");
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            dup = pfd.dup();
            assertEquals("first byte", (int) 'a',
                    new FileInputStream(pfd.getFileDescriptor()).read());
            assertEquals("dup sees next byte", (int) 'b',
                    new FileInputStream(dup.getFileDescriptor()).read());
        } finally {
            closeQuietly(dup);
            closeQuietly(pfd);
            f.delete();
        }
    }

    public void testDupStaticSharesOffset() throws Exception {
        File f = newTempFile();
        ParcelFileDescriptor pfd = null;
        ParcelFileDescriptor dup = null;
        try {
            writeFile(f, "abcdef");
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            dup = ParcelFileDescriptor.dup(pfd.getFileDescriptor());
            assertEquals("static dup first", (int) 'a',
                    new FileInputStream(pfd.getFileDescriptor()).read());
            assertEquals("static dup next", (int) 'b',
                    new FileInputStream(dup.getFileDescriptor()).read());
        } finally {
            closeQuietly(dup);
            closeQuietly(pfd);
            f.delete();
        }
    }

    public void testDupSurvivesOriginalClose() throws Exception {
        File f = newTempFile();
        ParcelFileDescriptor pfd = null;
        ParcelFileDescriptor dup = null;
        try {
            writeFile(f, "abc");
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            dup = pfd.dup();
            pfd.close();
            assertEquals("dup after original close", (int) 'a',
                    new FileInputStream(dup.getFileDescriptor()).read());
        } finally {
            closeQuietly(dup);
            closeQuietly(pfd);
            f.delete();
        }
    }

    public void testFromFdDuplicatesDescriptor() throws Exception {
        File f = newTempFile();
        ParcelFileDescriptor pfd = null;
        ParcelFileDescriptor copy = null;
        try {
            writeFile(f, "hello");
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            copy = ParcelFileDescriptor.fromFd(pfd.getFd());
            pfd.close();
            assertBytes("fromFd data", "hello".getBytes("UTF-8"),
                    readFully(new FileInputStream(copy.getFileDescriptor()), 5));
        } finally {
            closeQuietly(copy);
            closeQuietly(pfd);
            f.delete();
        }
    }

    public void testAdoptFdOwnsDescriptor() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            ParcelFileDescriptor adopted =
                    ParcelFileDescriptor.adoptFd(pipe[1].detachFd());
            ParcelFileDescriptor.AutoCloseOutputStream out =
                    new ParcelFileDescriptor.AutoCloseOutputStream(adopted);
            out.write("x".getBytes("UTF-8"));
            out.close();
            assertEquals("adopted write", (int) 'x',
                    new FileInputStream(pipe[0].getFileDescriptor()).read());
        } finally {
            closeQuietly(pipe[0]);
            closeQuietly(pipe[1]);
        }
    }

    // ---- pipe / socket pair ---------------------------------------------

    public void testCreatePipeReturnsTwoDescriptors() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            assertEquals("pipe length", 2, pipe.length);
            assertTrue("pipe read fd", pipe[0].getFd() >= 0);
            assertTrue("pipe write fd", pipe[1].getFd() >= 0);
        } finally {
            closeQuietly(pipe[0]);
            closeQuietly(pipe[1]);
        }
    }

    public void testCreatePipeTransfersBytes() throws Exception {
        byte[] data = "pipe".getBytes("UTF-8");
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            ParcelFileDescriptor.AutoCloseOutputStream out =
                    new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]);
            out.write(data);
            out.close();
            ParcelFileDescriptor.AutoCloseInputStream in =
                    new ParcelFileDescriptor.AutoCloseInputStream(pipe[0]);
            assertBytes("pipe bytes", data, readFully(in, data.length));
            in.close();
        } finally {
            closeQuietly(pipe[0]);
            closeQuietly(pipe[1]);
        }
    }

    public void testCreatePipeWriteCloseGivesEof() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            pipe[1].close();
            FileInputStream in = new FileInputStream(pipe[0].getFileDescriptor());
            assertEquals("pipe eof", -1, in.read());
        } finally {
            closeQuietly(pipe[0]);
            closeQuietly(pipe[1]);
        }
    }

    public void testCreateSocketPairReturnsTwoDescriptors() throws Exception {
        ParcelFileDescriptor[] pair = ParcelFileDescriptor.createSocketPair();
        try {
            assertEquals("socket pair length", 2, pair.length);
            assertTrue("socket pair fd 0", pair[0].getFd() >= 0);
            assertTrue("socket pair fd 1", pair[1].getFd() >= 0);
        } finally {
            closeQuietly(pair[0]);
            closeQuietly(pair[1]);
        }
    }

    public void testCreateSocketPairTransfersBytes() throws Exception {
        byte[] data = "sock".getBytes("UTF-8");
        ParcelFileDescriptor[] pair = ParcelFileDescriptor.createSocketPair();
        try {
            OutputStream out = new FileOutputStream(pair[0].getFileDescriptor());
            out.write(data);
            out.flush();
            InputStream in = new FileInputStream(pair[1].getFileDescriptor());
            assertBytes("socket bytes", data, readFully(in, data.length));
        } finally {
            closeQuietly(pair[0]);
            closeQuietly(pair[1]);
        }
    }

    public void testCreateSocketPairIsFullDuplex() throws Exception {
        ParcelFileDescriptor[] pair = ParcelFileDescriptor.createSocketPair();
        try {
            OutputStream out0 = new FileOutputStream(pair[0].getFileDescriptor());
            out0.write("ab".getBytes("UTF-8"));
            out0.flush();
            InputStream in1 = new FileInputStream(pair[1].getFileDescriptor());
            assertBytes("direction 0->1", "ab".getBytes("UTF-8"), readFully(in1, 2));

            OutputStream out1 = new FileOutputStream(pair[1].getFileDescriptor());
            out1.write("cd".getBytes("UTF-8"));
            out1.flush();
            InputStream in0 = new FileInputStream(pair[0].getFileDescriptor());
            assertBytes("direction 1->0", "cd".getBytes("UTF-8"), readFully(in0, 2));
        } finally {
            closeQuietly(pair[0]);
            closeQuietly(pair[1]);
        }
    }

    // ---- streams ---------------------------------------------------------



    // ---- Parcelable ------------------------------------------------------

    public void testDescribeContents() throws Exception {
        File f = newTempFile();
        ParcelFileDescriptor pfd = null;
        try {
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            assertEquals("contents file descriptor", Parcelable.CONTENTS_FILE_DESCRIPTOR,
                    pfd.describeContents());
        } finally {
            closeQuietly(pfd);
            f.delete();
        }
    }

    public void testToStringMentionsDescriptor() throws Exception {
        File f = newTempFile();
        ParcelFileDescriptor pfd = null;
        try {
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            String s = pfd.toString();
            assertNotNull("toString not null", s);
            assertTrue("toString mentions class", s.indexOf("ParcelFileDescriptor") >= 0);
        } finally {
            closeQuietly(pfd);
            f.delete();
        }
    }

    public void testCreatorNewArray() {
        ParcelFileDescriptor[] array = ParcelFileDescriptor.CREATOR.newArray(4);
        assertEquals("creator array length", 4, array.length);
        assertNull("creator array element", array[0]);
    }

    public void testParcelRoundTripReadFileDescriptor() throws Exception {
        File f = newTempFile();
        Parcel p = Parcel.obtain();
        ParcelFileDescriptor pfd = null;
        ParcelFileDescriptor read = null;
        try {
            writeFile(f, "parcel");
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            pfd.writeToParcel(p, 0);
            p.setDataPosition(0);
            read = p.readFileDescriptor();
            assertBytes("parcel data", "parcel".getBytes("UTF-8"),
                    readFully(new FileInputStream(read.getFileDescriptor()), 6));
        } finally {
            closeQuietly(read);
            closeQuietly(pfd);
            p.recycle();
            f.delete();
        }
    }

    public void testParcelRoundTripCreator() throws Exception {
        File f = newTempFile();
        Parcel p = Parcel.obtain();
        ParcelFileDescriptor pfd = null;
        ParcelFileDescriptor read = null;
        try {
            writeFile(f, "creator");
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            pfd.writeToParcel(p, 0);
            p.setDataPosition(0);
            read = ParcelFileDescriptor.CREATOR.createFromParcel(p);
            assertTrue("creator fd", read.getFd() >= 0);
        } finally {
            closeQuietly(read);
            closeQuietly(pfd);
            p.recycle();
            f.delete();
        }
    }


    public void testWriteToParcelWithoutReturnValueKeepsOriginal() throws Exception {
        File f = newTempFile();
        Parcel p = Parcel.obtain();
        ParcelFileDescriptor pfd = null;
        try {
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            pfd.writeToParcel(p, 0);
            assertTrue("original still open", pfd.getFd() >= 0);
        } finally {
            closeQuietly(pfd);
            p.recycle();
            f.delete();
        }
    }

    // ---- constructors / wrapping -----------------------------------------

    public void testConstructorNullFileDescriptorThrows() {
        assertThrows("null FileDescriptor", NullPointerException.class,
                () -> new ParcelFileDescriptor((FileDescriptor) null));
    }

    public void testWrappedDescriptorSharesFd() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        ParcelFileDescriptor wrap = null;
        try {
            wrap = new ParcelFileDescriptor(pipe[0]);
            assertEquals("wrapped fd", pipe[0].getFd(), wrap.getFd());
        } finally {
            closeQuietly(wrap);
            closeQuietly(pipe[0]);
            closeQuietly(pipe[1]);
        }
    }

    public void testWrappedDescriptorCloseClosesWrapped() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        ParcelFileDescriptor wrap = null;
        try {
            wrap = new ParcelFileDescriptor(pipe[0]);
            wrap.close();
            assertThrows("wrapped close", IllegalStateException.class, () -> pipe[0].getFd());
        } finally {
            closeQuietly(wrap);
            closeQuietly(pipe[0]);
            closeQuietly(pipe[1]);
        }
    }

    // ---- fromData --------------------------------------------------------

    public void testFromDataNullReturnsNull() throws Exception {
        assertNull("fromData null", ParcelFileDescriptor.fromData(null, "jbrtest"));
    }

    public void testFromDataEmptyReturnsDescriptor() throws Exception {
        ParcelFileDescriptor pfd = ParcelFileDescriptor.fromData(new byte[0], "jbrtest-empty");
        try {
            assertNotNull("fromData empty", pfd);
            assertEquals("fromData empty read", -1,
                    new FileInputStream(pfd.getFileDescriptor()).read());
        } finally {
            closeQuietly(pfd);
        }
    }

    public void testFromDataCopiesBytes() throws Exception {
        byte[] data = "memory".getBytes("UTF-8");
        ParcelFileDescriptor pfd = ParcelFileDescriptor.fromData(data, "jbrtest-memory");
        try {
            assertBytes("fromData bytes", data,
                    readFully(new FileInputStream(pfd.getFileDescriptor()), data.length));
        } finally {
            closeQuietly(pfd);
        }
    }

    // ---- basic fd accessors ---------------------------------------------

    public void testGetFileDescriptorAndFd() throws Exception {
        File f = newTempFile();
        ParcelFileDescriptor pfd = null;
        try {
            pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
            assertNotNull("file descriptor", pfd.getFileDescriptor());
            assertTrue("fd non-negative", pfd.getFd() >= 0);
        } finally {
            closeQuietly(pfd);
            f.delete();
        }
    }

    public void testPipeDescriptorsHaveDifferentFds() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        try {
            assertTrue("pipe fds differ", pipe[0].getFd() != pipe[1].getFd());
        } finally {
            closeQuietly(pipe[0]);
            closeQuietly(pipe[1]);
        }
    }

    public void testSocketPairDescriptorsHaveDifferentFds() throws Exception {
        ParcelFileDescriptor[] pair = ParcelFileDescriptor.createSocketPair();
        try {
            assertTrue("socket pair fds differ", pair[0].getFd() != pair[1].getFd());
        } finally {
            closeQuietly(pair[0]);
            closeQuietly(pair[1]);
        }
    }
}
