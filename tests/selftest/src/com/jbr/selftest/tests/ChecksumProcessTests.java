package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.zip.Adler32;
import java.util.zip.CRC32;
import java.util.zip.Checksum;

public class ChecksumProcessTests {

    private static byte[] utf8(String s) throws Exception {
        return s.getBytes("UTF-8");
    }

    public void testCrc32InitialValue() {
        CRC32 crc = new CRC32();
        assertEquals("CRC32 initial value", 0L, crc.getValue());
    }

    public void testCrc32KnownVector() throws Exception {
        CRC32 crc = new CRC32();
        crc.update(utf8("123456789"));
        assertEquals("CRC32 of 123456789", 0xCBF43926L, crc.getValue());
    }

    public void testCrc32UpdateIntMatchesBytes() {
        CRC32 byInt = new CRC32();
        for (int i = 0; i < 256; i++) {
            byInt.update(i);
        }
        byte[] all = new byte[256];
        for (int i = 0; i < all.length; i++) {
            all[i] = (byte) i;
        }
        CRC32 byBytes = new CRC32();
        byBytes.update(all);
        assertEquals("CRC32 update(int) matches bytes", byBytes.getValue(), byInt.getValue());
    }

    public void testCrc32UpdateArrayRange() throws Exception {
        byte[] data = utf8("abcdef");
        CRC32 range = new CRC32();
        range.update(data, 1, 3);
        CRC32 expected = new CRC32();
        expected.update(utf8("bcd"));
        assertEquals("CRC32 range", expected.getValue(), range.getValue());
    }

    public void testCrc32Reset() throws Exception {
        CRC32 crc = new CRC32();
        crc.update(utf8("abc"));
        crc.reset();
        assertEquals("CRC32 reset", 0L, crc.getValue());
    }

    public void testCrc32HeapByteBuffer() throws Exception {
        byte[] data = utf8("123456789");
        ByteBuffer buffer = ByteBuffer.wrap(data);
        CRC32 crc = new CRC32();
        crc.update(buffer);
        assertEquals("CRC32 heap buffer", 0xCBF43926L, crc.getValue());
        assertEquals("CRC32 heap buffer position", buffer.limit(), buffer.position());
    }

    public void testCrc32DirectByteBuffer() throws Exception {
        byte[] data = utf8("123456789");
        ByteBuffer buffer = ByteBuffer.allocateDirect(data.length);
        buffer.put(data);
        buffer.flip();
        CRC32 crc = new CRC32();
        crc.update(buffer);
        assertEquals("CRC32 direct buffer", 0xCBF43926L, crc.getValue());
        assertEquals("CRC32 direct buffer position", buffer.limit(), buffer.position());
    }

    public void testCrc32ReadOnlyByteBuffer() throws Exception {
        byte[] data = utf8("123456789");
        ByteBuffer buffer = ByteBuffer.wrap(data).asReadOnlyBuffer();
        CRC32 crc = new CRC32();
        crc.update(buffer);
        assertEquals("CRC32 read-only buffer", 0xCBF43926L, crc.getValue());
    }

    public void testCrc32ByteBufferSlice() throws Exception {
        byte[] data = utf8("abcdef");
        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.position(1);
        buffer.limit(4);
        CRC32 crc = new CRC32();
        crc.update(buffer);
        CRC32 expected = new CRC32();
        expected.update(utf8("bcd"));
        assertEquals("CRC32 slice", expected.getValue(), crc.getValue());
    }

    public void testCrc32EmptyByteBuffer() {
        CRC32 crc = new CRC32();
        crc.update(ByteBuffer.allocate(0));
        assertEquals("CRC32 empty buffer", 0L, crc.getValue());
    }

    public void testCrc32NullArray() {
        final CRC32 crc = new CRC32();
        assertThrows("CRC32 null array", NullPointerException.class, new Block() {
            public void run() {
                crc.update((byte[]) null);
            }
        });
    }

    public void testCrc32BadRange() {
        final CRC32 crc = new CRC32();
        final byte[] data = new byte[] { 1, 2, 3 };
        assertThrows("CRC32 bad range", IndexOutOfBoundsException.class, new Block() {
            public void run() {
                crc.update(data, 0, 4);
            }
        });
    }

    public void testCrc32IsChecksum() {
        assertTrue("CRC32 implements Checksum", new CRC32() instanceof Checksum);
    }

