package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.chrono.IsoChronology;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalQueries;
import java.time.format.DateTimeFormatter;

/** Narrow probes that localise a native crash (JavaTimeFormatTests.testIsoLocalDateTimeFormat segfaults). */
public class CrashProbeTests {
    public void testD1LdtToEpochSecond() { assertEquals("e", 1354529730L, dt().toEpochSecond(ZoneOffset.UTC) - 0L + 0L - 0L); }
    public void testD2OdtOf() { assertNotNull("o", OffsetDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.ofHours(2))); }
    public void testD3OdtEpoch() { assertEquals("o", 1354521600L, OffsetDateTime.of(2012, 12, 3, 8, 0, 0, 0, ZoneOffset.UTC).toEpochSecond()); }
    public void testD4OdtIsEqual() { assertTrue("eq", OffsetDateTime.of(2012, 12, 3, 10, 0, 0, 0, ZoneOffset.ofHours(2)).isEqual(OffsetDateTime.of(2012, 12, 3, 8, 0, 0, 0, ZoneOffset.UTC))); }
    public void testZE1LdtToInstant() { assertNotNull("i", dt().toInstant(ZoneOffset.UTC)); }
    public void testZE2OdtToInstant() { assertNotNull("i", OffsetDateTime.of(2012, 12, 3, 8, 0, 0, 0, ZoneOffset.UTC).toInstant()); }
    public void testE3InstantEquals() { assertEquals("i", java.time.Instant.ofEpochSecond(5), java.time.Instant.ofEpochSecond(5)); }
    public void testE4InstantToString() { assertEquals("s", "1970-01-01T00:00:05Z", java.time.Instant.ofEpochSecond(5).toString()); }
    public void testF1InstantEpoch() { assertNotNull("i", java.time.Instant.EPOCH); }
    public void testF2OfEpochSecond1() { assertNotNull("i", java.time.Instant.ofEpochSecond(5)); }
    public void testF3OfEpochSecond2() { assertNotNull("i", java.time.Instant.ofEpochSecond(1, 2)); }
    public void testF4Nano() { assertEquals("n", 0, dt().toLocalTime().getNano()); }
    public void testF5EpochSecond() { assertEquals("n", 1354529730L, dt().toEpochSecond(ZoneOffset.UTC)); }
    public void testG1Concat() {
        try { long n = java.util.stream.IntStream.concat(java.util.stream.IntStream.range(0, 3), java.util.stream.IntStream.range(10, 12)).count(); assertEquals("n", 5L, n); }
        catch (Throwable t) { java.io.StringWriter w = new java.io.StringWriter(); t.printStackTrace(new java.io.PrintWriter(w)); throw new AssertionError(w.toString().replace("\n", " | ")); }
    }
    public void testG2ConcatOf() {
        try { int[] v = java.util.stream.IntStream.concat(java.util.stream.IntStream.of(1, 2), java.util.stream.IntStream.of(3)).toArray(); assertEquals("n", 3L, (long) v.length); }
        catch (Throwable t) { java.io.StringWriter w = new java.io.StringWriter(); t.printStackTrace(new java.io.PrintWriter(w)); throw new AssertionError(w.toString().replace("\n", " | ")); }
    }
    public void testG3SplitClass() {
        java.util.Spliterator.OfInt sp = java.util.stream.IntStream.of(1, 2).spliterator();
        StringBuilder sb = new StringBuilder(sp.getClass().getName() + " super=" + sp.getClass().getSuperclass().getName() + " ifaces=");
        for (Class<?> c : sp.getClass().getInterfaces()) sb.append(c.getName()).append(',');
        String res;
        try { final int[] n = new int[1]; sp.forEachRemaining(new java.util.function.Consumer<Integer>() { public void accept(Integer i) { n[0] += i; } }); res = "forEachRemaining(Consumer) ok sum=" + n[0]; }
        catch (Throwable t) { res = "forEachRemaining(Consumer) -> " + t; }
        java.util.Spliterator<Integer> gs = java.util.stream.IntStream.of(1, 2).boxed().spliterator();
        try { java.util.Spliterator<Integer> g2 = (java.util.Spliterator<Integer>) (java.util.Spliterator) java.util.stream.IntStream.of(1, 2).spliterator(); final int[] n = new int[1]; g2.forEachRemaining(new java.util.function.Consumer<Integer>() { public void accept(Integer i) { n[0] += i; } }); res += " | via Spliterator<T> ok sum=" + n[0]; }
        catch (Throwable t) { res += " | via Spliterator<T> -> " + t; }
        try { java.util.Spliterator<Integer> g3 = (java.util.Spliterator<Integer>) (java.util.Spliterator) java.util.stream.IntStream.of(1, 2).spliterator(); res += " | tryAdvance=" + g3.tryAdvance(new java.util.function.Consumer<Integer>() { public void accept(Integer i) { } }); }
        catch (Throwable t) { res += " | tryAdvance(Consumer) via Spliterator<T> -> " + t; }
        if (res.contains("->")) throw new AssertionError(sb + " | " + res);
    }
    public void testG4Receivers() {
        StringBuilder sb = new StringBuilder();
        java.util.Spliterator.OfInt one = java.util.stream.IntStream.of(3).spliterator();
        sb.append("of(3)=").append(one.getClass().getName());
        for (Class<?> c = one.getClass(); c != null; c = c.getSuperclass()) { sb.append(" [").append(c.getName()).append(" ifs:"); for (Class<?> i : c.getInterfaces()) sb.append(i.getSimpleName()).append(','); sb.append(']'); }
        String[] names = {"direct tryAdvance(Consumer)", "Spliterator<T> tryAdvance", "Spliterator<T> forEachRemaining"};
        for (int m = 0; m < names.length; m++) {
            java.util.Spliterator.OfInt sp = java.util.stream.IntStream.of(3).spliterator();
            try {
                java.util.function.Consumer<Integer> cons = new java.util.function.Consumer<Integer>() { public void accept(Integer i) { } };
                java.util.Spliterator<Integer> g = (java.util.Spliterator<Integer>) (java.util.Spliterator) sp;
                if (m == 0) sp.tryAdvance(cons); else if (m == 1) g.tryAdvance(cons); else g.forEachRemaining(cons);
                sb.append(" | ").append(names[m]).append(" ok");
            } catch (Throwable t) { sb.append(" | ").append(names[m]).append(" -> ").append(t); }
        }
        if (sb.indexOf("->") >= 0) throw new AssertionError(sb.toString());
    }
    public void testG6ShortCache() throws Exception {
        java.lang.reflect.Method m = Short.class.getMethod("valueOf", short.class);
        assertTrue("Short.valueOf(128) not cached", m.invoke(null, (short) 128) != m.invoke(null, (short) 128));
        assertTrue("Short.valueOf(127) cached", m.invoke(null, (short) 127) == m.invoke(null, (short) 127));
    }
    private static LocalDateTime dt() { return LocalDateTime.of(2012, 12, 3, 10, 15, 30); }
    public void testC1Chrono() { assertNotNull("q", TemporalQueries.chronology()); }
    public void testC2LocalDate() { assertNotNull("q", dt().query(TemporalQueries.localDate())); }
    public void testC3LocalTime() { assertNotNull("q", dt().query(TemporalQueries.localTime())); }
    public void testC4Precision() { assertNotNull("q", dt().query(TemporalQueries.precision())); }
    public void testC5DateChrono() { assertNotNull("q", dt().toLocalDate().query(TemporalQueries.chronology())); }
    public void testC6TimeChrono() { LocalTime.of(1, 2).query(TemporalQueries.chronology()); }
    public void testC7Offset() { dt().query(TemporalQueries.offset()); }
    public void testC8Zone() { dt().query(TemporalQueries.zone()); }
    public void testZB1QueryChrono() { assertNotNull("c", dt().query(TemporalQueries.chronology())); }
    public void testZB2QueryZone() { dt().query(TemporalQueries.zoneId()); }
    public void testZB3Supported() { assertTrue("s", dt().isSupported(ChronoField.EPOCH_DAY)); }
    public void testZB4IsoDate() { assertNotNull("d", IsoChronology.INSTANCE.date(dt())); }
    public void testZB5GetChrono() { assertNotNull("c", DateTimeFormatter.ISO_LOCAL_DATE_TIME.getChronology()); }
    public void testZB6DateOfDt() { assertEquals("d", "2012-12-03", DateTimeFormatter.ISO_LOCAL_DATE.format(dt())); }
    public void testZB7TimeOfDt() { assertEquals("t", "10:15:30", DateTimeFormatter.ISO_LOCAL_TIME.format(dt())); }
    public void testZB8Get() { assertEquals("y", 2012, dt().get(ChronoField.YEAR)); assertEquals("e", 15677L, dt().getLong(ChronoField.EPOCH_DAY)); }
    public void testZB9ToLocalDate() { assertEquals("ld", LocalDate.of(2012, 12, 3), dt().toLocalDate()); }
    public void testA1Of() { LocalDateTime dt = LocalDateTime.of(2012, 12, 3, 10, 15, 30); assertNotNull("dt", dt); }
    public void testA2ToString() { assertEquals("ts", "2012-12-03T10:15:30", LocalDateTime.of(2012, 12, 3, 10, 15, 30).toString()); }
    public void testA3FormatDate() { assertEquals("d", "2012-12-03", DateTimeFormatter.ISO_LOCAL_DATE.format(LocalDate.of(2012, 12, 3))); }
    public void testA4FormatTime() { assertEquals("t", "10:15:30", DateTimeFormatter.ISO_LOCAL_TIME.format(LocalTime.of(10, 15, 30))); }
    public void testA50Field() { assertNotNull("f", DateTimeFormatter.ISO_LOCAL_DATE_TIME); }
    public void testA51ToString() { assertNotNull("s", DateTimeFormatter.ISO_LOCAL_DATE_TIME.toString()); }
    public void testZ52BigStack() throws Exception {
        final Throwable[] err = new Throwable[1]; final String[] res = new String[1];
        Thread t = new Thread(null, new Runnable() { public void run() { try { res[0] = DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.of(2012, 12, 3, 10, 15, 30)); } catch (Throwable e) { err[0] = e; } } }, "big", 16 << 20);
        t.start(); t.join(); if (err[0] != null) throw new AssertionError("thrown " + err[0]); assertEquals("r", "2012-12-03T10:15:30", res[0]);
    }
    public void testZ5FormatDateTime() { assertEquals("dt", "2012-12-03T10:15:30", DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.of(2012, 12, 3, 10, 15, 30))); }
    public void testZ6ParseDateTime() { assertEquals("p", LocalDateTime.of(2012, 12, 3, 10, 15, 30), LocalDateTime.parse("2012-12-03T10:15:30")); }

    // ---- invoke-super of an inherited interface default method through an abstract superclass (ACRA: ConfigurationCollector.enabled -> Object.clone)
    interface G8Plugin { default boolean enabled(String c) { return c != null; } }
    interface G8Collector extends G8Plugin { default boolean enabled(String c) { return G8Plugin.super.enabled(c); } }
    static abstract class G8Base implements G8Collector { }
    interface G8Startup { }
    static class G8Config extends G8Base implements G8Startup {
        public boolean enabled(String c) { return super.enabled(c); }
    }
    static class G8Config2 extends G8Base {
        public boolean enabled(String c) { return !super.enabled(c); }
    }

    public void testG8SuperDefaultThroughAbstractBase() {
        assertTrue("G8Config.enabled via super", new G8Config().enabled("x"));
        assertTrue("G8Config2.enabled negated via super", !new G8Config2().enabled("x"));
        G8Collector c = new G8Config();
        assertTrue("via interface", c.enabled("y"));
    }

    // ---- JLS 12.4.2 step 7 (Java 8): a class initializes its superinterfaces that declare default methods first (Compose: MonotonicFrameClock.getKey() default returned the uninitialized static INSTANCE = null)
    interface G9I { Object KEY = new Object(); default Object key() { return KEY; } }
    static class G9C implements G9I { }
    interface G9Plain { Object PKEY = new Object(); void m(); }
    static class G9P implements G9Plain { public void m() { } }

    public void testG9SuperinterfaceWithDefaultIsInitializedFirst() {
        assertTrue("default method must see the initialized interface constant", new G9C().key() != null);
    }

    // A86: Animator.AnimatorListener has Android 8 default methods onAnimationStart/End(Animator, boolean) delegating to the 1-arg versions.
    public void testA86AnimatorListenerDefaults() throws Exception {
        final int[] c = new int[2];
        android.animation.Animator.AnimatorListener l = new android.animation.Animator.AnimatorListener() {
            public void onAnimationStart(android.animation.Animator a) { c[0]++; }
            public void onAnimationEnd(android.animation.Animator a) { c[1]++; }
            public void onAnimationCancel(android.animation.Animator a) { }
            public void onAnimationRepeat(android.animation.Animator a) { }
        };
        android.animation.Animator a = android.animation.ValueAnimator.ofInt(0, 1);
        Class<?> L = android.animation.Animator.AnimatorListener.class;
        L.getMethod("onAnimationStart", android.animation.Animator.class, boolean.class).invoke(l, a, true);
        L.getMethod("onAnimationEnd", android.animation.Animator.class, boolean.class).invoke(l, a, false);
        assertEquals("start default", 1, c[0]);
        assertEquals("end default", 1, c[1]);
        android.animation.AnimatorListenerAdapter ad = new android.animation.AnimatorListenerAdapter() { };
        L.getMethod("onAnimationStart", android.animation.Animator.class, boolean.class).invoke(ad, a, true);
    }
}
