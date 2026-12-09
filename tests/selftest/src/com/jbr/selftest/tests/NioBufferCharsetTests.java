package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.nio.BufferOverflowException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.CharBuffer;
import java.nio.ReadOnlyBufferException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.UnsupportedCharsetException;

public class NioBufferCharsetTests {

    public void testByteBufferAllocateBasics() {
        ByteBuffer b = ByteBuffer.allocate(8);
        assertEquals("capacity", 8, b.capacity());
        assertEquals("limit", 8, b.limit());
        assertEquals("position", 0, b.position());
        assertEquals("remaining", 8, b.remaining());
    }

    public void testByteBufferPutFlipGet() {
        ByteBuffer b = ByteBuffer.allocate(4);
        b.put((byte) 1);
        b.put((byte) 2);
        assertEquals("position after put", 2, b.position());
        b.flip();
        assertEquals("position after flip", 0, b.position());
        assertEquals("limit after flip", 2, b.limit());
        assertEquals("first get", (byte) 1, b.get());
        assertEquals("position after get", 1, b.position());
    }

    public void testByteBufferAbsoluteGetDoesNotMovePosition() {
        ByteBuffer b = ByteBuffer.wrap(new byte[] { 1, 2, 3 });
        assertEquals("absolute get", (byte) 2, b.get(1));
        assertEquals("position unchanged", 0, b.position());
    }

    public void testByteBufferAbsolutePut() {
        ByteBuffer b = ByteBuffer.allocate(2);
        b.put(1, (byte) 9);
        assertEquals("absolute put", (byte) 9, b.get(1));
        assertEquals("position unchanged", 0, b.position());
    }

    public void testByteBufferWrapArray() {
        byte[] data = new byte[] { 1, 2, 3 };
        ByteBuffer b = ByteBuffer.wrap(data);
        assertTrue("hasArray", b.hasArray());
        assertSame("array identity", data, b.array());
        assertEquals("array offset", 0, b.arrayOffset());
    }

    public void testByteBufferWrapArrayRange() {
        byte[] data = new byte[] { 1, 2, 3, 4 };
        ByteBuffer b = ByteBuffer.wrap(data, 1, 2);
        assertEquals("range position", 1, b.position());
        assertEquals("range limit", 3, b.limit());
        assertEquals("range remaining", 2, b.remaining());
    }

    public void testByteBufferDirectHasNoArray() {
        ByteBuffer b = ByteBuffer.allocateDirect(4);
        assertFalse("direct hasArray", b.hasArray());
        b.put((byte) 5);
        b.flip();
        assertEquals("direct get", (byte) 5, b.get());
    }

    public void testByteBufferReadOnlyPutThrows() {
        final ByteBuffer b = ByteBuffer.allocate(2).asReadOnlyBuffer();
        assertThrows("read-only put", ReadOnlyBufferException.class, new Block() {
            public void run() {
                b.put((byte) 1);
            }
        });
    }

    public void testByteBufferMarkReset() {
        ByteBuffer b = ByteBuffer.wrap(new byte[] { 1, 2, 3, 4 });
        b.position(2);
        b.mark();
        b.position(3);
        b.reset();
        assertEquals("position after reset", 2, b.position());
    }

    public void testByteBufferRewind() {
        ByteBuffer b = ByteBuffer.wrap(new byte[] { 1, 2 });
        b.position(2);
        b.rewind();
        assertEquals("position after rewind", 0, b.position());
    }

    public void testByteBufferClear() {
        ByteBuffer b = ByteBuffer.wrap(new byte[] { 1, 2 });
        b.position(2);
        b.clear();
        assertEquals("position after clear", 0, b.position());
        assertEquals("limit after clear", 2, b.limit());
    }

    public void testByteBufferCompact() {
        ByteBuffer b = ByteBuffer.allocate(6);
        b.put((byte) 1);
        b.put((byte) 2);
        b.put((byte) 3);
        b.flip();
        b.get();
        b.compact();
        assertEquals("compact position", 2, b.position());
        assertEquals("compact limit", 6, b.limit());
        b.flip();
        assertEquals("compact first", (byte) 2, b.get());
        assertEquals("compact second", (byte) 3, b.get());
    }

    public void testByteBufferDuplicateIsIndependent() {
        ByteBuffer b = ByteBuffer.wrap(new byte[] { 1, 2, 3 });
        b.position(1);
        ByteBuffer d = b.duplicate();
        assertEquals("duplicate position", 1, d.position());
        assertEquals("duplicate get", (byte) 2, d.get());
        assertEquals("original position unchanged", 1, b.position());
        assertEquals("shared content", (byte) 2, b.get());
    }