    public void testAdler32InitialValue() {
        assertEquals("Adler32 initial value", 1L, new Adler32().getValue());
    }

    public void testAdler32KnownVector() throws Exception {
        Adler32 adler = new Adler32();
        adler.update(utf8("123456789"));
        assertEquals("Adler32 of 123456789", 0x091E01DEL, adler.getValue());
    }

    public void testAdler32UpdateIntMatchesBytes() {
        Adler32 byInt = new Adler32();
        for (int i = 0; i < 256; i++) {
            byInt.update(i);
        }
        byte[] all = new byte[256];
        for (int i = 0; i < all.length; i++) {
            all[i] = (byte) i;
        }
        Adler32 byBytes = new Adler32();
        byBytes.update(all);
        assertEquals("Adler32 update(int) matches bytes", byBytes.getValue(), byInt.getValue());
    }

    public void testAdler32UpdateArrayRange() throws Exception {
        byte[] data = utf8("abcdef");
        Adler32 range = new Adler32();
        range.update(data, 1, 3);
        Adler32 expected = new Adler32();
        expected.update(utf8("bcd"));
        assertEquals("Adler32 range", expected.getValue(), range.getValue());
    }

    public void testAdler32Reset() throws Exception {
        Adler32 adler = new Adler32();
        adler.update(utf8("abc"));
        adler.reset();
        assertEquals("Adler32 reset", 1L, adler.getValue());
    }

    public void testAdler32HeapByteBuffer() throws Exception {
        byte[] data = utf8("123456789");
        ByteBuffer buffer = ByteBuffer.wrap(data);
        Adler32 adler = new Adler32();
        adler.update(buffer);
        assertEquals("Adler32 heap buffer", 0x091E01DEL, adler.getValue());
        assertEquals("Adler32 heap buffer position", buffer.limit(), buffer.position());
    }

    public void testAdler32DirectByteBuffer() throws Exception {
        byte[] data = utf8("123456789");
        ByteBuffer buffer = ByteBuffer.allocateDirect(data.length);
        buffer.put(data);
        buffer.flip();
        Adler32 adler = new Adler32();
        adler.update(buffer);
        assertEquals("Adler32 direct buffer", 0x091E01DEL, adler.getValue());
    }

    public void testAdler32EmptyByteBuffer() {
        Adler32 adler = new Adler32();
        adler.update(ByteBuffer.allocate(0));
        assertEquals("Adler32 empty buffer", 1L, adler.getValue());
    }

    public void testAdler32BadRange() {
        final Adler32 adler = new Adler32();
        final byte[] data = new byte[] { 1, 2, 3 };
        assertThrows("Adler32 bad range", IndexOutOfBoundsException.class, new Block() {
            public void run() {
                adler.update(data, -1, 1);
            }
        });
    }

    static class FakeProcess extends Process {
        int exitCalls;
        int exitOnCall = Integer.MAX_VALUE;
        int exitValue = 7;
        boolean destroyed;

        @Override
        public void destroy() {
            destroyed = true;
        }

        @Override
        public int exitValue() {
            exitCalls++;
            if (exitCalls < exitOnCall) {
                throw new IllegalThreadStateException("still running");
            }
            return exitValue;
        }

        @Override
        public InputStream getErrorStream() {
            return null;
        }

        @Override
        public InputStream getInputStream() {
            return null;
        }

        @Override
        public OutputStream getOutputStream() {
            return null;
        }

        @Override
        public int waitFor() {
            return exitValue();
        }
    }

    public void testProcessIsAliveWhenRunning() {
        FakeProcess p = new FakeProcess();
        p.exitOnCall = 2;
        assertTrue("isAlive before exit", p.isAlive());
    }

    public void testProcessIsNotAliveAfterExit() {
        FakeProcess p = new FakeProcess();
        p.exitOnCall = 1;
        assertFalse("isAlive after exit", p.isAlive());
    }




    public void testProcessDestroyForciblyReturnsThis() {
        FakeProcess p = new FakeProcess();
        assertSame("destroyForcibly returns this", p, p.destroyForcibly());
        assertTrue("destroyForcibly destroyed", p.destroyed);
    }

