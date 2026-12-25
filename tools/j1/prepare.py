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

# AbstractChronology: PlatformLogger -> stderr
drop_imports(T + "chrono/AbstractChronology.java", ["sun.util.logging."])
sub(T + "chrono/AbstractChronology.java", r"PlatformLogger logger = PlatformLogger\.getLogger\(\"java\.time\.chrono\"\);\s*logger\.warning\(", "System.err.println(")

# ---- Japanese calendar without sun.util.calendar: the eras are a table and dates are derived from LocalDate
E = T + "chrono/JapaneseEra.java"
drop_imports(E, ["sun.util.calendar."])
sub(E, r"static final sun\.util\.calendar\.Era\[\] ERA_CONFIG;\n", "private static final String[] ERA_NAMES = {\"Meiji\", \"Taisho\", \"Showa\", \"Heisei\", \"Reiwa\"};\n")
sub(E, r"static \{\s*ERA_CONFIG = .*?\n    \};\n", "static {\n        KNOWN_ERAS = new JapaneseEra[] { MEIJI, TAISHO, SHOWA, HEISEI, REIWA };\n    };\n")
sub(E, r"sun\.util\.calendar\.Era getPrivateEra\(\) \{.*?\n    \}\n",
    "/** first day of the era */\n    LocalDate since() {\n        return since;\n    }\n\n    /** the latest era that has started on {@code date}, or null before Meiji */\n"
    "    static JapaneseEra eraFor(LocalDate date) {\n        for (int i = KNOWN_ERAS.length - 1; i >= 0; i--) {\n            if (date.compareTo(KNOWN_ERAS[i].since) >= 0) {\n                return KNOWN_ERAS[i];\n            }\n        }\n        return null;\n    }\n")
s_ = rd(E)
i_ = s_.index("static JapaneseEra toJapaneseEra("); i_ = s_.rfind("/**", 0, i_)
j_ = s_.index("\n    }\n", s_.index("static sun.util.calendar.Era privateEraFrom(")) + len("\n    }\n")
wr(E, s_[:i_] + s_[j_:])
sub(E, r"return ERA_CONFIG\[ordinal\(getValue\(\)\)\]\.getAbbreviation\(\);", "return ERA_NAMES[ordinal(getValue())].substring(0, 1);")
sub(E, r"return ERA_CONFIG\[ordinal\(getValue\(\)\)\]\.getName\(\);", "return ERA_NAMES[ordinal(getValue())];")
sub(E, r"if \(getValue\(\) > N_ERA_CONSTANTS - ERA_OFFSET\) \{.*?\.format\(this == MEIJI \? MEIJI_6_ISODATE : since\);",
    "Objects.requireNonNull(locale, \"locale\");   // jbr: English names, like the other java.time names here\n        return style.asNormal() == TextStyle.NARROW ? getAbbreviation() : getName();")

C = T + "chrono/JapaneseChronology.java"
drop_imports(C, ["sun.util.calendar."])
sub(C, r"static final LocalGregorianCalendar JCAL =\s*\(LocalGregorianCalendar\) CalendarSystem\.forName\(\"japanese\"\);", "")
sub(C, r"int gregorianYear = jera\.getPrivateEra\(\)\.getSinceDate\(\)\.getYear\(\) \+ yearOfEra - 1;", "int gregorianYear = jera.since().getYear() + yearOfEra - 1;")
sub(C, r"LocalGregorianCalendar\.Date jdate = JCAL\.newCalendarDate\(null\);.*?if \(JapaneseChronology\.JCAL\.validate\(jdate\)\) \{",
    "if (yearOfEra > 0 && JapaneseEra.eraFor(LocalDate.of(gregorianYear, 1, 1)) == jera) {")
sub(C, r"case YEAR_OF_ERA: \{\s*// Android-changed: use #createCalendar.*?Year\.MAX_VALUE - startYear\);\s*\}",
    "case YEAR_OF_ERA: {\n                // the shortest era (Taisho) has 15 years\n                return ValueRange.of(1, 1, 15, Year.MAX_VALUE - getCurrentEra().since().getYear());\n            }")
sub(C, r"case DAY_OF_YEAR: \{\s*// Android-changed: use #createCalendar.*?jcal\.getMaximum\(fieldIndex\)\);\s*\}",
    "case DAY_OF_YEAR: {\n                return ValueRange.of(1, 7, 366);   // Showa 64 lasted 7 days\n            }")
sub(C, r"return era\.getPrivateEra\(\)\.getSinceDate\(\)\.getYear\(\) \+ yearOfEra - 1;", "return era.since().getYear() + yearOfEra - 1;")

sub(C, r"static Calendar createCalendar\(\) \{.*?\n    \}\n", "")
drop_imports(C, ["java.util.Calendar", "java.util.TimeZone"])

