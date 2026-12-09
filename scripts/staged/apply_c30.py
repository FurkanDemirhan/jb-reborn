#!/usr/bin/env python3
"""C30 (staged): toolbox chmod accepts symbolic modes ("+x", "u+rwx,go-w", "a=r") like toybox (Android 6+). Apps run
`chmod +x <helper>` through ProcessBuilder; 4.2 answered "Bad mode" and left the helper non-executable (EACCES on exec)."""
import os
ROOT = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = ROOT + "/aosp-4.2.2/system/core/toolbox/chmod.c"; s = open(p).read()
helper = r'''
/* jbr [compat]: symbolic modes, toybox syntax subset: clause[,clause...], clause = [ugoa]*[+-=][rwxXst]*.
 * shortcut: an empty "who" means "a" (toybox masks with the umask) */
static int jbr_symbolic(const char* spec, mode_t cur, mode_t* out)
{
    mode_t m = cur & 07777;
    const char* p = spec;
    while (*p) {
        int who = 0;
        for (; *p == 'u' || *p == 'g' || *p == 'o' || *p == 'a'; p++)
            who |= *p == 'u' ? 04700 : *p == 'g' ? 02070 : *p == 'o' ? 01007 : 07777;
        if (who == 0) who = 07777;
        if (*p != '+' && *p != '-' && *p != '=') return -1;
        while (*p == '+' || *p == '-' || *p == '=') {
            char op = *p++;
            mode_t bits = 0;
            for (; *p && *p != ',' && *p != '+' && *p != '-' && *p != '='; p++) {
                switch (*p) {
                case 'r': bits |= 0444; break;
                case 'w': bits |= 0222; break;
                case 'x': bits |= 0111; break;
                case 'X': if (S_ISDIR(cur) || (cur & 0111)) bits |= 0111; break;
                case 's': bits |= 06000; break;
                case 't': bits |= 01000; break;
                default: return -1;
                }
            }
            bits &= who;
            if (op == '+') m |= bits;
            else if (op == '-') m &= ~bits;
            else m = (m & ~(who & 07777)) | bits;
        }
        if (*p == ',') p++;
    }
    *out = m;
    return 0;
}
'''
already = "jbr_symbolic" in s
if not already: s = s.replace("int chmod_main(int argc, char **argv)", helper + "\nint chmod_main(int argc, char **argv)", 1)
old = '''        else {
            fprintf(stderr, "Bad mode\\n");
            return 10;
        }'''
new = '''        else {
            /* jbr [compat]: not octal -> symbolic mode, applied per file */
            if (recursive) {
                fprintf(stderr, "Bad mode (symbolic modes are not supported with -R)\\n");
                return 10;
            }
            for (i = 2; i < argc; i++) {
                struct stat st;
                mode_t nm;
                if (stat(argv[i], &st) < 0 || jbr_symbolic(argv[1], st.st_mode, &nm) < 0) {
                    fprintf(stderr, "Bad mode or file %s\\n", argv[i]);
                    return 10;
                }
                if (chmod(argv[i], nm) < 0) {
                    fprintf(stderr, "Unable to chmod %s: %s\\n", argv[i], strerror(errno));
                    return 10;
                }
            }
            return 0;
        }'''
if not already: assert old in s, "anchor"; s = s.replace(old, new, 1)
if "#include <sys/stat.h>" not in s: s = s.replace("#include <stdio.h>", "#include <stdio.h>\n#include <sys/stat.h>", 1)
open(p, "w").write(s); print("C30 chmod applied")
# J1f: java8.jar with java.util.JbrArrays (Stream.of / sorted() / node spliterators); overlap.list unchanged (new class only)
import os, shutil
shutil.copy("/Volumes/Android-Source/scripts/staged/c30-bin/java8-j1f.jar", ROOT + "/aosp-4.2.2/libcore/jbr-java8/java8.jar")
print("J1f java8.jar published")
# J1f libcore half: java.util.Arrays.stream/spliterator (Java 8) for apps; javac 7 compiles them against COMPILE-ONLY stubs
# of the stream types (artifacts/scratch/c30/stubs, deleted from core before dexing via overlap.list), bodies call JbrArrays
LJ = ROOT + "/aosp-4.2.2/libcore/luni/src/main/java/"
for dp, dn, fn in os.walk("/Volumes/Android-Source/scripts/staged/c30-stubs"):
    for f in fn:
        rel = os.path.relpath(os.path.join(dp, f), "/Volumes/Android-Source/scripts/staged/c30-stubs")
        os.makedirs(os.path.dirname(LJ + rel), exist_ok=True); shutil.copy(os.path.join(dp, f), LJ + rel)
