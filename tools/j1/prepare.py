#!/usr/bin/env python3
"""J1 source preparation: copy the selected Android 10 (ojluni) sources into artifacts/java8/src, remove / patch the ICU4J- and
sun.util.calendar-dependent parts of java.time, then lay our replacement files (overlay/j1) on top.  Run by tools/j1/build.sh."""
import os, re, shutil, sys
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OJ = os.path.join(R, "ref/android-10/libcore/ojluni/src/main/java")
OUT = os.path.join(R, "artifacts/java8/src")
shutil.rmtree(OUT, ignore_errors=True); os.makedirs(OUT)

def cp(rel):
    src = os.path.join(OJ, rel); dst = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(dst), exist_ok=True); shutil.copyfile(src, dst)
def cptree(rel):
    for dp, dn, fn in os.walk(os.path.join(OJ, rel)):
        for f in fn:
            if f.endswith(".java"): cp(os.path.relpath(os.path.join(dp, f), OJ))

# ---- J1a: function, streams, Optional*, Spliterator*, the Java 8 collection interfaces
for d in ("java/util/function", "java/util/stream", "java/time"): cptree(d)
for f in ("Optional OptionalDouble OptionalInt OptionalLong Spliterator Spliterators PrimitiveIterator StringJoiner Comparator Comparators "
          "Iterator Collection List Map DoubleSummaryStatistics IntSummaryStatistics LongSummaryStatistics").split():
    cp("java/util/%s.java" % f)
cp("java/lang/Iterable.java")

def rd(rel): return open(os.path.join(OUT, rel)).read()
def wr(rel, s): open(os.path.join(OUT, rel), "w").write(s)
def sub(rel, pattern, repl, flags=re.S, count=1):
    s = rd(rel); n, c = re.subn(pattern, repl, s, count=count, flags=flags)
    if c == 0: sys.exit("patch did not apply: %s :: %s" % (rel, pattern[:60]))
    wr(rel, n)
def drop_imports(rel, prefixes):
    s = rd(rel)
    for p in prefixes: s = re.sub(r"^import %s[^;]*;\n" % re.escape(p), "", s, flags=re.M)
    wr(rel, s)

T = "java/time/"
# ---- J1b: java.time without ICU4J / sun.util.calendar
for f in ("chrono/HijrahChronology chrono/HijrahDate chrono/HijrahEra chrono/JapaneseChronology chrono/JapaneseDate chrono/JapaneseEra").split():
    os.remove(os.path.join(OUT, T + f + ".java"))
sub(T + "chrono/AbstractChronology.java", r"\s*registerChrono\(HijrahChronology\.INSTANCE\);\s*registerChrono\(JapaneseChronology\.INSTANCE\);", "\n")
# the provider that read ICU4J: replaced by overlay/j1/java/time/zone/IcuZoneRulesProvider.java (same class name)
# ChronoField / IsoFields / WeekFields: display names without DateTimePatternGenerator
drop_imports(T + "temporal/ChronoField.java", ["android.icu."])
sub(T + "temporal/ChronoField.java", r"// Android-changed: use ICU names\..*?return icuName != null && !icuName\.isEmpty\(\) \? icuName : name;", "return name;")
s = rd(T + "temporal/ChronoField.java")
i = s.index("private static int getIcuFieldNumber"); i = s.rfind("/**", 0, i)
j = s.index("\n    }\n", s.index("private static int getIcuFieldNumber")) + len("\n    }\n")
wr(T + "temporal/ChronoField.java", s[:i] + s[j:])
drop_imports(T + "temporal/IsoFields.java", ["android.icu."])
sub(T + "temporal/IsoFields.java", r"// Android-changed: Use ICU name values\..*?return icuName != null && !icuName\.isEmpty\(\) \? icuName : toString\(\);", "return toString();")
drop_imports(T + "temporal/WeekFields.java", ["android.icu."])
sub(T + "temporal/WeekFields.java", r"// Android-changed: get Week data from ICU4J.*?return WeekFields\.of\(dow, weekData\.minimalDaysInFirstWeek\);",
    "java.util.Calendar cal = java.util.Calendar.getInstance(locale);\n        DayOfWeek dow = DayOfWeek.SUNDAY.plus(cal.getFirstDayOfWeek() - 1);\n        return WeekFields.of(dow, cal.getMinimalDaysInFirstWeek());")