D_ = T + "chrono/JapaneseDate.java"
drop_imports(D_, ["java.util.Calendar"])
drop_imports(D_, ["sun.util.calendar."])
sub(D_, r"(Objects\.requireNonNull\(era, \"era\"\);)\s*LocalGregorianCalendar\.Date jdate = JapaneseChronology\.JCAL\.newCalendarDate\(null\);\s*jdate\.setEra.*?return new JapaneseDate\(era, yearOfEra, date\);",
    r"\1\n        LocalDate date = LocalDate.of(era.since().getYear() + yearOfEra - 1, month, dayOfMonth);\n        if (yearOfEra < 1 || JapaneseEra.eraFor(date) != era) {\n"
    "            throw new DateTimeException(\"year, month, and day not valid for Era\");\n        }\n        return new JapaneseDate(era, yearOfEra, date);")
sub(D_, r"CalendarDate firstDay = era\.getPrivateEra\(\)\.getSinceDate\(\);.*?return new JapaneseDate\(era, yearOfEra, localdate\);",
    "int year = era.since().getYear() + yearOfEra - 1;\n        LocalDate date = yearOfEra == 1 && dayOfYear > 0 ? era.since().plusDays(dayOfYear - 1) : LocalDate.ofYearDay(year, dayOfYear);\n"
    "        if (yearOfEra < 1 || date.getYear() != year || JapaneseEra.eraFor(date) != era) {\n            throw new DateTimeException(\"Invalid parameters\");\n        }\n        return new JapaneseDate(era, yearOfEra, date);")
sub(D_, r"LocalGregorianCalendar\.Date jdate = toPrivateJapaneseDate\(isoDate\);\s*this\.era = JapaneseEra\.toJapaneseEra\(jdate\.getEra\(\)\);\s*this\.yearOfEra = jdate\.getYear\(\);",
    "this.era = JapaneseEra.eraFor(isoDate);\n        this.yearOfEra = isoDate.getYear() - this.era.since().getYear() + 1;")
sub(D_, r"// Android-changed: use #createCalendar\(\) to create calendar\.\s*Calendar jcal = JapaneseChronology\.createCalendar\(\);\s*jcal\.set\(Calendar\.ERA[^\n]*\n\s*jcal\.set\(yearOfEra[^\n]*\n\s*return  jcal\.getActualMaximum\(Calendar\.DAY_OF_YEAR\);",
    "LocalDate start = yearOfEra == 1 ? era.since() : LocalDate.of(isoDate.getYear(), 1, 1);\n        LocalDate end = LocalDate.of(isoDate.getYear(), 12, 31);\n"
    "        if (era != JapaneseEra.REIWA_()) {\n            LocalDate last = JapaneseEra.of(era.getValue() + 1).since().minusDays(1);\n            if (last.isBefore(end)) end = last;\n        }\n"
    "        return (int) (end.toEpochDay() - start.toEpochDay()) + 1;")
sub(D_, r"case YEAR_OF_ERA: \{\s*// Android-changed: use #createCalendar.*?return ValueRange\.of\(1, jcal\.getActualMaximum\(Calendar\.YEAR\)\);\s*\}",
    "case YEAR_OF_ERA: {\n                        int max = era == JapaneseEra.REIWA_() ? Year.MAX_VALUE - era.since().getYear()\n"
    "                                : yearsInEra();\n                        return ValueRange.of(1, max);\n                    }")
sub(D_, r"// Android-changed: use #createCalendar\(\) to create calendar\.\s*Calendar jcal = JapaneseChronology\.createCalendar\(\);\s*jcal\.set\(Calendar\.ERA[^\n]*\n\s*jcal\.set\(yearOfEra[^\n]*\n\s*return jcal\.get\(Calendar\.DAY_OF_YEAR\);",
    "return yearOfEra == 1 ? isoDate.getDayOfYear() - era.since().getDayOfYear() + 1 : isoDate.getDayOfYear();")
s_ = rd(D_)
i_ = s_.index("private static LocalGregorianCalendar.Date toPrivateJapaneseDate("); i_ = s_.rfind("/**", 0, i_)
j_ = s_.index("\n    }\n", s_.index("private static LocalGregorianCalendar.Date toPrivateJapaneseDate(")) + len("\n    }\n")
wr(D_, s_[:i_] + s_[j_:].replace("\n", "\n", 0))
sub(D_, r"(\n    @Override\n    public int lengthOfMonth\(\))",
    "\n    /** the last year of a past era in which this month and day still belong to it */\n    private int yearsInEra() {\n"
    "        LocalDate next = JapaneseEra.of(era.getValue() + 1).since();\n        int years = next.getYear() - era.since().getYear();\n"
    "        return isoDate.withYear(next.getYear()).isBefore(next) ? years + 1 : years;\n    }\n\\1")
if "import java.time.Year;" not in rd(D_):
    sub(D_, r"import java\.time\.ZoneId;\n", "import java.time.Year;\nimport java.time.ZoneId;\n")
wr(D_, rd(D_).replace("JapaneseEra.REIWA_()", "JapaneseEra.current()"))
sub(E, r"/\*\* first day of the era \*/", "static JapaneseEra current() {\n        return KNOWN_ERAS[KNOWN_ERAS.length - 1];\n    }\n\n    /** first day of the era */")

