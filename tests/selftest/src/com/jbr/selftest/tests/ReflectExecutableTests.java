package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import java.lang.annotation.*;
import java.lang.reflect.*;
import java.util.List;

public class ReflectExecutableTests {
    public ReflectExecutableTests() {}

    public void testMethodNoParamsCount() throws Exception {
        Method m = R3Sample.class.getMethod("noParams");
        assertEquals("noParams count", 0L, (long) m.getParameterCount());
    }

    public void testMethodNoParamsParametersLength() throws Exception {
        Method m = R3Sample.class.getMethod("noParams");
        assertEquals("noParams parameters", 0L, (long) m.getParameters().length);
    }

    public void testMethodTwoParamsCount() throws Exception {
        Method m = R3Sample.class.getMethod("twoParams", int.class, String.class);
        assertEquals("twoParams count", 2L, (long) m.getParameterCount());
    }

    public void testMethodTwoParamsTypes() throws Exception {
        Parameter[] p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters();
        assertEquals("twoParams p0 type", int.class, p[0].getType());
        assertEquals("twoParams p1 type", String.class, p[1].getType());
    }

    public void testMethodTwoParamsDeclaringExecutable() throws Exception {
        Method m = R3Sample.class.getMethod("twoParams", int.class, String.class);
        assertSame("p0 declaring executable", m, m.getParameters()[0].getDeclaringExecutable());
        assertSame("p1 declaring executable", m, m.getParameters()[1].getDeclaringExecutable());
    }

    public void testMethodTwoParamsNames() throws Exception {
        Parameter[] p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters();
        assertEquals("p0 name", "arg0", p[0].getName());
        assertEquals("p1 name", "arg1", p[1].getName());
    }

    public void testMethodTwoParamsNamePresentFalse() throws Exception {
        Parameter[] p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters();
        assertFalse("p0 name present", p[0].isNamePresent());
        assertFalse("p1 name present", p[1].isNamePresent());
    }

    public void testMethodTwoParamsModifiersZero() throws Exception {
        Parameter[] p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters();
        assertEquals("p0 modifiers", 0L, (long) p[0].getModifiers());
        assertEquals("p1 modifiers", 0L, (long) p[1].getModifiers());
    }

    public void testMethodTwoParamsImplicitFalse() throws Exception {
        Parameter[] p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters();
        assertFalse("p0 implicit", p[0].isImplicit());
        assertFalse("p1 implicit", p[1].isImplicit());
    }

    public void testMethodTwoParamsSyntheticFalse() throws Exception {
        Parameter[] p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters();
        assertFalse("p0 synthetic", p[0].isSynthetic());
        assertFalse("p1 synthetic", p[1].isSynthetic());
    }

    public void testMethodTwoParamsVarArgsFalse() throws Exception {
        Parameter[] p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters();
        assertFalse("p0 varargs", p[0].isVarArgs());
        assertFalse("p1 varargs", p[1].isVarArgs());
    }

    public void testMethodTwoParamsParameterizedType() throws Exception {
        Parameter[] p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters();
        assertEquals("p0 parameterized type", int.class, p[0].getParameterizedType());
        assertEquals("p1 parameterized type", String.class, p[1].getParameterizedType());
    }

    public void testMethodTwoParamsEqualsSame() throws Exception {
        Method m = R3Sample.class.getMethod("twoParams", int.class, String.class);
        assertTrue("p0 equals itself", m.getParameters()[0].equals(m.getParameters()[0]));
    }

    public void testMethodTwoParamsHashCodeSame() throws Exception {
        Method m = R3Sample.class.getMethod("twoParams", int.class, String.class);
        assertEquals("p0 hash", (long) m.getParameters()[0].hashCode(), (long) m.getParameters()[0].hashCode());
    }

    public void testMethodTwoParamsNotEqualsDifferentIndex() throws Exception {
        Parameter[] p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters();
        assertFalse("p0 != p1", p[0].equals(p[1]));
    }

    public void testMethodTwoParamsNotEqualsOtherMethod() throws Exception {
        Parameter a = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters()[0];
        Parameter b = R3Sample.class.getMethod("annotatedParams", int.class, String.class).getParameters()[0];
        assertFalse("different executables", a.equals(b));
    }