sub(T + "temporal/WeekFields.java", r"// Android-changed: Use ICU name values\..*?return icuName != null && !icuName\.isEmpty\(\) \? icuName : name;", "return name;")

# AbstractChronology: PlatformLogger -> stderr;  Ser: no Japanese/Hijrah serialization
drop_imports(T + "chrono/AbstractChronology.java", ["sun.util.logging."])
sub(T + "chrono/AbstractChronology.java", r"PlatformLogger logger = PlatformLogger\.getLogger\(\"java\.time\.chrono\"\);\s*logger\.warning\(", "System.err.println(")
s2 = rd(T + "chrono/Ser.java")
for pat in (r"            case JAPANESE_DATE_TYPE:\n                \(\(JapaneseDate\) object\)\.writeExternal\(out\);\n                break;\n",
            r"            case JAPANESE_ERA_TYPE:\n                \(\(JapaneseEra\) object\)\.writeExternal\(out\);\n                break;\n",
            r"            case HIJRAH_DATE_TYPE:\n                \(\(HijrahDate\) object\)\.writeExternal\(out\);\n                break;\n",
            r"            case JAPANESE_DATE_TYPE:  return JapaneseDate\.readExternal\(in\);\n", r"            case JAPANESE_ERA_TYPE: return JapaneseEra\.readExternal\(in\);\n",
            r"            case HIJRAH_DATE_TYPE: return HijrahDate\.readExternal\(in\);\n"):
    s2, c = re.subn(pat, "", s2)
    if c == 0: sys.exit("Ser patch failed: " + pat[:50])
wr(T + "chrono/Ser.java", s2)
# DateTimeTextProvider: names through CalendarDataUtility (overlay), no Japanese era, English quarter names
D = T + "format/DateTimeTextProvider.java"
drop_imports(D, ["android.icu.", "java.time.chrono.JapaneseChronology"])
s = rd(D).replace("chrono == JapaneseChronology.INSTANCE", "false"); wr(D, s)
sub(D, r"ICUResourceBundle rb = \(ICUResourceBundle\) UResourceBundle.*?styleMap\.put\(TextStyle\.NARROW_STANDALONE, extractQuarters\(standaloneRb, \"narrow\"\)\);",
    'String[] qFull = {"1st quarter", "2nd quarter", "3rd quarter", "4th quarter"};\n            String[] qAbbr = {"Q1", "Q2", "Q3", "Q4"};\n            String[] qNarrow = {"1", "2", "3", "4"};\n'
    '            styleMap.put(TextStyle.FULL, quarters(qFull));\n            styleMap.put(TextStyle.FULL_STANDALONE, quarters(qFull));\n            styleMap.put(TextStyle.SHORT, quarters(qAbbr));\n'
    '            styleMap.put(TextStyle.SHORT_STANDALONE, quarters(qAbbr));\n            styleMap.put(TextStyle.NARROW, quarters(qNarrow));\n            styleMap.put(TextStyle.NARROW_STANDALONE, quarters(qNarrow));')
sub(D, r"private static Map<Long, String> extractQuarters\(ICUResourceBundle rb, String key\) \{.*?return map;\n    \}",
    "private static Map<Long, String> quarters(String[] names) {\n        Map<Long, String> map = new HashMap<>();\n        for (int q = 0; q < names.length; q++) {\n            map.put((long) (q + 1), names[q]);\n        }\n        return map;\n    }")
# DateTimeFormatterBuilder: localized pattern, zone names, chronology names
F = T + "format/DateTimeFormatterBuilder.java"
drop_imports(F, ["android.icu."])
sub(F, r"String pattern = Calendar\.getDateTimeFormatString\(.*?convertStyle\(dateStyle\), convertStyle\(timeStyle\)\);",
    "int ds = convertStyle(dateStyle), ts = convertStyle(timeStyle);\n        java.text.DateFormat df = (ds >= 0 && ts >= 0) ? java.text.DateFormat.getDateTimeInstance(ds, ts, locale)\n"
    "                : (ds >= 0 ? java.text.DateFormat.getDateInstance(ds, locale) : java.text.DateFormat.getTimeInstance(ts, locale));\n"
    "        String pattern = ((java.text.SimpleDateFormat) df).toPattern();")