# ---- Hijrah (umalqura): the month lengths of the resource file become one char per year (bit n set = month n+1 has 30 days)
H = T + "chrono/HijrahChronology.java"
props = dict(l.split("=", 1) for l in open(os.path.join(OJ, "../resources/hijrah-config-umalqura.properties")).read().splitlines()
             if "=" in l and not l.startswith("#"))
years = sorted(int(k) for k in props if k.isdigit())
assert years == list(range(years[0], years[-1] + 1))
packed = ""
for y in years:
    months = [int(x) for x in props[str(y)].split()]
    assert len(months) == 12 and set(months) <= {29, 30}
    packed += "\\u%04x" % (0x4000 | sum(1 << i for i, m in enumerate(months) if m == 30))
drop_imports(H, ["sun.util.logging.", "java.security.AccessController", "java.security.PrivilegedActionException"])
sub(H, r"calendarProperties = sun\.util\.calendar\.BaseCalendar\.getCalendarProperties\(\);\s*\} catch \(IOException ioe\) \{\s*throw new InternalError\(\"Can't initialize lib/calendars\.properties\", ioe\);",
    "calendarProperties = new Properties();\n            calendarProperties.setProperty(PROP_PREFIX + \"Hijrah-umalqura\", \"hijrah-config-umalqura.properties\");\n"
    "            calendarProperties.setProperty(PROP_PREFIX + \"Hijrah-umalqura\" + PROP_TYPE_SUFFIX, \"islamic-umalqura\");\n        } catch (RuntimeException e) {\n            throw e;")
wr(H, rd(H).replace("PlatformLogger logger = PlatformLogger.getLogger(\"java.time.chrono\");", "")
         .replace("logger.severe(\"Unable to initialize Hijrah calendar: Hijrah-umalqura\", ex);", "")
         .replace("logger.severe(\"Unable to initialize Hijrah calendar proxy: \" + typeId, ex);", "")
         .replace("logger.severe(\"Unable to initialize Hijrah calendar: \" + id, ex);", "System.err.println(\"Unable to initialize Hijrah calendar: \" + id + \": \" + ex);"))
table = ["        Properties props = new Properties();"]
for k in ("id", "type", "version", "iso-start"):
    table.append('        props.setProperty("%s", "%s");' % (k, props[k].strip()))
table += ['        String packed = "%s";' % packed,
          "        for (int i = 0; i < packed.length(); i++) {",
          "            StringBuilder months = new StringBuilder();",
          "            for (int m = 0; m < 12; m++) {",
          "                months.append((packed.charAt(i) & (1 << m)) != 0 ? \"30 \" : \"29 \");",
          "            }",
          '            props.setProperty(Integer.toString(%d + i), months.toString().trim());' % years[0],
          "        }",
          "        return props;"]
block = "\n".join(table)
sub(H, r"// Android-changed: Load system resources\.\s*Properties props = new Properties\(\);\s*try \(InputStream is = ClassLoader\.getSystemResourceAsStream\(resource\)\) \{\s*props\.load\(is\);\s*\}\s*return props;",
    lambda m: block.lstrip())

# DateTimeTextProvider: names through CalendarDataUtility (overlay), Japanese eras from JapaneseEra, English quarter names
D = T + "format/DateTimeTextProvider.java"
drop_imports(D, ["android.icu.", "java.time.chrono.JapaneseChronology"])
s = rd(D).replace("chrono == JapaneseChronology.INSTANCE", "false"); wr(D, s)
sub(D, r"(public String getText\(Chronology chrono, TemporalField field, long value,\s*TextStyle style, Locale locale\) \{)",
    r"\1\n        if (chrono == java.time.chrono.JapaneseChronology.INSTANCE && field == ERA) {\n"
    "            java.time.chrono.JapaneseEra era = java.time.chrono.JapaneseEra.of((int) value);\n"
    "            return style.asNormal() == TextStyle.NARROW ? era.toString().substring(0, 1) : era.toString();\n        }")
sub(D, r"(public Iterator<Entry<String, Long>> getTextIterator\(Chronology chrono, TemporalField field,\s*TextStyle style, Locale locale\) \{)",
    r"\1\n        if (chrono == java.time.chrono.JapaneseChronology.INSTANCE && field == ERA) {\n"
    "            List<Entry<String, Long>> eras = new ArrayList<>();\n            for (java.time.chrono.JapaneseEra era : java.time.chrono.JapaneseEra.values()) {\n"
    "                String name = style != null && style.asNormal() == TextStyle.NARROW ? era.toString().substring(0, 1) : era.toString();\n"
    "                eras.add(new SimpleImmutableEntry<>(name, (long) era.getValue()));\n            }\n            return eras.iterator();\n        }")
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
cp("java/security/Principal.java")   # jbr [AC221]: default implies(Subject); replaces core's interface like CharSequence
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