    public void testByteBufferSliceSharesContent() {
        ByteBuffer b = ByteBuffer.wrap(new byte[] { 1, 2, 3, 4 });
        b.position(1);
        b.limit(3);
        ByteBuffer s = b.slice();
        assertEquals("slice position", 0, s.position());
        assertEquals("slice remaining", 2, s.remaining());
        assertEquals("slice get", (byte) 2, s.get());
        s.put(0, (byte) 9);
        assertEquals("slice shared write", (byte) 9, b.get(1));
    }

    public void testByteBufferEqualsAndHashCode() {
        ByteBuffer a = ByteBuffer.wrap(new byte[] { 1, 2 });
        ByteBuffer b = ByteBuffer.wrap(new byte[] { 1, 2 });
        assertTrue("buffer equals", a.equals(b));
        assertEquals("buffer hashCode", a.hashCode(), b.hashCode());
    }

    public void testByteBufferCompareTo() {
        ByteBuffer a = ByteBuffer.wrap(new byte[] { 1, 2 });
        ByteBuffer b = ByteBuffer.wrap(new byte[] { 1, 3 });
        assertTrue("buffer compareTo", a.compareTo(b) < 0);
    }

    public void testByteBufferBulkGetPut() {
        ByteBuffer b = ByteBuffer.allocate(4);
        b.put(new byte[] { 1, 2, 3 });
        b.flip();
        byte[] out = new byte[2];
        b.get(out);
        assertEquals("bulk get 0", (byte) 1, out[0]);
        assertEquals("bulk get 1", (byte) 2, out[1]);
        b.get(out, 0, 1);
        assertEquals("bulk get offset", (byte) 3, out[0]);
    }

    public void testByteBufferPutBuffer() {
        ByteBuffer src = ByteBuffer.wrap(new byte[] { 4, 5 });
        ByteBuffer dst = ByteBuffer.allocate(3);
        dst.put((byte) 1);
        dst.put(src);
        dst.flip();
        assertEquals("put buffer 0", (byte) 1, dst.get());
        assertEquals("put buffer 1", (byte) 4, dst.get());
        assertEquals("put buffer 2", (byte) 5, dst.get());
    }

    public void testByteBufferPrimitiveInt() {
        ByteBuffer b = ByteBuffer.allocate(4);
        b.putInt(0x01020304);
        b.flip();
        assertEquals("int round trip", 0x01020304, b.getInt());
    }

    public void testByteBufferPrimitiveLong() {
        ByteBuffer b = ByteBuffer.allocate(8);
        b.putLong(0x0102030405060708L);
        b.flip();
        assertEquals("long round trip", 0x0102030405060708L, b.getLong());
    }

    public void testByteBufferPrimitiveShortAndChar() {
        ByteBuffer b = ByteBuffer.allocate(4);
        b.putShort((short) 0x1234);
        b.putChar('A');
        b.flip();
        assertEquals("short round trip", (short) 0x1234, b.getShort());
        assertEquals("char round trip", 'A', b.getChar());
    }

    public void testByteBufferPrimitiveFloatAndDouble() {
        ByteBuffer b = ByteBuffer.allocate(12);
        b.putFloat(1.5f);
        b.putDouble(2.5);
        b.flip();
        assertEquals("float round trip", 1.5f, b.getFloat(), 0.0001);
        assertEquals("double round trip", 2.5, b.getDouble(), 0.0001);
    }

    public void testByteBufferOrderBigEndianDefault() {
        ByteBuffer b = ByteBuffer.allocate(4);
        assertEquals("default order", ByteOrder.BIG_ENDIAN, b.order());
        b.putInt(0x01020304);
        assertEquals("big endian first byte", 1, b.array()[0]);
    }

