package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import java.lang.annotation.*;
import java.lang.reflect.*;

public class ReflectAnnotationTests {
    public ReflectAnnotationTests() {}

    public void testClassAnnotationPresent() {
        assertNotNull("R2Sample has R2TypeAnno", R2Sample.class.getAnnotation(R2TypeAnno.class));
    }

    public void testClassAnnotationValue() {
        assertEquals("R2TypeAnno value", "type", R2Sample.class.getAnnotation(R2TypeAnno.class).value());
    }

    public void testClassAnnotationsByTypeLength() {
        assertEquals("R2TypeAnno count", 1L, (long) R2Sample.class.getAnnotationsByType(R2TypeAnno.class).length);
    }

    public void testClassAnnotationsByTypeElement() {
        R2TypeAnno[] a = R2Sample.class.getAnnotationsByType(R2TypeAnno.class);
        assertEquals("R2TypeAnno element", "type", a[0].value());
    }

    public void testClassDeclaredAnnotation() {
        assertNotNull("declared R2TypeAnno", R2Sample.class.getDeclaredAnnotation(R2TypeAnno.class));
    }

    public void testClassInheritedAnnotationOnSub() {
        R2InheritedAnno a = R2Sub.class.getAnnotation(R2InheritedAnno.class);
        assertNotNull("inherited annotation visible", a);
        assertEquals("inherited value", 7L, (long) a.value());
    }

    public void testClassInheritedAnnotationByTypeOnSub() {
        R2InheritedAnno[] a = R2Sub.class.getAnnotationsByType(R2InheritedAnno.class);
        assertEquals("inherited by type count", 1L, (long) a.length);
        assertEquals("inherited by type value", 7L, (long) a[0].value());
    }

    public void testClassNotInheritedAnnotationOnSub() {
        assertNull("non-inherited annotation hidden", R2Sub.class.getAnnotation(R2NotInheritedAnno.class));
    }

    public void testClassNotInheritedByTypeOnSub() {
        assertEquals("non-inherited by type empty", 0L, (long) R2Sub.class.getAnnotationsByType(R2NotInheritedAnno.class).length);
    }

    public void testClassDeclaredAnnotationOnSubNull() {
        assertNull("sub does not declare inherited annotation", R2Sub.class.getDeclaredAnnotation(R2InheritedAnno.class));
    }

    public void testClassAnnotationsByTypeAbsent() {
        assertEquals("R2Marker absent on class", 0L, (long) R2Sample.class.getAnnotationsByType(R2Marker.class).length);
    }

