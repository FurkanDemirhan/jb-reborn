package com.jbr.selftest;

import java.util.Arrays;

/** Minimal assertion helpers for the compat self-test (no JUnit dependency: the tests run under app_process on the ROM itself). */
public final class JbrCheck {
    private JbrCheck() { }

    public interface Block { void run() throws Throwable; }

    /** thrown by a test that does not apply to this device/runtime (counted as SKIP) */
    public static final class Skip extends RuntimeException {
        public Skip(String why) { super(why); }
    }

    public static void skip(String why) { throw new Skip(why); }
    public static void fail(String msg) { throw new AssertionError(msg); }

    public static void assertTrue(String msg, boolean c) { if (!c) throw new AssertionError(msg + ": expected true"); }
    public static void assertFalse(String msg, boolean c) { if (c) throw new AssertionError(msg + ": expected false"); }
    public static void assertNull(String msg, Object o) { if (o != null) throw new AssertionError(msg + ": expected null, was " + str(o)); }
    public static void assertNotNull(String msg, Object o) { if (o == null) throw new AssertionError(msg + ": expected non-null"); }
    public static void assertSame(String msg, Object e, Object a) { if (e != a) throw new AssertionError(msg + ": expected same instance " + str(e) + ", was " + str(a)); }

    public static void assertEquals(Object e, Object a) { assertEquals("values", e, a); }
    public static void assertEquals(String msg, Object e, Object a) {
        if (e == a) return;
        if (e != null && a != null) {
            if (e.getClass().isArray() && a.getClass().isArray() && arrayEq(e, a)) return;
            if (e.equals(a)) return;
        }
        throw new AssertionError(msg + ": expected <" + str(e) + "> but was <" + str(a) + ">");
    }
    public static void assertEquals(String msg, long e, long a) { if (e != a) throw new AssertionError(msg + ": expected <" + e + "> but was <" + a + ">"); }
    public static void assertEquals(String msg, boolean e, boolean a) { if (e != a) throw new AssertionError(msg + ": expected <" + e + "> but was <" + a + ">"); }
    public static void assertEquals(String msg, double e, double a, double eps) {
        if (Double.isNaN(e) && Double.isNaN(a)) return;
        if (e == a) return;   // equal infinities: e - a is NaN
        if (!(Math.abs(e - a) <= eps)) throw new AssertionError(msg + ": expected <" + e + "> but was <" + a + "> (eps " + eps + ")");
    }

    /** the block must throw an exception of type t (or a subclass) */
    public static void assertThrows(String msg, Class<? extends Throwable> t, Block b) {
        try { b.run(); } catch (Throwable x) {
            if (t.isInstance(x)) return;
            throw new AssertionError(msg + ": expected " + t.getName() + " but got " + x);
        }
        throw new AssertionError(msg + ": expected " + t.getName() + " but nothing was thrown");
    }

    private static boolean arrayEq(Object e, Object a) {
        if (e instanceof Object[] && a instanceof Object[]) return Arrays.deepEquals((Object[]) e, (Object[]) a);
        if (e instanceof int[] && a instanceof int[]) return Arrays.equals((int[]) e, (int[]) a);
        if (e instanceof long[] && a instanceof long[]) return Arrays.equals((long[]) e, (long[]) a);
        if (e instanceof byte[] && a instanceof byte[]) return Arrays.equals((byte[]) e, (byte[]) a);
        if (e instanceof char[] && a instanceof char[]) return Arrays.equals((char[]) e, (char[]) a);
        if (e instanceof short[] && a instanceof short[]) return Arrays.equals((short[]) e, (short[]) a);
        if (e instanceof boolean[] && a instanceof boolean[]) return Arrays.equals((boolean[]) e, (boolean[]) a);
        if (e instanceof float[] && a instanceof float[]) return Arrays.equals((float[]) e, (float[]) a);
        if (e instanceof double[] && a instanceof double[]) return Arrays.equals((double[]) e, (double[]) a);
        return false;
    }

    static String str(Object o) {
        if (o == null) return "null";
        if (o.getClass().isArray()) {
            if (o instanceof Object[]) return Arrays.deepToString((Object[]) o);
            if (o instanceof int[]) return Arrays.toString((int[]) o);
            if (o instanceof long[]) return Arrays.toString((long[]) o);
            if (o instanceof byte[]) return Arrays.toString((byte[]) o);
            if (o instanceof char[]) return Arrays.toString((char[]) o);
            if (o instanceof float[]) return Arrays.toString((float[]) o);
            if (o instanceof double[]) return Arrays.toString((double[]) o);
        }
        String s = String.valueOf(o);
        return s.length() > 160 ? s.substring(0, 160) + "..." : s;
    }
}