sub(F, r"private static final TimeZoneNames\.NameType\[\] TYPES = .*?private static final TimeZoneNames\.NameType\[\] SHORT_TYPES = new TimeZoneNames\.NameType\[\] \{.*?\};", "")
sub(F, r"TimeZoneNames timeZoneNames = TimeZoneNames\.getInstance\(locale\);\s*names = new String\[TYPES\.length \+ 1\];.*?names\[5\] = names\[0\]; // use the id\s*\}\s*// END Android-changed: use ICU TimeZoneNames instead of TimeZoneNameUtility\.",
    "TimeZone jtz = TimeZone.getTimeZone(id);\n                names = new String[7];\n                names[0] = id;\n                names[1] = jtz.getDisplayName(false, TimeZone.LONG, locale);\n                names[2] = jtz.getDisplayName(false, TimeZone.SHORT, locale);\n"
    "                names[3] = jtz.getDisplayName(true, TimeZone.LONG, locale);\n                names[4] = jtz.getDisplayName(true, TimeZone.SHORT, locale);\n                names[5] = names[1];\n                names[6] = names[2];\n                // jbr [J1b]: zone names from java.util.TimeZone\n")
sub(F, r"TimeZoneNames timeZoneNames = TimeZoneNames\.getInstance\(locale\);\s*long now = System\.currentTimeMillis\(\);.*?// END Android-changed: use ICU TimeZoneNames to get Zone names\.",
    "for (String zid : regionIds) {\n                    tree.add(zid, zid);    // don't convert zid -> metazone\n                    TimeZone jtz = TimeZone.getTimeZone(zid);\n"
    "                    String[] nm = { jtz.getDisplayName(false, TimeZone.LONG, locale), jtz.getDisplayName(false, TimeZone.SHORT, locale),\n"
    "                                    jtz.getDisplayName(true, TimeZone.LONG, locale), jtz.getDisplayName(true, TimeZone.SHORT, locale) };\n"
    "                    for (String n : nm) {\n                        if (n != null) tree.add(n, zid);\n                    }\n                }\n                // jbr [J1b]: zone names from java.util.TimeZone")
sub(F, r"LocaleDisplayNames displayNames = LocaleDisplayNames\.getInstance\(ULocale\.forLocale\(locale\)\);\s*String name = displayNames\.keyValueDisplayName\(\"calendar\", chrono\.getCalendarType\(\)\);",
    "String name = null;   // jbr [J1b]: calendar names are not localised")
# ---- J1c: java.nio.file API (Android 10 sources) + Java 7 SeekableByteChannel; the provider is ours (overlay/j1/sun/nio/fs)
cptree("java/nio/file")
cp("java/nio/channels/SeekableByteChannel.java")
# ---- J1d: Java 8 concurrency + Base64/SplittableRandom (they REPLACE 4.2's jsr166 ConcurrentHashMap/ForkJoin*/ThreadLocalRandom/LockSupport
#      in core via overlap.list; libcore Thread gained threadLocalRandom{Seed,Probe,SecondarySeed} + inheritedAccessControlContext,
#      libcore Unsafe gained load/store/fullFence)
for f in ("ConcurrentHashMap CompletableFuture CompletionStage CompletionException ForkJoinPool ForkJoinTask ForkJoinWorkerThread "
          "RecursiveAction RecursiveTask CountedCompleter ThreadLocalRandom Helpers").split():
    if os.path.exists(os.path.join(OJ, "java/util/concurrent/%s.java" % f)): cp("java/util/concurrent/%s.java" % f)
for f in "LockSupport StampedLock".split(): cp("java/util/concurrent/locks/%s.java" % f)
for f in "Striped64 LongAdder DoubleAdder LongAccumulator DoubleAccumulator".split(): cp("java/util/concurrent/atomic/%s.java" % f)
for f in "Base64 SplittableRandom".split(): cp("java/util/%s.java" % f)
for f in "SafeVarargs FunctionalInterface".split(): cp("java/lang/%s.java" % f)
FJWT = "java/util/concurrent/ForkJoinWorkerThread.java"
s_ = rd(FJWT).replace('getDeclaredField("threadLocals")', 'getDeclaredField("localValues")').replace('getDeclaredField("inheritableThreadLocals")', 'getDeclaredField("inheritableValues")')
wr(FJWT, s_)
# ART's @CovariantReturnType makes a 2nd keySet() returning KeySetView; javac does the same with a covariant override + bridge
sub("java/util/concurrent/ConcurrentHashMap.java", r"\s*@dalvik\.annotation\.codegen\.CovariantReturnType\(returnType = KeySetView\.class, presentAfter = 28\)\s*public Set<K> keySet\(\) \{",
    "\n    public KeySetView<K,V> keySet() {   // jbr: covariant return + javac bridge = both descriptors (ART's CovariantReturnType)")
