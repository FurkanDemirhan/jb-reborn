package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class ReflectAccessibleObjectTests {

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ ElementType.METHOD, ElementType.FIELD, ElementType.CONSTRUCTOR, ElementType.TYPE })
    public @interface Mark {
        String value() default "";
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ ElementType.METHOD, ElementType.FIELD, ElementType.CONSTRUCTOR, ElementType.TYPE })
    public @interface Other {
    }

    @Inherited
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @interface InheritedMark {
    }

    @Mark("fixture")
    static class Fixture {
        @Mark("field")
        @Other
        public int field;

        @Mark("ctor")
        public Fixture() {
        }

        private Fixture(int value) {
            this.field = value;
        }

        @Mark("method")
        @Other
        public void annotated() {
        }

        public void plain() {
        }

        private String secret() {
            return "secret";
        }

        private int secretField = 7;
    }

    @InheritedMark
    static class Base {
    }

    static class Sub extends Base {
    }

    static class Direct extends AccessibleObject {
        Direct() {
            super();
        }
    }

    private static Method annotatedMethod() throws Exception {
        return Fixture.class.getDeclaredMethod("annotated");
    }

    private static Method plainMethod() throws Exception {
        return Fixture.class.getDeclaredMethod("plain");
    }

    private static Field publicField() throws Exception {
        return Fixture.class.getField("field");
    }

    private static Constructor<Fixture> publicConstructor() throws Exception {
        return Fixture.class.getDeclaredConstructor();
    }

    private static boolean hasAnnotation(Annotation[] annotations, Class<? extends Annotation> type) {
        for (Annotation annotation : annotations) {
            if (type.isInstance(annotation)) {
                return true;
            }
        }
        return false;
    }

    private static int countAnnotation(Annotation[] annotations, Class<? extends Annotation> type) {
        int count = 0;
        for (Annotation annotation : annotations) {
            if (type.isInstance(annotation)) {
                count++;
            }
        }
        return count;
    }

    public void testMethodStartsInaccessible() throws Exception {
        Method method = annotatedMethod();
        assertFalse("method starts inaccessible", method.isAccessible());
    }

    public void testFieldStartsInaccessible() throws Exception {
        Field field = publicField();
        assertFalse("field starts inaccessible", field.isAccessible());
    }

    public void testConstructorStartsInaccessible() throws Exception {
        Constructor<Fixture> constructor = publicConstructor();
        assertFalse("constructor starts inaccessible", constructor.isAccessible());
    }

    public void testDirectAccessibleObjectStartsInaccessible() {
        Direct direct = new Direct();
        assertFalse("direct object starts inaccessible", direct.isAccessible());
    }

    public void testSetAccessibleTrueOnMethod() throws Exception {
        Method method = annotatedMethod();
        method.setAccessible(true);
        assertTrue("method becomes accessible", method.isAccessible());
    }

    public void testSetAccessibleFalseOnMethod() throws Exception {
        Method method = annotatedMethod();
        method.setAccessible(true);
        method.setAccessible(false);
        assertFalse("method becomes inaccessible again", method.isAccessible());
    }

    public void testSetAccessibleTrueOnField() throws Exception {
        Field field = publicField();
        field.setAccessible(true);
        assertTrue("field becomes accessible", field.isAccessible());
    }

    public void testSetAccessibleTrueOnConstructor() throws Exception {
        Constructor<Fixture> constructor = publicConstructor();
        constructor.setAccessible(true);
        assertTrue("constructor becomes accessible", constructor.isAccessible());
    }

    public void testSetAccessibleTrueOnDirectObject() {
        Direct direct = new Direct();
        direct.setAccessible(true);
        assertTrue("direct object becomes accessible", direct.isAccessible());
    }

    public void testSetAccessibleIsIdempotent() throws Exception {
        Method method = annotatedMethod();
        method.setAccessible(true);
        method.setAccessible(true);
        assertTrue("setting true twice keeps accessible", method.isAccessible());
        method.setAccessible(false);
        method.setAccessible(false);
        assertFalse("setting false twice keeps inaccessible", method.isAccessible());
    }

    public void testAccessibleFlagIsPerObject() throws Exception {
        Method annotated = annotatedMethod();
        Method plain = plainMethod();
        annotated.setAccessible(true);
        assertFalse("other method remains inaccessible", plain.isAccessible());
    }

    public void testStaticSetAccessibleSetsAll() throws Exception {
        Method method = annotatedMethod();
        Field field = publicField();
        AccessibleObject.setAccessible(new AccessibleObject[] { method, field }, true);
        assertTrue("method set by array", method.isAccessible());
        assertTrue("field set by array", field.isAccessible());
    }

    public void testStaticSetAccessibleClearsAll() throws Exception {
        Method method = annotatedMethod();
        Field field = publicField();
        AccessibleObject.setAccessible(new AccessibleObject[] { method, field }, true);
        AccessibleObject.setAccessible(new AccessibleObject[] { method, field }, false);
        assertFalse("method cleared by array", method.isAccessible());
        assertFalse("field cleared by array", field.isAccessible());
    }

    public void testStaticSetAccessibleEmptyArray() throws Exception {
        Method method = annotatedMethod();
        AccessibleObject.setAccessible(new AccessibleObject[0], true);
        assertFalse("empty array leaves method inaccessible", method.isAccessible());
    }

    public void testStaticSetAccessibleOnDirectObject() {
        Direct direct = new Direct();
        AccessibleObject.setAccessible(new AccessibleObject[] { direct }, true);
        assertTrue("direct object set by array", direct.isAccessible());
    }

    public void testSetAccessibleAllowsPrivateMethodInvocation() throws Exception {
        final Method secret = Fixture.class.getDeclaredMethod("secret");
        assertThrows("private method without setAccessible", IllegalAccessException.class,
                new Block() {
                    public void run() throws Throwable {
                        secret.invoke(new Fixture());
                    }
                });
        secret.setAccessible(true);
        assertEquals("private method result", "secret", secret.invoke(new Fixture()));
    }

    public void testSetAccessibleAllowsPrivateFieldAccess() throws Exception {
        final Field secretField = Fixture.class.getDeclaredField("secretField");
        final Fixture fixture = new Fixture();
        assertThrows("private field without setAccessible", IllegalAccessException.class,
                new Block() {
                    public void run() throws Throwable {
                        secretField.getInt(fixture);
                    }
                });
        secretField.setAccessible(true);
        secretField.setInt(fixture, 9);
        assertEquals("private field value", 9, secretField.getInt(fixture));
    }

    public void testSetAccessibleAllowsPrivateConstructorInvocation() throws Exception {
        final Constructor<Fixture> secretConstructor = Fixture.class.getDeclaredConstructor(int.class);
        assertThrows("private constructor without setAccessible", IllegalAccessException.class,
                new Block() {
                    public void run() throws Throwable {
                        secretConstructor.newInstance(42);
                    }
                });
        secretConstructor.setAccessible(true);
        Fixture fixture = secretConstructor.newInstance(42);
        assertEquals("private constructor field", 42, fixture.field);
    }

    public void testMethodIsAnnotationPresent() throws Exception {
        Method method = annotatedMethod();
        assertTrue("method has Mark", method.isAnnotationPresent(Mark.class));
        assertTrue("method has Other", method.isAnnotationPresent(Other.class));
    }

    public void testMethodIsAnnotationPresentFalse() throws Exception {
        Method method = annotatedMethod();
        assertFalse("method lacks InheritedMark", method.isAnnotationPresent(InheritedMark.class));
    }

    public void testMethodGetAnnotation() throws Exception {
        Method method = annotatedMethod();
        assertNotNull("method Mark annotation", method.getAnnotation(Mark.class));
    }

    public void testMethodGetAnnotationAbsent() throws Exception {
        Method method = plainMethod();
        assertNull("plain method has no Mark", method.getAnnotation(Mark.class));
    }

    public void testMethodGetAnnotationsContainsDeclared() throws Exception {
        Annotation[] annotations = annotatedMethod().getAnnotations();
        assertTrue("getAnnotations has Mark", hasAnnotation(annotations, Mark.class));
        assertTrue("getAnnotations has Other", hasAnnotation(annotations, Other.class));
    }

    public void testMethodGetDeclaredAnnotationsContainsDeclared() throws Exception {
        Annotation[] annotations = annotatedMethod().getDeclaredAnnotations();
        assertTrue("getDeclaredAnnotations has Mark", hasAnnotation(annotations, Mark.class));
        assertTrue("getDeclaredAnnotations has Other", hasAnnotation(annotations, Other.class));
    }

    public void testMethodGetAnnotationsByTypePresent() throws Exception {
        Mark[] marks = annotatedMethod().getAnnotationsByType(Mark.class);
        assertEquals("Mark array length", 1, marks.length);
    }

    public void testMethodGetAnnotationsByTypeAbsentEmpty() throws Exception {
        Mark[] marks = plainMethod().getAnnotationsByType(Mark.class);
        assertNotNull("absent annotationsByType is not null", marks);
        assertEquals("absent annotationsByType length", 0, marks.length);
    }

    public void testMethodGetDeclaredAnnotationPresent() throws Exception {
        Method method = annotatedMethod();
        assertNotNull("declared Mark annotation", method.getDeclaredAnnotation(Mark.class));
    }

    public void testMethodGetDeclaredAnnotationAbsentNull() throws Exception {
        Method method = plainMethod();
        assertNull("plain method declared Mark", method.getDeclaredAnnotation(Mark.class));
    }

    public void testMethodGetDeclaredAnnotationsByTypePresent() throws Exception {
        Mark[] marks = annotatedMethod().getDeclaredAnnotationsByType(Mark.class);
        assertEquals("declared Mark array length", 1, marks.length);
    }

    public void testMethodGetDeclaredAnnotationsByTypeAbsentEmpty() throws Exception {
        Mark[] marks = plainMethod().getDeclaredAnnotationsByType(Mark.class);
        assertNotNull("absent declared annotationsByType is not null", marks);
        assertEquals("absent declared annotationsByType length", 0, marks.length);
    }

    public void testMethodMultipleAnnotations() throws Exception {
        Annotation[] annotations = annotatedMethod().getAnnotations();
        assertEquals("one Mark", 1, countAnnotation(annotations, Mark.class));
        assertEquals("one Other", 1, countAnnotation(annotations, Other.class));
    }

    public void testMethodAnnotationValue() throws Exception {
        Method method = annotatedMethod();
        assertEquals("method Mark value", "method", method.getAnnotation(Mark.class).value());
    }

    public void testMethodAnnotationMismatchReturnsNull() throws Exception {
        Method method = annotatedMethod();
        assertNull("method mismatched annotation", method.getAnnotation(InheritedMark.class));
    }

    public void testMethodAnnotationMismatchByTypeEmpty() throws Exception {
        InheritedMark[] marks = annotatedMethod().getAnnotationsByType(InheritedMark.class);
        assertEquals("mismatched annotationsByType length", 0, marks.length);
    }

    public void testFieldIsAnnotationPresent() throws Exception {
        Field field = publicField();
        assertTrue("field has Mark", field.isAnnotationPresent(Mark.class));
        assertTrue("field has Other", field.isAnnotationPresent(Other.class));
    }

    public void testFieldGetAnnotation() throws Exception {
        Field field = publicField();
        assertNotNull("field Mark annotation", field.getAnnotation(Mark.class));
    }

    public void testFieldGetAnnotationsByType() throws Exception {
        Mark[] marks = publicField().getAnnotationsByType(Mark.class);
        assertEquals("field Mark array length", 1, marks.length);
    }

    public void testFieldGetDeclaredAnnotation() throws Exception {
        Field field = publicField();
        assertNotNull("field declared Mark annotation", field.getDeclaredAnnotation(Mark.class));
    }

    public void testFieldGetDeclaredAnnotationsByType() throws Exception {
        Mark[] marks = publicField().getDeclaredAnnotationsByType(Mark.class);
        assertEquals("field declared Mark array length", 1, marks.length);
    }

    public void testFieldAnnotationValue() throws Exception {
        Field field = publicField();
        assertEquals("field Mark value", "field", field.getAnnotation(Mark.class).value());
    }

    public void testFieldMultipleAnnotations() throws Exception {
        Annotation[] annotations = publicField().getAnnotations();
        assertEquals("field one Mark", 1, countAnnotation(annotations, Mark.class));
        assertEquals("field one Other", 1, countAnnotation(annotations, Other.class));
    }

    public void testConstructorIsAnnotationPresent() throws Exception {
        Constructor<Fixture> constructor = publicConstructor();
        assertTrue("constructor has Mark", constructor.isAnnotationPresent(Mark.class));
    }

    public void testConstructorGetAnnotation() throws Exception {
        Constructor<Fixture> constructor = publicConstructor();
        assertNotNull("constructor Mark annotation", constructor.getAnnotation(Mark.class));
    }

    public void testConstructorGetAnnotationsByType() throws Exception {
        Mark[] marks = publicConstructor().getAnnotationsByType(Mark.class);
        assertEquals("constructor Mark array length", 1, marks.length);
    }

    public void testConstructorGetDeclaredAnnotation() throws Exception {
        Constructor<Fixture> constructor = publicConstructor();
        assertNotNull("constructor declared Mark annotation", constructor.getDeclaredAnnotation(Mark.class));
    }

    public void testConstructorGetDeclaredAnnotationsByType() throws Exception {
        Mark[] marks = publicConstructor().getDeclaredAnnotationsByType(Mark.class);
        assertEquals("constructor declared Mark array length", 1, marks.length);
    }

    public void testConstructorAnnotationValue() throws Exception {
        Constructor<Fixture> constructor = publicConstructor();
        assertEquals("constructor Mark value", "ctor", constructor.getAnnotation(Mark.class).value());
    }

    public void testClassIsAnnotationPresent() {
        assertTrue("class has Mark", Fixture.class.isAnnotationPresent(Mark.class));
    }

    public void testClassGetAnnotation() {
        assertNotNull("class Mark annotation", Fixture.class.getAnnotation(Mark.class));
    }

    public void testClassGetAnnotationsByType() {
        Mark[] marks = Fixture.class.getAnnotationsByType(Mark.class);
        assertEquals("class Mark array length", 1, marks.length);
    }

    public void testClassGetDeclaredAnnotation() {
        assertNotNull("class declared Mark annotation", Fixture.class.getDeclaredAnnotation(Mark.class));
    }

    public void testClassGetDeclaredAnnotationsByType() {
        Mark[] marks = Fixture.class.getDeclaredAnnotationsByType(Mark.class);
        assertEquals("class declared Mark array length", 1, marks.length);
    }

    public void testClassAnnotationValue() {
        assertEquals("class Mark value", "fixture", Fixture.class.getAnnotation(Mark.class).value());
    }

    public void testInheritedAnnotationVisibleOnSubclass() {
        assertNotNull("inherited annotation visible", Sub.class.getAnnotation(InheritedMark.class));
    }

    public void testInheritedAnnotationNotDeclaredOnSubclass() {
        assertNull("inherited annotation not declared", Sub.class.getDeclaredAnnotation(InheritedMark.class));
    }

    public void testInheritedAnnotationInGetAnnotations() {
        assertTrue("getAnnotations includes inherited", hasAnnotation(Sub.class.getAnnotations(), InheritedMark.class));
    }

    public void testInheritedAnnotationExcludedFromGetDeclaredAnnotations() {
        assertFalse("getDeclaredAnnotations excludes inherited",
                hasAnnotation(Sub.class.getDeclaredAnnotations(), InheritedMark.class));
    }

    public void testPlainMethodAnnotationsEmpty() throws Exception {
        Annotation[] annotations = plainMethod().getAnnotations();
        assertEquals("plain method annotations length", 0, annotations.length);
    }

    public void testPlainMethodDeclaredAnnotationsEmpty() throws Exception {
        Annotation[] annotations = plainMethod().getDeclaredAnnotations();
        assertEquals("plain method declared annotations length", 0, annotations.length);
    }

    public void testPlainMethodAnnotationsByTypeEmpty() throws Exception {
        Mark[] marks = plainMethod().getAnnotationsByType(Mark.class);
        assertEquals("plain method annotationsByType length", 0, marks.length);
    }

    public void testPlainMethodDeclaredAnnotationsByTypeEmpty() throws Exception {
        Mark[] marks = plainMethod().getDeclaredAnnotationsByType(Mark.class);
        assertEquals("plain method declared annotationsByType length", 0, marks.length);
    }

    public void testPlainMethodGetAnnotationNull() throws Exception {
        assertNull("plain method getAnnotation", plainMethod().getAnnotation(Mark.class));
    }

    public void testPlainMethodGetDeclaredAnnotationNull() throws Exception {
        assertNull("plain method getDeclaredAnnotation", plainMethod().getDeclaredAnnotation(Mark.class));
    }
}
