package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import dalvik.system.DelegateLastClassLoader;

public class ReflectDelegateLastClassLoaderTests {

    private static final String BOOT_CLASS = "java.lang.String";
    private static final String MISSING_CLASS = "com.jbr.selftest.tests.NoSuchClass";
    private static final String PARENT_ONLY_CLASS = "com.jbr.selftest.tests.OnlyInParent";

    private static DelegateLastClassLoader newLoader(ClassLoader parent) {
        return new DelegateLastClassLoader("", parent);
    }

    private static DelegateLastClassLoader newLoaderWithLibraryPath(ClassLoader parent) {
        return new DelegateLastClassLoader("", "/data/local/tmp/jbrtest-lib", parent);
    }

    private static final class RecordingParent extends ClassLoader {
        boolean called;
        String requested;
        int calls;
        private final Class<?> answer;

        RecordingParent(Class<?> answer) {
            this.answer = answer;
        }

        @Override
        public Class<?> loadClass(String name) throws ClassNotFoundException {
            called = true;
            calls++;
            requested = name;
            if (answer == null) {
                throw new ClassNotFoundException(name);
            }
            return answer;
        }
    }

    private static final class ThrowingParent extends ClassLoader {
        boolean called;

        @Override
        public Class<?> loadClass(String name) throws ClassNotFoundException {
            called = true;
            throw new ClassNotFoundException(name);
        }
    }

    public void testConstructorKeepsParent() throws Exception {
        ClassLoader parent = new RecordingParent(Integer.class);
        DelegateLastClassLoader loader = newLoader(parent);
        assertSame("getParent returns constructor parent", parent, loader.getParent());
    }

    public void testConstructorWithLibrarySearchPathKeepsParent() throws Exception {
        ClassLoader parent = new RecordingParent(Integer.class);
        DelegateLastClassLoader loader = newLoaderWithLibraryPath(parent);
        assertSame("getParent returns constructor parent with library path", parent, loader.getParent());
    }

    public void testConstructorWithNullParent() throws Exception {
        DelegateLastClassLoader loader = newLoader(null);
        assertNull("getParent is null when constructed with null", loader.getParent());
    }

    public void testConstructorWithLibrarySearchPathAndNullParent() throws Exception {
        DelegateLastClassLoader loader = newLoaderWithLibraryPath(null);
        assertNull("getParent is null with library path and null parent", loader.getParent());
    }

    public void testLoadBootClass() throws Exception {
        DelegateLastClassLoader loader = newLoader(null);
        Class<?> c = loader.loadClass(BOOT_CLASS);
        assertSame("java.lang.String resolves to boot class", String.class, c);
    }


    public void testLoadBootClassReturnsSameInstance() throws Exception {
        DelegateLastClassLoader loader = newLoader(null);
        Class<?> first = loader.loadClass(BOOT_CLASS);
        Class<?> second = loader.loadClass(BOOT_CLASS);
        assertSame("repeated boot lookup returns same Class", first, second);
    }

    public void testLoadBootClassDoesNotConsultParent() throws Exception {
        RecordingParent parent = new RecordingParent(Integer.class);
        DelegateLastClassLoader loader = newLoader(parent);
        Class<?> c = loader.loadClass(BOOT_CLASS);
        assertSame("boot class wins", String.class, c);
        assertFalse("parent not consulted for boot class", parent.called);
    }

    public void testLoadBootClassDoesNotConsultThrowingParent() throws Exception {
        ThrowingParent parent = new ThrowingParent();
        DelegateLastClassLoader loader = newLoader(parent);
        Class<?> c = loader.loadClass(BOOT_CLASS);
        assertSame("boot class wins over throwing parent", String.class, c);
        assertFalse("throwing parent not consulted for boot class", parent.called);
    }

    public void testLoadBootClassWinsOverParentAnswer() throws Exception {
        RecordingParent parent = new RecordingParent(Integer.class);
        DelegateLastClassLoader loader = newLoader(parent);
        Class<?> c = loader.loadClass(BOOT_CLASS);
        assertSame("boot answer used, not parent answer", String.class, c);
        assertFalse("parent did not answer a boot class", parent.called);
    }

    public void testLoadObjectClass() throws Exception {
        DelegateLastClassLoader loader = newLoader(null);
        assertSame("java.lang.Object resolves to boot class", Object.class, loader.loadClass("java.lang.Object"));
    }

    public void testLoadInterfaceClass() throws Exception {
        DelegateLastClassLoader loader = newLoader(null);
        assertSame("java.lang.Runnable resolves to boot class", Runnable.class, loader.loadClass("java.lang.Runnable"));
    }

