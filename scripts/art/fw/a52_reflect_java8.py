#!/usr/bin/env python3
"""A52 (aosp-art/libcore): java.lang.reflect.Parameter (+ MalformedParametersException, Executable.getParameters), Java 8 annotation lookups
(getAnnotationsByType / getDeclaredAnnotation(sByType) on Class, AccessibleObject (Method/Constructor/Field), Package), Class.toGenericString.
Parameter names are not recorded in dex on this platform: getName() is "arg<i>" and isNamePresent() false (exactly what Android 8+ answers for apps built without -parameters).  Idempotent."""
import os, re
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
L = T + "/libcore/"
def rw(path, fn):
    s = open(path).read(); n = fn(s)
    if n != s: open(path, "w").write(n); print("patched", path.replace(L, ""))

R = L + "libart/src/main/java/java/lang/reflect/"
open(R + "MalformedParametersException.java", "w").write('''package java.lang.reflect;

/** jbr [A52] */
public class MalformedParametersException extends RuntimeException {
    private static final long serialVersionUID = 20130919L;
    public MalformedParametersException() { }
    public MalformedParametersException(String reason) { super(reason); }
}
''')
open(R + "Parameter.java", "w").write('''package java.lang.reflect;

import java.lang.annotation.Annotation;

/** jbr [A52]: java.lang.reflect.Parameter (API 26) over Executable.getParameterTypes()/getParameterAnnotations(); no parameter names in dex -> "arg<i>". */
public final class Parameter implements AnnotatedElement {
    private final Executable executable;
    private final int index;

    Parameter(Executable executable, int index) { this.executable = executable; this.index = index; }

    public boolean isNamePresent() { return false; }
    public String getName() { return "arg" + index; }
    public int getModifiers() { return 0; }
    public boolean isImplicit() { return false; }
    public boolean isSynthetic() { return false; }
    public boolean isVarArgs() { return executable.isVarArgs() && index == executable.getParameterTypes().length - 1; }
    public Executable getDeclaringExecutable() { return executable; }
    public Class<?> getType() { return executable.getParameterTypes()[index]; }
    public Type getParameterizedType() {
        Type[] g = executable.getGenericParameterTypes();
        return index < g.length ? g[index] : getType();
    }

    private Annotation[] own() {
        Annotation[][] all = executable.getParameterAnnotations();
        return index < all.length ? all[index] : new Annotation[0];
    }
    public <T extends Annotation> T getAnnotation(Class<T> annotationType) {
        if (annotationType == null) throw new NullPointerException();
        for (Annotation a : own()) if (annotationType.isInstance(a)) return annotationType.cast(a);
        return null;
    }
    public Annotation[] getAnnotations() { return own().clone(); }
    public Annotation[] getDeclaredAnnotations() { return getAnnotations(); }
    public <T extends Annotation> T getDeclaredAnnotation(Class<T> annotationType) { return getAnnotation(annotationType); }
    public <T extends Annotation> T[] getAnnotationsByType(Class<T> annotationType) {
        java.util.ArrayList<T> l = new java.util.ArrayList<T>();
        for (Annotation a : own()) if (annotationType.isInstance(a)) l.add(annotationType.cast(a));
        return l.toArray((T[]) Array.newInstance(annotationType, l.size()));
    }
    public <T extends Annotation> T[] getDeclaredAnnotationsByType(Class<T> annotationType) { return getAnnotationsByType(annotationType); }
    public boolean isAnnotationPresent(Class<? extends Annotation> annotationType) { return getAnnotation(annotationType) != null; }

    @Override public boolean equals(Object o) {
        return o instanceof Parameter && ((Parameter) o).executable.equals(executable) && ((Parameter) o).index == index;
    }
    @Override public int hashCode() { return executable.hashCode() ^ index; }
    @Override public String toString() {
        Type t = getParameterizedType();
        String tn = t instanceof Class ? ((Class<?>) t).getName() : t.toString();
        if (isVarArgs()) tn = tn.replaceFirst("\\\\[\\\\]$", "...");
        return tn + " " + getName();
    }
}
''')
def ex(s):
    if "getParameters" in s: return s
    s = s.replace("    public abstract String toGenericString();", "    public abstract String toGenericString();\n    public abstract Type[] getGenericExceptionTypes();")
    return s.replace("    public int getParameterCount() { return getParameterTypes().length; }",
        "    public int getParameterCount() { return getParameterTypes().length; }\n    public Parameter[] getParameters() {\n        Parameter[] p = new Parameter[getParameterCount()];\n        for (int i = 0; i < p.length; i++) p[i] = new Parameter(this, i);\n        return p;\n    }")
