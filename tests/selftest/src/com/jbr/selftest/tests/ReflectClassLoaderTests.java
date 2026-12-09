package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import dalvik.system.*;

public class ReflectClassLoaderTests {
    public ReflectClassLoaderTests() {}

    public void testDelegateLastClassLoaderIsPathClassLoader() {
        assertTrue("DelegateLastClassLoader extends PathClassLoader",
                PathClassLoader.class.isAssignableFrom(DelegateLastClassLoader.class));
    }

    public void testDelegateLastClassLoaderIsFinal() {
        assertTrue("DelegateLastClassLoader is final",
                java.lang.reflect.Modifier.isFinal(DelegateLastClassLoader.class.getModifiers()));
    }

    public void testDelegateLastClassLoaderConstructorNeedsDex() {
        skip("needs a dex file to construct DelegateLastClassLoader");
    }

    public void testDelegateLastClassLoaderLibraryPathConstructorNeedsDex() {
        skip("needs a dex file to construct DelegateLastClassLoader with library path");
    }

    public void testInMemoryDexClassLoaderIsBaseDexClassLoader() {
        assertTrue("InMemoryDexClassLoader extends BaseDexClassLoader",
                BaseDexClassLoader.class.isAssignableFrom(InMemoryDexClassLoader.class));
    }

    public void testInMemoryDexClassLoaderConstructorNeedsDex() {
        skip("needs dex bytes to construct InMemoryDexClassLoader");
    }

    public void testInMemoryDexClassLoaderBufferArrayConstructorNeedsDex() {
        skip("needs dex bytes to construct InMemoryDexClassLoader(ByteBuffer[])");
    }

    public void testDelegateLastClassLoaderIsClassLoader() {
        assertTrue("DelegateLastClassLoader is ClassLoader",
                ClassLoader.class.isAssignableFrom(DelegateLastClassLoader.class));
    }
}