    public void testMethodTwoParamsNotEqualsNull() throws Exception {
        Parameter p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters()[0];
        assertFalse("parameter != null", p.equals(null));
    }

    public void testMethodTwoParamsNotEqualsString() throws Exception {
        Parameter p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters()[0];
        assertFalse("parameter != string", p.equals("arg0"));
    }

    public void testMethodTwoParamsToStringContainsType() throws Exception {
        Parameter p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters()[0];
        assertTrue("toString contains int", p.toString().contains("int"));
    }

    public void testMethodTwoParamsToStringContainsName() throws Exception {
        Parameter p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters()[0];
        assertTrue("toString contains arg0", p.toString().contains("arg0"));
    }

    public void testMethodVarargsIsVarArgs() throws Exception {
        Method m = R3Sample.class.getMethod("varargs", String.class, int[].class);
        assertTrue("method is varargs", m.isVarArgs());
    }

    public void testMethodVarargsParametersLength() throws Exception {
        Method m = R3Sample.class.getMethod("varargs", String.class, int[].class);
        assertEquals("varargs parameter count", 2L, (long) m.getParameters().length);
    }

    public void testMethodVarargsFirstNotVarArgs() throws Exception {
        Method m = R3Sample.class.getMethod("varargs", String.class, int[].class);
        assertFalse("first not varargs", m.getParameters()[0].isVarArgs());
    }

    public void testMethodVarargsLastIsVarArgs() throws Exception {
        Method m = R3Sample.class.getMethod("varargs", String.class, int[].class);
        assertTrue("last is varargs", m.getParameters()[1].isVarArgs());
    }

    public void testMethodVarargsLastType() throws Exception {
        Method m = R3Sample.class.getMethod("varargs", String.class, int[].class);
        assertEquals("varargs last type", int[].class, m.getParameters()[1].getType());
    }

    public void testMethodVarargsLastToStringContainsEllipsis() throws Exception {
        Method m = R3Sample.class.getMethod("varargs", String.class, int[].class);
        assertTrue("varargs toString contains ...", m.getParameters()[1].toString().contains("..."));
    }

    public void testMethodVarargsLastParameterizedType() throws Exception {
        Method m = R3Sample.class.getMethod("varargs", String.class, int[].class);
        assertEquals("varargs parameterized type", int[].class, m.getParameters()[1].getParameterizedType());
    }

    public void testMethodVarargsLastAnnotationValue() throws Exception {
        Method m = R3Sample.class.getMethod("varargs", String.class, int[].class);
        R3ParamAnno a = m.getParameters()[1].getAnnotation(R3ParamAnno.class);
        assertNotNull("varargs annotation", a);
        assertEquals("varargs annotation value", "v", a.value());
    }

    public void testConstructorNoParamsCount() throws Exception {
        Constructor<?> c = R3Sample.class.getConstructor();
        assertEquals("ctor0 count", 0L, (long) c.getParameterCount());
    }

    public void testConstructorNoParamsLength() throws Exception {
        Constructor<?> c = R3Sample.class.getConstructor();
        assertEquals("ctor0 parameters", 0L, (long) c.getParameters().length);
    }

    public void testConstructorThreeParamsCount() throws Exception {
        Constructor<?> c = R3Sample.class.getConstructor(int.class, String.class, long.class);
        assertEquals("ctor3 count", 3L, (long) c.getParameterCount());
    }

    public void testConstructorThreeParamsTypes() throws Exception {
        Parameter[] p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters();
        assertEquals("ctor p0", int.class, p[0].getType());
        assertEquals("ctor p1", String.class, p[1].getType());
        assertEquals("ctor p2", long.class, p[2].getType());
    }

    public void testConstructorThreeParamsDeclaringExecutable() throws Exception {
        Constructor<?> c = R3Sample.class.getConstructor(int.class, String.class, long.class);
        assertSame("ctor p0 executable", c, c.getParameters()[0].getDeclaringExecutable());
    }

    public void testConstructorParamAnnotationsLength() throws Exception {
        Constructor<?> c = R3Sample.class.getConstructor(int.class, String.class, long.class);
        assertEquals("ctor parameter annotations outer length", 3L, (long) c.getParameterAnnotations().length);
    }

