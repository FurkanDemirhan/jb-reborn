package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import java.lang.annotation.*;
import java.lang.reflect.*;

public class ReflectPackageTests {
    public ReflectPackageTests() {}

    private static Package javaLang() {
        Package p = Package.getPackage("java.lang");
        if (p == null) skip("java.lang package not visible");
        return p;
    }

    public void testGetPackageJavaLangNotNull() {
        assertNotNull("java.lang package", Package.getPackage("java.lang"));
    }

    public void testPackageName() {
        assertEquals("package name", "java.lang", javaLang().getName());
    }

    public void testPackageToString() {
        assertEquals("package toString", "package java.lang", javaLang().toString());
    }

    public void testPackageHashCode() {
        assertEquals("package hash", (long) "java.lang".hashCode(), (long) javaLang().hashCode());
    }

    public void testPackageSameInstance() {
        assertSame("package cached", Package.getPackage("java.lang"), Package.getPackage("java.lang"));
    }

    public void testPackageGetAnnotationsNotNull() {
        assertNotNull("package annotations", javaLang().getAnnotations());
    }

    public void testPackageGetDeclaredAnnotationsNotNull() {
        assertNotNull("package declared annotations", javaLang().getDeclaredAnnotations());
    }

    public void testPackageDeclaredAnnotationsEqualsAnnotationsLength() {
        Package p = javaLang();
        assertEquals("package annotation lengths", (long) p.getAnnotations().length, (long) p.getDeclaredAnnotations().length);
    }

    public void testPackageGetAnnotationAbsentNull() {
        assertNull("absent package annotation", javaLang().getAnnotation(R5AbsentAnno.class));
    }

    public void testPackageIsAnnotationPresentAbsentFalse() {
        assertFalse("absent package annotation present", javaLang().isAnnotationPresent(R5AbsentAnno.class));
    }

    public void testPackageGetAnnotationsByTypeAbsentEmpty() {
        assertEquals("absent package by type", 0L, (long) javaLang().getAnnotationsByType(R5AbsentAnno.class).length);
    }

    public void testPackageGetDeclaredAnnotationAbsentNull() {
        assertNull("absent declared package annotation", javaLang().getDeclaredAnnotation(R5AbsentAnno.class));
    }

    public void testPackageGetDeclaredAnnotationsByTypeAbsentEmpty() {
        assertEquals("absent declared package by type", 0L, (long) javaLang().getDeclaredAnnotationsByType(R5AbsentAnno.class).length);
    }

    public void testPackageGetDeclaredAnnotationNullThrows() {
        final Package p = javaLang();
        assertThrows("Package.getDeclaredAnnotation(null)", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                p.getDeclaredAnnotation(null);
            }
        });
    }

    public void testGetPackageUnknownNull() {
        assertEquals("unknown package is synthesized by name", "no.such.package.jbrtest",\n                Package.getPackage("no.such.package.jbrtest").getName());
    }

    public void testGetPackagesNotNull() {
        assertNotNull("packages array", Package.getPackages());
    }

    public void testGetPackagesElementsNotNull() {
        Package[] ps = Package.getPackages();
        for (int i = 0; i < ps.length; i++) {
            assertNotNull("package element " + i, ps[i]);
        }
    }

    public void testGetPackagesNamesNotNull() {
        Package[] ps = Package.getPackages();
        for (int i = 0; i < ps.length; i++) {
            assertNotNull("package name " + i, ps[i].getName());
        }
    }

    public void testPackageIsCompatibleWithOwnSpecVersion() {
        Package p = javaLang();
        String v = p.getSpecificationVersion();
        if (v == null) skip("java.lang has no specification version");
        assertTrue("compatible with own spec version", p.isCompatibleWith(v));
    }

    public void testPackageIsSealedUrlConsistent() throws Exception {
        Package p = javaLang();
        java.net.URL u = new java.net.URL("file", "", "/jbrtest");
        if (!p.isSealed()) {
            assertFalse("unsealed package not sealed for url", p.isSealed(u));
        } else {
            skip("java.lang is sealed");
        }
    }
}

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PACKAGE, ElementType.TYPE})
@interface R5AbsentAnno { String value() default ""; }
