package com.jbr.selftest.tests;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.List;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

/**
 * Tests java.lang.reflect.Parameter and Executable.getParameters() against the
 * documented Android 10 (API 29) behaviour. Runs under app_process with no Context.
 */
public class ReflectParameterTests {

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.PARAMETER)
    public @interface Marker {
        String value() default "m";
    }

    public interface Iface {
        void take(String s, int n);
    }

    public abstract static class AbstractProbe {
        public abstract void doIt(String s);
    }

    public static class Probe {
        public Probe() {
        }

        public Probe(int a, String b) {
        }

        public Probe(@Marker("c") long l) {
        }

        public void noArgs() {
        }

        public void twoArgs(int a, String b) {
        }

        public void varargs(String first, String... rest) {
        }

        public void intVarargs(int... values) {
        }

        public static void staticArgs(long a, boolean b) {
        }

        private void privateArgs(Object o) {
        }

        protected void protectedArgs(double d) {
        }

        public void primitives(int i, long l, double d, boolean z, char c, byte b, short s, float f) {
        }

        public void arrays(int[] a, String[][] b) {
        }

        public void genericList(List<String> list) {
        }

        public <T> void typeVar(T t) {
        }

        public <T extends Number> void bounded(T t) {
        }

        public void wildcard(List<? extends Number> list) {
        }

        public void annotatedParams(@Marker("x") int a, int b) {
        }
    }

    private static Method method(String name, Class<?>... types) throws Exception {
        return Probe.class.getMethod(name, types);
    }

    private static Parameter first(String name, Class<?>... types) throws Exception {
        return method(name, types).getParameters()[0];
    }

    private static Parameter last(String name, Class<?>... types) throws Exception {
        Method m = method(name, types);
        return m.getParameters()[m.getParameterCount() - 1];
    }

    public void testNoArgsHasNoParameters() throws Exception {
        assertEquals("no parameters", 0, method("noArgs").getParameters().length);
    }

    public void testParameterCountMatchesTypes() throws Exception {
        Method m = method("twoArgs", int.class, String.class);
        assertEquals("count", 2, m.getParameterCount());
        assertEquals("types", 2, m.getParameterTypes().length);
        assertEquals("parameters", 2, m.getParameters().length);
    }

    public void testGetParametersLengthMatchesCount() throws Exception {
        Method m = method("primitives", int.class, long.class, double.class, boolean.class,
                char.class, byte.class, short.class, float.class);
        assertEquals("count", 8, m.getParameterCount());
        assertEquals("parameters", m.getParameterCount(), m.getParameters().length);
    }

    public void testGetDeclaringExecutableMethod() throws Exception {
        Method m = method("twoArgs", int.class, String.class);
        assertSame("declaring executable", m, m.getParameters()[0].getDeclaringExecutable());
    }

    public void testGetDeclaringExecutableConstructor() throws Exception {
        Constructor<Probe> c = Probe.class.getConstructor(int.class, String.class);
        assertSame("declaring executable", c, c.getParameters()[1].getDeclaringExecutable());
    }

    public void testGetDeclaringExecutableAbstractMethod() throws Exception {
        Method m = AbstractProbe.class.getMethod("doIt", String.class);
        assertSame("declaring executable", m, m.getParameters()[0].getDeclaringExecutable());
    }

    public void testGetTypePrimitive() throws Exception {
        assertEquals("int type", int.class, first("twoArgs", int.class, String.class).getType());
    }

    public void testGetTypeReference() throws Exception {
        assertEquals("String type", String.class,
                method("twoArgs", int.class, String.class).getParameters()[1].getType());
    }

    public void testGetTypeArray() throws Exception {
        assertEquals("int[] type", int[].class,
                first("arrays", int[].class, String[][].class).getType());
    }

    public void testGetTypeMultiArray() throws Exception {
        assertEquals("String[][] type", String[][].class,
                method("arrays", int[].class, String[][].class).getParameters()[1].getType());
    }

    public void testGetTypeGenericErased() throws Exception {
        assertEquals("List erasure", List.class, first("genericList", List.class).getType());
    }

    public void testGetTypeTypeVariableErased() throws Exception {
        assertEquals("T erasure", Object.class, first("typeVar", Object.class).getType());
    }

    public void testGetTypeBoundedErased() throws Exception {
        assertEquals("T erasure", Number.class, first("bounded", Number.class).getType());
    }

    public void testGetTypeVarargsLastIsArray() throws Exception {
        assertEquals("varargs type", String[].class,
                last("varargs", String.class, String[].class).getType());
    }

    public void testGetParameterizedTypeNonGeneric() throws Exception {
        assertEquals("non generic", int.class,
                first("twoArgs", int.class, String.class).getParameterizedType());
    }

    public void testGetParameterizedTypeGenericList() throws Exception {
        Type t = first("genericList", List.class).getParameterizedType();
        assertTrue("parameterized", t instanceof ParameterizedType);
        ParameterizedType pt = (ParameterizedType) t;
        assertEquals("raw type", List.class, pt.getRawType());
        assertEquals("type argument", String.class, pt.getActualTypeArguments()[0]);
    }

    public void testGetParameterizedTypeTypeVariable() throws Exception {
        Type t = first("typeVar", Object.class).getParameterizedType();
        assertTrue("type variable", t instanceof TypeVariable);
        assertEquals("name", "T", ((TypeVariable<?>) t).getName());
    }

    public void testGetParameterizedTypeWildcard() throws Exception {
        Type t = first("wildcard", List.class).getParameterizedType();
        assertTrue("parameterized", t instanceof ParameterizedType);
        Type arg = ((ParameterizedType) t).getActualTypeArguments()[0];
        assertTrue("wildcard", arg instanceof WildcardType);
        assertEquals("upper bound", Number.class, ((WildcardType) arg).getUpperBounds()[0]);
    }

    public void testBoundedTypeVariableBound() throws Exception {
        Type t = first("bounded", Number.class).getParameterizedType();
        assertTrue("type variable", t instanceof TypeVariable);
        assertEquals("bound", Number.class, ((TypeVariable<?>) t).getBounds()[0]);
    }

    public void testIsVarArgsLastOfVarargs() throws Exception {
        assertTrue("last is varargs", last("varargs", String.class, String[].class).isVarArgs());
    }

    public void testIsVarArgsFirstOfVarargsIsFalse() throws Exception {
        assertFalse("first is not varargs",
                first("varargs", String.class, String[].class).isVarArgs());
    }

    public void testIsVarArgsSingleArrayVarargs() throws Exception {
        assertTrue("single varargs", first("intVarargs", int[].class).isVarArgs());
    }

    public void testIsVarArgsFalseForNormalMethod() throws Exception {
        assertFalse("normal parameter", first("twoArgs", int.class, String.class).isVarArgs());
    }

    public void testGetNameFirstParameter() throws Exception {
        assertEquals("name", "arg0", first("twoArgs", int.class, String.class).getName());
    }

    public void testGetNameSecondParameter() throws Exception {
        assertEquals("name", "arg1",
                method("twoArgs", int.class, String.class).getParameters()[1].getName());
    }

    public void testGetNameLastOfMany() throws Exception {
        Parameter p = last("primitives", int.class, long.class, double.class, boolean.class,
                char.class, byte.class, short.class, float.class);
        assertEquals("name", "arg7", p.getName());
        assertEquals("type", float.class, p.getType());
    }

    public void testIsNamePresentFalse() throws Exception {
        assertFalse("name not present", first("twoArgs", int.class, String.class).isNamePresent());
    }

    public void testGetModifiersPlainParameter() throws Exception {
        assertEquals("modifiers", 0, first("twoArgs", int.class, String.class).getModifiers());
    }

    public void testIsImplicitFalse() throws Exception {
        assertFalse("implicit", first("twoArgs", int.class, String.class).isImplicit());
    }

    public void testIsSyntheticFalse() throws Exception {
        assertFalse("synthetic", first("twoArgs", int.class, String.class).isSynthetic());
    }

    public void testEqualsSameParameter() throws Exception {
        Parameter p = first("twoArgs", int.class, String.class);
        assertTrue("reflexive", p.equals(p));
    }

    public void testEqualsDifferentIndex() throws Exception {
        Method m = method("twoArgs", int.class, String.class);
        assertFalse("different index", m.getParameters()[0].equals(m.getParameters()[1]));
    }

    public void testEqualsDifferentExecutable() throws Exception {
        Parameter a = first("twoArgs", int.class, String.class);
        Parameter b = first("staticArgs", long.class, boolean.class);
        assertFalse("different executable", a.equals(b));
    }

    public void testEqualsNull() throws Exception {
        assertFalse("null", first("twoArgs", int.class, String.class).equals(null));
    }

    public void testEqualsOtherType() throws Exception {
        assertFalse("other type", first("twoArgs", int.class, String.class).equals("arg0"));
    }

    public void testHashCodeEqualForEqualParameters() throws Exception {
        Method m = method("twoArgs", int.class, String.class);
        Parameter a = m.getParameters()[0];
        Parameter b = m.getParameters()[0];
        assertTrue("equal", a.equals(b));
        assertEquals("hash", a.hashCode(), b.hashCode());
    }

    public void testToStringPrimitive() throws Exception {
        String s = first("twoArgs", int.class, String.class).toString();
        assertTrue("contains type", s.contains("int"));
        assertTrue("contains name", s.contains("arg0"));
    }

    public void testToStringArray() throws Exception {
        assertTrue("contains brackets",
                first("arrays", int[].class, String[][].class).toString().contains("[]"));
    }

    public void testToStringVarargs() throws Exception {
        String s = last("varargs", String.class, String[].class).toString();
        assertTrue("contains ellipsis", s.contains("..."));
        assertTrue("contains name", s.contains("arg1"));
    }

    public void testAnnotationAbsent() throws Exception {
        assertNull("no annotation",
                first("twoArgs", int.class, String.class).getAnnotation(Marker.class));
    }

    public void testDeclaredAnnotationAbsent() throws Exception {
        assertNull("no declared annotation",
                first("twoArgs", int.class, String.class).getDeclaredAnnotation(Marker.class));
    }

    public void testAnnotationsEmpty() throws Exception {
        assertEquals("annotations", 0,
                first("twoArgs", int.class, String.class).getAnnotations().length);
    }

    public void testDeclaredAnnotationsEmpty() throws Exception {
        assertEquals("declared annotations", 0,
                first("twoArgs", int.class, String.class).getDeclaredAnnotations().length);
    }

    public void testAnnotationsByTypeEmpty() throws Exception {
        assertEquals("by type", 0,
                first("twoArgs", int.class, String.class).getAnnotationsByType(Marker.class).length);
    }

    public void testDeclaredAnnotationsByTypeEmpty() throws Exception {
        assertEquals("declared by type", 0,
                first("twoArgs", int.class, String.class)
                        .getDeclaredAnnotationsByType(Marker.class).length);
    }

    public void testAnnotationPresentFalse() throws Exception {
        assertFalse("not present",
                first("twoArgs", int.class, String.class).isAnnotationPresent(Marker.class));
    }

    public void testAnnotationPresentTrue() throws Exception {
        assertTrue("present",
                first("annotatedParams", int.class, int.class).isAnnotationPresent(Marker.class));
    }

    public void testAnnotationValue() throws Exception {
        Marker m = first("annotatedParams", int.class, int.class).getAnnotation(Marker.class);
        assertNotNull("marker", m);
        assertEquals("value", "x", m.value());
    }

    public void testAnnotationCount() throws Exception {
        assertEquals("annotations", 1,
                first("annotatedParams", int.class, int.class).getAnnotations().length);
    }

    public void testSecondParameterHasNoAnnotation() throws Exception {
        Parameter p = method("annotatedParams", int.class, int.class).getParameters()[1];
        assertNull("no annotation", p.getAnnotation(Marker.class));
        assertEquals("annotations", 0, p.getAnnotations().length);
    }

    public void testAnnotationsByTypePresent() throws Exception {
        Marker[] a = first("annotatedParams", int.class, int.class)
                .getAnnotationsByType(Marker.class);
        assertEquals("length", 1, a.length);
        assertEquals("value", "x", a[0].value());
    }

    public void testDeclaredAnnotationsByTypePresent() throws Exception {
        Marker[] a = first("annotatedParams", int.class, int.class)
                .getDeclaredAnnotationsByType(Marker.class);
        assertEquals("length", 1, a.length);
        assertEquals("value", "x", a[0].value());
    }

    public void testAnnotationsReturnsDefensiveCopy() throws Exception {
        Parameter p = first("annotatedParams", int.class, int.class);
        Annotation[] a = p.getAnnotations();
        assertEquals("first length", 1, a.length);
        a[0] = null;
        Annotation[] b = p.getAnnotations();
        assertEquals("second length", 1, b.length);
        assertNotNull("second element", b[0]);
    }

    public void testConstructorParameterAnnotation() throws Exception {
        Constructor<Probe> c = Probe.class.getConstructor(long.class);
        Marker m = c.getParameters()[0].getAnnotation(Marker.class);
        assertNotNull("constructor marker", m);
        assertEquals("value", "c", m.value());
    }

    public void testGetAnnotationNullThrowsNpe() throws Exception {
        Parameter p = first("twoArgs", int.class, String.class);
        try {
            p.getAnnotation(null);
            fail("getAnnotation(null) should throw");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testGetAnnotationsByTypeNullThrowsNpe() throws Exception {
        Parameter p = first("twoArgs", int.class, String.class);
        try {
            p.getAnnotationsByType(null);
            fail("getAnnotationsByType(null) should throw");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testIsAnnotationPresentNullThrowsNpe() throws Exception {
        Parameter p = first("twoArgs", int.class, String.class);
        try {
            p.isAnnotationPresent(null);
            fail("isAnnotationPresent(null) should throw");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    public void testParameterFromStaticMethod() throws Exception {
        Method m = method("staticArgs", long.class, boolean.class);
        assertEquals("type", long.class, m.getParameters()[0].getType());
        assertSame("executable", m, m.getParameters()[0].getDeclaringExecutable());
    }

    public void testParameterFromPrivateMethod() throws Exception {
        Method m = Probe.class.getDeclaredMethod("privateArgs", Object.class);
        assertEquals("type", Object.class, m.getParameters()[0].getType());
    }

    public void testParameterFromProtectedMethod() throws Exception {
        Method m = Probe.class.getDeclaredMethod("protectedArgs", double.class);
        assertEquals("type", double.class, m.getParameters()[0].getType());
    }

    public void testParameterFromInterfaceMethod() throws Exception {
        Method m = Iface.class.getMethod("take", String.class, int.class);
        Parameter p = m.getParameters()[1];
        assertEquals("type", int.class, p.getType());
        assertEquals("name", "arg1", p.getName());
    }

    public void testParameterFromAbstractMethod() throws Exception {
        Method m = AbstractProbe.class.getMethod("doIt", String.class);
        assertEquals("type", String.class, m.getParameters()[0].getType());
    }

    public void testParameterOrderMatchesTypes() throws Exception {
        Parameter[] ps = method("twoArgs", int.class, String.class).getParameters();
        assertEquals("p0 type", int.class, ps[0].getType());
        assertEquals("p1 type", String.class, ps[1].getType());
        assertEquals("p0 name", "arg0", ps[0].getName());
        assertEquals("p1 name", "arg1", ps[1].getName());
    }

    public void testParametersEqualAcrossCalls() throws Exception {
        Method m = method("twoArgs", int.class, String.class);
        Parameter a = m.getParameters()[0];
        Parameter b = m.getParameters()[0];
        assertTrue("equal", a.equals(b));
        assertEquals("hash", a.hashCode(), b.hashCode());
    }
}