ap = LJ + "java/util/Arrays.java"; a = open(ap).read()
if "jbr [J1f, Java 8]" not in a:
    members = "    /**\n     * jbr [J1f, Java 8]: streams/spliterators over arrays (implemented by java.util.JbrArrays in java8.jar).\n     * @hide\n     */\n"
    for t, st, sp in (("<T> ", "java.util.stream.Stream<T>", "Spliterator<T>"), ("", "java.util.stream.IntStream", "Spliterator.OfInt"),
                      ("", "java.util.stream.LongStream", "Spliterator.OfLong"), ("", "java.util.stream.DoubleStream", "Spliterator.OfDouble")):
        arr = {"java.util.stream.Stream<T>": "T[]", "java.util.stream.IntStream": "int[]", "java.util.stream.LongStream": "long[]", "java.util.stream.DoubleStream": "double[]"}[st]
        for name, ret in (("stream", st), ("spliterator", sp)):
            members += "    /** @hide */\n    public static %s%s %s(%s array) { return JbrArrays.%s(array, 0, array.length); }\n" % (t, ret, name, arr, name)
            members += "    /** @hide */\n    public static %s%s %s(%s array, int startInclusive, int endExclusive) { return JbrArrays.%s(array, startInclusive, endExclusive); }\n" % (t, ret, name, arr, name)
    members += "    /** @hide jbr [J1f, Java 8] */\n    public static <T> void setAll(T[] array, java.util.function.IntFunction<? extends T> generator) { if (generator == null) throw new NullPointerException(); for (int i = 0; i < array.length; i++) array[i] = generator.apply(i); }\n"
    members += "    /** @hide */\n    public static void setAll(int[] array, java.util.function.IntUnaryOperator generator) { if (generator == null) throw new NullPointerException(); for (int i = 0; i < array.length; i++) array[i] = generator.applyAsInt(i); }\n"
    members += "    /** @hide */\n    public static void setAll(long[] array, java.util.function.IntToLongFunction generator) { if (generator == null) throw new NullPointerException(); for (int i = 0; i < array.length; i++) array[i] = generator.applyAsLong(i); }\n"
    members += "    /** @hide */\n    public static void setAll(double[] array, java.util.function.IntToDoubleFunction generator) { if (generator == null) throw new NullPointerException(); for (int i = 0; i < array.length; i++) array[i] = generator.applyAsDouble(i); }\n"
    members += "    /** @hide */\n    public static <T> void parallelSetAll(T[] array, java.util.function.IntFunction<? extends T> generator) { setAll(array, generator); }\n"
    members += "    /** @hide */\n    public static void parallelSetAll(int[] array, java.util.function.IntUnaryOperator generator) { setAll(array, generator); }\n"
    members += "    /** @hide */\n    public static void parallelSetAll(long[] array, java.util.function.IntToLongFunction generator) { setAll(array, generator); }\n"
    members += "    /** @hide */\n    public static void parallelSetAll(double[] array, java.util.function.IntToDoubleFunction generator) { setAll(array, generator); }\n"
    a = a.replace("    // jbr-stubgen begin", members + "\n    // jbr-stubgen begin", 1); open(ap, "w").write(a); print("Arrays.stream/spliterator added")
ol = ROOT + "/aosp-4.2.2/libcore/jbr-java8/overlap.list"; lines = open(ol).read().split()
for x in ("java/util/stream/Stream.class", "java/util/stream/IntStream.class", "java/util/stream/LongStream.class", "java/util/stream/DoubleStream.class",
          "java/util/Spliterator.class", "java/util/Spliterator$*", "java/util/JbrArrays.class", "java/util/function/IntFunction.class", "java/util/function/IntUnaryOperator.class",
          "java/util/function/IntToLongFunction.class", "java/util/function/IntToDoubleFunction.class"):
    if x not in lines: lines.append(x)
open(ol, "w").write("\n".join(sorted(lines)) + "\n"); print("overlap.list updated")

