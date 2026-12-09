#!/usr/bin/env python3
"""A41 (aosp-art/libcore): (1) java.lang.reflect.Executable (Java 8 common superclass of Method/Constructor: apps call Executable.getParameterCount on a Method -> verifier failure) inserted between
AccessibleObject and AbstractMethod (no instance fields, layout unchanged); (2) java.lang.ProcessBuilder with Redirect/inheritIO from the project's patched 4.2.2 core (NoClassDefFoundError ProcessBuilder$Redirect).
Idempotent."""
import os, shutil
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
R = T + "/libcore/libart/src/main/java/java/lang/reflect/"
open(R + "Executable.java", "w").write('''package java.lang.reflect;

import java.lang.annotation.Annotation;

/** jbr [A41]: Java 8 superclass of Method and Constructor (empty of state; abstract members implemented by AbstractMethod's subclasses). */
public abstract class Executable extends AccessibleObject implements Member, GenericDeclaration {
    Executable() { }
    public abstract Class<?> getDeclaringClass();
    public abstract String getName();
    public abstract int getModifiers();
    public abstract Class<?>[] getParameterTypes();
    public abstract Class<?>[] getExceptionTypes();
    public abstract TypeVariable<?>[] getTypeParameters();
    public abstract Type[] getGenericParameterTypes();
    public abstract Annotation[][] getParameterAnnotations();
    public abstract boolean isVarArgs();
    public abstract boolean isSynthetic();
    public abstract String toGenericString();
    public int getParameterCount() { return getParameterTypes().length; }
}
''')
am = R + "AbstractMethod.java"
s = open(am, encoding="utf-8").read()
if "extends AccessibleObject {" in s:
    open(am, "w", encoding="utf-8").write(s.replace("public abstract class AbstractMethod extends AccessibleObject {", "public abstract class AbstractMethod extends Executable {   // jbr [A41]", 1)); print("AbstractMethod -> Executable")
pb_new = T + "/libcore/luni/src/main/java/java/lang/ProcessBuilder.java"
pb_old = SRC + "/aosp-4.2.2/libcore/luni/src/main/java/java/lang/ProcessBuilder.java"
t = open(pb_new, encoding="utf-8").read()
if "Redirect" not in t.replace("// jbr [A40]", ""):
    shutil.copy(pb_new, pb_new + ".5.1")
    shutil.copy(pb_old, pb_new); print("ProcessBuilder replaced by the 4.2.2 project version")

# AbstractMethod's package-private implementations must be public to satisfy Executable's public abstract declarations
s = open(am, encoding="utf-8").read(); o = s
for sig in ("    int getModifiers() {", "    boolean isVarArgs() {", "    boolean isSynthetic() {", "    Class<?> getDeclaringClass() {", "    Class<?>[] getParameterTypes() {", "    String toGenericString() {", "    Type[] getGenericParameterTypes() {"):
    if sig in s: s = s.replace(sig, "    public" + sig[3:], 1)
if s != o: open(am, "w", encoding="utf-8").write(s); print("AbstractMethod members public")
