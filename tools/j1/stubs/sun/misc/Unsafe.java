// jbr [J1d]: COMPILE-ONLY stub of the 4.2 libcore sun.misc.Unsafe API (+ the fences/getAndAdd* added in libcore for J1d).
// Compiled into a separate class dir used only as javac classpath; never part of java8.jar (the real class is in core.jar).
package sun.misc;
public final class Unsafe {
    public static Unsafe getUnsafe() { return null; }
    public long objectFieldOffset(java.lang.reflect.Field f) { return 0; }
    public int arrayBaseOffset(Class<?> c) { return 0; }
    public int arrayIndexScale(Class<?> c) { return 0; }
    public boolean compareAndSwapInt(Object o, long off, int e, int n) { return false; }
    public boolean compareAndSwapLong(Object o, long off, long e, long n) { return false; }
    public boolean compareAndSwapObject(Object o, long off, Object e, Object n) { return false; }
    public int getIntVolatile(Object o, long off) { return 0; }
    public void putIntVolatile(Object o, long off, int v) { }
    public long getLongVolatile(Object o, long off) { return 0; }
    public void putLongVolatile(Object o, long off, long v) { }
    public Object getObjectVolatile(Object o, long off) { return null; }
    public void putObjectVolatile(Object o, long off, Object v) { }
    public int getInt(Object o, long off) { return 0; }
    public void putInt(Object o, long off, int v) { }
    public long getLong(Object o, long off) { return 0; }
    public void putLong(Object o, long off, long v) { }
    public Object getObject(Object o, long off) { return null; }
    public void putObject(Object o, long off, Object v) { }
    public void putOrderedInt(Object o, long off, int v) { }
    public void putOrderedLong(Object o, long off, long v) { }
    public void putOrderedObject(Object o, long off, Object v) { }
    public void park(boolean absolute, long time) { }
    public void unpark(Object thread) { }
    public final int getAndAddInt(Object o, long off, int d) { return 0; }
    public final long getAndAddLong(Object o, long off, long d) { return 0; }
    public final int getAndSetInt(Object o, long off, int v) { return 0; }
    public final long getAndSetLong(Object o, long off, long v) { return 0; }
    public final Object getAndSetObject(Object o, long off, Object v) { return null; }
    public void loadFence() { }
    public void storeFence() { }
    public void fullFence() { }
}
