package com.jbr.selftest.tests;

import android.util.AtomicFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

public class AtomicFileTests {

    private static final File DIR = new File("/data/local/tmp");

    private File newFile() {
        return new File(DIR, "jbrtest-atomic-" + System.nanoTime() + ".dat");
    }

    private static void write(AtomicFile af, String text) throws Exception {
        FileOutputStream out = af.startWrite();
        try {
            out.write(text.getBytes("UTF-8"));
        } catch (Exception e) {
            af.failWrite(out);
            throw e;
        }
        af.finishWrite(out);
    }

    public void testGetBaseFile() {
        File f = newFile();
        AtomicFile af = new AtomicFile(f);
        assertEquals("getBaseFile", f, af.getBaseFile());
        af.delete();
    }

    public void testExistsAndDelete() throws Exception {
        File f = newFile();
        AtomicFile af = new AtomicFile(f);
        try {
            assertFalse("does not exist yet", af.getBaseFile().exists());
            write(af, "hello");
            assertTrue("exists after write", af.getBaseFile().exists());
        } finally {
            af.delete();
        }
        assertFalse("gone after delete", af.getBaseFile().exists());
    }

    public void testWriteThenReadFully() throws Exception {
        File f = newFile();
        AtomicFile af = new AtomicFile(f);
        try {
            write(af, "hello");
            assertEquals("readFully", "hello", new String(af.readFully(), "UTF-8"));
        } finally {
            af.delete();
        }
    }

    public void testOpenRead() throws Exception {
        File f = newFile();
        AtomicFile af = new AtomicFile(f);
        try {
            write(af, "abc");
            FileInputStream in = af.openRead();
            try {
                byte[] buf = new byte[8];
                int n = in.read(buf);
                assertEquals("bytes read", 3, n);
                assertEquals("first byte", (byte) 'a', buf[0]);
                assertEquals("last byte", (byte) 'c', buf[2]);
            } finally {
                in.close();
            }
        } finally {
            af.delete();
        }
    }

    public void testOpenReadMissingThrows() throws Exception {
        File f = newFile();
        AtomicFile af = new AtomicFile(f);
        try {
            af.openRead();
            fail("openRead on missing file should throw FileNotFoundException");
        } catch (FileNotFoundException expected) {
            // expected
        } finally {
            af.delete();
        }
    }

    public void testReadFullyMissingThrows() throws Exception {
        File f = newFile();
        AtomicFile af = new AtomicFile(f);
        try {
            af.readFully();
            fail("readFully on missing file should throw FileNotFoundException");
        } catch (FileNotFoundException expected) {
            // expected
        } finally {
            af.delete();
        }
    }

    public void testOverwrite() throws Exception {
        File f = newFile();
        AtomicFile af = new AtomicFile(f);
        try {
            write(af, "one");
            write(af, "two");
            assertEquals("overwritten content", "two", new String(af.readFully(), "UTF-8"));
        } finally {
            af.delete();
        }
    }

    public void testFailWriteKeepsOldContent() throws Exception {
        File f = newFile();
        AtomicFile af = new AtomicFile(f);
        try {
            write(af, "old");
            FileOutputStream out = af.startWrite();
            out.write("new".getBytes("UTF-8"));
            af.failWrite(out);
            assertEquals("old content restored", "old", new String(af.readFully(), "UTF-8"));
        } finally {
            af.delete();
        }
    }

    public void testEmptyContent() throws Exception {
        File f = newFile();
        AtomicFile af = new AtomicFile(f);
        try {
            write(af, "");
            assertEquals("empty content length", 0, af.readFully().length);
            assertTrue("file exists", af.getBaseFile().exists());
        } finally {
            af.delete();
        }
    }
}
