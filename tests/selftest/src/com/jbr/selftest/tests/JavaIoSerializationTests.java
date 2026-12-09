package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.RandomAccessFile;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class JavaIoSerializationTests {

    private static File tempFile(String suffix) throws IOException {
        File dir = new File("/data/local/tmp");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("cannot create " + dir);
        }
        return File.createTempFile("jbrtest-", suffix, dir);
    }

    private static void deleteTree(File f) {
        if (f == null) {
            return;
        }
        File[] children = f.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteTree(child);
            }
        }
        f.delete();
    }

    static class Point implements Serializable {
        private static final long serialVersionUID = 1L;
        final int x;
        final int y;
        transient String note = "transient";

        Point(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    public void testFileCreateNewFile() throws Exception {
        File f = tempFile(".tmp");
        f.delete();
        try {
            assertTrue("createNewFile first", f.createNewFile());
            assertFalse("createNewFile second", f.createNewFile());
        } finally {
            f.delete();
        }
    }

    public void testFileWriteAndLength() throws Exception {
        File f = tempFile(".tmp");
        try {
            FileOutputStream out = new FileOutputStream(f);
            out.write(new byte[] { 1, 2, 3, 4 });
            out.close();
            assertEquals("file length", 4L, f.length());
        } finally {
            f.delete();
        }
    }

    public void testFileInputRead() throws Exception {
        File f = tempFile(".tmp");
        try {
            FileOutputStream out = new FileOutputStream(f);
            out.write(7);
            out.close();
            FileInputStream in = new FileInputStream(f);
            assertEquals("file read", 7, in.read());
            assertEquals("file read EOF", -1, in.read());
            in.close();
        } finally {
            f.delete();
        }
    }

    public void testFileRenameTo() throws Exception {
        File f = tempFile(".tmp");
        File target = new File(f.getParentFile(), f.getName() + ".renamed");
        try {
            assertTrue("renameTo", f.renameTo(target));
            assertTrue("renamed exists", target.exists());
            assertFalse("old gone", f.exists());
        } finally {
            target.delete();
            f.delete();
        }
    }

    public void testFileMkdirAndList() throws Exception {
        File dir = new File("/data/local/tmp/jbrtest-dir-" + System.nanoTime());
        try {
            assertTrue("mkdir", dir.mkdir());
            File a = new File(dir, "a.txt");
            assertTrue("child create", a.createNewFile());
            String[] names = dir.list();
            assertNotNull("list not null", names);
            assertEquals("list length", 1, names.length);
            assertEquals("list name", "a.txt", names[0]);
            File[] files = dir.listFiles();
            assertNotNull("listFiles not null", files);
            assertEquals("listFiles length", 1, files.length);
        } finally {
            deleteTree(dir);
        }
    }

    public void testFileMkdirsNested() throws Exception {
        File dir = new File("/data/local/tmp/jbrtest-nested-" + System.nanoTime() + "/a/b");
        try {
            assertTrue("mkdirs", dir.mkdirs());
            assertTrue("nested is directory", dir.isDirectory());
        } finally {
            deleteTree(dir);
        }
    }

    public void testFileDelete() throws Exception {
        File f = tempFile(".tmp");
        assertTrue("delete", f.delete());
        assertFalse("exists after delete", f.exists());
    }

    public void testFileListOnFileReturnsNull() throws Exception {
        File f = tempFile(".tmp");
        try {
            assertNull("list on file", f.list());
        } finally {
            f.delete();
        }
    }

    public void testFilePathParts() throws Exception {
        File f = tempFile(".tmp");
        try {
            assertEquals("file name", f.getName(), f.getName());
            assertEquals("parent", f.getAbsoluteFile().getParentFile(), f.getParentFile());
            assertTrue("absolute path contains name", f.getAbsolutePath().endsWith(f.getName()));
        } finally {
            f.delete();
        }
    }

    public void testFileEqualsAndHashCode() {
        File a = new File("/data/local/tmp/a");
        File b = new File("/data/local/tmp/a");
        assertTrue("file equals", a.equals(b));
        assertEquals("file hashCode", a.hashCode(), b.hashCode());
    }

    public void testFileToUri() throws Exception {
        File f = tempFile(".tmp");
        try {
            assertTrue("file URI scheme", f.toURI().toString().startsWith("file:"));
        } finally {
            f.delete();
        }
    }

    public void testFileCreateTempFileShortPrefix() {
        assertThrows("short temp prefix", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                File.createTempFile("x", ".tmp");
            }
        });
    }

    public void testRandomAccessFilePrimitives() throws Exception {
        File f = tempFile(".raf");
        try {
            RandomAccessFile raf = new RandomAccessFile(f, "rw");
            raf.writeInt(0x01020304);
            raf.writeLong(5L);
            raf.writeBoolean(true);
            raf.writeUTF("h\u00e9");
            long len = raf.length();
            raf.seek(0);
            assertEquals("raf int", 0x01020304, raf.readInt());
            assertEquals("raf long", 5L, raf.readLong());
            assertTrue("raf boolean", raf.readBoolean());
            assertEquals("raf UTF", "h\u00e9", raf.readUTF());
            assertEquals("raf pointer at end", len, raf.getFilePointer());
            raf.close();
        } finally {
            f.delete();
        }
    }

    public void testRandomAccessFileSeek() throws Exception {
        File f = tempFile(".raf");
        try {
            RandomAccessFile raf = new RandomAccessFile(f, "rw");
            raf.writeInt(1);
            raf.writeInt(2);
            raf.seek(4);
            assertEquals("seek read", 2, raf.readInt());
            raf.close();
        } finally {
            f.delete();
        }
    }

    public void testRandomAccessFileSetLength() throws Exception {
        File f = tempFile(".raf");
        try {
            RandomAccessFile raf = new RandomAccessFile(f, "rw");
            raf.write(new byte[] { 1, 2, 3, 4 });
            raf.setLength(2);
            assertEquals("setLength", 2L, raf.length());
            raf.close();
        } finally {
            f.delete();
        }
    }

    public void testRandomAccessFileReadFully() throws Exception {
        File f = tempFile(".raf");
        try {
            RandomAccessFile raf = new RandomAccessFile(f, "rw");
            raf.write(new byte[] { 1, 2, 3 });
            raf.seek(0);
            byte[] out = new byte[3];
            raf.readFully(out);
            assertEquals("readFully 0", (byte) 1, out[0]);
            assertEquals("readFully 2", (byte) 3, out[2]);
            raf.close();
        } finally {
            f.delete();
        }
    }

    public void testRandomAccessFileReadFullyEof() throws Exception {
        File f = tempFile(".raf");
        try {
            final RandomAccessFile raf = new RandomAccessFile(f, "rw");
            raf.write(new byte[] { 1 });
            raf.seek(0);
            assertThrows("readFully EOF", EOFException.class, new Block() {
                public void run() throws Throwable {
                    raf.readFully(new byte[2]);
                }
            });
            raf.close();
        } finally {
            f.delete();
        }
    }

    public void testRandomAccessFileReadEof() throws Exception {
        File f = tempFile(".raf");
        try {
            RandomAccessFile raf = new RandomAccessFile(f, "rw");
            assertEquals("read EOF", -1, raf.read());
            raf.close();
        } finally {
            f.delete();
        }
    }

    public void testRandomAccessFileWriteBeyondEof() throws Exception {
        File f = tempFile(".raf");
        try {
            RandomAccessFile raf = new RandomAccessFile(f, "rw");
            raf.seek(8);
            raf.writeInt(7);
            raf.seek(8);
            assertEquals("write beyond EOF", 7, raf.readInt());
            raf.close();
        } finally {
            f.delete();
        }
    }

    public void testRandomAccessFileReadOnlyModeWriteThrows() throws Exception {
        File f = tempFile(".raf");
        try {
            FileOutputStream out = new FileOutputStream(f);
            out.write(1);
            out.close();
            final RandomAccessFile raf = new RandomAccessFile(f, "r");
            assertThrows("read-only raf write", IOException.class, new Block() {
                public void run() throws Throwable {
                    raf.write(2);
                }
            });
            raf.close();
        } finally {
            f.delete();
        }
    }

    public void testDataStreamPrimitivesRoundTrip() throws Exception {
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bout);
        out.writeInt(0x01020304);
        out.writeLong(0x0102030405060708L);
        out.writeBoolean(true);
        out.writeUTF("h\u00e9");
        out.writeDouble(1.5);
        out.writeShort(0x1234);
        out.writeByte(7);
        out.flush();
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bout.toByteArray()));
        assertEquals("data int", 0x01020304, in.readInt());
        assertEquals("data long", 0x0102030405060708L, in.readLong());
        assertTrue("data boolean", in.readBoolean());
        assertEquals("data UTF", "h\u00e9", in.readUTF());
        assertEquals("data double", 1.5, in.readDouble(), 0.0001);
        assertEquals("data short", (short) 0x1234, in.readShort());
        assertEquals("data byte", (byte) 7, in.readByte());
    }

    public void testDataStreamBytesRoundTrip() throws Exception {
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bout);
        out.write(new byte[] { 1, 2, 3 });
        out.writeByte(4);
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bout.toByteArray()));
        assertEquals("data byte 0", 1, in.read());
        assertEquals("data byte 1", 2, in.read());
        assertEquals("data byte 2", 3, in.read());
        assertEquals("data byte 3", 4, in.read());
    }

    public void testDataOutputStreamSize() throws Exception {
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bout);
        out.writeInt(1);
        out.writeShort(2);
        assertEquals("data size", 6, out.size());
    }

    public void testDataInputStreamEof() throws Exception {
        final DataInputStream in = new DataInputStream(new ByteArrayInputStream(new byte[0]));
        assertThrows("data EOF", EOFException.class, new Block() {
            public void run() throws Throwable {
                in.readInt();
            }
        });
    }

    public void testObjectStreamStringRoundTrip() throws Exception {
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bout);
        out.writeObject("hello");
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bout.toByteArray()));
        assertEquals("object string", "hello", in.readObject());
        in.close();
    }

    public void testObjectStreamListRoundTrip() throws Exception {
        List<String> list = new ArrayList<String>();
        list.add("a");
        list.add("b");
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bout);
        out.writeObject(list);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bout.toByteArray()));
        assertEquals("object list", list, in.readObject());
        in.close();
    }

    public void testObjectStreamMultipleObjects() throws Exception {
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bout);
        out.writeObject("s");
        out.writeObject(Integer.valueOf(5));
        out.writeObject(null);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bout.toByteArray()));
        assertEquals("object 0", "s", in.readObject());
        assertEquals("object 1", Integer.valueOf(5), in.readObject());
        assertNull("object 2", in.readObject());
        in.close();
    }

    public void testObjectStreamNull() throws Exception {
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bout);
        out.writeObject(null);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bout.toByteArray()));
        assertNull("object null", in.readObject());
        in.close();
    }

    public void testObjectStreamCustomSerializable() throws Exception {
        Point p = new Point(3, 4);
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bout);
        out.writeObject(p);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bout.toByteArray()));
        Point q = (Point) in.readObject();
        assertEquals("point x", 3, q.x);
        assertEquals("point y", 4, q.y);
        in.close();
    }

    public void testObjectStreamTransientField() throws Exception {
        Point p = new Point(1, 2);
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bout);
        out.writeObject(p);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bout.toByteArray()));
        Point q = (Point) in.readObject();
        assertNull("transient not serialized", q.note);
        in.close();
    }

    public void testObjectStreamIntArray() throws Exception {
        int[] values = new int[] { 1, 2, 3 };
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bout);
        out.writeObject(values);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bout.toByteArray()));
        int[] read = (int[]) in.readObject();
        assertEquals("array length", 3, read.length);
        assertEquals("array value", 2, read[1]);
        in.close();
    }
}