# ---- J1e: Java 8/9 core members that javac 7 cannot express in libcore: CharSequence.chars()/codePoints() and Type.getTypeName()
#      (default methods -> REPLACE core's interfaces via overlap.list), UncheckedIOException; ClassValue + Stream.toList/takeWhile/dropWhile
#      are ours (overlay/j1, patch below).  libcore-side members (ThreadLocal.withInitial, getParameterCount, ...) are in libcore.
cp("java/lang/CharSequence.java")
cp("java/lang/reflect/Type.java")
cp("java/io/UncheckedIOException.java")
sub("java/util/stream/Stream.java", r"(\n    /\*\*\n     \* Returns a stream consisting of the elements of this stream that match)",
    r"""
    /** jbr [J1e, Java 16]: unmodifiable list of the elements (nulls allowed). */
    @SuppressWarnings("unchecked")
    default java.util.List<T> toList() {
        return (java.util.List<T>) java.util.Collections.unmodifiableList(new java.util.ArrayList<>(java.util.Arrays.asList(this.toArray())));
    }

    /** jbr [J1e, Java 9]: the longest prefix whose elements match {@code predicate} (sequential semantics). */
    default Stream<T> takeWhile(java.util.function.Predicate<? super T> predicate) {
        java.util.Objects.requireNonNull(predicate);
        final java.util.Spliterator<T> s = spliterator();
        return StreamSupport.stream(new java.util.Spliterators.AbstractSpliterator<T>(s.estimateSize(),
                s.characteristics() & ~(java.util.Spliterator.SIZED | java.util.Spliterator.SUBSIZED)) {
            private boolean done;
            private T cur;
            @Override public boolean tryAdvance(java.util.function.Consumer<? super T> action) {
                if (done || !s.tryAdvance(t -> cur = t) || !predicate.test(cur)) { done = true; cur = null; return false; }
                T t = cur; cur = null; action.accept(t); return true;
            }
        }, isParallel()).onClose(this::close);
    }

    /** jbr [J1e, Java 9]: the remaining elements after the longest prefix that matches {@code predicate}. */
    default Stream<T> dropWhile(java.util.function.Predicate<? super T> predicate) {
        java.util.Objects.requireNonNull(predicate);
        final java.util.Spliterator<T> s = spliterator();
        return StreamSupport.stream(new java.util.Spliterators.AbstractSpliterator<T>(s.estimateSize(),
                s.characteristics() & ~(java.util.Spliterator.SIZED | java.util.Spliterator.SUBSIZED)) {
            private boolean dropping = true;
            private T cur;
            @Override public boolean tryAdvance(java.util.function.Consumer<? super T> action) {
                if (dropping) {
                    dropping = false;
                    while (s.tryAdvance(t -> cur = t)) {
                        if (!predicate.test(cur)) { T t = cur; cur = null; action.accept(t); return true; }
                    }
                    cur = null; return false;
                }
                return s.tryAdvance(action);
            }
        }, isParallel()).onClose(this::close);
    }
\1""")
# ---- J1f: 4.2's core java.util.Arrays is Java 7 -> the A10 stream sources' calls to Arrays.stream/spliterator/parallelSort
#      (Stream.of, IntStream.of, sorted(), Nodes/SpinedBuffer) go to java.util.JbrArrays (overlay/j1)
for dp_, dn_, fn_ in os.walk(OUT):
    for f_ in fn_:
        if f_.endswith(".java"):
            pth = os.path.join(dp_, f_); t_ = open(pth).read()
            n_ = re.sub(r"\bArrays\.(stream|spliterator|parallelSort)\(", r"java.util.JbrArrays.\1(", t_)
            if n_ != t_: open(pth, "w").write(n_)
# ---- our replacement / additional files win
ov = os.path.join(R, "overlay/j1")
for dp, dn, fn in os.walk(ov):
    for f in fn:
        if f.endswith(".java"):
            rel = os.path.relpath(os.path.join(dp, f), ov); dst = os.path.join(OUT, rel)
            os.makedirs(os.path.dirname(dst), exist_ok=True); shutil.copyfile(os.path.join(dp, f), dst)
n = sum(len(fn) for _, _, fn in os.walk(OUT)); print("prepared %d source files in %s" % (n, OUT))