    public void testConstructorParamAnnotationsFirst() throws Exception {
        Constructor<?> c = R3Sample.class.getConstructor(int.class, String.class, long.class);
        assertEquals("ctor p0 annotations", 1L, (long) c.getParameterAnnotations()[0].length);
    }

    public void testConstructorParamAnnotationsSecond() throws Exception {
        Constructor<?> c = R3Sample.class.getConstructor(int.class, String.class, long.class);
        assertEquals("ctor p1 annotations", 1L, (long) c.getParameterAnnotations()[1].length);
    }

    public void testConstructorParamAnnotationsThirdEmpty() throws Exception {
        Constructor<?> c = R3Sample.class.getConstructor(int.class, String.class, long.class);
        assertEquals("ctor p2 annotations", 0L, (long) c.getParameterAnnotations()[2].length);
    }

    public void testConstructorParamAnnotationValue() throws Exception {
        Parameter[] p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters();
        assertEquals("ctor p0 annotation", "p0", p[0].getAnnotation(R3ParamAnno.class).value());
        assertEquals("ctor p1 annotation", "p1", p[1].getAnnotation(R3ParamAnno.class).value());
    }

    public void testConstructorParamAnnotationAbsent() throws Exception {
        Parameter[] p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters();
        assertNull("ctor p2 annotation absent", p[2].getAnnotation(R3ParamAnno.class));
    }

    public void testConstructorParamAnnotationsArray() throws Exception {
        Parameter[] p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters();
        assertEquals("ctor p0 annotations array", 1L, (long) p[0].getAnnotations().length);
        assertEquals("ctor p2 annotations array", 0L, (long) p[2].getAnnotations().length);
    }

    public void testConstructorParamDeclaredAnnotations() throws Exception {
        Parameter[] p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters();
        assertEquals("ctor p0 declared annotations", (long) p[0].getAnnotations().length, (long) p[0].getDeclaredAnnotations().length);
    }

    public void testConstructorParamAnnotationsByType() throws Exception {
        Parameter[] p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters();
        assertEquals("ctor p0 by type", 1L, (long) p[0].getAnnotationsByType(R3ParamAnno.class).length);
        assertEquals("ctor p2 by type", 0L, (long) p[2].getAnnotationsByType(R3ParamAnno.class).length);
    }

    public void testConstructorParamDeclaredAnnotationsByType() throws Exception {
        Parameter p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters()[0];
        assertEquals("ctor p0 declared by type", 1L, (long) p.getDeclaredAnnotationsByType(R3ParamAnno.class).length);
    }

    public void testConstructorParamIsAnnotationPresent() throws Exception {
        Parameter[] p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters();
        assertTrue("ctor p0 present", p[0].isAnnotationPresent(R3ParamAnno.class));
        assertFalse("ctor p2 present", p[2].isAnnotationPresent(R3ParamAnno.class));
    }

