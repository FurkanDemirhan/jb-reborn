package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC238]: ART finds class definitions through a type index table instead of a scan of the dex file. */
public class ClassLookupTests {
    public void testEveryClassOfThisDexAndNoOther() throws Exception {
        String jar = System.getProperty("java.class.path").split(":")[0];
        ClassLoader loader = new dalvik.system.PathClassLoader(jar, Object.class.getClassLoader());
        int n = 0;
        for (java.util.Enumeration<String> e = new dalvik.system.DexFile(jar).entries(); e.hasMoreElements();) {
            String name = e.nextElement();
            if (!name.startsWith("com.jbr.selftest.")) continue;
            Class<?> c = loader.loadClass(name);
            assertTrue(name, c.getName().equals(name) && c.getClassLoader() == loader);
            boolean absent = false;
            try { loader.loadClass(name + "Jbr$Absent"); } catch (ClassNotFoundException x) { absent = true; }
            assertTrue(name + " absent", absent);
            n++;
        }
        assertTrue("classes " + n, n > 100);
        // referenced by the dex, defined by the boot class path: not found here
        assertTrue("boot", loader.loadClass("java.lang.StringBuilder") == StringBuilder.class);
    }
}
