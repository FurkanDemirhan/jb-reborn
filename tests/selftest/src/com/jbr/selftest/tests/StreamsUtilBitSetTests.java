package com.jbr.selftest.tests;

import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import java.util.BitSet;
import java.util.stream.IntStream;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Tests for java.util.BitSet, with emphasis on BitSet.stream() (made real in A51).
 * Oracle: the documented behaviour of the Java 8/Android 10 API.
 */
public class StreamsUtilBitSetTests {

    private static void assertIndices(String msg, int[] expected, int[] actual) {
        assertEquals(msg + ": length", (long) expected.length, (long) actual.length);
        for (int i = 0; i < expected.length && i < actual.length; i++) {
            assertEquals(msg + "[" + i + "]", (long) expected[i], (long) actual[i]);
        }
    }

    private static void expectThrows(String msg, Class<? extends Throwable> type, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            fail(msg + ": expected " + type.getSimpleName() + " but got " + t.getClass().getName());
        }
        fail(msg + ": expected " + type.getSimpleName() + " but nothing was thrown");
    }

    // ---------------------------------------------------------------- basics

    public void testDefaultConstructorIsEmpty() {
        BitSet bs = new BitSet();
        assertTrue("new BitSet is empty", bs.isEmpty());
        assertEquals("new BitSet cardinality", 0L, (long) bs.cardinality());
        assertEquals("new BitSet length", 0L, (long) bs.length());
        assertEquals("new BitSet nextSetBit(0)", -1L, (long) bs.nextSetBit(0));
    }

    public void testConstructorWithCapacity() {
        BitSet bs = new BitSet(100);
        assertTrue("BitSet(100) is empty", bs.isEmpty());
        assertTrue("BitSet(100).size() >= 100", bs.size() >= 100);
        bs.set(99);
        assertTrue("BitSet(100).get(99)", bs.get(99));
    }

    public void testConstructorNegativeThrows() {
        expectThrows("BitSet(-1)", NegativeArraySizeException.class, () -> new BitSet(-1));
    }

    public void testGetAndSetSingleBit() {
        BitSet bs = new BitSet();
        bs.set(3);
        assertTrue("get(3) after set(3)", bs.get(3));
        assertFalse("get(4) after set(3)", bs.get(4));
        assertFalse("get(1000) beyond length", bs.get(1000));
        assertEquals("length after set(3)", 4L, (long) bs.length());
    }

    public void testGetNegativeThrows() {
        expectThrows("BitSet#get(-1)", IndexOutOfBoundsException.class, () -> new BitSet().get(-1));
    }

    public void testSetNegativeThrows() {
        expectThrows("BitSet#set(-1)", IndexOutOfBoundsException.class, () -> new BitSet().set(-1));
    }

    public void testClearNegativeThrows() {
        expectThrows("BitSet#clear(-1)", IndexOutOfBoundsException.class, () -> new BitSet().clear(-1));
    }

    public void testFlipNegativeThrows() {
        expectThrows("BitSet#flip(-1)", IndexOutOfBoundsException.class, () -> new BitSet().flip(-1));
    }

    public void testSetWithBooleanState() {
        BitSet bs = new BitSet();
        bs.set(5, true);
        assertTrue("set(5, true)", bs.get(5));
        bs.set(5, false);
        assertFalse("set(5, false)", bs.get(5));
        assertTrue("isEmpty after set(5, false)", bs.isEmpty());
    }

    public void testClearSingleBitShrinksLength() {
        BitSet bs = new BitSet();
        bs.set(5);
        bs.set(100);
        assertEquals("length with bit 100", 101L, (long) bs.length());
        bs.clear(100);
        assertEquals("length after clear(100)", 6L, (long) bs.length());
    }

    public void testClearUnsetBitBeyondLengthIsNoOp() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.clear(500);
        assertEquals("clear(500) keeps cardinality", 1L, (long) bs.cardinality());
        assertEquals("clear(500) keeps length", 2L, (long) bs.length());
    }

    public void testFlipSingleBit() {
        BitSet bs = new BitSet();
        bs.flip(3);
        assertTrue("flip(3) sets", bs.get(3));
        assertEquals("length after flip(3)", 4L, (long) bs.length());
    }

    public void testFlipTwiceRestores() {
        BitSet bs = new BitSet();
        bs.flip(3);
        bs.flip(3);
        assertFalse("flip twice clears", bs.get(3));
        assertTrue("isEmpty after flip twice", bs.isEmpty());
    }

    public void testSetAcrossLongBoundary() {
        BitSet bs = new BitSet();
        bs.set(63);
        bs.set(64);
        assertTrue("get(63)", bs.get(63));
        assertTrue("get(64)", bs.get(64));
        assertFalse("get(62)", bs.get(62));
        assertEquals("boundary cardinality", 2L, (long) bs.cardinality());
        assertEquals("boundary length", 65L, (long) bs.length());
    }

    public void testSetRange() {
        BitSet bs = new BitSet();
        bs.set(10, 20);
        assertEquals("set(10,20) cardinality", 10L, (long) bs.cardinality());
        assertFalse("get(9)", bs.get(9));
        assertTrue("get(10)", bs.get(10));
        assertTrue("get(19)", bs.get(19));
        assertFalse("get(20)", bs.get(20));
    }

    public void testSetRangeEmptyIsNoOp() {
        BitSet bs = new BitSet();
        bs.set(7, 7);
        assertTrue("set(7,7) is empty", bs.isEmpty());
    }

    public void testSetRangeAcrossLongBoundary() {
        BitSet bs = new BitSet();
        bs.set(60, 70);
        assertEquals("set(60,70) cardinality", 10L, (long) bs.cardinality());
        assertFalse("get(59)", bs.get(59));
        assertTrue("get(60)", bs.get(60));
        assertTrue("get(69)", bs.get(69));
        assertFalse("get(70)", bs.get(70));
    }

    public void testSetRangeWithFalseClears() {
        BitSet bs = new BitSet();
        bs.set(0, 20);
        bs.set(5, 10, false);
        assertFalse("get(5) cleared", bs.get(5));
        assertFalse("get(9) cleared", bs.get(9));
        assertTrue("get(4) kept", bs.get(4));
        assertTrue("get(10) kept", bs.get(10));
    }

    public void testClearRange() {
        BitSet bs = new BitSet();
        bs.set(0, 130);
        bs.clear(64, 128);
        assertEquals("clear(64,128) cardinality", 66L, (long) bs.cardinality());
        assertTrue("get(63)", bs.get(63));
        assertFalse("get(64)", bs.get(64));
        assertFalse("get(127)", bs.get(127));
        assertTrue("get(128)", bs.get(128));
    }

    public void testClearRangeEmptyIsNoOp() {
        BitSet bs = new BitSet();
        bs.set(3);
        bs.clear(3, 3);
        assertTrue("clear(3,3) keeps bit", bs.get(3));
    }

    public void testClearRangeBeyondLengthIsNoOp() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.clear(100, 200);
        assertEquals("clear beyond length", 1L, (long) bs.cardinality());
    }

    public void testFlipRange() {
        BitSet bs = new BitSet();
        bs.flip(0, 10);
        assertEquals("flip(0,10) cardinality", 10L, (long) bs.cardinality());
        assertTrue("get(0)", bs.get(0));
        assertFalse("get(10)", bs.get(10));
    }

    public void testFlipRangeTwiceRestores() {
        BitSet bs = new BitSet();
        bs.flip(0, 130);
        bs.flip(0, 130);
        assertTrue("flip twice is empty", bs.isEmpty());
    }

    public void testGetRange() {
        BitSet bs = new BitSet();
        bs.set(10, 20);
        BitSet sub = bs.get(10, 20);
        assertEquals("get(10,20) cardinality", 10L, (long) sub.cardinality());
        assertTrue("sub get(0)", sub.get(0));
        assertTrue("sub get(9)", sub.get(9));
        assertFalse("sub get(10)", sub.get(10));
        assertTrue("original unchanged", bs.get(10));
    }

    public void testGetRangeEmpty() {
        BitSet bs = new BitSet();
        bs.set(5);
        assertTrue("get(5,5) is empty", bs.get(5, 5).isEmpty());
    }

    public void testGetRangeBoundedByLength() {
        BitSet bs = new BitSet();
        bs.set(5);
        BitSet sub = bs.get(0, 100);
        assertEquals("get(0,100) length", 6L, (long) sub.length());
        assertEquals("get(0,100) cardinality", 1L, (long) sub.cardinality());
    }

    public void testGetRangeNegativeThrows() {
        expectThrows("BitSet#get(-1,2)", IndexOutOfBoundsException.class, () -> new BitSet().get(-1, 2));
    }

    public void testGetRangeReversedThrows() {
        expectThrows("BitSet#get(2,1)", IndexOutOfBoundsException.class, () -> new BitSet().get(2, 1));
    }

    public void testSetRangeReversedThrows() {
        expectThrows("BitSet#set(2,1)", IndexOutOfBoundsException.class, () -> new BitSet().set(2, 1));
    }

    public void testClearRangeReversedThrows() {
        expectThrows("BitSet#clear(2,1)", IndexOutOfBoundsException.class, () -> new BitSet().clear(2, 1));
    }

    public void testFlipRangeReversedThrows() {
        expectThrows("BitSet#flip(2,1)", IndexOutOfBoundsException.class, () -> new BitSet().flip(2, 1));
    }

    // ------------------------------------------------------------ set algebra

    public void testAnd() {
        BitSet a = new BitSet();
        a.set(0, 10);
        BitSet b = new BitSet();
        b.set(5, 15);
        a.and(b);
        assertEquals("and cardinality", 5L, (long) a.cardinality());
        assertFalse("and get(4)", a.get(4));
        assertTrue("and get(5)", a.get(5));
        assertTrue("and get(9)", a.get(9));
        assertFalse("and get(10)", a.get(10));
    }

    public void testOr() {
        BitSet a = new BitSet();
        a.set(0);
        BitSet b = new BitSet();
        b.set(100);
        a.or(b);
        assertTrue("or get(0)", a.get(0));
        assertTrue("or get(100)", a.get(100));
        assertEquals("or cardinality", 2L, (long) a.cardinality());
        assertEquals("or length", 101L, (long) a.length());
    }

    public void testXor() {
        BitSet a = new BitSet();
        a.set(0, 10);
        BitSet b = new BitSet();
        b.set(5, 15);
        a.xor(b);
        assertEquals("xor cardinality", 10L, (long) a.cardinality());
        assertTrue("xor get(0)", a.get(0));
        assertFalse("xor get(5)", a.get(5));
        assertFalse("xor get(9)", a.get(9));
        assertTrue("xor get(10)", a.get(10));
        assertTrue("xor get(14)", a.get(14));
        assertFalse("xor get(15)", a.get(15));
    }

    public void testAndNot() {
        BitSet a = new BitSet();
        a.set(0, 10);
        BitSet b = new BitSet();
        b.set(5, 7);
        a.andNot(b);
        assertEquals("andNot cardinality", 8L, (long) a.cardinality());
        assertTrue("andNot get(4)", a.get(4));
        assertFalse("andNot get(5)", a.get(5));
        assertFalse("andNot get(6)", a.get(6));
        assertTrue("andNot get(7)", a.get(7));
    }

    public void testIntersects() {
        BitSet a = new BitSet();
        a.set(0);
        a.set(100);
        BitSet b = new BitSet();
        b.set(100);
        assertTrue("intersects on high bit", a.intersects(b));
        BitSet c = new BitSet();
        c.set(1);
        assertFalse("intersects disjoint", a.intersects(c));
        assertFalse("intersects empty", a.intersects(new BitSet()));
    }

    public void testCardinality() {
        BitSet bs = new BitSet();
        assertEquals("empty cardinality", 0L, (long) bs.cardinality());
        bs.set(0, 10);
        assertEquals("cardinality 10", 10L, (long) bs.cardinality());
        bs.set(1000);
        assertEquals("cardinality after high bit", 11L, (long) bs.cardinality());
        bs.clear();
        assertEquals("cardinality after clear", 0L, (long) bs.cardinality());
    }

    public void testLength() {
        BitSet bs = new BitSet();
        assertEquals("empty length", 0L, (long) bs.length());
        bs.set(0);
        assertEquals("length with bit 0", 1L, (long) bs.length());
        bs.set(63);
        assertEquals("length with bit 63", 64L, (long) bs.length());
        bs.set(64);
        assertEquals("length with bit 64", 65L, (long) bs.length());
        bs.clear(64);
        assertEquals("length after clear(64)", 64L, (long) bs.length());
        bs.clear();
        assertEquals("length after clear", 0L, (long) bs.length());
    }

    public void testSizeGrowsWithSetBit() {
        BitSet bs = new BitSet();
        assertTrue("default size >= 64", bs.size() >= 64);
        bs.set(1000);
        assertTrue("size after set(1000)", bs.size() > 1000);
    }

    // -------------------------------------------------------------- searching

    public void testNextSetBit() {
        BitSet bs = new BitSet();
        bs.set(5);
        bs.set(10);
        assertEquals("nextSetBit(0)", 5L, (long) bs.nextSetBit(0));
        assertEquals("nextSetBit(5) is inclusive", 5L, (long) bs.nextSetBit(5));
        assertEquals("nextSetBit(6)", 10L, (long) bs.nextSetBit(6));
        assertEquals("nextSetBit(11)", -1L, (long) bs.nextSetBit(11));
    }

    public void testNextSetBitAcrossLongBoundary() {
        BitSet bs = new BitSet();
        bs.set(64);
        assertEquals("nextSetBit(0)", 64L, (long) bs.nextSetBit(0));
        assertEquals("nextSetBit(64)", 64L, (long) bs.nextSetBit(64));
        assertEquals("nextSetBit(65)", -1L, (long) bs.nextSetBit(65));
    }

    public void testNextSetBitNegativeThrows() {
        expectThrows("BitSet#nextSetBit(-1)", IndexOutOfBoundsException.class,
                () -> new BitSet().nextSetBit(-1));
    }

    public void testNextClearBit() {
        BitSet bs = new BitSet();
        bs.set(0);
        bs.set(2);
        assertEquals("nextClearBit(0)", 1L, (long) bs.nextClearBit(0));
        assertEquals("nextClearBit(1)", 1L, (long) bs.nextClearBit(1));
        assertEquals("nextClearBit(2)", 3L, (long) bs.nextClearBit(2));
        assertEquals("nextClearBit(3)", 3L, (long) bs.nextClearBit(3));
        assertEquals("empty nextClearBit(5)", 5L, (long) new BitSet().nextClearBit(5));
    }

    public void testNextClearBitAfterFullLong() {
        BitSet bs = new BitSet();
        bs.set(0, 64);
        assertEquals("nextClearBit(0) with 0..63 set", 64L, (long) bs.nextClearBit(0));
        bs.set(64);
        assertEquals("nextClearBit(0) with 0..64 set", 65L, (long) bs.nextClearBit(0));
    }

    public void testNextClearBitNegativeThrows() {
        expectThrows("BitSet#nextClearBit(-1)", IndexOutOfBoundsException.class,
                () -> new BitSet().nextClearBit(-1));
    }

    public void testPreviousSetBit() {
        BitSet bs = new BitSet();
        bs.set(5);
        bs.set(10);
        assertEquals("previousSetBit(10)", 10L, (long) bs.previousSetBit(10));
        assertEquals("previousSetBit(9)", 5L, (long) bs.previousSetBit(9));
        assertEquals("previousSetBit(100)", 10L, (long) bs.previousSetBit(100));
        assertEquals("previousSetBit(4)", -1L, (long) bs.previousSetBit(4));
    }

    public void testPreviousSetBitMinusOne() {
        BitSet bs = new BitSet();
        bs.set(0);
        assertEquals("previousSetBit(-1)", -1L, (long) bs.previousSetBit(-1));
    }

    public void testPreviousSetBitNegativeThrows() {
        expectThrows("BitSet#previousSetBit(-2)", IndexOutOfBoundsException.class,
                () -> new BitSet().previousSetBit(-2));
    }

    public void testPreviousClearBit() {
        BitSet bs = new BitSet();
        bs.set(0, 10);
        assertEquals("previousClearBit(10)", 10L, (long) bs.previousClearBit(10));
        assertEquals("previousClearBit(9) all set", -1L, (long) bs.previousClearBit(9));
        assertEquals("empty previousClearBit(5)", 5L, (long) new BitSet().previousClearBit(5));
    }

    public void testPreviousClearBitMinusOne() {
        BitSet bs = new BitSet();
        bs.set(0);
        assertEquals("previousClearBit(-1)", -1L, (long) bs.previousClearBit(-1));
    }

    public void testPreviousClearBitNegativeThrows() {
        expectThrows("BitSet#previousClearBit(-2)", IndexOutOfBoundsException.class,
                () -> new BitSet().previousClearBit(-2));
    }

    // -------------------------------------------------- clone/equals/hash/print

    public void testCloneEqualsAndIndependent() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.set(64);
        BitSet clone = (BitSet) bs.clone();
        assertTrue("clone is a distinct object", clone != bs);
        assertEquals("clone equals original", bs, clone);
        assertEquals("clone hash", (long) bs.hashCode(), (long) clone.hashCode());
        clone.set(2);
        assertFalse("clone change is independent", bs.get(2));
        bs.set(3);
        assertFalse("original change is independent", clone.get(3));
    }

    public void testEquals() {
        BitSet a = new BitSet();
        a.set(1);
        a.set(64);
        BitSet b = new BitSet();
        b.set(64);
        b.set(1);
        assertTrue("equals same bits", a.equals(b));
        assertTrue("equals self", a.equals(a));
    }

    public void testEqualsIgnoresCapacity() {
        BitSet wide = new BitSet(4096);
        wide.set(3);
        BitSet narrow = new BitSet();
        narrow.set(3);
        assertTrue("equals ignores capacity", wide.equals(narrow));
        assertEquals("hash ignores capacity", (long) wide.hashCode(), (long) narrow.hashCode());
    }

    public void testEqualsDifferentBits() {
        BitSet a = new BitSet();
        a.set(1);
        BitSet b = new BitSet();
        b.set(2);
        assertFalse("different bits are not equal", a.equals(b));
        assertFalse("non-empty vs empty", a.equals(new BitSet()));
    }

    public void testEqualsNonBitSet() {
        BitSet a = new BitSet();
        a.set(1);
        assertFalse("equals non-BitSet", a.equals("x"));
        assertFalse("equals null", a.equals(null));
    }

    public void testToStringEmpty() {
        assertEquals("empty toString", "{}", new BitSet().toString());
    }

    public void testToStringSimple() {
        BitSet bs = new BitSet();
        bs.set(0);
        bs.set(1);
        bs.set(8);
        assertEquals("toString {0, 1, 8}", "{0, 1, 8}", bs.toString());
    }

    public void testToStringMultipleLongs() {
        BitSet bs = new BitSet();
        bs.set(0);
        bs.set(64);
        assertEquals("toString across long boundary", "{0, 64}", bs.toString());
    }

    public void testToStringAfterClear() {
        BitSet bs = new BitSet();
        bs.set(5);
        bs.clear(5);
        assertEquals("toString after clear", "{}", bs.toString());
    }

    public void testClearAll() {
        BitSet bs = new BitSet();
        bs.set(0, 100);
        bs.clear();
        assertTrue("isEmpty after clear()", bs.isEmpty());
        assertEquals("cardinality after clear()", 0L, (long) bs.cardinality());
        assertEquals("length after clear()", 0L, (long) bs.length());
        assertEquals("toString after clear()", "{}", bs.toString());
    }

    // --------------------------------------------------- valueOf/array exports

    public void testValueOfLongArray() {
        long[] longs = { 0x1L, 0x8000000000000000L };
        BitSet bs = BitSet.valueOf(longs);
        assertTrue("valueOf(long[]) bit 0", bs.get(0));
        assertFalse("valueOf(long[]) bit 64", bs.get(64));
        assertTrue("valueOf(long[]) bit 127", bs.get(127));
        assertEquals("valueOf(long[]) cardinality", 3L, (long) bs.cardinality());
    }

    public void testValueOfLongArrayCopiesInput() {
        long[] longs = { 0x1L };
        BitSet bs = BitSet.valueOf(longs);
        longs[0] = 0L;
        assertTrue("valueOf(long[]) does not alias input", bs.get(0));
    }

    public void testValueOfByteArray() {
        BitSet bs = BitSet.valueOf(new byte[] { (byte) 0x01, (byte) 0x80 });
        assertTrue("valueOf(byte[]) bit 0", bs.get(0));
        assertTrue("valueOf(byte[]) bit 15", bs.get(15));
        assertEquals("valueOf(byte[]) cardinality", 2L, (long) bs.cardinality());
    }

    public void testValueOfByteBufferPreservesPosition() {
        ByteBuffer bb = ByteBuffer.wrap(new byte[] { 9, 1, 0, 0, 0, 0, 0, 0, 2 });
        bb.position(1);
        BitSet bs = BitSet.valueOf(bb);
        assertEquals("valueOf(ByteBuffer) leaves position", 1L, (long) bb.position());
        assertTrue("valueOf(ByteBuffer) reads from position", bs.get(0));
        assertTrue("valueOf(ByteBuffer) reads last byte", bs.get(57));
        assertFalse("valueOf(ByteBuffer) ignores byte before position", bs.get(3));
    }

    public void testValueOfByteBufferPartialBytes() {
        BitSet bs = BitSet.valueOf(ByteBuffer.wrap(new byte[] { 1, 0, (byte) 0x80 }));
        assertTrue("valueOf(ByteBuffer) bit 0", bs.get(0));
        assertTrue("valueOf(ByteBuffer) bit 23", bs.get(23));
        assertEquals("valueOf(ByteBuffer) partial cardinality", 2L, (long) bs.cardinality());
    }

    public void testValueOfLongBuffer() {
        LongBuffer lb = LongBuffer.wrap(new long[] { 1L, 2L });
        BitSet bs = BitSet.valueOf(lb);
        assertTrue("valueOf(LongBuffer) bit 0", bs.get(0));
        assertTrue("valueOf(LongBuffer) bit 65", bs.get(65));
        assertEquals("valueOf(LongBuffer) cardinality", 2L, (long) bs.cardinality());
    }

    public void testValueOfLongBufferPreservesPosition() {
        LongBuffer lb = LongBuffer.wrap(new long[] { 1L, 2L });
        lb.position(1);
        BitSet bs = BitSet.valueOf(lb);
        assertEquals("valueOf(LongBuffer) leaves position", 1L, (long) lb.position());
        assertTrue("valueOf(LongBuffer) reads from position", bs.get(1));
        assertFalse("valueOf(LongBuffer) skips earlier long", bs.get(0));
    }

    public void testToLongArray() {
        BitSet bs = new BitSet();
        bs.set(0);
        bs.set(64);
        long[] longs = bs.toLongArray();
        assertEquals("toLongArray length", 2L, (long) longs.length);
        assertEquals("toLongArray[0]", 1L, longs[0]);
        assertEquals("toLongArray[1]", 1L, longs[1]);
    }

    public void testToLongArrayEmpty() {
        assertEquals("empty toLongArray length", 0L, (long) new BitSet().toLongArray().length);
    }

    public void testToLongArrayIsCopy() {
        BitSet bs = new BitSet();
        bs.set(0);
        long[] longs = bs.toLongArray();
        longs[0] = 0L;
        assertTrue("toLongArray returns a copy", bs.get(0));
    }

    public void testToByteArray() {
        BitSet bs = new BitSet();
        bs.set(0);
        bs.set(8);
        byte[] bytes = bs.toByteArray();
        assertEquals("toByteArray length", 2L, (long) bytes.length);
        assertEquals("toByteArray byte 0", 1L, (long) (bytes[0] & 0xff));
        assertEquals("toByteArray byte 1", 1L, (long) (bytes[1] & 0xff));
    }

    public void testToByteArrayHighBit() {
        BitSet bs = new BitSet();
        bs.set(7);
        byte[] bytes = bs.toByteArray();
        assertEquals("toByteArray bit 7 length", 1L, (long) bytes.length);
        assertEquals("toByteArray bit 7", 0x80L, (long) (bytes[0] & 0xff));
    }

    public void testToByteArrayEmpty() {
        assertEquals("empty toByteArray length", 0L, (long) new BitSet().toByteArray().length);
    }

    public void testByteArrayRoundTrip() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.set(9);
        bs.set(63);
        bs.set(64);
        bs.set(200);
        assertEquals("byte[] round-trip", bs, BitSet.valueOf(bs.toByteArray()));
    }

    public void testLongArrayRoundTrip() {
        BitSet bs = new BitSet();
        bs.set(0);
        bs.set(63);
        bs.set(64);
        bs.set(127);
        assertEquals("long[] round-trip", bs, BitSet.valueOf(bs.toLongArray()));
    }

    // -------------------------------------------------------------- stream()

    public void testStreamEmpty() {
        BitSet bs = new BitSet();
        assertEquals("empty stream count", 0L, bs.stream().count());
        assertEquals("empty stream sum", 0L, (long) bs.stream().sum());
        assertIndices("empty stream array", new int[0], bs.stream().toArray());
    }

    public void testStreamOrdered() {
        BitSet bs = new BitSet();
        bs.set(5);
        bs.set(1);
        bs.set(64);
        bs.set(63);
        assertIndices("stream ascending", new int[] { 1, 5, 63, 64 }, bs.stream().toArray());
    }

    public void testStreamMatchesNextSetBit() {
        BitSet bs = new BitSet();
        bs.set(0);
        bs.set(2);
        bs.set(65);
        bs.set(130);
        int[] actual = bs.stream().toArray();
        int from = 0;
        for (int i = 0; i < actual.length; i++) {
            assertEquals("stream matches nextSetBit at " + from,
                    (long) bs.nextSetBit(from), (long) actual[i]);
            from = actual[i] + 1;
        }
        assertEquals("stream visited all set bits", (long) bs.cardinality(), (long) actual.length);
    }

    public void testStreamCountMatchesCardinality() {
        BitSet bs = new BitSet();
        bs.set(0);
        bs.set(7);
        bs.set(63);
        bs.set(64);
        bs.set(1000);
        assertEquals("stream count == cardinality", (long) bs.cardinality(), bs.stream().count());
    }

    public void testStreamSum() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.set(2);
        bs.set(3);
        assertEquals("stream sum", 6L, (long) bs.stream().sum());
    }

    public void testStreamHighBit() {
        BitSet bs = new BitSet();
        bs.set(1000);
        int[] actual = bs.stream().toArray();
        assertEquals("high bit stream length", 1L, (long) actual.length);
        assertEquals("high bit stream value", 1000L, (long) actual[0]);
    }

    public void testStreamAcrossLongBoundaries() {
        BitSet bs = new BitSet();
        bs.set(63);
        bs.set(64);
        bs.set(127);
        bs.set(128);
        assertIndices("stream boundaries", new int[] { 63, 64, 127, 128 }, bs.stream().toArray());
    }

    public void testStreamAfterClear() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.set(2);
        bs.set(3);
        bs.clear(2);
        assertIndices("stream after clear", new int[] { 1, 3 }, bs.stream().toArray());
    }

    public void testStreamAfterFlip() {
        BitSet bs = new BitSet();
        bs.set(0, 4);
        bs.flip(1, 3);
        assertIndices("stream after flip", new int[] { 0, 3 }, bs.stream().toArray());
    }

    public void testStreamAfterAnd() {
        BitSet a = new BitSet();
        a.set(0, 10);
        BitSet b = new BitSet();
        b.set(5, 15);
        a.and(b);
        assertIndices("stream after and", new int[] { 5, 6, 7, 8, 9 }, a.stream().toArray());
    }

    public void testStreamAfterOr() {
        BitSet a = new BitSet();
        a.set(0);
        BitSet b = new BitSet();
        b.set(100);
        a.or(b);
        assertIndices("stream after or", new int[] { 0, 100 }, a.stream().toArray());
    }

    public void testStreamAfterXor() {
        BitSet a = new BitSet();
        a.set(0, 10);
        BitSet b = new BitSet();
        b.set(5, 15);
        a.xor(b);
        assertIndices("stream after xor",
                new int[] { 0, 1, 2, 3, 4, 10, 11, 12, 13, 14 }, a.stream().toArray());
    }

    public void testStreamAfterClearAll() {
        BitSet bs = new BitSet();
        bs.set(0, 100);
        bs.clear();
        assertEquals("stream after clear() count", 0L, bs.stream().count());
    }

    public void testStreamIsRepeatable() {
        BitSet bs = new BitSet();
        bs.set(1);
        bs.set(3);
        IntStream first = bs.stream();
        IntStream second = bs.stream();
        assertIndices("first stream", new int[] { 1, 3 }, first.toArray());
        assertIndices("second stream", new int[] { 1, 3 }, second.toArray());
    }

    public void testStreamMax() {
        BitSet bs = new BitSet();
        bs.set(2);
        bs.set(70);
        assertEquals("stream max", 70L, (long) bs.stream().max().getAsInt());
    }
}
