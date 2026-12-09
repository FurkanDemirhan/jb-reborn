package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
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
 * Self-tests for java.lang.reflect (Parameter, Executable, AccessibleObject annotation
 * lookups, Modifier, Proxy) and java.lang.Package. Expected values are the Android 10 /
 * Java 8 documented behaviour of the public API.
 */
public class ReflectTests {

    // ---------------------------------------------------------------- fixtures

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ ElementType.METHOD, ElementType.FIELD, ElementType.CONSTRUCTOR,
            ElementType.PARAMETER, ElementType.TYPE, ElementType.PACKAGE })
    public @interface TestAnno {
        String value() default "default";

        int number() default 7;
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    @Inherited
    public @interface InheritedAnno {
    }

    @TestAnno("field")
    public static int annotatedField;

    public static String plainField;

    @TestAnno("type")
    public static class AnnotatedClass {
    }

    public static class PlainClass {
    }

    public static class SubClass extends AnnotatedClass {
    }

    @InheritedAnno
    public static class InheritedBase {
    }

    public static class InheritedSub extends InheritedBase {
    }

    private long longValue;

    public ReflectTests() {
    }

    @TestAnno("ctor")
    public ReflectTests(@TestAnno("ctorParam") long value) {
        this.longValue = value;
    }

    public ReflectTests(int a, String b) {
    }

    @TestAnno(value = "method", number = 3)
    public void annotatedMethod(@TestAnno("methodParam") String s) {
    }

    public static void noParams() {
    }

    public static void mix(int i, String s, int[] arr, Object o) {
    }

    public static void varargs(String first, String... rest) {
    }

    public static <T> T identity(T value) {
        return value;
    }

    public static void listParam(List<String> list) {
    }

    public static void throwing() throws IOException, InterruptedException {
    }

    private static void privateHelper(int x) {
    }

    public interface Greeter {
        String greet(String name);

        int add(int a, int b);
    }

    public interface Named {
        String name();
    }

    public static class RecordingHandler implements InvocationHandler {
        Object proxySeen;
        Method methodSeen;
        Object[] argsSeen;

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            proxySeen = proxy;
            methodSeen = method;
            argsSeen = args;
            String name = method.getName();
            if (name.equals("greet")) {
                return "hello " + args[0];
            }
            if (name.equals("add")) {
                return ((Integer) args[0]) + ((Integer) args[1]);
            }
            if (name.equals("name")) {
                return "named";
            }
            if (name.equals("toString")) {
                return "proxy-toString";
            }
            if (name.equals("hashCode")) {
                return 42;
            }
            if (name.equals("equals")) {
                return proxy == args[0];
            }
            return null;
        }
    }

    // ----------------------------------------------------------------- helpers

    private static Method method(String name, Class<?>... parameterTypes) {
        try {
            return ReflectTests.class.getDeclaredMethod(name, parameterTypes);
        } catch (NoSuchMethodException e) {
            throw new AssertionError(e);
        }
    }

    private static Constructor<ReflectTests> constructor(Class<?>... parameterTypes) {
        try {
            return ReflectTests.class.getDeclaredConstructor(parameterTypes);
        } catch (NoSuchMethodException e) {
            throw new AssertionError(e);
        }
    }

    private static Field field(String name) {
        try {
            return ReflectTests.class.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            throw new AssertionError(e);
        }
    }

    private static ClassLoader loader() {
        return ReflectTests.class.getClassLoader();
    }

    private static Object proxy(InvocationHandler handler, Class<?>... interfaces) {
        return Proxy.newProxyInstance(loader(), interfaces, handler);
    }

    private static Package testPackage() {
        return ReflectTests.class.getPackage();
    }

    // ------------------------------------------------------- Parameter: basics

    public void testParameterCountMatchesTypesForAllMethods() {
        for (Method m : ReflectTests.class.getDeclaredMethods()) {
            assertEquals(m.getName() + " parameterCount", m.getParameterTypes().length, m.getParameterCount());
            assertEquals(m.getName() + " parameters length", m.getParameterTypes().length, m.getParameters().length);
        }
    }

    public void testParameterCountMatchesTypesForAllConstructors() {
        for (Constructor<?> c : ReflectTests.class.getDeclaredConstructors()) {
            assertEquals(c.getName() + " parameterCount", c.getParameterTypes().length, c.getParameterCount());
            assertEquals(c.getName() + " parameters length", c.getParameterTypes().length, c.getParameters().length);
        }
    }

    public void testParameterTypesMatchExecutableForAllMethods() {
        for (Method m : ReflectTests.class.getDeclaredMethods()) {
            Class<?>[] types = m.getParameterTypes();
            Parameter[] parameters = m.getParameters();
            for (int i = 0; i < types.length; i++) {
                assertSame(m.getName() + " parameter " + i + " type", types[i], parameters[i].getType());
                assertSame(m.getName() + " parameter " + i + " executable", m, parameters[i].getDeclaringExecutable());
            }
        }
    }

    public void testParameterTypesMatchExecutableForAllConstructors() {
        for (Constructor<?> c : ReflectTests.class.getDeclaredConstructors()) {
            Class<?>[] types = c.getParameterTypes();
            Parameter[] parameters = c.getParameters();
            for (int i = 0; i < types.length; i++) {
                assertSame(c.getName() + " parameter " + i + " type", types[i], parameters[i].getType());
                assertSame(c.getName() + " parameter " + i + " executable", c, parameters[i].getDeclaringExecutable());
            }
        }
    }

    public void testParameterNamesAreArgN() {
        Parameter[] p = method("mix", int.class, String.class, int[].class, Object.class).getParameters();
        assertEquals("parameter 0 name", "arg0", p[0].getName());
        assertEquals("parameter 1 name", "arg1", p[1].getName());
        assertEquals("parameter 2 name", "arg2", p[2].getName());
        assertEquals("parameter 3 name", "arg3", p[3].getName());
    }

    public void testParameterIsNamePresentFalse() {
        for (Parameter p : method("mix", int.class, String.class, int[].class, Object.class).getParameters()) {
            assertFalse("isNamePresent", p.isNamePresent());
        }
    }

    public void testParameterModifiersAreZero() {
        for (Parameter p : method("mix", int.class, String.class, int[].class, Object.class).getParameters()) {
            assertEquals("parameter modifiers", 0, p.getModifiers());
        }
    }

    public void testParameterIsImplicitFalse() {
        for (Parameter p : method("mix", int.class, String.class, int[].class, Object.class).getParameters()) {
            assertFalse("isImplicit", p.isImplicit());
        }
    }

    public void testParameterIsSyntheticFalse() {
        for (Parameter p : method("mix", int.class, String.class, int[].class, Object.class).getParameters()) {
            assertFalse("isSynthetic", p.isSynthetic());
        }
    }

    public void testParameterGetDeclaringExecutable() {
        Method m = method("mix", int.class, String.class, int[].class, Object.class);
        for (Parameter p : m.getParameters()) {
            assertSame("declaring executable", m, p.getDeclaringExecutable());
        }
    }

    public void testParameterGetTypePrimitive() {
        Parameter p = method("mix", int.class, String.class, int[].class, Object.class).getParameters()[0];
        assertSame("int parameter type", int.class, p.getType());
    }

    public void testParameterGetTypeString() {
        Parameter p = method("mix", int.class, String.class, int[].class, Object.class).getParameters()[1];
        assertSame("String parameter type", String.class, p.getType());
    }

    public void testParameterGetTypeArray() {
        Parameter p = method("mix", int.class, String.class, int[].class, Object.class).getParameters()[2];
        assertSame("int[] parameter type", int[].class, p.getType());
    }

    public void testParameterGetTypeObject() {
        Parameter p = method("mix", int.class, String.class, int[].class, Object.class).getParameters()[3];
        assertSame("Object parameter type", Object.class, p.getType());
    }

    public void testParameterizedTypeEqualsTypeWhenNotGeneric() {
        Parameter[] p = method("mix", int.class, String.class, int[].class, Object.class).getParameters();
        for (int i = 0; i < p.length; i++) {
            assertEquals("parameterized type " + i, p[i].getType(), p[i].getParameterizedType());
        }
    }

    public void testParameterizedTypeForTypeVariable() {
        Parameter p = method("identity", Object.class).getParameters()[0];
        assertSame("erased type", Object.class, p.getType());
        Type t = p.getParameterizedType();
        assertTrue("parameterized type is TypeVariable", t instanceof TypeVariable);
        assertEquals("type variable name", "T", ((TypeVariable<?>) t).getName());
    }

    public void testParameterizedTypeForParameterizedType() {
        Parameter p = method("listParam", List.class).getParameters()[0];
        assertSame("erased list type", List.class, p.getType());
        Type t = p.getParameterizedType();
        assertTrue("parameterized type", t instanceof ParameterizedType);
        ParameterizedType pt = (ParameterizedType) t;
        assertSame("raw type", List.class, pt.getRawType());
        assertEquals("type argument count", 1, pt.getActualTypeArguments().length);
        assertSame("type argument", String.class, pt.getActualTypeArguments()[0]);
    }

    public void testParameterEqualsSameIndexAcrossCalls() {
        Method m = method("mix", int.class, String.class, int[].class, Object.class);
        Parameter a = m.getParameters()[1];
        Parameter b = m.getParameters()[1];
        assertEquals("equal parameters", a, b);
        assertEquals("equal hash codes", a.hashCode(), b.hashCode());
    }

    public void testParameterEqualsDifferentIndex() {
        Parameter[] p = method("mix", int.class, String.class, int[].class, Object.class).getParameters();
        assertFalse("different index not equal", p[0].equals(p[1]));
    }

    public void testParameterEqualsNull() {
        assertFalse("parameter not equal to null",
                method("mix", int.class, String.class, int[].class, Object.class).getParameters()[0].equals(null));
    }

    public void testParameterEqualsOtherObject() {
        assertFalse("parameter not equal to string",
                method("mix", int.class, String.class, int[].class, Object.class).getParameters()[0].equals("arg0"));
    }

    public void testParameterEqualsOtherExecutable() {
        Parameter a = method("mix", int.class, String.class, int[].class, Object.class).getParameters()[0];
        Parameter b = method("varargs", String.class, String[].class).getParameters()[0];
        assertFalse("parameters of different methods differ", a.equals(b));
    }

    public void testParameterHashCodeDiffersByIndex() {
        Parameter[] p = method("mix", int.class, String.class, int[].class, Object.class).getParameters();
        assertTrue("index is part of the hash code", p[0].hashCode() != p[1].hashCode());
    }

    public void testParameterToStringSimple() {
        Parameter p = method("mix", int.class, String.class, int[].class, Object.class).getParameters()[0];
        String s = p.toString();
        assertTrue("toString contains type", s.contains("int"));
        assertTrue("toString ends with name", s.endsWith("arg0"));
    }

    public void testParameterToStringVarArgs() {
        Parameter p = method("varargs", String.class, String[].class).getParameters()[1];
        String s = p.toString();
        assertTrue("varargs toString uses ...", s.contains("..."));
        assertTrue("varargs toString ends with name", s.endsWith("arg1"));
    }

    public void testParameterToStringUsesParameterizedType() {
        Parameter p = method("listParam", List.class).getParameters()[0];
        String s = p.toString();
        assertTrue("toString contains List", s.contains("List"));
        assertTrue("toString contains String", s.contains("String"));
        assertTrue("toString ends with name", s.endsWith("arg0"));
    }

    public void testMethodIsVarArgs() {
        assertTrue("varargs method", method("varargs", String.class, String[].class).isVarArgs());
        assertFalse("normal method", method("mix", int.class, String.class, int[].class, Object.class).isVarArgs());
    }

    public void testParameterIsVarArgsLastOnly() {
        Parameter[] p = method("varargs", String.class, String[].class).getParameters();
        assertFalse("first parameter is not varargs", p[0].isVarArgs());
        assertTrue("last parameter is varargs", p[1].isVarArgs());
    }

    public void testParameterIsVarArgsFalseForNonVarArgs() {
        for (Parameter p : method("mix", int.class, String.class, int[].class, Object.class).getParameters()) {
            assertFalse("not varargs", p.isVarArgs());
        }
    }

    public void testVarArgsParameterTypeIsArray() {
        Parameter p = method("varargs", String.class, String[].class).getParameters()[1];
        assertSame("varargs type is array", String[].class, p.getType());
    }

    // --------------------------------------------- Parameter: annotations API

    public void testParameterAnnotationPresent() {
        Parameter p = method("annotatedMethod", String.class).getParameters()[0];
        TestAnno a = p.getAnnotation(TestAnno.class);
        assertNotNull("parameter annotation", a);
        assertEquals("parameter annotation value", "methodParam", a.value());
    }

    public void testParameterAnnotationAbsentReturnsNull() {
        Parameter p = method("mix", int.class, String.class, int[].class, Object.class).getParameters()[0];
        assertNull("no TestAnno", p.getAnnotation(TestAnno.class));
        assertNull("no Deprecated", p.getAnnotation(Deprecated.class));
    }

    public void testParameterAnnotationNullTypeThrows() {
        final Parameter p = method("mix", int.class, String.class, int[].class, Object.class).getParameters()[0];
        assertThrows("getAnnotation(null)", NullPointerException.class, () -> p.getAnnotation(null));
    }

    public void testParameterIsAnnotationPresent() {
        Parameter p = method("annotatedMethod", String.class).getParameters()[0];
        assertTrue("TestAnno present", p.isAnnotationPresent(TestAnno.class));
        assertFalse("Deprecated absent", p.isAnnotationPresent(Deprecated.class));
    }

    public void testParameterIsAnnotationPresentNullThrows() {
        final Parameter p = method("mix", int.class, String.class, int[].class, Object.class).getParameters()[0];
        assertThrows("isAnnotationPresent(null)", NullPointerException.class,
                () -> p.isAnnotationPresent(null));
    }

    public void testParameterGetAnnotations() {
        Parameter p = method("annotatedMethod", String.class).getParameters()[0];
        Annotation[] a = p.getAnnotations();
        assertEquals("annotation count", 1, a.length);
        assertSame("annotation type", TestAnno.class, a[0].annotationType());
    }

    public void testParameterGetAnnotationsReturnsClone() {
        Parameter p = method("annotatedMethod", String.class).getParameters()[0];
        Annotation[] a = p.getAnnotations();
        Annotation[] b = p.getAnnotations();
        assertTrue("each call returns a new array", a != b);
    }

    public void testParameterGetDeclaredAnnotations() {
        Parameter p = method("annotatedMethod", String.class).getParameters()[0];
        assertEquals("declared annotation count", 1, p.getDeclaredAnnotations().length);
        assertTrue("declared annotations is a new array", p.getAnnotations() != p.getDeclaredAnnotations());
    }

    public void testParameterGetDeclaredAnnotation() {
        Parameter p = method("annotatedMethod", String.class).getParameters()[0];
        TestAnno a = p.getDeclaredAnnotation(TestAnno.class);
        assertNotNull("declared annotation", a);
        assertEquals("declared annotation value", "methodParam", a.value());
        assertNull("declared Deprecated absent", p.getDeclaredAnnotation(Deprecated.class));
    }

    public void testParameterGetAnnotationsByType() {
        Parameter p = method("annotatedMethod", String.class).getParameters()[0];
        TestAnno[] a = p.getAnnotationsByType(TestAnno.class);
        assertEquals("by type count", 1, a.length);
        assertEquals("by type value", "methodParam", a[0].value());
        assertSame("by type component", TestAnno.class, a.getClass().getComponentType());
    }

    public void testParameterGetAnnotationsByTypeAbsent() {
        Parameter p = method("mix", int.class, String.class, int[].class, Object.class).getParameters()[0];
        TestAnno[] a = p.getAnnotationsByType(TestAnno.class);
        assertNotNull("empty array not null", a);
        assertEquals("empty by type count", 0, a.length);
        assertSame("empty by type component", TestAnno.class, a.getClass().getComponentType());
    }

    public void testParameterGetDeclaredAnnotationsByType() {
        Parameter p = method("annotatedMethod", String.class).getParameters()[0];
        assertEquals("declared by type count", 1, p.getDeclaredAnnotationsByType(TestAnno.class).length);
        assertEquals("declared by type absent", 0, p.getDeclaredAnnotationsByType(Deprecated.class).length);
    }

    // ------------------------------------------------------ Executable: basics

    public void testMethodIsExecutable() {
        Executable e = method("mix", int.class, String.class, int[].class, Object.class);
        assertEquals("Executable parameter count", 4, e.getParameterCount());
        assertEquals("Executable parameters length", 4, e.getParameters().length);
        assertSame("Executable parameter type", int.class, e.getParameterTypes()[0]);
    }

    public void testExecutableGetParametersEmpty() {
        Executable e = method("noParams");
        assertEquals("no parameter count", 0, e.getParameterCount());
        assertEquals("no parameters length", 0, e.getParameters().length);
        assertEquals("no parameter types", 0, e.getParameterTypes().length);
    }

    public void testConstructorGetParameters() {
        Constructor<ReflectTests> c = constructor(long.class);
        assertEquals("constructor parameter count", 1, c.getParameterCount());
        Parameter p = c.getParameters()[0];
        assertSame("constructor parameter type", long.class, p.getType());
        assertSame("constructor parameter executable", c, p.getDeclaringExecutable());
        assertEquals("constructor parameter annotation", "ctorParam", p.getAnnotation(TestAnno.class).value());
    }

    public void testConstructorGetParametersEmpty() {
        assertEquals("no-arg constructor parameter count", 0, constructor().getParameterCount());
        assertEquals("no-arg constructor parameters", 0, constructor().getParameters().length);
    }

    public void testExecutableTypeParameters() {
        Method identity = method("identity", Object.class);
        TypeVariable<Method>[] tps = identity.getTypeParameters();
        assertEquals("identity type parameter count", 1, tps.length);
        assertEquals("identity type parameter name", "T", tps[0].getName());
        assertEquals("noParams type parameter count", 0, method("noParams").getTypeParameters().length);
    }

    public void testExecutableGenericParameterTypes() {
        Method identity = method("identity", Object.class);
        Type[] generic = identity.getGenericParameterTypes();
        assertEquals("generic parameter count", identity.getParameterCount(), generic.length);
        assertTrue("generic parameter is TypeVariable", generic[0] instanceof TypeVariable);
    }

    public void testExecutableExceptionTypes() {
        Method m = method("throwing");
        Class<?>[] ex = m.getExceptionTypes();
        assertEquals("exception type count", 2, ex.length);
        boolean io = false;
        boolean interrupted = false;
        for (Class<?> c : ex) {
            if (c == IOException.class) {
                io = true;
            }
            if (c == InterruptedException.class) {
                interrupted = true;
            }
        }
        assertTrue("IOException declared", io);
        assertTrue("InterruptedException declared", interrupted);
    }

    public void testExecutableNoExceptionTypes() {
        assertEquals("no exception types", 0, method("noParams").getExceptionTypes().length);
    }

    public void testExecutableGenericExceptionTypes() {
        assertEquals("generic exception types", 2, method("throwing").getGenericExceptionTypes().length);
    }

    // ------------------------------------------------ Method: annotations API

    public void testMethodGetAnnotation() {
        Method m = method("annotatedMethod", String.class);
        TestAnno a = m.getAnnotation(TestAnno.class);
        assertNotNull("method annotation", a);
        assertEquals("method annotation value", "method", a.value());
        assertEquals("method annotation number", 3, a.number());
        assertNull("no Deprecated", m.getAnnotation(Deprecated.class));
    }

    public void testMethodGetAnnotationNullThrows() {
        final Method m = method("annotatedMethod", String.class);
        assertThrows("getAnnotation(null)", NullPointerException.class, () -> m.getAnnotation(null));
    }

    public void testMethodIsAnnotationPresent() {
        Method m = method("annotatedMethod", String.class);
        assertTrue("TestAnno present", m.isAnnotationPresent(TestAnno.class));
        assertFalse("Deprecated absent", m.isAnnotationPresent(Deprecated.class));
    }

    public void testMethodIsAnnotationPresentNullThrows() {
        final Method m = method("annotatedMethod", String.class);
        assertThrows("isAnnotationPresent(null)", NullPointerException.class,
                () -> m.isAnnotationPresent(null));
    }

    public void testMethodGetAnnotations() {
        Annotation[] a = method("annotatedMethod", String.class).getAnnotations();
        assertEquals("method annotation count", 1, a.length);
        assertSame("method annotation type", TestAnno.class, a[0].annotationType());
    }

    public void testMethodGetDeclaredAnnotations() {
        Annotation[] a = method("annotatedMethod", String.class).getDeclaredAnnotations();
        assertEquals("declared annotation count", 1, a.length);
        assertEquals("declared annotations empty", 0, method("noParams").getDeclaredAnnotations().length);
    }

    public void testMethodGetAnnotationsByType() {
        TestAnno[] a = method("annotatedMethod", String.class).getAnnotationsByType(TestAnno.class);
        assertEquals("by type count", 1, a.length);
        assertEquals("by type value", "method", a[0].value());
        assertSame("by type component", TestAnno.class, a.getClass().getComponentType());
    }

    public void testMethodGetAnnotationsByTypeAbsent() {
        TestAnno[] a = method("noParams").getAnnotationsByType(TestAnno.class);
        assertNotNull("empty array", a);
        assertEquals("empty by type count", 0, a.length);
        assertEquals("empty Deprecated by type", 0,
                method("noParams").getAnnotationsByType(Deprecated.class).length);
    }

    public void testMethodGetAnnotationsByTypeNullThrows() {
        final Method m = method("noParams");
        assertThrows("getAnnotationsByType(null)", NullPointerException.class,
                () -> m.getAnnotationsByType(null));
    }

    public void testMethodGetDeclaredAnnotation() {
        Method m = method("annotatedMethod", String.class);
        TestAnno a = m.getDeclaredAnnotation(TestAnno.class);
        assertNotNull("declared annotation", a);
        assertEquals("declared annotation value", "method", a.value());
        assertNull("declared annotation absent", m.getDeclaredAnnotation(Deprecated.class));
    }

    public void testMethodGetDeclaredAnnotationNullThrows() {
        final Method m = method("noParams");
        assertThrows("getDeclaredAnnotation(null)", NullPointerException.class,
                () -> m.getDeclaredAnnotation(null));
    }

    public void testMethodGetDeclaredAnnotationsByType() {
        Method m = method("annotatedMethod", String.class);
        assertEquals("declared by type count", 1, m.getDeclaredAnnotationsByType(TestAnno.class).length);
        assertEquals("declared by type absent", 0, m.getDeclaredAnnotationsByType(Deprecated.class).length);
    }

    public void testMethodGetParameterAnnotations() {
        Method m = method("annotatedMethod", String.class);
        Annotation[][] pa = m.getParameterAnnotations();
        assertEquals("parameter annotation rows", m.getParameterCount(), pa.length);
        assertEquals("parameter annotation count", 1, pa[0].length);
        assertSame("parameter annotation type", TestAnno.class, pa[0][0].annotationType());
        assertEquals("no parameter annotations", 0, method("noParams").getParameterAnnotations().length);
    }

    public void testMethodAnnotationEquals() {
        Method m = method("annotatedMethod", String.class);
        TestAnno a = m.getAnnotation(TestAnno.class);
        TestAnno b = m.getAnnotationsByType(TestAnno.class)[0];
        assertEquals("annotation equals", a, b);
        assertEquals("annotation hash code", a.hashCode(), b.hashCode());
    }

    // ------------------------------------------------- Field: annotations API

    public void testFieldGetAnnotation() {
        Field f = field("annotatedField");
        TestAnno a = f.getAnnotation(TestAnno.class);
        assertNotNull("field annotation", a);
        assertEquals("field annotation value", "field", a.value());
        assertEquals("field annotation default", 7, a.number());
    }

    public void testFieldGetAnnotationAbsent() {
        Field f = field("plainField");
        assertNull("no TestAnno", f.getAnnotation(TestAnno.class));
        assertNull("no Deprecated", f.getAnnotation(Deprecated.class));
    }

    public void testFieldIsAnnotationPresent() {
        assertTrue("annotated field", field("annotatedField").isAnnotationPresent(TestAnno.class));
        assertFalse("plain field", field("plainField").isAnnotationPresent(TestAnno.class));
    }

    public void testFieldGetAnnotationsByType() {
        TestAnno[] a = field("annotatedField").getAnnotationsByType(TestAnno.class);
        assertEquals("field by type count", 1, a.length);
        assertSame("field by type component", TestAnno.class, a.getClass().getComponentType());
    }

    public void testFieldGetAnnotationsByTypeAbsent() {
        TestAnno[] a = field("plainField").getAnnotationsByType(TestAnno.class);
        assertNotNull("empty array", a);
        assertEquals("empty by type count", 0, a.length);
    }

    public void testFieldGetDeclaredAnnotation() {
        assertNotNull("declared annotation",
                field("annotatedField").getDeclaredAnnotation(TestAnno.class));
        assertNull("declared annotation absent",
                field("plainField").getDeclaredAnnotation(TestAnno.class));
    }

    public void testFieldGetDeclaredAnnotationsByType() {
        assertEquals("field declared by type", 1,
                field("annotatedField").getDeclaredAnnotationsByType(TestAnno.class).length);
        assertEquals("field declared by type absent", 0,
                field("plainField").getDeclaredAnnotationsByType(TestAnno.class).length);
    }

    public void testFieldGetAnnotations() {
        assertEquals("field annotation count", 1, field("annotatedField").getAnnotations().length);
        assertEquals("plain field annotation count", 0, field("plainField").getAnnotations().length);
    }

    public void testFieldGetDeclaredAnnotations() {
        assertEquals("field declared annotations", 1,
                field("annotatedField").getDeclaredAnnotations().length);
        assertEquals("plain field declared annotations", 0,
                field("plainField").getDeclaredAnnotations().length);
    }

    // -------------------------------------------- Constructor: annotations API

    public void testConstructorGetAnnotation() {
        Constructor<ReflectTests> c = constructor(long.class);
        TestAnno a = c.getAnnotation(TestAnno.class);
        assertNotNull("constructor annotation", a);
        assertEquals("constructor annotation value", "ctor", a.value());
        assertEquals("constructor annotation default", 7, a.number());
    }

    public void testConstructorGetAnnotationAbsent() {
        Constructor<ReflectTests> c = constructor(int.class, String.class);
        assertNull("no annotation", c.getAnnotation(TestAnno.class));
    }

    public void testConstructorIsAnnotationPresent() {
        assertTrue("annotated constructor",
                constructor(long.class).isAnnotationPresent(TestAnno.class));
        assertFalse("plain constructor",
                constructor(int.class, String.class).isAnnotationPresent(TestAnno.class));
    }

    public void testConstructorGetAnnotationsByType() {
        TestAnno[] a = constructor(long.class).getAnnotationsByType(TestAnno.class);
        assertEquals("constructor by type count", 1, a.length);
        assertSame("constructor by type component", TestAnno.class, a.getClass().getComponentType());
        assertEquals("constructor by type absent", 0,
                constructor(int.class, String.class).getAnnotationsByType(TestAnno.class).length);
    }

    public void testConstructorGetDeclaredAnnotation() {
        assertNotNull("constructor declared annotation",
                constructor(long.class).getDeclaredAnnotation(TestAnno.class));
        assertNull("constructor declared annotation absent",
                constructor(int.class, String.class).getDeclaredAnnotation(TestAnno.class));
    }

    public void testConstructorGetDeclaredAnnotationsByType() {
        assertEquals("constructor declared by type", 1,
                constructor(long.class).getDeclaredAnnotationsByType(TestAnno.class).length);
        assertEquals("constructor declared by type absent", 0,
                constructor(int.class, String.class).getDeclaredAnnotationsByType(TestAnno.class).length);
    }

    public void testConstructorGetAnnotations() {
        assertEquals("constructor annotation count", 1,
                constructor(long.class).getAnnotations().length);
        assertEquals("plain constructor annotation count", 0,
                constructor(int.class, String.class).getAnnotations().length);
    }

    // ------------------------------------------------- AccessibleObject API

    public void testAccessibleObjectGetDeclaredAnnotation() {
        AccessibleObject ao = method("annotatedMethod", String.class);
        TestAnno a = ao.getDeclaredAnnotation(TestAnno.class);
        assertNotNull("AccessibleObject declared annotation", a);
        assertEquals("AccessibleObject declared annotation value", "method", a.value());
    }

    public void testAccessibleObjectGetAnnotationsByType() {
        AccessibleObject ao = field("annotatedField");
        TestAnno[] a = ao.getAnnotationsByType(TestAnno.class);
        assertEquals("AccessibleObject by type count", 1, a.length);
        assertEquals("AccessibleObject by type value", "field", a[0].value());
    }

    public void testAccessibleObjectIsAccessibleFlag() {
        Method m = method("noParams");
        assertFalse("not accessible by default", m.isAccessible());
        m.setAccessible(true);
        assertTrue("accessible after setAccessible", m.isAccessible());
        m.setAccessible(false);
        assertFalse("not accessible after reset", m.isAccessible());
    }

    public void testAccessibleObjectStaticSetAccessible() {
        Method a = method("noParams");
        Method b = method("mix", int.class, String.class, int[].class, Object.class);
        AccessibleObject.setAccessible(new AccessibleObject[] { a, b }, true);
        assertTrue("first accessible", a.isAccessible());
        assertTrue("second accessible", b.isAccessible());
        AccessibleObject.setAccessible(new AccessibleObject[] { a, b }, false);
        assertFalse("first reset", a.isAccessible());
        assertFalse("second reset", b.isAccessible());
    }

    // ------------------------------------------------------------ Class API

    public void testClassGetAnnotation() {
        TestAnno a = AnnotatedClass.class.getAnnotation(TestAnno.class);
        assertNotNull("class annotation", a);
        assertEquals("class annotation value", "type", a.value());
        assertEquals("class annotation default", 7, a.number());
        assertNull("plain class annotation", PlainClass.class.getAnnotation(TestAnno.class));
    }

    public void testClassGetAnnotationsByType() {
        TestAnno[] a = AnnotatedClass.class.getAnnotationsByType(TestAnno.class);
        assertEquals("class by type count", 1, a.length);
        assertEquals("class by type value", "type", a[0].value());
        assertSame("class by type component", TestAnno.class, a.getClass().getComponentType());
        assertEquals("plain class by type", 0,
                PlainClass.class.getAnnotationsByType(TestAnno.class).length);
    }

    public void testClassGetDeclaredAnnotation() {
        assertNotNull("class declared annotation",
                AnnotatedClass.class.getDeclaredAnnotation(TestAnno.class));
        assertNull("plain class declared annotation",
                PlainClass.class.getDeclaredAnnotation(TestAnno.class));
    }

    public void testClassIsAnnotationPresent() {
        assertTrue("annotated class", AnnotatedClass.class.isAnnotationPresent(TestAnno.class));
        assertFalse("plain class", PlainClass.class.isAnnotationPresent(TestAnno.class));
    }

    public void testClassAnnotationNotInheritedWithoutInherited() {
        assertNull("subclass does not inherit", SubClass.class.getAnnotation(TestAnno.class));
        assertEquals("subclass by type", 0,
                SubClass.class.getAnnotationsByType(TestAnno.class).length);
        assertNull("subclass declared", SubClass.class.getDeclaredAnnotation(TestAnno.class));
        assertNotNull("superclass declared",
                AnnotatedClass.class.getDeclaredAnnotation(TestAnno.class));
    }

    public void testClassInheritedAnnotationVisibleOnSubclass() {
        assertNotNull("inherited annotation on base",
                InheritedBase.class.getAnnotation(InheritedAnno.class));
        assertNotNull("inherited annotation on subclass",
                InheritedSub.class.getAnnotation(InheritedAnno.class));
        assertEquals("inherited by type on subclass", 1,
                InheritedSub.class.getAnnotationsByType(InheritedAnno.class).length);
    }

    public void testClassInheritedAnnotationNotDeclaredOnSubclass() {
        assertNull("not declared on subclass",
                InheritedSub.class.getDeclaredAnnotation(InheritedAnno.class));
        assertEquals("declared by type on subclass", 0,
                InheritedSub.class.getDeclaredAnnotationsByType(InheritedAnno.class).length);
        assertNotNull("declared on base",
                InheritedBase.class.getDeclaredAnnotation(InheritedAnno.class));
    }

    public void testClassAnnotationsOnString() {
        assertEquals("String has no TestAnno", 0,
                String.class.getAnnotationsByType(TestAnno.class).length);
        assertNull("String has no TestAnno annotation", String.class.getAnnotation(TestAnno.class));
    }

    // ---------------------------------------------------------- Package API

    public void testPackageName() {
        Package p = testPackage();
        assertNotNull("test package", p);
        assertEquals("package name", "com.jbr.selftest.tests", p.getName());
    }

    public void testPackageToString() {
        Package p = testPackage();
        String s = p.toString();
        assertNotNull("package toString", s);
        assertTrue("toString contains name", s.contains(p.getName()));
        assertTrue("toString starts with package", s.startsWith("package"));
    }

    public void testPackageHashCode() {
        Package p = testPackage();
        assertEquals("package hash code", p.getName().hashCode(), p.hashCode());
    }

    public void testPackageAnnotationsAbsent() {
        Package p = testPackage();
        assertNotNull("package annotations", p.getAnnotations());
        assertNull("no TestAnno", p.getAnnotation(TestAnno.class));
        assertFalse("no TestAnno present", p.isAnnotationPresent(TestAnno.class));
    }

    public void testPackageGetAnnotationsByTypeAbsent() {
        Package p = testPackage();
        TestAnno[] a = p.getAnnotationsByType(TestAnno.class);
        assertNotNull("empty array", a);
        assertEquals("empty by type", 0, a.length);
        assertSame("by type component", TestAnno.class, a.getClass().getComponentType());
    }

    public void testPackageGetDeclaredAnnotationAbsent() {
        Package p = testPackage();
        assertNull("no declared annotation", p.getDeclaredAnnotation(TestAnno.class));
        assertEquals("no declared by type", 0,
                p.getDeclaredAnnotationsByType(TestAnno.class).length);
        assertNotNull("declared annotations", p.getDeclaredAnnotations());
    }

    public void testPackageGetPackageReturnsSharedInstance() {
        Package p = testPackage();
        Package found = Package.getPackage(p.getName());
        if (found == null) {
            skip("Package.getPackage does not see the test package");
            return;
        }
        assertSame("shared Package instance", p, found);
    }

    public void testPackageGetPackages() {
        Package[] all = Package.getPackages();
        assertNotNull("packages", all);
        for (Package p : all) {
            assertNotNull("package name", p.getName());
            assertNotNull("package toString", p.toString());
        }
    }

    public void testPackageIsSealed() {
        Package p = testPackage();
        assertFalse("test package is not sealed", p.isSealed());
    }

    public void testPackageIsSealedWithUrl() throws Exception {
        Package p = testPackage();
        if (p.isSealed()) {
            skip("test package is sealed");
            return;
        }
        assertFalse("not sealed for url", p.isSealed(new URL("file:/tmp/jbr-selftest")));
    }

    public void testPackageIsCompatibleWithWithoutSpecVersion() {
        final Package p = testPackage();
        if (p.getSpecificationVersion() != null) {
            skip("package has a specification version");
            return;
        }
        assertThrows("isCompatibleWith without spec version", NullPointerException.class,
                () -> p.isCompatibleWith("1.0"));
    }

    // ---------------------------------------------------------- Modifier API

    public void testModifierConstantValues() {
        assertEquals("PUBLIC", 0x1, Modifier.PUBLIC);
        assertEquals("PRIVATE", 0x2, Modifier.PRIVATE);
        assertEquals("PROTECTED", 0x4, Modifier.PROTECTED);
        assertEquals("STATIC", 0x8, Modifier.STATIC);
        assertEquals("FINAL", 0x10, Modifier.FINAL);
        assertEquals("SYNCHRONIZED", 0x20, Modifier.SYNCHRONIZED);
        assertEquals("VOLATILE", 0x40, Modifier.VOLATILE);
        assertEquals("TRANSIENT", 0x80, Modifier.TRANSIENT);
        assertEquals("NATIVE", 0x100, Modifier.NATIVE);
        assertEquals("INTERFACE", 0x200, Modifier.INTERFACE);
        assertEquals("ABSTRACT", 0x400, Modifier.ABSTRACT);
        assertEquals("STRICT", 0x800, Modifier.STRICT);
    }

    public void testModifierToStringEmpty() {
        assertEquals("no modifiers", "", Modifier.toString(0));
    }

    public void testModifierToStringPublic() {
        String s = Modifier.toString(Modifier.PUBLIC);
        assertTrue("contains public", s.contains("public"));
        assertFalse("does not contain private", s.contains("private"));
    }

    public void testModifierToStringMultiple() {
        String s = Modifier.toString(Modifier.PUBLIC | Modifier.STATIC | Modifier.FINAL);
        assertTrue("contains public", s.contains("public"));
        assertTrue("contains static", s.contains("static"));
        assertTrue("contains final", s.contains("final"));
    }

    public void testModifierToStringInterface() {
        assertTrue("contains interface", Modifier.toString(Modifier.INTERFACE).contains("interface"));
    }

    public void testModifierIsPublic() {
        assertTrue("PUBLIC", Modifier.isPublic(Modifier.PUBLIC));
        assertTrue("PUBLIC|STATIC", Modifier.isPublic(Modifier.PUBLIC | Modifier.STATIC));
        assertFalse("PRIVATE", Modifier.isPublic(Modifier.PRIVATE));
        assertFalse("zero", Modifier.isPublic(0));
    }

    public void testModifierIsPrivate() {
        assertTrue("PRIVATE", Modifier.isPrivate(Modifier.PRIVATE));
        assertFalse("PUBLIC", Modifier.isPrivate(Modifier.PUBLIC));
        assertFalse("zero", Modifier.isPrivate(0));
    }

    public void testModifierIsProtected() {
        assertTrue("PROTECTED", Modifier.isProtected(Modifier.PROTECTED));
        assertFalse("PUBLIC", Modifier.isProtected(Modifier.PUBLIC));
        assertFalse("zero", Modifier.isProtected(0));
    }

    public void testModifierIsStatic() {
        assertTrue("STATIC", Modifier.isStatic(Modifier.STATIC));
        assertFalse("FINAL", Modifier.isStatic(Modifier.FINAL));
        assertFalse("zero", Modifier.isStatic(0));
    }

    public void testModifierIsFinal() {
        assertTrue("FINAL", Modifier.isFinal(Modifier.FINAL));
        assertFalse("STATIC", Modifier.isFinal(Modifier.STATIC));
        assertFalse("zero", Modifier.isFinal(0));
    }

    public void testModifierIsSynchronized() {
        assertTrue("SYNCHRONIZED", Modifier.isSynchronized(Modifier.SYNCHRONIZED));
        assertFalse("STATIC", Modifier.isSynchronized(Modifier.STATIC));
        assertFalse("zero", Modifier.isSynchronized(0));
    }

    public void testModifierIsVolatile() {
        assertTrue("VOLATILE", Modifier.isVolatile(Modifier.VOLATILE));
        assertFalse("FINAL", Modifier.isVolatile(Modifier.FINAL));
        assertFalse("zero", Modifier.isVolatile(0));
    }

    public void testModifierIsTransient() {
        assertTrue("TRANSIENT", Modifier.isTransient(Modifier.TRANSIENT));
        assertFalse("FINAL", Modifier.isTransient(Modifier.FINAL));
        assertFalse("zero", Modifier.isTransient(0));
    }

    public void testModifierIsNative() {
        assertTrue("NATIVE", Modifier.isNative(Modifier.NATIVE));
        assertFalse("STATIC", Modifier.isNative(Modifier.STATIC));
        assertFalse("zero", Modifier.isNative(0));
    }

    public void testModifierIsInterface() {
        assertTrue("INTERFACE", Modifier.isInterface(Modifier.INTERFACE));
        assertFalse("ABSTRACT", Modifier.isInterface(Modifier.ABSTRACT));
        assertFalse("zero", Modifier.isInterface(0));
    }

    public void testModifierIsAbstract() {
        assertTrue("ABSTRACT", Modifier.isAbstract(Modifier.ABSTRACT));
        assertFalse("FINAL", Modifier.isAbstract(Modifier.FINAL));
        assertFalse("zero", Modifier.isAbstract(0));
    }

    public void testModifierIsStrict() {
        assertTrue("STRICT", Modifier.isStrict(Modifier.STRICT));
        assertFalse("STATIC", Modifier.isStrict(Modifier.STATIC));
        assertFalse("zero", Modifier.isStrict(0));
    }

    public void testModifierOnReflectedMethod() {
        int m = method("noParams").getModifiers();
        assertTrue("method is public", Modifier.isPublic(m));
        assertTrue("method is static", Modifier.isStatic(m));
        assertFalse("method is not abstract", Modifier.isAbstract(m));
        int p = method("privateHelper", int.class).getModifiers();
        assertTrue("helper is private", Modifier.isPrivate(p));
        assertTrue("helper is static", Modifier.isStatic(p));
    }

    public void testModifierOnReflectedField() {
        int f = field("annotatedField").getModifiers();
        assertTrue("field is public", Modifier.isPublic(f));
        assertTrue("field is static", Modifier.isStatic(f));
    }

    public void testModifierOnReflectedClass() {
        int c = AnnotatedClass.class.getModifiers();
        assertTrue("class is public", Modifier.isPublic(c));
        assertTrue("class is static", Modifier.isStatic(c));
        assertTrue("interface is interface", Modifier.isInterface(Greeter.class.getModifiers()));
        assertFalse("test class is not interface",
                Modifier.isInterface(ReflectTests.class.getModifiers()));
    }

    // ------------------------------------------------------------ Proxy API

    public void testProxyImplementsInterface() {
        Object p = proxy(new RecordingHandler(), Greeter.class);
        assertTrue("proxy is a Greeter", p instanceof Greeter);
        assertFalse("proxy is not a Named", p instanceof Named);
    }

    public void testProxyMethodDispatch() {
        RecordingHandler h = new RecordingHandler();
        Greeter g = (Greeter) proxy(h, Greeter.class);
        assertEquals("greet result", "hello bob", g.greet("bob"));
        assertEquals("method name", "greet", h.methodSeen.getName());
    }

    public void testProxyArguments() {
        RecordingHandler h = new RecordingHandler();
        Greeter g = (Greeter) proxy(h, Greeter.class);
        assertEquals("add result", 5, g.add(2, 3));
        assertEquals("argument count", 2, h.argsSeen.length);
        assertEquals("first argument", 2, h.argsSeen[0]);
        assertEquals("second argument", 3, h.argsSeen[1]);
    }

    public void testProxyNoArgMethodGetsNullArgs() {
        RecordingHandler h = new RecordingHandler();
        Named n = (Named) proxy(h, Named.class);
        assertEquals("name result", "named", n.name());
        assertNull("no-arg method args are null", h.argsSeen);
    }

    public void testProxyHandlerReceivesProxy() {
        RecordingHandler h = new RecordingHandler();
        Greeter g = (Greeter) proxy(h, Greeter.class);
        g.greet("x");
        assertSame("handler receives the proxy", g, h.proxySeen);
    }

    public void testProxyHandlerReceivesInterfaceMethod() {
        RecordingHandler h = new RecordingHandler();
        Greeter g = (Greeter) proxy(h, Greeter.class);
        g.greet("x");
        assertSame("method declaring class", Greeter.class, h.methodSeen.getDeclaringClass());
    }

    public void testProxyMultipleInterfaces() {
        RecordingHandler h = new RecordingHandler();
        Object p = proxy(h, Greeter.class, Named.class);
        assertTrue("is Greeter", p instanceof Greeter);
        assertTrue("is Named", p instanceof Named);
        assertEquals("greet through multiple", "hello y", ((Greeter) p).greet("y"));
        assertEquals("name through multiple", "named", ((Named) p).name());
    }

    public void testProxyGetInvocationHandler() {
        RecordingHandler h = new RecordingHandler();
        Greeter g = (Greeter) proxy(h, Greeter.class);
        assertSame("invocation handler", h, Proxy.getInvocationHandler(g));
    }

    public void testProxyIsProxyClass() {
        Greeter g = (Greeter) proxy(new RecordingHandler(), Greeter.class);
        assertTrue("proxy class", Proxy.isProxyClass(g.getClass()));
        assertFalse("interface is not a proxy class", Proxy.isProxyClass(Greeter.class));
        assertFalse("test class is not a proxy class", Proxy.isProxyClass(ReflectTests.class));
        assertFalse("Object is not a proxy class", Proxy.isProxyClass(Object.class));
    }

    public void testProxyGetProxyClass() {
        Class<?> pc = Proxy.getProxyClass(loader(), Greeter.class);
        assertNotNull("proxy class", pc);
        assertTrue("proxy class implements Greeter", Greeter.class.isAssignableFrom(pc));
        Greeter g = (Greeter) proxy(new RecordingHandler(), Greeter.class);
        assertSame("same proxy class", pc, g.getClass());
    }

    public void testProxyGetProxyClassNonInterface() {
        assertThrows("String is not an interface", IllegalArgumentException.class,
                () -> Proxy.getProxyClass(loader(), String.class));
    }

    public void testProxyNewProxyInstanceNullHandler() {
        assertThrows("null handler", NullPointerException.class,
                () -> Proxy.newProxyInstance(loader(), new Class<?>[] { Greeter.class }, null));
    }

    public void testProxyGetInvocationHandlerNonProxy() {
        assertThrows("not a proxy", IllegalArgumentException.class,
                () -> Proxy.getInvocationHandler(new Object()));
    }

    public void testProxyToString() {
        RecordingHandler h = new RecordingHandler();
        Greeter g = (Greeter) proxy(h, Greeter.class);
        assertEquals("proxy toString", "proxy-toString", g.toString());
        assertSame("toString is an Object method", Object.class, h.methodSeen.getDeclaringClass());
        assertNull("toString has no arguments", h.argsSeen);
    }

    public void testProxyHashCode() {
        Greeter g = (Greeter) proxy(new RecordingHandler(), Greeter.class);
        assertEquals("proxy hashCode", 42, g.hashCode());
    }

    public void testProxyEquals() {
        RecordingHandler h = new RecordingHandler();
        Greeter g = (Greeter) proxy(h, Greeter.class);
        assertTrue("proxy equals itself", g.equals(g));
        assertEquals("equals argument count", 1, h.argsSeen.length);
        assertSame("equals argument is the proxy", g, h.argsSeen[0]);
        assertFalse("proxy does not equal a string", g.equals("x"));
    }

    public void testProxyReflectiveInvoke() throws Exception {
        Greeter g = (Greeter) proxy(new RecordingHandler(), Greeter.class);
        Method greet = Greeter.class.getMethod("greet", String.class);
        assertEquals("reflective invoke", "hello x", greet.invoke(g, "x"));
    }

    public void testProxyHandlerRuntimeException() {
        Greeter g = (Greeter) proxy(new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                throw new IllegalStateException("boom");
            }
        }, Greeter.class);
        assertThrows("runtime exception propagates", IllegalStateException.class,
                () -> g.greet("x"));
    }

    public void testProxyHandlerCheckedExceptionWrapped() {
        Greeter g = (Greeter) proxy(new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                throw new IOException("io");
            }
        }, Greeter.class);
        assertThrows("checked exception is wrapped", UndeclaredThrowableException.class,
                () -> g.greet("x"));
    }
}
