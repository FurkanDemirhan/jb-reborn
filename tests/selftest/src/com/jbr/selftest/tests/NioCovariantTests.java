package com.jbr.selftest.tests;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.IntBuffer;

import static com.jbr.selftest.JbrCheck.assertEquals;

/** NIO buffers return their own type, as on Android 10 (Cromite calls ByteBuffer.position(I)ByteBuffer). */
public class NioCovariantTests {
    private static int typed(Class<?> c) {
        int n = 0;
        for (java.lang.reflect.Method m : c.getDeclaredMethods())
            if (m.getReturnType() == c && m.getName().matches("clear|flip|limit|mark|position|reset|rewind") && !m.isBridge()) n++;
        return n;
    }

    public void testCovariantSignatures() {
        assertEquals("ByteBuffer", 7, typed(ByteBuffer.class));
        assertEquals("CharBuffer", 7, typed(CharBuffer.class));
        assertEquals("IntBuffer", 7, typed(IntBuffer.class));
    }

    public void testBehaviourUnchanged() {
        ByteBuffer b = ByteBuffer.allocateDirect(8);
        assertEquals("position", 3, b.position(3).position());
        assertEquals("flip", 3, b.flip().limit());
        assertEquals("clear", 8, b.clear().limit());
    }
}