    public void testLoadPrimitiveWrapperClass() throws Exception {
        DelegateLastClassLoader loader = newLoader(null);
        assertSame("java.lang.Integer resolves to boot class", Integer.class, loader.loadClass("java.lang.Integer"));
    }

    public void testLoadClassLoaderClassFromBootPath() throws Exception {
        DelegateLastClassLoader loader = newLoader(null);
        assertSame("DelegateLastClassLoader itself is a boot class",
                DelegateLastClassLoader.class, loader.loadClass("dalvik.system.DelegateLastClassLoader"));
    }

    public void testLoadClassFallsBackToParent() throws Exception {
        RecordingParent parent = new RecordingParent(Integer.class);
        DelegateLastClassLoader loader = newLoader(parent);
        Class<?> c = loader.loadClass(PARENT_ONLY_CLASS);
        assertSame("non-boot class comes from parent", Integer.class, c);
        assertTrue("parent was consulted", parent.called);
    }

    public void testLoadClassFallsBackToParentRecordsName() throws Exception {
        RecordingParent parent = new RecordingParent(Integer.class);
        DelegateLastClassLoader loader = newLoader(parent);
        loader.loadClass(PARENT_ONLY_CLASS);
        assertEquals("parent received requested name", PARENT_ONLY_CLASS, parent.requested);
    }

    public void testLoadClassConsultsParentOnce() throws Exception {
        RecordingParent parent = new RecordingParent(Integer.class);
        DelegateLastClassLoader loader = newLoader(parent);
        loader.loadClass(PARENT_ONLY_CLASS);
        assertEquals("parent consulted exactly once", 1, parent.calls);
    }




    public void testLoadMissingClassWithNullParentThrows() throws Exception {
        DelegateLastClassLoader loader = newLoader(null);
        try {
            loader.loadClass(MISSING_CLASS);
            fail("expected ClassNotFoundException for missing class");
        } catch (ClassNotFoundException expected) {
            // expected
        }
    }

    public void testLoadMissingClassWithThrowingParentThrows() throws Exception {
        ThrowingParent parent = new ThrowingParent();
        DelegateLastClassLoader loader = newLoader(parent);
        try {
            loader.loadClass(MISSING_CLASS);
            fail("expected ClassNotFoundException from parent");
        } catch (ClassNotFoundException expected) {
            assertTrue("throwing parent was consulted", parent.called);
        }
    }

    public void testLoadMissingClassMessageContainsName() throws Exception {
        DelegateLastClassLoader loader = newLoader(null);
        try {
            loader.loadClass(MISSING_CLASS);
            fail("expected ClassNotFoundException");
        } catch (ClassNotFoundException e) {
            assertNotNull("exception message is set", e.getMessage());
            assertTrue("message names the missing class", e.getMessage().contains(MISSING_CLASS));
        }
    }

    public void testLoadTestClassThroughApplicationLoader() throws Exception {
        ClassLoader app = ReflectDelegateLastClassLoaderTests.class.getClassLoader();
        if (app == null) {
            skip("tests have no application class loader");
            return;
        }
        DelegateLastClassLoader loader = newLoader(app);
        Class<?> c = loader.loadClass(ReflectDelegateLastClassLoaderTests.class.getName());
        assertSame("test class found through application loader",
                ReflectDelegateLastClassLoaderTests.class, c);
    }



    public void testLoadClassTwiceThroughParentReturnsSameClass() throws Exception {
        RecordingParent parent = new RecordingParent(Integer.class);
        DelegateLastClassLoader loader = newLoader(parent);
        Class<?> first = loader.loadClass(PARENT_ONLY_CLASS);
        Class<?> second = loader.loadClass(PARENT_ONLY_CLASS);
        assertSame("same parent Class on repeat lookup", first, second);
    }

    public void testLibrarySearchPathLoaderLoadsBootClass() throws Exception {
        DelegateLastClassLoader loader = newLoaderWithLibraryPath(null);
        assertSame("boot class loads with library search path", String.class, loader.loadClass(BOOT_CLASS));
    }

    public void testLibrarySearchPathLoaderFallsBackToParent() throws Exception {
        RecordingParent parent = new RecordingParent(Integer.class);
        DelegateLastClassLoader loader = newLoaderWithLibraryPath(parent);
        assertSame("parent fallback with library search path", Integer.class, loader.loadClass(PARENT_ONLY_CLASS));
        assertTrue("parent consulted with library search path", parent.called);
    }

    public void testParentNullLoaderCannotLoadApplicationClass() throws Exception {
        DelegateLastClassLoader loader = newLoader(null);
        try {
            loader.loadClass(ReflectDelegateLastClassLoaderTests.class.getName());
            fail("expected ClassNotFoundException without a parent");
        } catch (ClassNotFoundException expected) {
            // expected
        }
    }
}