rw(R + "Executable.java", ex)
rw(R + "AbstractMethod.java", lambda s: s.replace("\n    Type[] getGenericExceptionTypes() {", "\n    public Type[] getGenericExceptionTypes() {"))

BY_TYPE = '''
    // jbr [A52]: Java 8 AnnotatedElement lookups (no @Repeatable containers on this platform)
    public <A extends java.lang.annotation.Annotation> A[] getAnnotationsByType(Class<A> annotationType) {
        java.util.ArrayList<A> l = new java.util.ArrayList<A>();
        for (java.lang.annotation.Annotation a : getAnnotations()) if (annotationType.isInstance(a)) l.add(annotationType.cast(a));
        return l.toArray((A[]) java.lang.reflect.Array.newInstance(annotationType, l.size()));
    }
    public <A extends java.lang.annotation.Annotation> A getDeclaredAnnotation(Class<A> annotationType) {
        if (annotationType == null) throw new NullPointerException();
        for (java.lang.annotation.Annotation a : getDeclaredAnnotations()) if (annotationType.isInstance(a)) return annotationType.cast(a);
        return null;
    }
    public <A extends java.lang.annotation.Annotation> A[] getDeclaredAnnotationsByType(Class<A> annotationType) {
        java.util.ArrayList<A> l = new java.util.ArrayList<A>();
        for (java.lang.annotation.Annotation a : getDeclaredAnnotations()) if (annotationType.isInstance(a)) l.add(annotationType.cast(a));
        return l.toArray((A[]) java.lang.reflect.Array.newInstance(annotationType, l.size()));
    }
'''
def ao(s):
    if "getAnnotationsByType" in s: return s
    k = s.rindex("}"); return s[:k] + BY_TYPE + s[k:]
rw(R + "AccessibleObject.java", ao)

def cls(s):
    # NOTE: java.lang.Class has a HARD-CODED vtable length in the ART runtime (mirror::Class::ClassClassSize, patched by A36 to 66+2).  Any new
    # virtual method on Class makes dex2oat/zygote abort at startup ("Check failed: java_lang_Class.Get() == Class_class").  So only the generated
    # stub Class.getAnnotationsByType (already counted) is replaced by a real body; getDeclaredAnnotation(sByType)/toGenericString are NOT added.
    if "jbr [A52]" in s: return s
    stub = re.compile(r"(public <A extends java\.lang\.annotation\.Annotation> A\[\] getAnnotationsByType\(Class<A> p0\)) \{ return null; \}")
    real = (" { // jbr [A52]\n            java.util.ArrayList<A> l = new java.util.ArrayList<A>();\n"
            "            for (java.lang.annotation.Annotation a : getAnnotations()) if (p0.isInstance(a)) l.add(p0.cast(a));\n"
            "            return l.toArray((A[]) java.lang.reflect.Array.newInstance(p0, l.size())); }")
    return stub.sub(lambda m: m.group(1) + real, s)
rw(L + "libart/src/main/java/java/lang/Class.java", cls)

def pkg(s):
    if "jbr [A52]" in s: return s
    for sig, body in (("getAnnotationsByType", None), ("getDeclaredAnnotation", None), ("getDeclaredAnnotationsByType", None)):
        s = re.sub(r"\n[^\n]*\n[^\n]*\n[^\n]*\n[^\n]*\n    public <A extends java\.lang\.annotation\.Annotation> A(\[\])? %s\(Class<A> p0\) \{ return null; \}\n" % sig, "\n", s) if False else s
    return s
PKG = L + "luni/src/main/java/java/lang/Package.java"
s = open(PKG).read()
if "jbr [A52]" not in s:
    s = re.sub(r"    public <A extends java\.lang\.annotation\.Annotation> A(\[\])? (getAnnotationsByType|getDeclaredAnnotation|getDeclaredAnnotationsByType)\(Class<A> p0\) \{ return null; \}\n", "", s)
    k = s.rindex("}"); s = s[:k] + "    // jbr [A52]\n" + BY_TYPE + s[k:]
    open(PKG, "w").write(s); print("patched Package")
