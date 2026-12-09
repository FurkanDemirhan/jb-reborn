package com.jbr.selftest.tests;

import com.jbr.selftest.*;
import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.Arrays;
import java.util.List;

import static com.jbr.selftest.JbrCheck.*;

public class ReflectMethodTests {

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.METHOD, ElementType.PARAMETER})
    public @interface Anno {
        String value() default "";
        int count() default 0;
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    public @interface OtherAnno {}

    public static class Sample {
        public int add(int a, int b) { return a + b; }
        public static String staticHello(String name) { return "hello " + name; }
        public void nothing() {}
        public void boom() throws IOException { throw new IOException("boom"); }
        public int varargs(String... s) { return s.length; }
        public List<String> genericList(List<Integer> in) { return null; }
        public <T extends Number> T genericMethod(List<T> in) { return null; }
        private int secret(int x) { return x * 2; }
        protected long widen(long v) { return v; }
        @Deprecated
        @Anno(value = "m", count = 3)
        public void annotatedMethod(@Anno("p") int p) {}
    }

    public static class Child extends Sample {}

    public static class Other {
        public int add(int a, int b) { return a + b; }
    }

    public interface Iface {
        void run();
    }

    public static class BridgeBase {
        public Object bridgeTarget() { return null; }
    }

    public static class BridgeSub extends BridgeBase {
        @Override public String bridgeTarget() { return null; }
    }

    // ---- identity ----

    public void testGetName() throws Exception {
        Method m = Sample.class.getMethod("add", int.class, int.class);
        assertEquals("Method.getName", "add", m.getName());
    }

    public void testGetDeclaringClass() throws Exception {
        Method m = Sample.class.getMethod("add", int.class, int.class);
        assertEquals("Method.getDeclaringClass", Sample.class, m.getDeclaringClass());
    }

    public void testGetDeclaringClassOfInheritedMethod() throws Exception {
        Method m = Child.class.getMethod("add", int.class, int.class);
        assertEquals("inherited method declared in Sample", Sample.class, m.getDeclaringClass());
    }

    public void testGetDeclaringClassOfInterfaceMethod() throws Exception {
        Method m = Iface.class.getMethod("run");
        assertEquals("interface method declaring class", Iface.class, m.getDeclaringClass());
    }

    // ---- return and parameter types ----

    public void testGetReturnTypePrimitive() throws Exception {
        assertEquals("add returns int", int.class, Sample.class.getMethod("add", int.class, int.class).getReturnType());
    }

    public void testGetReturnTypeVoid() throws Exception {
        assertEquals("nothing returns void", void.class, Sample.class.getMethod("nothing").getReturnType());
    }

    public void testGetReturnTypeReference() throws Exception {
        assertEquals("genericList returns List", List.class, Sample.class.getMethod("genericList", List.class).getReturnType());
    }

    public void testGetParameterTypesEmpty() throws Exception {
        assertEquals("no parameter types", 0, Sample.class.getMethod("nothing").getParameterTypes().length);
    }

    public void testGetParameterTypesTwoPrimitives() throws Exception {
        Class<?>[] types = Sample.class.getMethod("add", int.class, int.class).getParameterTypes();
        assertTrue("add parameter types are int,int", Arrays.equals(new Class<?>[] { int.class, int.class }, types));
    }

    public void testGetParameterTypesVarArgsIsArray() throws Exception {
        Class<?>[] types = Sample.class.getMethod("varargs", String[].class).getParameterTypes();
        assertEquals("varargs has one parameter", 1, types.length);
        assertEquals("varargs parameter is String[]", String[].class, types[0]);
    }

    // ---- exceptions ----

    public void testGetExceptionTypesEmptyArrayNotNull() throws Exception {
        Class<?>[] ex = Sample.class.getMethod("nothing").getExceptionTypes();
        assertNotNull("exception types array is not null", ex);
        assertEquals("no declared exceptions", 0, ex.length);
    }

    public void testGetExceptionTypesDeclared() throws Exception {
        Class<?>[] ex = Sample.class.getMethod("boom").getExceptionTypes();
        assertTrue("boom throws IOException", Arrays.equals(new Class<?>[] { IOException.class }, ex));
    }

    // ---- modifiers ----

    public void testGetModifiersPublic() throws Exception {
        int mods = Sample.class.getMethod("add", int.class, int.class).getModifiers();
        assertTrue("add is public", Modifier.isPublic(mods));
        assertFalse("add is not static", Modifier.isStatic(mods));
    }

    public void testGetModifiersStatic() throws Exception {
        int mods = Sample.class.getMethod("staticHello", String.class).getModifiers();
        assertTrue("staticHello is static", Modifier.isStatic(mods));
        assertTrue("staticHello is public", Modifier.isPublic(mods));
    }

    public void testGetModifiersProtected() throws Exception {
        int mods = Sample.class.getDeclaredMethod("widen", long.class).getModifiers();
        assertTrue("widen is protected", Modifier.isProtected(mods));
    }

    public void testGetModifiersAbstractInterfaceMethod() throws Exception {
        int mods = Iface.class.getMethod("run").getModifiers();
        assertTrue("interface method is abstract", Modifier.isAbstract(mods));
        assertTrue("interface method is public", Modifier.isPublic(mods));
    }

    public void testModifierToStringDecodesMethodModifiers() throws Exception {
        String s = Modifier.toString(Sample.class.getMethod("staticHello", String.class).getModifiers());
        assertTrue("modifier string contains public: " + s, s.contains("public"));
        assertTrue("modifier string contains static: " + s, s.contains("static"));
    }

    // ---- flags ----

    public void testIsVarArgsTrue() throws Exception {
        assertTrue("varargs is varargs", Sample.class.getMethod("varargs", String[].class).isVarArgs());
    }

    public void testIsVarArgsFalse() throws Exception {
        assertFalse("add is not varargs", Sample.class.getMethod("add", int.class, int.class).isVarArgs());
    }

    public void testIsSyntheticFalseForNormalMethod() throws Exception {
        assertFalse("add is not synthetic", Sample.class.getMethod("add", int.class, int.class).isSynthetic());
    }

    public void testIsBridgeForCovariantOverride() throws Exception {
        Method[] methods = BridgeSub.class.getDeclaredMethods();
        Method bridge = null;
        Method real = null;
        for (int i = 0; i < methods.length; i++) {
            Method m = methods[i];
            if (m.isBridge()) {
                bridge = m;
            } else if ("bridgeTarget".equals(m.getName())) {
                real = m;
            }
        }
        assertNotNull("bridge method exists", bridge);
        assertNotNull("real method exists", real);
        assertTrue("bridge is bridge", bridge.isBridge());
        assertEquals("bridge returns Object", Object.class, bridge.getReturnType());
        assertEquals("real returns String", String.class, real.getReturnType());
    }

    public void testIsDefaultFalseForClassMethod() throws Exception {
        assertFalse("class method is not default", Sample.class.getMethod("add", int.class, int.class).isDefault());
    }

    // ---- parameter count ----

    public void testGetParameterCountZero() throws Exception {
        assertEquals("nothing has 0 parameters", 0, Sample.class.getMethod("nothing").getParameterCount());
    }

    public void testGetParameterCountTwo() throws Exception {
        assertEquals("add has 2 parameters", 2, Sample.class.getMethod("add", int.class, int.class).getParameterCount());
    }

    public void testGetParameterCountVarArgsIsOne() throws Exception {
        assertEquals("varargs counts as one parameter", 1, Sample.class.getMethod("varargs", String[].class).getParameterCount());
    }

    public void testGetParameterCountMatchesParameterTypes() throws Exception {
        Method[] methods = Sample.class.getDeclaredMethods();
        for (int i = 0; i < methods.length; i++) {
            Method m = methods[i];
            assertEquals("getParameterCount for " + m.getName(), m.getParameterTypes().length, m.getParameterCount());
        }
    }

    // ---- equals / hashCode ----

    public void testEqualsSameMethodTrue() throws Exception {
        Method a = Sample.class.getMethod("add", int.class, int.class);
        Method b = Sample.class.getMethod("add", int.class, int.class);
        assertEquals("same method equals", a, b);
    }

    public void testEqualMethodsHaveEqualHashCode() throws Exception {
        Method a = Sample.class.getMethod("add", int.class, int.class);
        Method b = Sample.class.getMethod("add", int.class, int.class);
        assertEquals("equal methods share hashCode", a.hashCode(), b.hashCode());
    }

    public void testHashCodeMatchesDocumentedFormula() throws Exception {
        Method m = Sample.class.getMethod("add", int.class, int.class);
        int expected = m.getDeclaringClass().getName().hashCode() ^ m.getName().hashCode();
        assertEquals("Method.hashCode formula", expected, m.hashCode());
    }

    public void testEqualsDifferentNameFalse() throws Exception {
        Method a = Sample.class.getMethod("add", int.class, int.class);
        Method b = Sample.class.getMethod("nothing");
        assertFalse("different methods are not equal", a.equals(b));
    }

    public void testEqualsDifferentParametersFalse() throws Exception {
        Method a = Sample.class.getMethod("add", int.class, int.class);
        Method b = Sample.class.getMethod("varargs", String[].class);
        assertFalse("different parameter lists are not equal", a.equals(b));
    }

    public void testEqualsDifferentDeclaringClassFalse() throws Exception {
        Method a = Sample.class.getMethod("add", int.class, int.class);
        Method b = Other.class.getMethod("add", int.class, int.class);
        assertFalse("same signature in other class is not equal", a.equals(b));
    }

    public void testEqualsNullFalse() throws Exception {
        Method a = Sample.class.getMethod("add", int.class, int.class);
        assertFalse("method is not equal to null", a.equals(null));
    }

    // ---- toString / toGenericString ----

    public void testToStringNoArgVoidMethod() throws Exception {
        Method m = Sample.class.getMethod("nothing");
        String expected = "public void " + Sample.class.getName() + ".nothing()";
        assertEquals("Method.toString", expected, m.toString());
    }

    public void testToStringContainsSingleParameterType() throws Exception {
        String s = Sample.class.getDeclaredMethod("widen", long.class).toString();
        assertTrue("toString contains (long): " + s, s.contains("(long)"));
        assertTrue("toString contains method name: " + s, s.contains(".widen("));
    }

    public void testToStringContainsThrowsClause() throws Exception {
        String s = Sample.class.getMethod("boom").toString();
        assertTrue("toString contains throws IOException: " + s, s.contains("throws java.io.IOException"));
    }

    public void testToStringStaticMethodStartsWithPublicStatic() throws Exception {
        String s = Sample.class.getMethod("staticHello", String.class).toString();
        assertTrue("static toString prefix: " + s, s.startsWith("public static "));
    }

    public void testToGenericStringContainsTypeVariable() throws Exception {
        Method m = Sample.class.getMethod("genericMethod", List.class);
        String s = m.toGenericString();
        assertTrue("generic string contains <T: " + s, s.contains("<T"));
        assertTrue("generic string contains method name: " + s, s.contains("genericMethod"));
    }

    // ---- generic types ----

    public void testGetTypeParametersEmptyForNonGeneric() throws Exception {
        assertEquals("non-generic method has no type parameters", 0,
                Sample.class.getMethod("add", int.class, int.class).getTypeParameters().length);
    }

    public void testGetTypeParametersName() throws Exception {
        Method m = Sample.class.getMethod("genericMethod", List.class);
        TypeVariable<Method>[] tvs = m.getTypeParameters();
        assertEquals("one type parameter", 1, tvs.length);
        assertEquals("type parameter name", "T", tvs[0].getName());
    }

    public void testGetTypeParametersGenericDeclaration() throws Exception {
        Method m = Sample.class.getMethod("genericMethod", List.class);
        assertEquals("type variable declares this method", m, m.getTypeParameters()[0].getGenericDeclaration());
    }

    public void testGetGenericParameterTypesParameterized() throws Exception {
        Method m = Sample.class.getMethod("genericList", List.class);
        Type[] types = m.getGenericParameterTypes();
        assertEquals("one generic parameter", 1, types.length);
        assertTrue("parameter is ParameterizedType", types[0] instanceof ParameterizedType);
        ParameterizedType p = (ParameterizedType) types[0];
        assertEquals("raw type is List", List.class, p.getRawType());
        assertTrue("type argument is Integer", Arrays.equals(new Type[] { Integer.class }, p.getActualTypeArguments()));
    }

    public void testGetGenericReturnTypeParameterized() throws Exception {
        Method m = Sample.class.getMethod("genericList", List.class);
        Type t = m.getGenericReturnType();
        assertTrue("return type is ParameterizedType", t instanceof ParameterizedType);
        ParameterizedType p = (ParameterizedType) t;
        assertEquals("raw return type is List", List.class, p.getRawType());
        assertEquals("return type argument is String", String.class, p.getActualTypeArguments()[0]);
    }

    public void testGetGenericParameterTypesClassForPrimitive() throws Exception {
        Type[] types = Sample.class.getMethod("add", int.class, int.class).getGenericParameterTypes();
        assertEquals("primitive generic parameter is int", int.class, types[0]);
    }

    public void testGetGenericExceptionTypes() throws Exception {
        Type[] types = Sample.class.getMethod("boom").getGenericExceptionTypes();
        assertEquals("one generic exception type", 1, types.length);
        assertEquals("generic exception type is IOException", IOException.class, types[0]);
    }

    // ---- annotations ----

    public void testGetAnnotationPresent() throws Exception {
        Method m = Sample.class.getMethod("annotatedMethod", int.class);
        Anno a = m.getAnnotation(Anno.class);
        assertNotNull("Anno is present", a);
        assertEquals("Anno value", "m", a.value());
        assertEquals("Anno count", 3, a.count());
    }

    public void testGetAnnotationAbsentReturnsNull() throws Exception {
        Method m = Sample.class.getMethod("add", int.class, int.class);
        assertNull("no Anno on add", m.getAnnotation(Anno.class));
    }

    public void testGetAnnotationNullThrowsNpe() throws Exception {
        final Method m = Sample.class.getMethod("add", int.class, int.class);
        assertThrows("getAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable { m.getAnnotation(null); }
        });
    }

    public void testIsAnnotationPresentTrue() throws Exception {
        assertTrue("Deprecated present", Sample.class.getMethod("annotatedMethod", int.class).isAnnotationPresent(Deprecated.class));
    }

    public void testIsAnnotationPresentFalse() throws Exception {
        assertFalse("OtherAnno absent", Sample.class.getMethod("annotatedMethod", int.class).isAnnotationPresent(OtherAnno.class));
    }

    public void testIsAnnotationPresentNullThrowsNpe() throws Exception {
        final Method m = Sample.class.getMethod("add", int.class, int.class);
        assertThrows("isAnnotationPresent(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable { m.isAnnotationPresent(null); }
        });
    }

    public void testGetDeclaredAnnotationsEmptyNotNull() throws Exception {
        Method m = Sample.class.getMethod("add", int.class, int.class);
        Object[] anns = m.getDeclaredAnnotations();
        assertNotNull("declared annotations not null", anns);
        assertEquals("no declared annotations", 0, anns.length);
    }

    public void testGetDeclaredAnnotationsContainsBoth() throws Exception {
        Method m = Sample.class.getMethod("annotatedMethod", int.class);
        Object[] anns = m.getDeclaredAnnotations();
        assertEquals("two declared annotations", 2, anns.length);
        int annoCount = 0;
        int deprecatedCount = 0;
        for (int i = 0; i < anns.length; i++) {
            if (anns[i] instanceof Anno) {
                annoCount++;
            } else if (anns[i] instanceof Deprecated) {
                deprecatedCount++;
            }
        }
        assertEquals("exactly one Anno", 1, annoCount);
        assertEquals("exactly one Deprecated", 1, deprecatedCount);
    }

    public void testGetAnnotationsMatchesDeclaredAnnotations() throws Exception {
        Method m = Sample.class.getMethod("annotatedMethod", int.class);
        assertEquals("getAnnotations length equals declared",
                m.getDeclaredAnnotations().length, m.getAnnotations().length);
    }

    public void testGetParameterAnnotationsEmptyArrays() throws Exception {
        Method m = Sample.class.getMethod("add", int.class, int.class);
        Object[][] anns = m.getParameterAnnotations();
        assertEquals("one array per parameter", 2, anns.length);
        assertEquals("first parameter has no annotations", 0, anns[0].length);
        assertEquals("second parameter has no annotations", 0, anns[1].length);
    }

    public void testGetParameterAnnotationsOnAnnotatedParameter() throws Exception {
        Method m = Sample.class.getMethod("annotatedMethod", int.class);
        Object[][] anns = m.getParameterAnnotations();
        assertEquals("one parameter", 1, anns.length);
        assertEquals("one annotation on parameter", 1, anns[0].length);
        assertTrue("parameter annotation is Anno", anns[0][0] instanceof Anno);
        assertEquals("parameter Anno value", "p", ((Anno) anns[0][0]).value());
    }

    public void testGetDefaultValueOfAnnotationMember() throws Exception {
        assertEquals("Anno.value default", "", Anno.class.getMethod("value").getDefaultValue());
    }

    public void testGetDefaultValueOfIntAnnotationMember() throws Exception {
        assertEquals("Anno.count default", Integer.valueOf(0), Anno.class.getMethod("count").getDefaultValue());
    }

    public void testGetDefaultValueNullForOrdinaryMethod() throws Exception {
        assertNull("ordinary method has no default value", Sample.class.getMethod("add", int.class, int.class).getDefaultValue());
    }

    // ---- invoke ----

    public void testInvokeInstanceMethod() throws Exception {
        Method m = Sample.class.getMethod("add", int.class, int.class);
        assertEquals("add(20,22)", Integer.valueOf(42), m.invoke(new Sample(), 20, 22));
    }

    public void testInvokeStaticMethodWithNullReceiver() throws Exception {
        Method m = Sample.class.getMethod("staticHello", String.class);
        assertEquals("static invoke with null receiver", "hello jbr", m.invoke(null, "jbr"));
    }

    public void testInvokeStaticMethodIgnoresReceiver() throws Exception {
        Method m = Sample.class.getMethod("staticHello", String.class);
        assertEquals("static invoke ignores receiver", "hello x", m.invoke(new Sample(), "x"));
    }

    public void testInvokeVoidReturnsNull() throws Exception {
        Method m = Sample.class.getMethod("nothing");
        assertNull("void invoke returns null", m.invoke(new Sample()));
    }

    public void testInvokeNoArgWithNullArgsArray() throws Exception {
        Method m = Sample.class.getMethod("nothing");
        assertNull("null args array accepted", m.invoke(new Sample(), (Object[]) null));
    }

    public void testInvokeWrapsThrownException() throws Exception {
        Method m = Sample.class.getMethod("boom");
        try {
            m.invoke(new Sample());
            fail("boom should throw InvocationTargetException");
        } catch (InvocationTargetException e) {
            assertTrue("cause is IOException", e.getCause() instanceof IOException);
            assertEquals("cause message", "boom", e.getCause().getMessage());
        }
    }

    public void testInvokeWrongArgCountThrowsIae() throws Exception {
        final Method m = Sample.class.getMethod("add", int.class, int.class);
        final Sample s = new Sample();
        assertThrows("wrong arg count", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable { m.invoke(s, 1); }
        });
    }

    public void testInvokeNullReceiverThrowsNpe() throws Exception {
        final Method m = Sample.class.getMethod("add", int.class, int.class);
        assertThrows("null receiver", NullPointerException.class, new Block() {
            public void run() throws Throwable { m.invoke(null, 1, 2); }
        });
    }

    public void testInvokeNullPrimitiveArgThrowsIae() throws Exception {
        final Method m = Sample.class.getMethod("add", int.class, int.class);
        final Sample s = new Sample();
        assertThrows("null for primitive", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable { m.invoke(s, null, null); }
        });
    }

    public void testInvokeUnboxesArgument() throws Exception {
        Method m = Sample.class.getMethod("add", int.class, int.class);
        assertEquals("boxed arguments are unboxed", Integer.valueOf(3),
                m.invoke(new Sample(), Integer.valueOf(1), Integer.valueOf(2)));
    }

    public void testInvokeWidensArgument() throws Exception {
        Method m = Sample.class.getDeclaredMethod("widen", long.class);
        assertEquals("Integer widens to long", Long.valueOf(5L), m.invoke(new Sample(), Integer.valueOf(5)));
    }

    public void testInvokePrivateAfterSetAccessible() throws Exception {
        Method m = Sample.class.getDeclaredMethod("secret", int.class);
        m.setAccessible(true);
        assertEquals("private invoke after setAccessible", Integer.valueOf(10), m.invoke(new Sample(), 5));
    }

    public void testInvokeVarArgsWithArrayArgument() throws Exception {
        Method m = Sample.class.getMethod("varargs", String[].class);
        Object[] args = new Object[] { new String[] { "a", "b" } };
        assertEquals("varargs receives the array", Integer.valueOf(2), m.invoke(new Sample(), args));
    }
}
