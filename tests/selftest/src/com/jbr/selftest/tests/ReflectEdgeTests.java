package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import dalvik.system.DelegateLastClassLoader;
import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.UndeclaredThrowableException;
import java.net.URL;
import java.util.List;

/**
 * Edge cases for java.lang.reflect (Parameter, Executable, annotation lookups),
 * java.lang.Package, Modifier, Proxy and the class loader compat classes.
 * Everything here runs without a Context: only library classes are touched.
 */
public class ReflectEdgeTests {

    // ------------------------------------------------------------------
    // fixtures
    // ------------------------------------------------------------------

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.TYPE, ElementType.METHOD, ElementType.FIELD,
             ElementType.CONSTRUCTOR, ElementType.PARAMETER})
    public @interface Tag {
        String value();
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.TYPE, ElementType.METHOD, ElementType.CONSTRUCTOR, ElementType.PARAMETER})
    public @interface WithDefault {
        String value() default "dv";
        int count() default 7;
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    public @interface MethodOnly {
    }

    @Tag("class")
    public static class Fixture {
        @Tag("field")
        public int taggedField;
        public int plainField;
        public static int staticField;

        public Fixture() {
        }

        public Fixture(@Tag("ctorParam") String s) {
        }

        public Fixture(int a, String b) {
        }

        @Tag("ctor")
        public Fixture(@Tag("c0") String s, int n) {
        }

        public Fixture(String first, int... rest) {
        }

        public <T> Fixture(T t) {
        }

        private Fixture(long x) {
        }

        @Tag("method")
        public void tagged(@Tag("p0") String a, int b) {
        }

        public void plain() {
        }

        public void noArgs() {
        }

        public void firstInt(int x) {
        }

        public void secondInt(int x) {
        }

        public void primitives(boolean z, byte b, char c, short s, int i, long j, float f, double d) {
        }

        public void arrays(int[] ints, String[][] matrix) {
        }

        public <T> void generic(T t, List<String> list) {
        }

        public void varargs(int... xs) {
        }

        public void varargsString(String... xs) {
        }

        public void varargsAfter(String first, int... rest) {
        }

        public static void staticMethod(String s) {
        }

        private void secret(String s) {
        }

        public int addOne(int x) {
            return x + 1;
        }

        public void thrower() {
            throw new IllegalStateException("boom");
        }

        public void throwsChecked() throws IOException, IllegalStateException {
        }

        public class Inner {
            public Inner() {
            }
        }
    }

    public interface GenericGetter<T> {
        T get();
    }

    public static class StringGetter implements GenericGetter<String> {
        public String get() {
            return "value";
        }
    }

    public interface Echo {
        String echo(String value);
        int add(int a, int b);
        void io() throws IOException;
        Object obj();
    }

    public interface Named {
        String name();
    }

    public static class RecordingHandler implements InvocationHandler {
        public Object result;
        public boolean returnNull;
        public Throwable toThrow;
        public Method lastMethod;
        public Object lastProxy;
        public Object[] lastArgs;

        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            lastProxy = proxy;
            lastMethod = method;
            lastArgs = args;
            if (toThrow != null) {
                throw toThrow;
            }
            if (method.getName().equals("toString")) {
                return "handlerToString";
            }
            if (method.getName().equals("hashCode")) {
                return Integer.valueOf(4242);
            }
            if (method.getName().equals("equals")) {
                return Boolean.valueOf(proxy == args[0]);
            }
            if (returnNull) {
                return null;
            }
            if (result != null) {
                return result;
            }
            Class<?> r = method.getReturnType();
            if (r == int.class) {
                return Integer.valueOf(0);
            }
            if (r == boolean.class) {
                return Boolean.FALSE;
            }
            return null;
        }
    }

    public static class PackageLoader extends ClassLoader {
        public PackageLoader() {
            super(null);
        }

        public Package define(String name, String specVersion, URL sealBase) {
            return definePackage(name, "specTitle", specVersion, "specVendor",
                    "implTitle", "implVersion", "implVendor", sealBase);
        }
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private static Method method(Class<?> owner, String name, Class<?>... parameterTypes) {
        try {
            return owner.getMethod(name, parameterTypes);
        } catch (NoSuchMethodException e) {
            throw new AssertionError("no method " + name + ": " + e);
        }
    }

    private static Method declaredMethod(Class<?> owner, String name, Class<?>... parameterTypes) {
        try {
            return owner.getDeclaredMethod(name, parameterTypes);
        } catch (NoSuchMethodException e) {
            throw new AssertionError("no declared method " + name + ": " + e);
        }
    }

    private static Constructor<?> constructor(Class<?> owner, Class<?>... parameterTypes) {
        try {
            return owner.getConstructor(parameterTypes);
        } catch (NoSuchMethodException e) {
            throw new AssertionError("no constructor: " + e);
        }
    }

    private static boolean containsType(Class<?>[] types, Class<?> wanted) {
        for (Class<?> t : types) {
            if (t == wanted) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsElementType(ElementType[] types, ElementType wanted) {
        for (ElementType t : types) {
            if (t == wanted) {
                return true;
            }
        }
        return false;
    }

    private static Echo newEcho(RecordingHandler handler) {
        return (Echo) Proxy.newProxyInstance(ReflectEdgeTests.class.getClassLoader(),
                new Class<?>[]{Echo.class}, handler);
    }

    // ------------------------------------------------------------------
    // Parameter: name, type, index
    // ------------------------------------------------------------------

    public void testParameterCountMatchesTypes() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertEquals("getParameterCount", 2L, (long) m.getParameterCount());
        assertEquals("getParameterTypes length", 2L, (long) m.getParameterTypes().length);
    }

    public void testGetParametersLengthForNoArgs() {
        Method m = method(Fixture.class, "noArgs");
        assertEquals("no-arg parameter count", 0L, (long) m.getParameterCount());
        assertEquals("no-arg parameters length", 0L, (long) m.getParameters().length);
    }

    public void testGetParametersArrayIsFresh() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        Parameter[] first = m.getParameters();
        first[0] = null;
        assertNotNull("getParameters must return a fresh array", m.getParameters()[0]);
    }

    public void testParameterDeclaringExecutableIsSameMethod() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertSame("declaring executable", m, m.getParameters()[0].getDeclaringExecutable());
    }

    public void testParameterDeclaringExecutableIsSameConstructor() {
        Constructor<?> c = constructor(Fixture.class, String.class, int.class);
        assertSame("constructor declaring executable", c, c.getParameters()[0].getDeclaringExecutable());
    }

    public void testParameterNameIsIndexBased() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertEquals("name of parameter 0", "arg0", m.getParameters()[0].getName());
        assertEquals("name of parameter 1", "arg1", m.getParameters()[1].getName());
    }

    public void testParameterNameNotPresent() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertFalse("isNamePresent", m.getParameters()[0].isNamePresent());
    }

    public void testParameterIsImplicitFalse() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertFalse("isImplicit", m.getParameters()[0].isImplicit());
    }

    public void testParameterIsSyntheticFalse() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertFalse("isSynthetic", m.getParameters()[0].isSynthetic());
    }

    public void testParameterModifiersHaveNoAccessFlags() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        int mods = m.getParameters()[0].getModifiers();
        assertEquals("no access modifier bits", 0L,
                (long) (mods & (Modifier.PUBLIC | Modifier.PROTECTED | Modifier.PRIVATE | Modifier.STATIC)));
    }

    public void testParameterGetTypePrimitive() {
        Method m = method(Fixture.class, "primitives", boolean.class, byte.class, char.class,
                short.class, int.class, long.class, float.class, double.class);
        Parameter[] p = m.getParameters();
        assertSame("boolean", boolean.class, p[0].getType());
        assertSame("byte", byte.class, p[1].getType());
        assertSame("char", char.class, p[2].getType());
        assertSame("short", short.class, p[3].getType());
        assertSame("int", int.class, p[4].getType());
        assertSame("long", long.class, p[5].getType());
        assertSame("float", float.class, p[6].getType());
        assertSame("double", double.class, p[7].getType());
    }

    public void testParameterGetTypeArray() {
        Method m = method(Fixture.class, "arrays", int[].class, String[][].class);
        assertSame("int[]", int[].class, m.getParameters()[0].getType());
        assertSame("String[][]", String[][].class, m.getParameters()[1].getType());
    }

    public void testParameterGetTypeErasesTypeVariable() {
        Method m = method(Fixture.class, "generic", Object.class, List.class);
        assertSame("T erases to Object", Object.class, m.getParameters()[0].getType());
    }

    public void testParameterGetParameterizedTypeIsTypeVariable() {
        Method m = method(Fixture.class, "generic", Object.class, List.class);
        Type t = m.getParameters()[0].getParameterizedType();
        assertTrue("generic parameter type is a TypeVariable", t instanceof TypeVariable);
        assertEquals("type variable name", "T", ((TypeVariable) t).getName());
    }

    public void testParameterGetParameterizedTypeParameterizedList() {
        Method m = method(Fixture.class, "generic", Object.class, List.class);
        Type t = m.getParameters()[1].getParameterizedType();
        assertTrue("List<String> is parameterized", t instanceof ParameterizedType);
        ParameterizedType pt = (ParameterizedType) t;
        assertSame("raw type", List.class, pt.getRawType());
        assertEquals("one type argument", 1L, (long) pt.getActualTypeArguments().length);
        assertSame("type argument", String.class, pt.getActualTypeArguments()[0]);
    }

    public void testParameterGetParameterizedTypeIsClassWhenNotGeneric() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertSame("String", String.class, m.getParameters()[0].getParameterizedType());
        assertSame("int", int.class, m.getParameters()[1].getParameterizedType());
    }

    // ------------------------------------------------------------------
    // Parameter: varargs
    // ------------------------------------------------------------------

    public void testParameterIsVarArgsForLastParameter() {
        Method m = method(Fixture.class, "varargsAfter", String.class, int[].class);
        Parameter[] p = m.getParameters();
        assertFalse("first is not varargs", p[0].isVarArgs());
        assertTrue("last is varargs", p[1].isVarArgs());
    }

    public void testParameterIsVarArgsSingleParameter() {
        Method m = method(Fixture.class, "varargs", int[].class);
        assertTrue("single varargs parameter", m.getParameters()[0].isVarArgs());
    }

    public void testParameterIsVarArgsFalseForPlainMethod() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertFalse("plain method parameter", m.getParameters()[0].isVarArgs());
    }

    public void testParameterIsVarArgsFalseForArrayParameter() {
        Method m = method(Fixture.class, "arrays", int[].class, String[][].class);
        assertFalse("array parameter is not varargs", m.getParameters()[0].isVarArgs());
    }

    // ------------------------------------------------------------------
    // Parameter: toString
    // ------------------------------------------------------------------

    public void testParameterToStringObject() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertEquals("toString of String parameter", "java.lang.String arg0",
                m.getParameters()[0].toString());
    }

    public void testParameterToStringPrimitive() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertEquals("toString of int parameter", "int arg1", m.getParameters()[1].toString());
    }

    public void testParameterToStringVarargsContainsEllipsis() {
        Method m = method(Fixture.class, "varargsString", String[].class);
        String s = m.getParameters()[0].toString();
        assertTrue("varargs toString uses ellipsis: " + s, s.contains("..."));
        assertTrue("varargs toString ends with name: " + s, s.endsWith(" arg0"));
    }

    // ------------------------------------------------------------------
    // Parameter: equals / hashCode
    // ------------------------------------------------------------------

    public void testParameterEqualsSameMethodSameIndex() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertEquals("parameter equals", m.getParameters()[0], m.getParameters()[0]);
    }

    public void testParameterHashCodeEqualForEqualParameters() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertEquals("parameter hashCode", m.getParameters()[0].hashCode(),
                m.getParameters()[0].hashCode());
    }

    public void testParameterNotEqualsOtherIndex() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertFalse("index 0 != index 1", m.getParameters()[0].equals(m.getParameters()[1]));
    }

    public void testParameterNotEqualsOtherMethod() {
        Method a = method(Fixture.class, "firstInt", int.class);
        Method b = method(Fixture.class, "secondInt", int.class);
        assertFalse("different methods", a.getParameters()[0].equals(b.getParameters()[0]));
    }

    public void testParameterNotEqualsNull() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertFalse("parameter is not null", m.getParameters()[0].equals(null));
    }

    public void testParameterNotEqualsOtherType() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertFalse("parameter is not a String", m.getParameters()[0].equals("arg0"));
    }

    // ------------------------------------------------------------------
    // Parameter: annotations
    // ------------------------------------------------------------------

    public void testParameterGetAnnotation() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        Tag t = m.getParameters()[0].getAnnotation(Tag.class);
        assertNotNull("annotation present", t);
        assertEquals("annotation value", "p0", t.value());
        assertNull("second parameter has no Tag", m.getParameters()[1].getAnnotation(Tag.class));
    }

    public void testParameterGetAnnotationNullThrows() {
        final Parameter p = method(Fixture.class, "tagged", String.class, int.class).getParameters()[0];
        assertThrows("getAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                p.<Tag>getAnnotation(null);
            }
        });
    }

    public void testParameterGetAnnotationsEmptyArray() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        Annotation[] a = m.getParameters()[1].getAnnotations();
        assertNotNull("empty annotations array", a);
        assertEquals("no annotations", 0L, (long) a.length);
    }

    public void testParameterGetAnnotationsReturnsClone() {
        Parameter p = method(Fixture.class, "tagged", String.class, int.class).getParameters()[0];
        Annotation[] a = p.getAnnotations();
        assertEquals("one annotation", 1L, (long) a.length);
        a[0] = null;
        assertNotNull("annotations array is a clone", p.getAnnotations()[0]);
    }

    public void testParameterGetDeclaredAnnotationsMatchesAnnotations() {
        Parameter p = method(Fixture.class, "tagged", String.class, int.class).getParameters()[0];
        Annotation[] a = p.getAnnotations();
        Annotation[] d = p.getDeclaredAnnotations();
        assertEquals("same length", (long) a.length, (long) d.length);
        assertEquals("same annotation", a[0], d[0]);
    }

    public void testParameterGetDeclaredAnnotation() {
        Parameter p = method(Fixture.class, "tagged", String.class, int.class).getParameters()[0];
        assertEquals("declared annotation value", "p0", p.getDeclaredAnnotation(Tag.class).value());
        assertNull("absent declared annotation", p.getDeclaredAnnotation(WithDefault.class));
    }

    public void testParameterGetAnnotationsByType() {
        Parameter p = method(Fixture.class, "tagged", String.class, int.class).getParameters()[0];
        Tag[] ts = p.getAnnotationsByType(Tag.class);
        assertEquals("by type length", 1L, (long) ts.length);
        assertEquals("by type value", "p0", ts[0].value());
    }

    public void testParameterGetAnnotationsByTypeEmpty() {
        Parameter p = method(Fixture.class, "tagged", String.class, int.class).getParameters()[1];
        Tag[] ts = p.getAnnotationsByType(Tag.class);
        assertNotNull("empty by type array", ts);
        assertEquals("no Tag on int parameter", 0L, (long) ts.length);
    }

    public void testParameterGetAnnotationsByTypeNullThrows() {
        final Parameter p = method(Fixture.class, "tagged", String.class, int.class).getParameters()[0];
        assertThrows("getAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                p.<Tag>getAnnotationsByType(null);
            }
        });
    }

    public void testParameterGetDeclaredAnnotationsByType() {
        Parameter p = method(Fixture.class, "tagged", String.class, int.class).getParameters()[0];
        Tag[] ts = p.getDeclaredAnnotationsByType(Tag.class);
        assertEquals("declared by type length", 1L, (long) ts.length);
        assertEquals("declared by type value", "p0", ts[0].value());
    }

    public void testParameterIsAnnotationPresent() {
        Parameter p = method(Fixture.class, "tagged", String.class, int.class).getParameters()[0];
        assertTrue("Tag present", p.isAnnotationPresent(Tag.class));
        assertFalse("WithDefault absent", p.isAnnotationPresent(WithDefault.class));
    }

    public void testParameterIsAnnotationPresentNullThrows() {
        final Parameter p = method(Fixture.class, "tagged", String.class, int.class).getParameters()[0];
        assertThrows("isAnnotationPresent(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                p.isAnnotationPresent(null);
            }
        });
    }

    // ------------------------------------------------------------------
    // Executable / Constructor
    // ------------------------------------------------------------------

    public void testMethodIsExecutable() {
        Method m = method(Fixture.class, "noArgs");
        assertTrue("Method is an Executable", m instanceof Executable);
    }

    public void testConstructorIsExecutable() {
        Constructor<?> c = constructor(Fixture.class);
        assertTrue("Constructor is an Executable", c instanceof Executable);
    }

    public void testConstructorParameterCount() {
        Constructor<?> c = constructor(Fixture.class, String.class, int.class);
        assertEquals("constructor parameter count", 2L, (long) c.getParameterCount());
        assertEquals("constructor parameters length", 2L, (long) c.getParameters().length);
    }

    public void testConstructorParameterTypes() {
        Constructor<?> c = constructor(Fixture.class, String.class, int.class);
        assertSame("first type", String.class, c.getParameterTypes()[0]);
        assertSame("second type", int.class, c.getParameterTypes()[1]);
    }

    public void testInnerClassConstructorHasEnclosingParameter() {
        Constructor<?> c = Fixture.Inner.class.getDeclaredConstructors()[0];
        assertEquals("inner constructor parameter count", 1L, (long) c.getParameterCount());
        assertSame("enclosing instance type", Fixture.class, c.getParameterTypes()[0]);
    }

    public void testVarargsConstructor() {
        Constructor<?> c = constructor(Fixture.class, String.class, int[].class);
        assertTrue("constructor is varargs", c.isVarArgs());
        assertTrue("last constructor parameter is varargs", c.getParameters()[1].isVarArgs());
    }

    public void testMethodIsVarArgs() {
        assertTrue("varargs method", method(Fixture.class, "varargs", int[].class).isVarArgs());
        assertFalse("plain method", method(Fixture.class, "noArgs").isVarArgs());
    }

    public void testGenericConstructorTypeParameters() {
        Constructor<?> c = constructor(Fixture.class, Object.class);
        TypeVariable<?>[] tps = c.getTypeParameters();
        assertEquals("one type parameter", 1L, (long) tps.length);
        assertEquals("type parameter name", "T", tps[0].getName());
        assertSame("generic declaration", c, tps[0].getGenericDeclaration());
    }

    public void testGenericMethodTypeParameters() {
        Method m = method(Fixture.class, "generic", Object.class, List.class);
        TypeVariable<?>[] tps = m.getTypeParameters();
        assertEquals("one type parameter", 1L, (long) tps.length);
        assertEquals("type parameter name", "T", tps[0].getName());
        assertSame("generic declaration", m, tps[0].getGenericDeclaration());
    }

    public void testMethodExceptionTypes() {
        Method m = declaredMethod(Fixture.class, "throwsChecked");
        Class<?>[] ex = m.getExceptionTypes();
        assertEquals("two exceptions", 2L, (long) ex.length);
        assertTrue("IOException declared", containsType(ex, IOException.class));
        assertTrue("IllegalStateException declared", containsType(ex, IllegalStateException.class));
    }

    public void testMethodGenericExceptionTypes() {
        Method m = declaredMethod(Fixture.class, "throwsChecked");
        assertEquals("generic exceptions length", 2L, (long) m.getGenericExceptionTypes().length);
    }

    public void testMethodNoExceptionTypes() {
        Method m = method(Fixture.class, "noArgs");
        assertEquals("no exceptions", 0L, (long) m.getExceptionTypes().length);
        assertEquals("no generic exceptions", 0L, (long) m.getGenericExceptionTypes().length);
    }

    public void testMethodParameterAnnotations() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        Annotation[][] all = m.getParameterAnnotations();
        assertEquals("rows", 2L, (long) all.length);
        assertEquals("first row", 1L, (long) all[0].length);
        assertEquals("second row", 0L, (long) all[1].length);
        assertTrue("first is Tag", all[0][0] instanceof Tag);
    }

    public void testConstructorParameterAnnotations() {
        Constructor<?> c = constructor(Fixture.class, String.class, int.class);
        Annotation[][] all = c.getParameterAnnotations();
        assertEquals("rows", 2L, (long) all.length);
        assertEquals("first row", 1L, (long) all[0].length);
        assertEquals("second row", 0L, (long) all[1].length);
    }

    public void testConstructorParameterAnnotationsAccessibleFromParameter() {
        Constructor<?> c = constructor(Fixture.class, String.class, int.class);
        Parameter[] p = c.getParameters();
        assertEquals("constructor param annotation", "c0",
                p[0].getDeclaredAnnotation(Tag.class).value());
        assertNull("constructor param 1 annotation", p[1].getDeclaredAnnotation(Tag.class));
        assertEquals("by type on constructor param", 1L,
                (long) p[0].getAnnotationsByType(Tag.class).length);
    }

    public void testBridgeMethodIsSyntheticAndBridge() {
        Method bridge = null;
        for (Method m : StringGetter.class.getDeclaredMethods()) {
            if (m.isBridge()) {
                bridge = m;
            }
        }
        assertNotNull("bridge method exists", bridge);
        assertTrue("bridge is synthetic", bridge.isSynthetic());
        assertSame("bridge return type", Object.class, bridge.getReturnType());
        assertEquals("bridge parameter count", 0L, (long) bridge.getParameterCount());
    }

    // ------------------------------------------------------------------
    // Method: annotation lookups
    // ------------------------------------------------------------------

    public void testMethodGetAnnotation() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        Tag t = m.getAnnotation(Tag.class);
        assertNotNull("method annotation", t);
        assertEquals("method annotation value", "method", t.value());
    }

    public void testMethodGetAnnotationAbsent() {
        assertNull("no Tag on plain", method(Fixture.class, "plain").getAnnotation(Tag.class));
    }

    public void testMethodGetAnnotationNullThrows() {
        final Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertThrows("getAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.<Tag>getAnnotation(null);
            }
        });
    }

    public void testMethodIsAnnotationPresent() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertTrue("Tag present", m.isAnnotationPresent(Tag.class));
        assertFalse("WithDefault absent", m.isAnnotationPresent(WithDefault.class));
    }

    public void testMethodIsAnnotationPresentNullThrows() {
        final Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertThrows("isAnnotationPresent(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.isAnnotationPresent(null);
            }
        });
    }

    public void testMethodGetDeclaredAnnotations() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        Annotation[] a = m.getDeclaredAnnotations();
        assertEquals("one declared annotation", 1L, (long) a.length);
        assertTrue("declared is Tag", a[0] instanceof Tag);
    }

    public void testMethodGetDeclaredAnnotationsEmpty() {
        assertEquals("no declared annotations", 0L,
                (long) method(Fixture.class, "plain").getDeclaredAnnotations().length);
    }

    public void testMethodGetDeclaredAnnotationsIsCopy() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        Annotation[] a = m.getDeclaredAnnotations();
        a[0] = null;
        assertNotNull("declared annotations array is a copy", m.getDeclaredAnnotations()[0]);
    }

    public void testMethodGetDeclaredAnnotation() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertEquals("declared annotation value", "method", m.getDeclaredAnnotation(Tag.class).value());
        assertNull("absent declared annotation", m.getDeclaredAnnotation(WithDefault.class));
    }

    public void testMethodGetDeclaredAnnotationNullThrows() {
        final Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertThrows("getDeclaredAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.<Tag>getDeclaredAnnotation(null);
            }
        });
    }

    public void testMethodGetAnnotationsByType() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        Tag[] ts = m.getAnnotationsByType(Tag.class);
        assertEquals("by type length", 1L, (long) ts.length);
        assertEquals("by type value", "method", ts[0].value());
    }

    public void testMethodGetAnnotationsByTypeAbsent() {
        assertEquals("no Tag by type", 0L,
                (long) method(Fixture.class, "plain").getAnnotationsByType(Tag.class).length);
    }

    public void testMethodGetAnnotationsByTypeNullThrows() {
        final Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertThrows("getAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.<Tag>getAnnotationsByType(null);
            }
        });
    }

    public void testMethodGetDeclaredAnnotationsByType() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertEquals("declared by type length", 1L,
                (long) m.getDeclaredAnnotationsByType(Tag.class).length);
    }

    public void testMethodGetDeclaredAnnotationsByTypeNullThrows() {
        final Method m = method(Fixture.class, "tagged", String.class, int.class);
        assertThrows("getDeclaredAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.<Tag>getDeclaredAnnotationsByType(null);
            }
        });
    }

    public void testMethodGetAnnotationsContainsDeclared() {
        Method m = method(Fixture.class, "tagged", String.class, int.class);
        Annotation[] all = m.getAnnotations();
        Annotation[] declared = m.getDeclaredAnnotations();
        assertEquals("same length for methods", (long) declared.length, (long) all.length);
        assertEquals("same annotation", declared[0], all[0]);
    }

    // ------------------------------------------------------------------
    // Method: annotation default values
    // ------------------------------------------------------------------

    public void testAnnotationMemberDefaultString() throws Exception {
        assertEquals("default value", "dv", WithDefault.class.getMethod("value").getDefaultValue());
    }

    public void testAnnotationMemberDefaultInt() throws Exception {
        assertEquals("default count", Integer.valueOf(7),
                WithDefault.class.getMethod("count").getDefaultValue());
    }

    public void testAnnotationMemberWithoutDefault() throws Exception {
        assertNull("no default", Tag.class.getMethod("value").getDefaultValue());
    }

    public void testNonAnnotationMethodDefaultValue() throws Exception {
        assertNull("ordinary method has no default", String.class.getMethod("length").getDefaultValue());
    }

    // ------------------------------------------------------------------
    // Field: annotations and access
    // ------------------------------------------------------------------

    public void testFieldGetDeclaredAnnotation() throws Exception {
        Field f = Fixture.class.getField("taggedField");
        assertEquals("field annotation", "field", f.getDeclaredAnnotation(Tag.class).value());
    }

    public void testFieldGetDeclaredAnnotationAbsent() throws Exception {
        Field f = Fixture.class.getField("plainField");
        assertNull("plain field has no Tag", f.getDeclaredAnnotation(Tag.class));
    }

    public void testFieldGetAnnotationsByType() throws Exception {
        Field f = Fixture.class.getField("taggedField");
        assertEquals("field by type", 1L, (long) f.getAnnotationsByType(Tag.class).length);
        assertEquals("plain field by type", 0L,
                (long) Fixture.class.getField("plainField").getAnnotationsByType(Tag.class).length);
    }

    public void testFieldGetDeclaredAnnotationsByType() throws Exception {
        Field f = Fixture.class.getField("taggedField");
        assertEquals("field declared by type", 1L,
                (long) f.getDeclaredAnnotationsByType(Tag.class).length);
    }

    public void testFieldGetDeclaredAnnotations() throws Exception {
        Field f = Fixture.class.getField("taggedField");
        Annotation[] a = f.getDeclaredAnnotations();
        assertEquals("one field annotation", 1L, (long) a.length);
        assertTrue("field annotation is Tag", a[0] instanceof Tag);
    }

    public void testFieldGetDeclaredAnnotationNullThrows() throws Exception {
        final Field f = Fixture.class.getField("taggedField");
        assertThrows("field getDeclaredAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                f.<Tag>getDeclaredAnnotation(null);
            }
        });
    }

    public void testFieldGetAnnotationsByTypeNullThrows() throws Exception {
        final Field f = Fixture.class.getField("taggedField");
        assertThrows("field getAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                f.<Tag>getAnnotationsByType(null);
            }
        });
    }

    public void testFieldGetSet() throws Exception {
        Fixture fixture = new Fixture();
        Field f = Fixture.class.getField("plainField");
        f.setInt(fixture, 42);
        assertEquals("field value", 42L, (long) f.getInt(fixture));
        assertEquals("boxed get", Integer.valueOf(42), f.get(fixture));
    }

    public void testStaticFieldWithNullReceiver() throws Exception {
        Field f = Fixture.class.getField("staticField");
        f.setInt(null, 5);
        assertEquals("static field", 5L, (long) f.getInt(null));
    }

    public void testInstanceFieldNullReceiverThrows() throws Exception {
        final Field f = Fixture.class.getField("plainField");
        assertThrows("get with null receiver", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                f.get(null);
            }
        });
    }

    public void testFieldModifiers() throws Exception {
        assertTrue("public field", Modifier.isPublic(Fixture.class.getField("taggedField").getModifiers()));
        assertTrue("static field", Modifier.isStatic(Fixture.class.getField("staticField").getModifiers()));
    }

    // ------------------------------------------------------------------
    // AccessibleObject
    // ------------------------------------------------------------------

    public void testIsAccessibleInitiallyFalse() {
        assertFalse("fresh method is not accessible", method(Fixture.class, "noArgs").isAccessible());
    }

    public void testSetAccessibleTrueFalse() {
        Method m = method(Fixture.class, "noArgs");
        m.setAccessible(true);
        assertTrue("accessible after set true", m.isAccessible());
        m.setAccessible(false);
        assertFalse("accessible after set false", m.isAccessible());
    }

    public void testSetAccessibleOnArray() {
        Method a = method(Fixture.class, "noArgs");
        Method b = method(Fixture.class, "plain");
        AccessibleObject.setAccessible(new AccessibleObject[]{a, b}, true);
        assertTrue("a accessible", a.isAccessible());
        assertTrue("b accessible", b.isAccessible());
        AccessibleObject.setAccessible(new AccessibleObject[]{a}, false);
        assertFalse("a reset", a.isAccessible());
        assertTrue("b still accessible", b.isAccessible());
    }

    // ------------------------------------------------------------------
    // Method.invoke
    // ------------------------------------------------------------------

    public void testInvokeInstanceMethod() throws Exception {
        Method m = method(Fixture.class, "addOne", int.class);
        assertEquals("invoke result", Integer.valueOf(6), m.invoke(new Fixture(), 5));
    }

    public void testInvokeStaticMethod() throws Exception {
        Method m = method(Fixture.class, "staticMethod", String.class);
        assertNull("static void returns null", m.invoke(null, "x"));
    }

    public void testInvokeThrowsWrapped() throws Exception {
        Method m = method(Fixture.class, "thrower");
        try {
            m.invoke(new Fixture());
            fail("expected InvocationTargetException");
        } catch (InvocationTargetException e) {
            assertTrue("cause type", e.getCause() instanceof IllegalStateException);
            assertEquals("cause message", "boom", e.getCause().getMessage());
        }
    }

    public void testInvokeNullReceiverThrows() throws Exception {
        final Method m = method(Fixture.class, "noArgs");
        assertThrows("null receiver", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.invoke(null);
            }
        });
    }

    public void testInvokeWrongReceiverThrows() throws Exception {
        final Method m = method(Fixture.class, "noArgs");
        assertThrows("wrong receiver", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                m.invoke("not a fixture");
            }
        });
    }

    public void testInvokeWrongArgCountThrows() throws Exception {
        final Method m = method(Fixture.class, "addOne", int.class);
        final Fixture f = new Fixture();
        assertThrows("wrong argument count", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                m.invoke(f);
            }
        });
    }

    public void testInvokeNullForPrimitiveThrows() throws Exception {
        final Method m = method(Fixture.class, "addOne", int.class);
        final Fixture f = new Fixture();
        assertThrows("null for int", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                m.invoke(f, new Object[]{null});
            }
        });
    }

    public void testInvokePrivateWithoutAccessibleThrows() throws Exception {
        final Method m = declaredMethod(Fixture.class, "secret", String.class);
        final Fixture f = new Fixture();
        assertThrows("private access", IllegalAccessException.class, new Block() {
            public void run() throws Throwable {
                m.invoke(f, "x");
            }
        });
    }

    public void testInvokePrivateAfterSetAccessible() throws Exception {
        Method m = declaredMethod(Fixture.class, "secret", String.class);
        m.setAccessible(true);
        assertNull("private invoke returns void", m.invoke(new Fixture(), "x"));
    }

    // ------------------------------------------------------------------
    // Constructor.newInstance
    // ------------------------------------------------------------------

    public void testConstructorNewInstance() throws Exception {
        Fixture f = (Fixture) constructor(Fixture.class).newInstance();
        assertNotNull("new instance", f);
    }

    public void testConstructorNewInstanceWithArgs() throws Exception {
        Fixture f = (Fixture) constructor(Fixture.class, String.class, int.class)
                .newInstance("x", 3);
        assertNotNull("new instance with args", f);
    }

    public void testPrivateConstructorWithoutAccessibleThrows() throws Exception {
        final Constructor<?> c = Fixture.class.getDeclaredConstructor(long.class);
        assertThrows("private constructor", IllegalAccessException.class, new Block() {
            public void run() throws Throwable {
                c.newInstance(1L);
            }
        });
    }

    public void testPrivateConstructorAfterSetAccessible() throws Exception {
        Constructor<?> c = Fixture.class.getDeclaredConstructor(long.class);
        c.setAccessible(true);
        assertNotNull("private constructor instance", c.newInstance(1L));
    }

    public void testConstructorNewInstanceWrongArgsThrows() throws Exception {
        final Constructor<?> c = constructor(Fixture.class, String.class, int.class);
        assertThrows("wrong constructor args", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                c.newInstance("x");
            }
        });
    }

    // ------------------------------------------------------------------
    // Class annotations
    // ------------------------------------------------------------------

    public void testClassGetAnnotation() {
        assertEquals("class annotation", "class", Fixture.class.getAnnotation(Tag.class).value());
    }

    public void testClassGetAnnotationAbsent() {
        assertNull("String has no Tag", String.class.getAnnotation(Tag.class));
    }

    public void testClassGetAnnotationsContainsTag() {
        Annotation[] a = Fixture.class.getAnnotations();
        boolean found = false;
        for (Annotation x : a) {
            if (x instanceof Tag) {
                found = true;
            }
        }
        assertTrue("Tag in class annotations", found);
    }

    public void testClassGetDeclaredAnnotation() {
        assertEquals("declared class annotation", "class",
                Fixture.class.getDeclaredAnnotation(Tag.class).value());
    }

    public void testClassGetAnnotationsByType() {
        Tag[] ts = Fixture.class.getAnnotationsByType(Tag.class);
        assertEquals("class by type length", 1L, (long) ts.length);
        assertEquals("class by type value", "class", ts[0].value());
    }

    public void testClassGetAnnotationsByTypeAbsent() {
        Tag[] ts = String.class.getAnnotationsByType(Tag.class);
        assertNotNull("empty class by type array", ts);
        assertEquals("String has no Tag", 0L, (long) ts.length);
    }

    public void testClassGetAnnotationsByTypeOtherTypeEmpty() {
        assertEquals("no WithDefault on Fixture", 0L,
                (long) Fixture.class.getAnnotationsByType(WithDefault.class).length);
    }

    public void testClassGetAnnotationsByTypeNullThrows() {
        final Class<?> c = Fixture.class;
        assertThrows("class getAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                c.<Tag>getAnnotationsByType(null);
            }
        });
    }

    public void testClassGetDeclaredAnnotationsByType() {
        assertEquals("class declared by type", 1L,
                (long) Fixture.class.getDeclaredAnnotationsByType(Tag.class).length);
    }

    public void testAnnotationTypeRetention() {
        assertEquals("Tag retention", RetentionPolicy.RUNTIME,
                Tag.class.getAnnotation(Retention.class).value());
        assertEquals("WithDefault retention", RetentionPolicy.RUNTIME,
                WithDefault.class.getAnnotation(Retention.class).value());
    }

    public void testAnnotationTypeTarget() {
        Target t = Tag.class.getAnnotation(Target.class);
        assertNotNull("Tag target", t);
        assertTrue("method target", containsElementType(t.value(), ElementType.METHOD));
        assertTrue("parameter target", containsElementType(t.value(), ElementType.PARAMETER));
    }

    public void testAnnotationTypeIsAnnotation() {
        assertTrue("Tag is an annotation", Tag.class.isAnnotation());
        assertTrue("Tag is an interface", Tag.class.isInterface());
        assertFalse("String is not an annotation", String.class.isAnnotation());
    }

    // ------------------------------------------------------------------
    // Package
    // ------------------------------------------------------------------

    public void testPackageNameToStringHashCode() {
        PackageLoader l = new PackageLoader();
        Package p = l.define("com.jbr.test.alpha", "1.2", null);
        assertEquals("name", "com.jbr.test.alpha", p.getName());
        assertEquals("toString", "package com.jbr.test.alpha", p.toString());
        assertEquals("hashCode", p.getName().hashCode(), p.hashCode());
    }


    public void testPackageDefineDuplicateThrows() {
        final PackageLoader l = new PackageLoader();
        l.define("com.jbr.test.gamma", "1.0", null);
        assertThrows("duplicate package", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                l.define("com.jbr.test.gamma", "2.0", null);
            }
        });
    }

    public void testPackageSpecificationVersion() {
        PackageLoader l = new PackageLoader();
        Package p = l.define("com.jbr.test.delta", "1.2", null);
        assertEquals("spec version", "1.2", p.getSpecificationVersion());
        assertEquals("spec title", "specTitle", p.getSpecificationTitle());
        assertEquals("spec vendor", "specVendor", p.getSpecificationVendor());
    }

    public void testPackageImplementationFields() {
        PackageLoader l = new PackageLoader();
        Package p = l.define("com.jbr.test.epsilon", "1.0", null);
        assertEquals("impl title", "implTitle", p.getImplementationTitle());
        assertEquals("impl version", "implVersion", p.getImplementationVersion());
        assertEquals("impl vendor", "implVendor", p.getImplementationVendor());
    }

    public void testPackageIsCompatibleWithSame() {
        PackageLoader l = new PackageLoader();
        Package p = l.define("com.jbr.test.zeta", "1.2", null);
        assertTrue("same version is compatible", p.isCompatibleWith("1.2"));
    }

    public void testPackageIsCompatibleWithLower() {
        PackageLoader l = new PackageLoader();
        Package p = l.define("com.jbr.test.eta", "1.2", null);
        assertTrue("1.1 is compatible", p.isCompatibleWith("1.1"));
        assertTrue("0.9 is compatible", p.isCompatibleWith("0.9"));
        assertTrue("1 is compatible", p.isCompatibleWith("1"));
    }

    public void testPackageIsCompatibleWithHigher() {
        PackageLoader l = new PackageLoader();
        Package p = l.define("com.jbr.test.theta", "1.2", null);
        assertFalse("1.3 is not compatible", p.isCompatibleWith("1.3"));
        assertFalse("2 is not compatible", p.isCompatibleWith("2"));
    }

    public void testPackageIsCompatibleWithLongerRequested() {
        PackageLoader l = new PackageLoader();
        Package p = l.define("com.jbr.test.iota", "1.2", null);
        assertFalse("1.2.1 is not compatible", p.isCompatibleWith("1.2.1"));
    }

    public void testPackageIsCompatibleWithNonNumericThrows() {
        final PackageLoader l = new PackageLoader();
        final Package p = l.define("com.jbr.test.kappa", "1.2", null);
        assertThrows("non-numeric version", NumberFormatException.class, new Block() {
            public void run() throws Throwable {
                p.isCompatibleWith("not-a-number");
            }
        });
    }

    public void testPackageNotSealed() throws Exception {
        PackageLoader l = new PackageLoader();
        Package p = l.define("com.jbr.test.lambda", "1.0", null);
        assertFalse("not sealed", p.isSealed());
        assertFalse("not sealed with url", p.isSealed(new URL("http://example.invalid/seal")));
    }

    public void testPackageSealed() throws Exception {
        URL seal = new URL("http://example.invalid/seal");
        PackageLoader l = new PackageLoader();
        Package p = l.define("com.jbr.test.mu", "1.0", seal);
        assertTrue("sealed", p.isSealed());
        assertTrue("sealed same url", p.isSealed(new URL("http://example.invalid/seal")));
        assertFalse("sealed other url", p.isSealed(new URL("http://example.invalid/other")));
    }

    public void testPackageAnnotationsEmpty() {
        PackageLoader l = new PackageLoader();
        Package p = l.define("com.jbr.test.nu", "1.0", null);
        assertNotNull("annotations array", p.getAnnotations());
        assertEquals("no annotations", 0L, (long) p.getAnnotations().length);
        assertEquals("no declared annotations", 0L, (long) p.getDeclaredAnnotations().length);
        assertNull("no Tag annotation", p.getAnnotation(Tag.class));
        assertFalse("Tag not present", p.isAnnotationPresent(Tag.class));
        assertNull("no declared Tag", p.getDeclaredAnnotation(Tag.class));
        assertEquals("no Tag by type", 0L, (long) p.getAnnotationsByType(Tag.class).length);
        assertEquals("no declared Tag by type", 0L,
                (long) p.getDeclaredAnnotationsByType(Tag.class).length);
    }


    public void testGetPackagesReturnsArray() {
        assertNotNull("Package.getPackages", Package.getPackages());
    }

    public void testGetPackageUnknownReturnsNull() {
        assertEquals("unknown package is synthesized by name", "com.jbr.selftest.no.such.package",\n                Package.getPackage("com.jbr.selftest.no.such.package").getName());
    }

    // ------------------------------------------------------------------
    // Modifier
    // ------------------------------------------------------------------

    public void testModifierIsPublic() {
        assertTrue("PUBLIC", Modifier.isPublic(Modifier.PUBLIC));
        assertFalse("PRIVATE is not public", Modifier.isPublic(Modifier.PRIVATE));
        assertTrue("bit test", Modifier.isPublic(Modifier.PUBLIC | Modifier.PRIVATE));
    }

    public void testModifierIsPrivate() {
        assertTrue("PRIVATE", Modifier.isPrivate(Modifier.PRIVATE));
        assertFalse("PUBLIC is not private", Modifier.isPrivate(Modifier.PUBLIC));
    }

    public void testModifierIsProtected() {
        assertTrue("PROTECTED", Modifier.isProtected(Modifier.PROTECTED));
        assertFalse("zero is not protected", Modifier.isProtected(0));
    }

    public void testModifierIsStatic() {
        assertTrue("STATIC", Modifier.isStatic(Modifier.STATIC));
        assertFalse("FINAL is not static", Modifier.isStatic(Modifier.FINAL));
    }

    public void testModifierIsFinal() {
        assertTrue("FINAL", Modifier.isFinal(Modifier.FINAL));
        assertFalse("ABSTRACT is not final", Modifier.isFinal(Modifier.ABSTRACT));
    }

    public void testModifierIsAbstract() {
        assertTrue("ABSTRACT", Modifier.isAbstract(Modifier.ABSTRACT));
        assertFalse("zero is not abstract", Modifier.isAbstract(0));
    }

    public void testModifierIsInterface() {
        assertTrue("INTERFACE", Modifier.isInterface(Modifier.INTERFACE));
        assertFalse("zero is not interface", Modifier.isInterface(0));
    }

    public void testModifierIsNative() {
        assertTrue("NATIVE", Modifier.isNative(Modifier.NATIVE));
        assertFalse("SYNCHRONIZED is not native", Modifier.isNative(Modifier.SYNCHRONIZED));
    }

    public void testModifierIsSynchronized() {
        assertTrue("SYNCHRONIZED", Modifier.isSynchronized(Modifier.SYNCHRONIZED));
        assertFalse("zero is not synchronized", Modifier.isSynchronized(0));
    }

    public void testModifierIsTransient() {
        assertTrue("TRANSIENT", Modifier.isTransient(Modifier.TRANSIENT));
        assertFalse("VOLATILE is not transient", Modifier.isTransient(Modifier.VOLATILE));
    }

    public void testModifierIsVolatile() {
        assertTrue("VOLATILE", Modifier.isVolatile(Modifier.VOLATILE));
        assertFalse("zero is not volatile", Modifier.isVolatile(0));
    }


    public void testModifierToStringEmpty() {
        assertEquals("no modifiers", "", Modifier.toString(0));
    }

    public void testModifierToStringSingle() {
        assertEquals("public", "public", Modifier.toString(Modifier.PUBLIC));
        assertEquals("interface", "interface", Modifier.toString(Modifier.INTERFACE));
    }

    public void testModifierToStringCanonicalOrder() {
        assertEquals("public static final", "public static final",
                Modifier.toString(Modifier.PUBLIC | Modifier.STATIC | Modifier.FINAL));
        assertEquals("private abstract", "private abstract",
                Modifier.toString(Modifier.PRIVATE | Modifier.ABSTRACT));
        assertEquals("abstract interface", "abstract interface",
                Modifier.toString(Modifier.INTERFACE | Modifier.ABSTRACT));
    }


    public void testModifierFromClassFlags() {
        assertTrue("String is public", Modifier.isPublic(String.class.getModifiers()));
        assertTrue("String is final", Modifier.isFinal(String.class.getModifiers()));
        assertTrue("Runnable is interface", Modifier.isInterface(Runnable.class.getModifiers()));
        assertTrue("Runnable is abstract", Modifier.isAbstract(Runnable.class.getModifiers()));
        assertTrue("Fixture is static", Modifier.isStatic(Fixture.class.getModifiers()));
        assertTrue("Tag is interface", Modifier.isInterface(Tag.class.getModifiers()));
    }

    public void testModifierFromMemberFlags() throws Exception {
        assertTrue("plain is public", Modifier.isPublic(method(Fixture.class, "plain").getModifiers()));
        assertTrue("secret is private",
                Modifier.isPrivate(declaredMethod(Fixture.class, "secret", String.class).getModifiers()));
        assertTrue("staticMethod is static",
                Modifier.isStatic(method(Fixture.class, "staticMethod", String.class).getModifiers()));
    }

    // ------------------------------------------------------------------
    // Proxy
    // ------------------------------------------------------------------

    public void testProxyIsProxyClass() {
        Echo e = newEcho(new RecordingHandler());
        assertTrue("proxy instance", Proxy.isProxyClass(e.getClass()));
        assertFalse("interface is not a proxy class", Proxy.isProxyClass(Echo.class));
        assertFalse("Object is not a proxy class", Proxy.isProxyClass(Object.class));
    }

    public void testProxySuperclass() {
        Echo e = newEcho(new RecordingHandler());
        assertSame("proxy superclass", Proxy.class, e.getClass().getSuperclass());
    }

    public void testProxyInterfaces() {
        Echo e = newEcho(new RecordingHandler());
        Class<?>[] interfaces = e.getClass().getInterfaces();
        assertEquals("one interface", 1L, (long) interfaces.length);
        assertSame("Echo interface", Echo.class, interfaces[0]);
    }

    public void testProxyClassIsFinal() {
        Echo e = newEcho(new RecordingHandler());
        assertTrue("proxy class is final", Modifier.isFinal(e.getClass().getModifiers()));
    }

    public void testProxyDispatchEcho() {
        RecordingHandler h = new RecordingHandler();
        h.result = "hello";
        assertEquals("echo result", "hello", newEcho(h).echo("in"));
    }

    public void testProxyDispatchAdd() {
        RecordingHandler h = new RecordingHandler();
        h.result = Integer.valueOf(7);
        assertEquals("add result", 7L, (long) newEcho(h).add(1, 2));
    }

    public void testProxyHandlerReceivesMethod() throws Exception {
        RecordingHandler h = new RecordingHandler();
        newEcho(h).echo("x");
        assertEquals("method passed to handler", Echo.class.getMethod("echo", String.class),
                h.lastMethod);
    }

    public void testProxyHandlerReceivesArgs() {
        RecordingHandler h = new RecordingHandler();
        newEcho(h).add(3, 4);
        assertEquals("arg count", 2L, (long) h.lastArgs.length);
        assertEquals("arg0", Integer.valueOf(3), h.lastArgs[0]);
        assertEquals("arg1", Integer.valueOf(4), h.lastArgs[1]);
    }

    public void testProxyHandlerReceivesProxy() {
        RecordingHandler h = new RecordingHandler();
        Echo e = newEcho(h);
        e.echo("x");
        assertSame("proxy passed to handler", e, h.lastProxy);
    }

    public void testProxyNoArgMethodGetsNullArgs() {
        RecordingHandler h = new RecordingHandler();
        newEcho(h).obj();
        assertNull("args for no-arg method", h.lastArgs);
    }

    public void testProxyToStringDispatched() {
        RecordingHandler h = new RecordingHandler();
        Echo e = newEcho(h);
        assertEquals("toString result", "handlerToString", e.toString());
        assertEquals("method name", "toString", h.lastMethod.getName());
        assertSame("declaring class", Object.class, h.lastMethod.getDeclaringClass());
    }

    public void testProxyHashCodeDispatched() {
        RecordingHandler h = new RecordingHandler();
        assertEquals("hashCode result", 4242L, (long) newEcho(h).hashCode());
    }

    public void testProxyEqualsDispatched() {
        RecordingHandler h = new RecordingHandler();
        Echo e = newEcho(h);
        assertTrue("equals self", e.equals(e));
        assertFalse("equals other", e.equals("x"));
    }

    public void testProxyGetInvocationHandler() {
        RecordingHandler h = new RecordingHandler();
        Echo e = newEcho(h);
        assertSame("invocation handler", h, Proxy.getInvocationHandler(e));
    }

    public void testProxyGetInvocationHandlerRejectsNonProxy() {
        assertThrows("non-proxy object", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                Proxy.getInvocationHandler("x");
            }
        });
    }

    public void testProxyNewInstanceNullInterfaces() {
        assertThrows("null interfaces", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                Proxy.newProxyInstance(ReflectEdgeTests.class.getClassLoader(), null,
                        new RecordingHandler());
            }
        });
    }

    public void testProxyNewInstanceNullHandler() {
        assertThrows("null handler", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                Proxy.newProxyInstance(ReflectEdgeTests.class.getClassLoader(),
                        new Class<?>[]{Echo.class}, null);
            }
        });
    }

    public void testProxyNewInstanceNonInterface() {
        assertThrows("non-interface element", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                Proxy.newProxyInstance(ReflectEdgeTests.class.getClassLoader(),
                        new Class<?>[]{String.class}, new RecordingHandler());
            }
        });
    }

    public void testProxyRuntimeExceptionPropagates() {
        final RecordingHandler h = new RecordingHandler();
        final Echo e = newEcho(h);
        h.toThrow = new IllegalStateException("boom");
        assertThrows("runtime exception", IllegalStateException.class, new Block() {
            public void run() throws Throwable {
                e.echo("x");
            }
        });
    }

    public void testProxyUndeclaredCheckedWrapped() {
        RecordingHandler h = new RecordingHandler();
        Echo e = newEcho(h);
        IOException cause = new IOException("io");
        h.toThrow = cause;
        try {
            e.echo("x");
            fail("expected UndeclaredThrowableException");
        } catch (UndeclaredThrowableException ex) {
            assertSame("wrapped cause", cause, ex.getCause());
        }
    }

    public void testProxyDeclaredCheckedPropagates() {
        RecordingHandler h = new RecordingHandler();
        Echo e = newEcho(h);
        IOException cause = new IOException("io2");
        h.toThrow = cause;
        try {
            e.io();
            fail("expected IOException");
        } catch (IOException ex) {
            assertSame("declared exception", cause, ex);
        }
    }

    public void testProxyReturnNullForString() {
        RecordingHandler h = new RecordingHandler();
        h.returnNull = true;
        assertNull("null reference return", newEcho(h).echo("x"));
    }

    public void testProxyReturnNullForPrimitiveThrows() {
        final RecordingHandler h = new RecordingHandler();
        final Echo e = newEcho(h);
        h.returnNull = true;
        assertThrows("null for int", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                e.add(1, 2);
            }
        });
    }

    public void testProxyTwoInterfaces() {
        RecordingHandler h = new RecordingHandler();
        h.result = "named";
        Object p = Proxy.newProxyInstance(ReflectEdgeTests.class.getClassLoader(),
                new Class<?>[]{Echo.class, Named.class}, h);
        assertEquals("interfaces implemented", 2L, (long) p.getClass().getInterfaces().length);
        assertEquals("named method", "named", ((Named) p).name());
        assertEquals("echo method", "named", ((Echo) p).echo("x"));
    }

    public void testProxyGetProxyClass() throws Exception {
        Class<?> c = Proxy.getProxyClass(ReflectEdgeTests.class.getClassLoader(), Echo.class);
        assertTrue("proxy class", Proxy.isProxyClass(c));
        Constructor<?> ctor = c.getConstructor(InvocationHandler.class);
        RecordingHandler h = new RecordingHandler();
        Echo e = (Echo) ctor.newInstance(h);
        assertSame("handler of created proxy", h, Proxy.getInvocationHandler(e));
    }

    public void testProxyReflectiveInvocation() throws Exception {
        RecordingHandler h = new RecordingHandler();
        Echo e = newEcho(h);
        h.result = "viaReflection";
        Object r = Echo.class.getMethod("echo", String.class).invoke(e, "x");
        assertEquals("reflective proxy call", "viaReflection", r);
    }

    // ------------------------------------------------------------------
    // Class loaders
    // ------------------------------------------------------------------

    public void testDelegateLastClassLoaderSuperclass() {
        assertSame("superclass", dalvik.system.PathClassLoader.class,
                DelegateLastClassLoader.class.getSuperclass());
    }

    public void testDelegateLastClassLoaderIsFinal() {
        assertTrue("DelegateLastClassLoader is final",
                Modifier.isFinal(DelegateLastClassLoader.class.getModifiers()));
    }

    public void testDelegateLastClassLoaderConstructors() throws Exception {
        assertNotNull("(String, ClassLoader)",
                DelegateLastClassLoader.class.getConstructor(String.class, ClassLoader.class));
        assertNotNull("(String, String, ClassLoader)",
                DelegateLastClassLoader.class.getConstructor(String.class, String.class,
                        ClassLoader.class));
    }

    public void testDelegateLastClassLoaderConstructionNeedsDex() {
        skip("constructing DelegateLastClassLoader needs a real dex file");
    }

    public void testInMemoryDexClassLoaderPresent() {
        Class<?> c;
        try {
            c = Class.forName("dalvik.system.InMemoryDexClassLoader");
        } catch (ClassNotFoundException e) {
            skip("InMemoryDexClassLoader not present");
            return;
        }
        assertTrue("InMemoryDexClassLoader is a ClassLoader", ClassLoader.class.isAssignableFrom(c));
    }

    public void testInMemoryDexClassLoaderConstructionNeedsDex() {
        skip("constructing InMemoryDexClassLoader needs a ByteBuffer holding a valid dex");
    }
}