    public void testByteBufferOrderLittleEndian() {
        ByteBuffer b = ByteBuffer.allocate(4);
        b.order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0x01020304);
        assertEquals("little endian first byte", 4, b.array()[0]);
    }

    public void testByteBufferAsIntBuffer() {
        ByteBuffer b = ByteBuffer.allocate(8);
        b.asIntBuffer().put(42);
        assertEquals("int view content", 42, b.getInt(0));
    }

    public void testByteBufferAsCharBuffer() {
        ByteBuffer b = ByteBuffer.allocate(4);
        CharBuffer cb = b.asCharBuffer();
        cb.put('A');
        cb.flip();
        assertEquals("char view", 'A', cb.get());
    }

    public void testByteBufferUnderflow() {
        final ByteBuffer b = ByteBuffer.allocate(1);
        assertThrows("buffer underflow", BufferUnderflowException.class, new Block() {
            public void run() {
                b.getInt();
            }
        });
    }

    public void testByteBufferOverflow() {
        final ByteBuffer b = ByteBuffer.allocate(2);
        assertThrows("buffer overflow", BufferOverflowException.class, new Block() {
            public void run() {
                b.putInt(1);
            }
        });
    }

    public void testByteBufferInvalidPosition() {
        final ByteBuffer b = ByteBuffer.allocate(2);
        assertThrows("invalid position", IllegalArgumentException.class, new Block() {
            public void run() {
                b.position(3);
            }
        });
    }

    public void testByteBufferInvalidLimit() {
        final ByteBuffer b = ByteBuffer.allocate(2);
        assertThrows("invalid limit", IllegalArgumentException.class, new Block() {
            public void run() {
                b.limit(3);
            }
        });
    }

    public void testByteBufferNegativeCapacity() {
        assertThrows("negative capacity", IllegalArgumentException.class, new Block() {
            public void run() {
                ByteBuffer.allocate(-1);
            }
        });
    }

    public void testByteBufferWrapNull() {
        assertThrows("wrap null", NullPointerException.class, new Block() {
            public void run() {
                ByteBuffer.wrap((byte[]) null);
            }
        });
    }

    public void testCharBufferPutFlipGet() {
        CharBuffer cb = CharBuffer.allocate(8);
        cb.put("abc");
        assertEquals("char buffer position", 3, cb.position());
        cb.flip();
        assertEquals("char buffer get", 'a', cb.get());
        assertEquals("char buffer charAt", 'b', cb.charAt(0));
        assertEquals("char buffer length", 2, cb.length());
    }

    public void testCharBufferSubSequenceAndToString() {
        CharBuffer cb = CharBuffer.wrap("hello");
        cb.position(1);
        assertEquals("char buffer subSequence", "el", cb.subSequence(0, 2).toString());
        assertEquals("char buffer toString", "ello", cb.toString());
    }

    public void testCharBufferAppend() {
        CharBuffer cb = CharBuffer.allocate(8);
        cb.append('x');
        cb.append("yz");
        cb.flip();
        assertEquals("char buffer append", "xyz", cb.toString());
    }

    public void testCharBufferWrap() {
        CharBuffer cb = CharBuffer.wrap("hello");
        assertEquals("wrap limit", 5, cb.limit());
        assertEquals("wrap first", 'h', cb.get());
    }

    public void testCharsetUtf8Name() {
        Charset utf8 = Charset.forName("UTF-8");
        assertEquals("charset name", "UTF-8", utf8.name());
        assertEquals("charset case-insensitive lookup", utf8, Charset.forName("utf-8"));
    }

    public void testCharsetIsSupported() {
        assertTrue("UTF-8 supported", Charset.isSupported("UTF-8"));
        assertFalse("unknown charset unsupported", Charset.isSupported("no-such-charset"));
    }

    public void testCharsetForNameUnknown() {
        assertThrows("unknown charset", UnsupportedCharsetException.class, new Block() {
            public void run() {
                Charset.forName("no-such-charset");
            }
        });
    }

    public void testCharsetDefaultNotNull() {
        assertNotNull("default charset", Charset.defaultCharset());
    }

    public void testCharsetEncodeDecodeRoundTrip() throws Exception {
        Charset utf8 = Charset.forName("UTF-8");
        ByteBuffer encoded = utf8.encode("h\u00e9");
        assertEquals("encoded remaining", 3, encoded.remaining());
        assertEquals("decoded", "h\u00e9", utf8.decode(encoded).toString());
    }

    public void testCharsetEncodeAscii() throws Exception {
        Charset utf8 = Charset.forName("UTF-8");
        assertEquals("ascii encode length", 3, utf8.encode("abc").remaining());
    }

    public void testCharsetDecodeAscii() throws Exception {
        Charset utf8 = Charset.forName("UTF-8");
        ByteBuffer bytes = ByteBuffer.wrap(new byte[] { 97, 98, 99 });
        assertEquals("ascii decode", "abc", utf8.decode(bytes).toString());
    }

    public void testCharsetCanEncode() {
        assertTrue("UTF-8 canEncode", Charset.forName("UTF-8").canEncode());
    }

    public void testCharsetAvailableContainsUtf8() {
        assertTrue("available charsets contains UTF-8",
                Charset.availableCharsets().containsKey("UTF-8"));
    }

    public void testCharsetEncoderDecoder() throws Exception {
        Charset utf8 = Charset.forName("UTF-8");
        CharsetEncoder encoder = utf8.newEncoder();
        ByteBuffer bytes = encoder.encode(CharBuffer.wrap("abc"));
        assertEquals("encoder length", 3, bytes.remaining());
        CharsetDecoder decoder = utf8.newDecoder();
        assertEquals("decoder text", "abc", decoder.decode(bytes).toString());
    }
}