    public void testProcessBuilderCommandConstructor() {
        ProcessBuilder pb = new ProcessBuilder("echo", "hi");
        assertEquals("command size", 2, pb.command().size());
        assertEquals("command first", "echo", pb.command().get(0));
        assertEquals("command second", "hi", pb.command().get(1));
    }

    public void testProcessBuilderCommandSetter() {
        ProcessBuilder pb = new ProcessBuilder();
        List<String> command = new ArrayList<String>();
        command.add("sh");
        command.add("-c");
        command.add("true");
        assertSame("command setter returns this", pb, pb.command(command));
        assertEquals("command size after set", 3, pb.command().size());
        assertEquals("command after set", "sh", pb.command().get(0));
    }

    public void testProcessBuilderDirectory() {
        ProcessBuilder pb = new ProcessBuilder("true");
        assertNull("directory default", pb.directory());
        java.io.File dir = new java.io.File("/data/local/tmp");
        assertSame("directory setter returns this", pb, pb.directory(dir));
        assertEquals("directory getter", dir, pb.directory());
    }

    public void testProcessBuilderRedirectErrorStream() {
        ProcessBuilder pb = new ProcessBuilder("true");
        assertFalse("redirectErrorStream default", pb.redirectErrorStream());
        assertSame("redirectErrorStream setter returns this", pb, pb.redirectErrorStream(true));
        assertTrue("redirectErrorStream after set", pb.redirectErrorStream());
    }

    public void testProcessBuilderEnvironment() {
        ProcessBuilder pb = new ProcessBuilder("true");
        assertNotNull("environment not null", pb.environment());
        pb.environment().put("JBR_SELFTEST_KEY", "value");
        assertEquals("environment put/get", "value", pb.environment().get("JBR_SELFTEST_KEY"));
        pb.environment().remove("JBR_SELFTEST_KEY");
        assertFalse("environment removed", pb.environment().containsKey("JBR_SELFTEST_KEY"));
    }

    public void testProcessBuilderRedirectInput() {
        ProcessBuilder pb = new ProcessBuilder("true");
        pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
        assertEquals("redirectInput", ProcessBuilder.Redirect.INHERIT, pb.redirectInput());
    }

    public void testProcessBuilderRedirectOutput() {
        ProcessBuilder pb = new ProcessBuilder("true");
        pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        assertEquals("redirectOutput", ProcessBuilder.Redirect.INHERIT, pb.redirectOutput());
    }

    public void testProcessBuilderRedirectError() {
        ProcessBuilder pb = new ProcessBuilder("true");
        pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        assertEquals("redirectError", ProcessBuilder.Redirect.INHERIT, pb.redirectError());
    }

    public void testProcessBuilderInheritIO() {
        ProcessBuilder pb = new ProcessBuilder("true");
        assertSame("inheritIO returns this", pb, pb.inheritIO());
        assertEquals("inheritIO input", ProcessBuilder.Redirect.INHERIT, pb.redirectInput());
        assertEquals("inheritIO output", ProcessBuilder.Redirect.INHERIT, pb.redirectOutput());
        assertEquals("inheritIO error", ProcessBuilder.Redirect.INHERIT, pb.redirectError());
    }


    public void testProcessBuilderStartsAndWaits() {
        Process p;
        try {
            p = new ProcessBuilder("/system/bin/sh", "-c", "exit 7").start();
        } catch (IOException e) {
            skip("cannot start process: " + e.getMessage());
            return;
        }
        try {
            assertEquals("exit value", 7, p.waitFor());
            assertFalse("not alive after wait", p.isAlive());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("interrupted while waiting");
        }
    }

    public void testProcessBuilderMergesErrorStream() {
        Process p;
        try {
            p = new ProcessBuilder("/system/bin/sh", "-c", "echo out; echo err 1>&2")
                    .redirectErrorStream(true)
                    .start();
        } catch (IOException e) {
            skip("cannot start process: " + e.getMessage());
            return;
        }
        try {
            String all = readAll(p.getInputStream());
            assertEquals("exit value", 0, p.waitFor());
            assertTrue("merged output contains out", all.contains("out"));
            assertTrue("merged output contains err", all.contains("err"));
        } catch (IOException e) {
            fail("cannot read process output: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("interrupted while waiting");
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[256];
        int n;
        while ((n = in.read(buffer)) != -1) {
            out.write(buffer, 0, n);
        }
        return out.toString("UTF-8");
    }
}