    public void testConstructorParamGetAnnotationNullThrows() throws Exception {
        final Parameter p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters()[0];
        assertThrows("Parameter.getAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                p.getAnnotation(null);
            }
        });
    }

    public void testConstructorParamGetAnnotationsByTypeNullThrows() throws Exception {
        final Parameter p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters()[0];
        assertThrows("Parameter.getAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                p.getAnnotationsByType(null);
            }
        });
    }

    public void testConstructorParamGetDeclaredAnnotationsByTypeNullThrows() throws Exception {
        final Parameter p = R3Sample.class.getConstructor(int.class, String.class, long.class).getParameters()[0];
        assertThrows("Parameter.getDeclaredAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                p.getDeclaredAnnotationsByType(null);
            }
        });
    }

    public void testConstructorPlainParamGetAnnotationNullThrows() throws Exception {
        final Parameter p = R3Sample.class.getConstructor(int.class, String.class).getParameters()[0];
        assertThrows("plain Parameter.getAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                p.getAnnotation(null);
            }
        });
    }

    public void testMethodParameterAnnotationsLength() throws Exception {
        Method m = R3Sample.class.getMethod("annotatedParams", int.class, String.class);
        assertEquals("method parameter annotations outer", 2L, (long) m.getParameterAnnotations().length);
    }

    public void testMethodParameterAnnotationsFirst() throws Exception {
        Method m = R3Sample.class.getMethod("annotatedParams", int.class, String.class);
        assertEquals("method p0 annotations", 1L, (long) m.getParameterAnnotations()[0].length);
    }

    public void testMethodParameterAnnotationsSecond() throws Exception {
        Method m = R3Sample.class.getMethod("annotatedParams", int.class, String.class);
        assertEquals("method p1 annotations", 1L, (long) m.getParameterAnnotations()[1].length);
    }

    public void testMethodParameterAnnotationValue() throws Exception {
        Parameter[] p = R3Sample.class.getMethod("annotatedParams", int.class, String.class).getParameters();
        assertEquals("method p0 value", "x", p[0].getAnnotation(R3ParamAnno.class).value());
        assertEquals("method p1 value", "y", p[1].getAnnotation(R3ParamAnno.class).value());
    }

    public void testGenericFirstParameterizedTypeTypeVariable() throws Exception {
        Method m = R3Sample.class.getMethod("generic", Object.class, List.class);
        assertTrue("generic p0 is TypeVariable", m.getParameters()[0].getParameterizedType() instanceof TypeVariable);
    }

    public void testGenericSecondParameterizedTypeParameterized() throws Exception {
        Method m = R3Sample.class.getMethod("generic", Object.class, List.class);
        assertTrue("generic p1 is ParameterizedType", m.getParameters()[1].getParameterizedType() instanceof ParameterizedType);
    }

    public void testGenericSecondRawType() throws Exception {
        Method m = R3Sample.class.getMethod("generic", Object.class, List.class);
        ParameterizedType t = (ParameterizedType) m.getParameters()[1].getParameterizedType();
        assertEquals("generic p1 raw type", List.class, t.getRawType());
    }

    public void testGenericSecondTypeArgumentCount() throws Exception {
        Method m = R3Sample.class.getMethod("generic", Object.class, List.class);
        ParameterizedType t = (ParameterizedType) m.getParameters()[1].getParameterizedType();
        assertEquals("generic p1 type args", 1L, (long) t.getActualTypeArguments().length);
    }

    public void testParameterEqualsAcrossExecutablesFalse() throws Exception {
        Parameter a = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters()[0];
        Parameter b = R3Sample.class.getMethod("annotatedParams", int.class, String.class).getParameters()[0];
        assertFalse("parameters from different methods differ", a.equals(b));
    }

    public void testParameterGetDeclaringExecutableConstructor() throws Exception {
        Constructor<?> c = R3Sample.class.getConstructor(int.class, String.class, long.class);
        assertSame("ctor p0 executable", c, c.getParameters()[0].getDeclaringExecutable());
    }

    public void testParameterToStringNonVarargs() throws Exception {
        Parameter p = R3Sample.class.getMethod("twoParams", int.class, String.class).getParameters()[1];
        assertTrue("toString contains String", p.toString().contains("String"));
        assertTrue("toString contains arg1", p.toString().contains("arg1"));
    }

    public void testParameterHashCodeSameForSameIndex() throws Exception {
        Method m = R3Sample.class.getMethod("twoParams", int.class, String.class);
        assertEquals("p0 hash stable", (long) m.getParameters()[0].hashCode(), (long) m.getParameters()[0].hashCode());
    }

    public void testMethodGetParametersElementsEqual() throws Exception {
        Method m = R3Sample.class.getMethod("twoParams", int.class, String.class);
        assertTrue("fresh parameter equals", m.getParameters()[0].equals(m.getParameters()[0]));
    }

    public void testMethodGetParametersLengthMatchesCount() throws Exception {
        Method m = R3Sample.class.getMethod("twoParams", int.class, String.class);
        assertEquals("parameters length matches count", (long) m.getParameterCount(), (long) m.getParameters().length);
    }
}

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
@interface R3ParamAnno { String value(); }

class R3Sample {
    public R3Sample() {}

    public R3Sample(int a, String b) {}

    public R3Sample(@R3ParamAnno("p0") int a, @R3ParamAnno("p1") String b, long c) {}

    public void noParams() {}

    public void twoParams(int a, String b) {}

    public void varargs(String first, @R3ParamAnno("v") int... rest) {}

    public <T> void generic(T t, List<T> list) {}

    public void annotatedParams(@R3ParamAnno("x") int x, @R3ParamAnno("y") String y) {}
}