    public void testClassAnnotationsByTypeNullThrows() {
        assertThrows("Class.getAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                R2Sample.class.getAnnotationsByType(null);
            }
        });
    }

    public void testClassGetDeclaredAnnotationNullThrows() {
        assertThrows("Class.getDeclaredAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                R2Sample.class.getDeclaredAnnotation(null);
            }
        });
    }

    public void testClassIsAnnotationPresent() {
        assertTrue("R2TypeAnno present", R2Sample.class.isAnnotationPresent(R2TypeAnno.class));
        assertFalse("R2Marker absent", R2Sample.class.isAnnotationPresent(R2Marker.class));
    }

    public void testSubIsAnnotationPresentInherited() {
        assertTrue("inherited present", R2Sub.class.isAnnotationPresent(R2InheritedAnno.class));
    }

    public void testSubIsAnnotationPresentNotInherited() {
        assertFalse("non-inherited absent", R2Sub.class.isAnnotationPresent(R2NotInheritedAnno.class));
    }

    public void testMethodMarker() throws Exception {
        Method m = R2Sample.class.getMethod("method", int.class, String.class);
        R2Marker a = m.getAnnotation(R2Marker.class);
        assertNotNull("method R2Marker", a);
        assertEquals("method marker value", "method", a.value());
    }

    public void testMethodMarkerByType() throws Exception {
        Method m = R2Sample.class.getMethod("method", int.class, String.class);
        R2Marker[] a = m.getAnnotationsByType(R2Marker.class);
        assertEquals("method marker by type count", 1L, (long) a.length);
        assertEquals("method marker by type value", "method", a[0].value());
    }

    public void testMethodDeclaredAnnotation() throws Exception {
        Method m = R2Sample.class.getMethod("method", int.class, String.class);
        assertNotNull("method declared R2Marker", m.getDeclaredAnnotation(R2Marker.class));
    }

    public void testMethodDeclaredAnnotationsByType() throws Exception {
        Method m = R2Sample.class.getMethod("method", int.class, String.class);
        assertEquals("method declared by type count", 1L, (long) m.getDeclaredAnnotationsByType(R2Marker.class).length);
    }

    public void testMethodOtherAnnotation() throws Exception {
        Method m = R2Sample.class.getMethod("method", int.class, String.class);
        R2MethodAnno a = m.getAnnotation(R2MethodAnno.class);
        assertNotNull("R2MethodAnno", a);
        assertEquals("R2MethodAnno value", 3L, (long) a.value());
    }

    public void testMethodAnnotationsArrayContains() throws Exception {
        Method m = R2Sample.class.getMethod("method", int.class, String.class);
        Annotation[] as = m.getAnnotations();
        boolean marker = false;
        boolean methodAnno = false;
        for (Annotation a : as) {
            if (a instanceof R2Marker) marker = true;
            if (a instanceof R2MethodAnno) methodAnno = true;
        }
        assertTrue("annotations contain R2Marker", marker);
        assertTrue("annotations contain R2MethodAnno", methodAnno);
    }

    public void testMethodDeclaredAnnotationsEqualsAnnotations() throws Exception {
        Method m = R2Sample.class.getMethod("method", int.class, String.class);
        assertEquals("method annotations lengths", (long) m.getAnnotations().length, (long) m.getDeclaredAnnotations().length);
    }

    public void testMethodPlainAnnotationNull() throws Exception {
        assertNull("plain method annotation", R2Sample.class.getMethod("plain").getAnnotation(R2Marker.class));
    }

    public void testMethodPlainAnnotationsByTypeEmpty() throws Exception {
        assertEquals("plain method by type", 0L, (long) R2Sample.class.getMethod("plain").getAnnotationsByType(R2Marker.class).length);
    }

    public void testMethodPlainDeclaredAnnotationNull() throws Exception {
        assertNull("plain method declared annotation", R2Sample.class.getMethod("plain").getDeclaredAnnotation(R2Marker.class));
    }

    public void testMethodIsAnnotationPresent() throws Exception {
        Method m = R2Sample.class.getMethod("method", int.class, String.class);
        assertTrue("method marker present", m.isAnnotationPresent(R2Marker.class));
        assertFalse("method type annotation absent", m.isAnnotationPresent(R2TypeAnno.class));
    }

    public void testMethodIsAnnotationPresentNullThrows() throws Exception {
        final Method m = R2Sample.class.getMethod("method", int.class, String.class);
        assertThrows("Method.isAnnotationPresent(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.isAnnotationPresent(null);
            }
        });
    }

    public void testMethodGetAnnotationNullThrows() throws Exception {
        final Method m = R2Sample.class.getMethod("method", int.class, String.class);
        assertThrows("Method.getAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.getAnnotation(null);
            }
        });
    }

    public void testMethodGetAnnotationsByTypeNullThrows() throws Exception {
        final Method m = R2Sample.class.getMethod("method", int.class, String.class);
        assertThrows("Method.getAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.getAnnotationsByType(null);
            }
        });
    }

    public void testMethodGetDeclaredAnnotationsByTypeNullThrows() throws Exception {
        final Method m = R2Sample.class.getMethod("method", int.class, String.class);
        assertThrows("Method.getDeclaredAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.getDeclaredAnnotationsByType(null);
            }
        });
    }

    public void testMethodGetDeclaredAnnotationNullThrows() throws Exception {
        final Method m = R2Sample.class.getMethod("method", int.class, String.class);
        assertThrows("Method.getDeclaredAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                m.getDeclaredAnnotation(null);
            }
        });
    }

    public void testFieldMarker() throws Exception {
        Field f = R2Sample.class.getField("field");
        R2Marker a = f.getAnnotation(R2Marker.class);
        assertNotNull("field R2Marker", a);
        assertEquals("field marker value", "field", a.value());
    }

    public void testFieldMarkerByType() throws Exception {
        Field f = R2Sample.class.getField("field");
        assertEquals("field marker by type", 1L, (long) f.getAnnotationsByType(R2Marker.class).length);
    }

    public void testFieldDeclaredAnnotation() throws Exception {
        Field f = R2Sample.class.getField("field");
        assertNotNull("field declared R2Marker", f.getDeclaredAnnotation(R2Marker.class));
        assertNotNull("field R2FieldAnno", f.getDeclaredAnnotation(R2FieldAnno.class));
    }

    public void testFieldDeclaredAnnotationsByType() throws Exception {
        Field f = R2Sample.class.getField("field");
        assertEquals("field declared by type", 1L, (long) f.getDeclaredAnnotationsByType(R2Marker.class).length);
    }

    public void testFieldPlainAnnotationNull() throws Exception {
        assertNull("plain field annotation", R2Sample.class.getField("plainField").getAnnotation(R2Marker.class));
    }

    public void testFieldPlainAnnotationsByTypeEmpty() throws Exception {
        assertEquals("plain field by type", 0L, (long) R2Sample.class.getField("plainField").getAnnotationsByType(R2Marker.class).length);
    }

    public void testFieldGetAnnotationsByTypeNullThrows() throws Exception {
        final Field f = R2Sample.class.getField("field");
        assertThrows("Field.getAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                f.getAnnotationsByType(null);
            }
        });
    }

    public void testFieldGetDeclaredAnnotationNullThrows() throws Exception {
        final Field f = R2Sample.class.getField("field");
        assertThrows("Field.getDeclaredAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                f.getDeclaredAnnotation(null);
            }
        });
    }

    public void testCtorMarker() throws Exception {
        Constructor<?> c = R2Sample.class.getConstructor(int.class, String.class);
        R2Marker a = c.getAnnotation(R2Marker.class);
        assertNotNull("ctor R2Marker", a);
        assertEquals("ctor marker value", "ctor", a.value());
    }

    public void testCtorMarkerByType() throws Exception {
        Constructor<?> c = R2Sample.class.getConstructor(int.class, String.class);
        assertEquals("ctor marker by type", 1L, (long) c.getAnnotationsByType(R2Marker.class).length);
    }

    public void testCtorDeclaredAnnotation() throws Exception {
        Constructor<?> c = R2Sample.class.getConstructor(int.class, String.class);
        assertNotNull("ctor declared R2CtorAnno", c.getDeclaredAnnotation(R2CtorAnno.class));
        assertEquals("ctor annotation value", String.class, c.getDeclaredAnnotation(R2CtorAnno.class).value());
    }

    public void testCtorDeclaredAnnotationsByType() throws Exception {
        Constructor<?> c = R2Sample.class.getConstructor(int.class, String.class);
        assertEquals("ctor declared by type", 1L, (long) c.getDeclaredAnnotationsByType(R2Marker.class).length);
    }

    public void testCtorPlainAnnotationNull() throws Exception {
        assertNull("plain ctor annotation", R2Sample.class.getConstructor().getAnnotation(R2Marker.class));
    }

    public void testCtorGetAnnotationsByTypeNullThrows() throws Exception {
        final Constructor<?> c = R2Sample.class.getConstructor(int.class, String.class);
        assertThrows("Constructor.getAnnotationsByType(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                c.getAnnotationsByType(null);
            }
        });
    }

    public void testCtorGetDeclaredAnnotationNullThrows() throws Exception {
        final Constructor<?> c = R2Sample.class.getConstructor(int.class, String.class);
        assertThrows("Constructor.getDeclaredAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                c.getDeclaredAnnotation(null);
            }
        });
    }

    public void testSetAccessibleMethod() throws Exception {
        Method m = R2Sample.class.getMethod("plain");
        assertFalse("method initially not accessible", m.isAccessible());
        m.setAccessible(true);
        assertTrue("method accessible", m.isAccessible());
    }

    public void testSetAccessibleField() throws Exception {
        Field f = R2Sample.class.getField("plainField");
        assertFalse("field initially not accessible", f.isAccessible());
        f.setAccessible(true);
        assertTrue("field accessible", f.isAccessible());
    }

    public void testSetAccessibleConstructor() throws Exception {
        Constructor<?> c = R2Sample.class.getConstructor();
        assertFalse("ctor initially not accessible", c.isAccessible());
        c.setAccessible(true);
        assertTrue("ctor accessible", c.isAccessible());
    }

    public void testSetAccessibleArray() throws Exception {
        Method m = R2Sample.class.getMethod("plain");
        Field f = R2Sample.class.getField("plainField");
        AccessibleObject.setAccessible(new AccessibleObject[]{m, f}, true);
        assertTrue("array method accessible", m.isAccessible());
        assertTrue("array field accessible", f.isAccessible());
    }

    public void testSetAccessibleFalse() throws Exception {
        Method m = R2Sample.class.getMethod("plain");
        m.setAccessible(true);
        m.setAccessible(false);
        assertFalse("method accessible cleared", m.isAccessible());
    }
}

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD, ElementType.FIELD, ElementType.CONSTRUCTOR, ElementType.PARAMETER})
@interface R2Marker { String value() default ""; }

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface R2MethodAnno { int value(); }

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
@interface R2FieldAnno { String value(); }

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.CONSTRUCTOR)
@interface R2CtorAnno { Class<?> value(); }

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
@interface R2ParamAnno { String value(); }

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@interface R2TypeAnno { String value(); }

@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@interface R2InheritedAnno { int value(); }

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@interface R2NotInheritedAnno { int value(); }

@R2TypeAnno("type")
@R2InheritedAnno(7)
@R2NotInheritedAnno(9)
class R2Sample {
    @R2Marker("field")
    @R2FieldAnno("f")
    public int field;
    public int plainField;

    public R2Sample() {}

    @R2Marker("ctor")
    @R2CtorAnno(String.class)
    public R2Sample(@R2ParamAnno("p0") int a, String b) {}

    @R2Marker("method")
    @R2MethodAnno(3)
    public void method(@R2ParamAnno("m0") int x, @R2ParamAnno("m1") String y) {}

    public void plain() {}

    public void varargs(@R2ParamAnno("v") String... args) {}
}

class R2Sub extends R2Sample {
    public R2Sub() { super(); }
}
