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

    // C91: factories that used to return null (callers NPE'd): GridLayout.spec(.., weight), InetAddresses (PendingIntent.getForegroundService needs a Context: not testable here).
    public void testC91NullFactories() throws Exception {
        assertNotNull("spec(int,float)", android.widget.GridLayout.class.getMethod("spec", int.class, float.class).invoke(null, 0, 1f));
        assertNotNull("spec(int,int,float)", android.widget.GridLayout.class.getMethod("spec", int.class, int.class, float.class).invoke(null, 0, 2, 1f));
        Class<?> ia = Class.forName("android.net.InetAddresses");
        assertEquals("127.0.0.1", ((java.net.InetAddress) ia.getMethod("parseNumericAddress", String.class).invoke(null, "127.0.0.1")).getHostAddress());
        assertTrue("isNumericAddress", (Boolean) ia.getMethod("isNumericAddress", String.class).invoke(null, "10.1.2.3"));
        assertFalse("isNumericAddress host", (Boolean) ia.getMethod("isNumericAddress", String.class).invoke(null, "example.com"));
    }

    // C93: MacAddress / ProxyInfo are real value classes now (stubs returned null).
    public void testC93MacAddressProxyInfo() throws Exception {
        Class<?> mac = Class.forName("android.net.MacAddress");
        Object m = mac.getMethod("fromString", String.class).invoke(null, "aa:bb:cc:01:02:03");
        assertEquals("aa:bb:cc:01:02:03", m.toString());
        assertEquals("aa:bb:cc", mac.getMethod("toOuiString").invoke(m));
        assertEquals(1, mac.getMethod("getAddressType").invoke(m));   // unicast
        assertTrue("locally assigned", (Boolean) mac.getMethod("isLocallyAssigned").invoke(mac.getMethod("fromString", String.class).invoke(null, "02:00:00:00:00:01")));
        assertEquals(m, mac.getMethod("fromBytes", byte[].class).invoke(null, (Object) new byte[] { (byte) 0xaa, (byte) 0xbb, (byte) 0xcc, 1, 2, 3 }));
        Class<?> pi = Class.forName("android.net.ProxyInfo");
        Object p = pi.getMethod("buildDirectProxy", String.class, int.class).invoke(null, "proxy.example", 8080);
        assertEquals("proxy.example", pi.getMethod("getHost").invoke(p));
        assertEquals(8080, pi.getMethod("getPort").invoke(p));
    }

    // C94: LinkProperties.getLinkAddresses/getRoutes/getAddresses return List (API 21 descriptor), ConnectBot crashed with NoSuchMethodError.
    public void testC94LinkPropertiesLists() throws Exception {
        Class<?> lp = Class.forName("android.net.LinkProperties");
        assertEquals(java.util.List.class, lp.getMethod("getLinkAddresses").getReturnType());
        assertEquals(java.util.List.class, lp.getMethod("getRoutes").getReturnType());
        assertEquals(java.util.List.class, lp.getMethod("getAddresses").getReturnType());
        assertEquals(0, ((java.util.List<?>) lp.getMethod("getLinkAddresses").invoke(lp.newInstance())).size());
    }

    // C97/C98 (API scan 2026-12-15): members that were crashing or silently wrong stubs.
    public void testC97PatternUnicodeCharacterClass() {
        assertTrue("m", java.util.regex.Pattern.compile("a+", 0x100).matcher("aaa").matches());
    }
    public void testC97CalendarStandaloneStyles() {
        java.util.Calendar c = java.util.Calendar.getInstance(java.util.Locale.US);
        c.set(java.util.Calendar.MONTH, java.util.Calendar.MARCH);
        assertEquals("long", "March", c.getDisplayName(java.util.Calendar.MONTH, 0x8002, java.util.Locale.US));
        assertNotNull("narrow", c.getDisplayName(java.util.Calendar.MONTH, 4, java.util.Locale.US));
    }
    public void testC97HtmlToHtmlFlags() throws Exception {
        Object r = Class.forName("android.text.Html").getMethod("toHtml", Class.forName("android.text.Spanned"), int.class)
                .invoke(null, new android.text.SpannedString("hi"), 0);
        assertNotNull("html", r);
    }
    public void testC98AnimatorsEnabled() throws Exception {
        assertEquals("on", Boolean.TRUE, Class.forName("android.animation.ValueAnimator").getMethod("areAnimatorsEnabled").invoke(null));
    }
    public void testC97ViewConfigurationAmbiguous() throws Exception {
        assertEquals("f", Float.valueOf(2f), Class.forName("android.view.ViewConfiguration").getMethod("getAmbiguousGestureMultiplier").invoke(null));
    }
    public void testC97NewMembersExist() throws Exception {
        Class.forName("android.graphics.drawable.AdaptiveIconDrawable").getMethod("setOpacity", int.class);
        Class.forName("android.drm.DrmManagerClient").getMethod("close");
        Class.forName("android.app.Fragment").getMethod("isStateSaved");
        Class.forName("android.app.FragmentTransaction").getMethod("commitNow");
        Class.forName("android.content.pm.PackageInstaller$SessionInfo").getMethod("isCommitted");
        Class.forName("android.renderscript.Type").getMethod("createXY", Class.forName("android.renderscript.RenderScript"),
                Class.forName("android.renderscript.Element"), int.class, int.class);
        assertEquals("fg", 0, Class.forName("android.app.Service").getMethod("getForegroundServiceType").getReturnType() == int.class ? 0 : 1);
    }

    public void testGeminiContentG04() throws Throwable {
        android.content.Intent i = new android.content.Intent("android.intent.action.VIEW");
        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        android.content.Intent.class.getMethod("removeFlags", int.class).invoke(i, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        assertEquals("flags", (long) android.content.Intent.FLAG_ACTIVITY_NEW_TASK, (long) i.getFlags());
        android.content.Intent.class.getMethod("setIdentifier", String.class).invoke(i, "id-1");
        assertEquals("id", "id-1", android.content.Intent.class.getMethod("getIdentifier").invoke(i));

        android.net.Uri u = android.net.Uri.parse("content://authority/items/42");
        assertEquals("removeId", "content://authority/items",
                android.content.ContentUris.class.getMethod("removeId", android.net.Uri.class).invoke(null, u).toString());

        android.content.ContentProviderOperation op = android.content.ContentProviderOperation.newInsert(u).build();
        assertEquals("isInsert", Boolean.TRUE, android.content.ContentProviderOperation.class.getMethod("isInsert").invoke(op));
        assertEquals("isDelete", Boolean.FALSE, android.content.ContentProviderOperation.class.getMethod("isDelete").invoke(op));

        android.content.ClipDescription desc = new android.content.ClipDescription("lbl", new String[] { "text/plain" });
        Class<?> pbCls = Class.forName("android.os.PersistableBundle");
        Object pb = pbCls.newInstance();
        pbCls.getMethod("putString", String.class, String.class).invoke(pb, "k", "v");
        android.content.ClipDescription.class.getMethod("setExtras", pbCls).invoke(desc, pb);
        assertNotNull("clip extras", android.content.ClipDescription.class.getMethod("getExtras").invoke(desc));

        android.content.ClipData cd = android.content.ClipData.newPlainText("a", "one");
        android.content.ClipData.class.getMethod("addItem", android.content.ContentResolver.class, android.content.ClipData.Item.class)
                .invoke(cd, null, new android.content.ClipData.Item("two"));
        assertEquals("clip count", 2L, (long) cd.getItemCount());
    }

    public void testGeminiPmSqliteG05() throws Throwable {
        android.content.pm.PackageInfo pi = new android.content.pm.PackageInfo();
        android.content.pm.PackageInfo.class.getMethod("setLongVersionCode", long.class).invoke(pi, 0x100000002L);
        assertEquals("versionCode", 2L, (long) pi.versionCode);
        assertEquals("longVersionCode", 0x100000002L,
                ((Long) android.content.pm.PackageInfo.class.getMethod("getLongVersionCode").invoke(pi)).longValue());

        android.content.IntentFilter flt = new android.content.IntentFilter("android.intent.action.PACKAGE_ADDED");
        flt.addDataScheme("package");
        android.content.IntentFilter.class.getMethod("addDataSchemeSpecificPart", String.class, int.class)
                .invoke(flt, "com.example.pkg", android.os.PatternMatcher.PATTERN_LITERAL);
        assertEquals("ssp count", 1L,
                ((Integer) android.content.IntentFilter.class.getMethod("countDataSchemeSpecificParts").invoke(flt)).longValue());
        assertTrue("ssp match", ((Boolean) android.content.IntentFilter.class
                .getMethod("hasDataSchemeSpecificPart", String.class).invoke(flt, "com.example.pkg")).booleanValue());

        Class<?> opCls = Class.forName("android.database.sqlite.SQLiteDatabase$OpenParams");
        Class<?> bCls = Class.forName("android.database.sqlite.SQLiteDatabase$OpenParams$Builder");
        Object b = bCls.newInstance();
        bCls.getMethod("setOpenFlags", int.class).invoke(b, android.database.sqlite.SQLiteDatabase.CREATE_IF_NECESSARY);
        Object op = bCls.getMethod("build").invoke(b);
        assertNotNull("OpenParams.build", op);
        android.database.sqlite.SQLiteDatabase db = (android.database.sqlite.SQLiteDatabase)
                android.database.sqlite.SQLiteDatabase.class.getMethod("createInMemory", opCls).invoke(null, op);
        assertNotNull("createInMemory", db);
        try {
            android.database.sqlite.SQLiteDatabase.class.getMethod("validateSql", String.class, android.os.CancellationSignal.class)
                    .invoke(db, "SELECT 1", null);
        } finally {
            db.close();
        }
    }

    public void testGeminiGraphicsSensorG05G06() throws Throwable {
        android.graphics.Bitmap srcBmp = android.graphics.Bitmap.createBitmap(
                8, 8, android.graphics.Bitmap.Config.ARGB_8888);
        srcBmp.eraseColor(0xFFFF0000);
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        srcBmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, baos);
        srcBmp.recycle();
        java.nio.ByteBuffer buf = java.nio.ByteBuffer.wrap(baos.toByteArray());
        Class<?> decCls = Class.forName("android.graphics.ImageDecoder");
        Class<?> srcCls = Class.forName("android.graphics.ImageDecoder$Source");
        Object source = decCls.getMethod("createSource", java.nio.ByteBuffer.class).invoke(null, buf);
        assertNotNull("ImageDecoder.createSource", source);
        android.graphics.Bitmap decoded = (android.graphics.Bitmap) decCls
                .getMethod("decodeBitmap", srcCls).invoke(null, source);
        assertNotNull("ImageDecoder.decodeBitmap", decoded);
        assertEquals("decoded width", 8L, (long) decoded.getWidth());
        decoded.recycle();

        Class<?> pdfCls = Class.forName("android.graphics.pdf.PdfDocument");
        Class<?> infoCls = Class.forName("android.graphics.pdf.PdfDocument$PageInfo");
        Class<?> bldCls = Class.forName("android.graphics.pdf.PdfDocument$PageInfo$Builder");
        Class<?> pageCls = Class.forName("android.graphics.pdf.PdfDocument$Page");
        Object pdf = pdfCls.newInstance();
        Object bld = bldCls.getConstructor(int.class, int.class, int.class).newInstance(100, 200, 0);
        Object info = bldCls.getMethod("create").invoke(bld);
        Object page = pdfCls.getMethod("startPage", infoCls).invoke(pdf, info);
        assertNotNull("PdfDocument.Page.getCanvas", pageCls.getMethod("getCanvas").invoke(page));
        pdfCls.getMethod("finishPage", pageCls).invoke(pdf, page);
        java.util.List<?> pages = (java.util.List<?>) pdfCls.getMethod("getPages").invoke(pdf);
        assertEquals("PdfDocument page count", 1L, (long) pages.size());
        pdfCls.getMethod("close").invoke(pdf);

        Class<?> csCls = Class.forName("android.graphics.ColorSpace");
        Class<?> namedCls = Class.forName("android.graphics.ColorSpace$Named");
        Object srgbEnum = Enum.valueOf((Class) namedCls, "SRGB");
        Object cs = csCls.getMethod("get", namedCls).invoke(null, srgbEnum);
        assertNotNull("ColorSpace.get(SRGB)", cs);
        assertTrue("ColorSpace.isSrgb()", ((Boolean) csCls.getMethod("isSrgb").invoke(cs)).booleanValue());
        assertEquals("ColorSpace.getComponentCount", 3L,
                ((Integer) csCls.getMethod("getComponentCount").invoke(cs)).longValue());

        Class<?> bmCls = Class.forName("android.graphics.BlendMode");
        Class<?> bmcfCls = Class.forName("android.graphics.BlendModeColorFilter");
        Object srcOver = Enum.valueOf((Class) bmCls, "SRC_OVER");
        Object filter = bmcfCls.getConstructor(int.class, bmCls).newInstance(0xFF112233, srcOver);
        assertEquals("BlendModeColorFilter.getColor", (long) 0xFF112233,
                ((Integer) bmcfCls.getMethod("getColor").invoke(filter)).longValue());
        assertEquals("BlendModeColorFilter.getMode", srcOver, bmcfCls.getMethod("getMode").invoke(filter));

        Class<?> asldCls = Class.forName("android.graphics.drawable.AnimatedStateListDrawable");
        Object asld = asldCls.newInstance();
        asldCls.getMethod("addState", int[].class, android.graphics.drawable.Drawable.class, int.class)
                .invoke(asld, new int[] { android.R.attr.state_pressed },
                        new android.graphics.drawable.ColorDrawable(0xFF00FF00), 1);

        android.hardware.SensorManager.class.getMethod("getDefaultSensor", int.class, boolean.class);
        android.hardware.SensorManager.class.getMethod("registerListener",
                android.hardware.SensorEventListener.class, android.hardware.Sensor.class, int.class, int.class);
    }

    private static android.content.Context systemContext() throws Exception {
        if (android.os.Looper.getMainLooper() == null) android.os.Looper.prepareMainLooper();   // one thread runs all tests
        Class<?> at = Class.forName("android.app.ActivityThread");
        return (android.content.Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
    }

    public void testGeminiMediaG07G08() throws Throwable {
        Class<?> cmdCls = Class.forName("android.media.Session2Command");
        Object cmd = cmdCls.getConstructor(String.class, android.os.Bundle.class)
                .newInstance("jbr.action", new android.os.Bundle());
        assertEquals("customAction", "jbr.action", cmdCls.getMethod("getCustomAction").invoke(cmd));
        assertNotNull("getCustomExtras", cmdCls.getMethod("getCustomExtras").invoke(cmd));

        Class<?> resCls = Class.forName("android.media.Session2Command$Result");
        Object res = resCls.getConstructor(int.class, android.os.Bundle.class).newInstance(0, new android.os.Bundle());
        assertEquals("resultCode", 0L, ((Integer) resCls.getMethod("getResultCode").invoke(res)).longValue());
        assertNotNull("getResultData", resCls.getMethod("getResultData").invoke(res));

        Class<?> grpCls = Class.forName("android.media.Session2CommandGroup");
        Class<?> grpBldCls = Class.forName("android.media.Session2CommandGroup$Builder");
        Object grpBld = grpBldCls.newInstance();
        grpBldCls.getMethod("addCommand", cmdCls).invoke(grpBld, cmd);
        Object grp = grpBldCls.getMethod("build").invoke(grpBld);
        assertNotNull("Session2CommandGroup.build", grp);
        assertTrue("hasCommand", ((Boolean) grpCls.getMethod("hasCommand", cmdCls).invoke(grp, cmd)).booleanValue());

        android.os.Parcel p = android.os.Parcel.obtain();
        ((android.os.Parcelable) grp).writeToParcel(p, 0);
        p.setDataPosition(0);
        android.os.Parcelable.Creator<?> grpCre = (android.os.Parcelable.Creator<?>) grpCls.getField("CREATOR").get(null);
        Object grp2 = grpCre.createFromParcel(p);
        p.recycle();
        assertTrue("unparceled hasCommand", ((Boolean) grpCls.getMethod("hasCommand", cmdCls).invoke(grp2, cmd)).booleanValue());

        Class<?> tokCls = Class.forName("android.media.Session2Token");
        android.content.ComponentName cn = new android.content.ComponentName("android", "com.example.Svc");
        Object tok = tokCls.getConstructor(android.content.Context.class, android.content.ComponentName.class)
                .newInstance(systemContext(), cn);   // jbr [AC207]: as Android 10, context and package must exist
        assertEquals("pkgName", "android", tokCls.getMethod("getPackageName").invoke(tok));
        assertEquals("svcName", "com.example.Svc", tokCls.getMethod("getServiceName").invoke(tok));

        Class<?> cfgCls = Class.forName("android.media.VolumeShaper$Configuration");
        Class<?> cfgBldCls = Class.forName("android.media.VolumeShaper$Configuration$Builder");
        assertNotNull("CUBIC_RAMP", cfgCls.getField("CUBIC_RAMP").get(null));
        assertNotNull("LINEAR_RAMP", cfgCls.getField("LINEAR_RAMP").get(null));
        Object cfgBld = cfgBldCls.newInstance();
        cfgBldCls.getMethod("setDuration", long.class).invoke(cfgBld, 750L);
        cfgBldCls.getMethod("setCurve", float[].class, float[].class)
                .invoke(cfgBld, new float[] { 0f, 1f }, new float[] { 0f, 0.5f });
        Object cfg = cfgBldCls.getMethod("build").invoke(cfgBld);
        assertNotNull("VolumeShaper.Configuration.build", cfg);
        assertEquals("duration", 750L, ((Long) cfgCls.getMethod("getDuration").invoke(cfg)).longValue());
        Class<?> opCls = Class.forName("android.media.VolumeShaper$Operation");
        assertNotNull("Operation.PLAY", opCls.getField("PLAY").get(null));

        Class<?> capCls = Class.forName("android.media.AudioPlaybackCaptureConfiguration");
        Class<?> capBldCls = Class.forName("android.media.AudioPlaybackCaptureConfiguration$Builder");
        Class<?> mpCls = Class.forName("android.media.projection.MediaProjection");
        Object capBld = capBldCls.getConstructor(mpCls).newInstance((Object) null);
        capBldCls.getMethod("addMatchingUsage", int.class).invoke(capBld, 1);
        capBldCls.getMethod("excludeUid", int.class).invoke(capBld, 10042);
        Object cap = capBldCls.getMethod("build").invoke(capBld);
        assertNotNull("AudioPlaybackCaptureConfiguration.build", cap);
        assertEquals("usage", 1L, (long) ((int[]) capCls.getMethod("getMatchingUsages").invoke(cap))[0]);
        assertEquals("uid", 10042L, (long) ((int[]) capCls.getMethod("getExcludeUids").invoke(cap))[0]);
    }

    public void testGeminiNetG08G09() throws Throwable {
        android.nfc.NdefRecord rec = (android.nfc.NdefRecord) android.nfc.NdefRecord.class
                .getMethod("createTextRecord", String.class, String.class)
                .invoke(null, "en", "hello");
        assertNotNull("NdefRecord.createTextRecord", rec);
        assertEquals("tnf", (long) android.nfc.NdefRecord.TNF_WELL_KNOWN, (long) rec.getTnf());
        assertEquals("type", android.nfc.NdefRecord.RTD_TEXT, rec.getType());

        android.net.nsd.NsdServiceInfo nsd = new android.net.nsd.NsdServiceInfo();
        android.net.nsd.NsdServiceInfo.class.getMethod("setAttribute", String.class, String.class)
                .invoke(nsd, "k1", "v1");
        java.util.Map<?, ?> attrs = (java.util.Map<?, ?>) android.net.nsd.NsdServiceInfo.class
                .getMethod("getAttributes").invoke(nsd);
        assertTrue("NsdServiceInfo contains k1", attrs.containsKey("k1"));

        int oldTag = ((Integer) android.net.TrafficStats.class
                .getMethod("getAndSetThreadStatsTag", int.class).invoke(null, 0x1234)).intValue();
        assertEquals("tag", 0x1234L, (long) android.net.TrafficStats.getThreadStatsTag());
        android.net.TrafficStats.setThreadStatsTag(oldTag);
        android.net.TrafficStats.class.getMethod("setThreadStatsUid", int.class).invoke(null, 10099);
        assertEquals("uid", 10099L, ((Integer) android.net.TrafficStats.class
                .getMethod("getThreadStatsUid").invoke(null)).longValue());

        android.net.ConnectivityManager.class.getMethod("getRestrictBackgroundStatus");
        android.net.ConnectivityManager.class.getMethod("bindProcessToNetwork", Class.forName("android.net.Network"));
        android.net.ConnectivityManager.class.getMethod("getBoundNetworkForProcess");

        Class<?> algCls = Class.forName("android.net.IpSecAlgorithm");
        Object alg = algCls.getConstructor(String.class, byte[].class, int.class)
                .newInstance("hmac(sha256)", new byte[] { 1, 2, 3, 4 }, 128);
        assertEquals("algName", "hmac(sha256)", algCls.getMethod("getName").invoke(alg));
        assertEquals("truncBits", 128L, ((Integer) algCls.getMethod("getTruncationLengthBits").invoke(alg)).longValue());

        Class<?> wnsBldCls = Class.forName("android.net.wifi.WifiNetworkSuggestion$Builder");
        Object wnsBld = wnsBldCls.newInstance();
        wnsBldCls.getMethod("setSsid", String.class).invoke(wnsBld, "TestWifi");
        assertNotNull("WifiNetworkSuggestion.build", wnsBldCls.getMethod("build").invoke(wnsBld));

        Class<?> pcCls = Class.forName("android.net.wifi.hotspot2.PasspointConfiguration");
        Class<?> crCls = Class.forName("android.net.wifi.hotspot2.pps.Credential");
        Object pc = pcCls.newInstance();
        Object cr = crCls.newInstance();
        crCls.getMethod("setRealm", String.class).invoke(cr, "example.com");
        pcCls.getMethod("setCredential", crCls).invoke(pc, cr);
        assertSame("credential", cr, pcCls.getMethod("getCredential").invoke(pc));
    }

    public void testGeminiOsPrefG11G12() throws Throwable {
        Class<?> szCls = Class.forName("android.util.Size");
        Object sz = szCls.getConstructor(int.class, int.class).newInstance(320, 240);
        android.os.Bundle b = new android.os.Bundle();
        android.os.Bundle.class.getMethod("putSize", String.class, szCls).invoke(b, "sz", sz);
        android.os.Parcel p = android.os.Parcel.obtain();
        p.writeBundle(b);
        p.setDataPosition(0);
        android.os.Bundle b2 = p.readBundle();
        p.recycle();
        Object gotSz = android.os.Bundle.class.getMethod("getSize", String.class).invoke(b2, "sz");
        assertNotNull("Bundle.getSize", gotSz);
        assertEquals("Size.getWidth", 320L, ((Integer) szCls.getMethod("getWidth").invoke(gotSz)).longValue());

        Class<?> pbCls = Class.forName("android.os.PersistableBundle");
        Object pb = pbCls.newInstance();
        pbCls.getMethod("putString", String.class, String.class).invoke(pb, "pk", "pv");
        android.os.Parcel p2 = android.os.Parcel.obtain();
        android.os.Parcel.class.getMethod("writePersistableBundle", pbCls).invoke(p2, pb);
        p2.setDataPosition(0);
        Object pb2 = android.os.Parcel.class.getMethod("readPersistableBundle").invoke(p2);
        p2.recycle();
        assertNotNull("readPersistableBundle", pb2);
        assertEquals("pb string", "pv", pbCls.getMethod("getString", String.class).invoke(pb2, "pk"));

        long tok = ((Long) android.os.Binder.class.getMethod("setCallingWorkSourceUid", int.class)
                .invoke(null, 10123)).longValue();
        assertEquals("workSourceUid", 10123L,
                ((Integer) android.os.Binder.class.getMethod("getCallingWorkSourceUid").invoke(null)).longValue());
        android.os.Binder.class.getMethod("restoreCallingWorkSource", long.class).invoke(null, tok);

        assertTrue("isApplicationUid(10000)",
                ((Boolean) android.os.Process.class.getMethod("isApplicationUid", int.class).invoke(null, 10000)).booleanValue());
        assertFalse("isApplicationUid(1000)",
                ((Boolean) android.os.Process.class.getMethod("isApplicationUid", int.class).invoke(null, 1000)).booleanValue());
        assertNotNull("StorageManager.UUID_DEFAULT",
                android.os.storage.StorageManager.class.getField("UUID_DEFAULT").get(null));

        assertTrue("PreferenceManager.isStorageDefault exists",
                android.preference.PreferenceManager.class.getMethod("isStorageDefault").getReturnType() == boolean.class);
        assertTrue("Preference.getParent exists",
                android.preference.Preference.class.getMethod("getParent").getReturnType() == android.preference.PreferenceGroup.class);
        assertNotNull("RemoteCallbackList.getRegisteredCallbackItem exists",
                android.os.RemoteCallbackList.class.getMethod("getRegisteredCallbackItem", int.class));
    }

    public void testGeminiPrintG12G13() throws Throwable {
        Class<?> paCls = Class.forName("android.print.PrintAttributes");
        Class<?> paBldCls = Class.forName("android.print.PrintAttributes$Builder");
        Class<?> msCls = Class.forName("android.print.PrintAttributes$MediaSize");
        Class<?> mgCls = Class.forName("android.print.PrintAttributes$Margins");
        Class<?> resCls = Class.forName("android.print.PrintAttributes$Resolution");

        Object a4 = msCls.getField("ISO_A4").get(null);
        assertNotNull("MediaSize.ISO_A4", a4);
        assertTrue("ISO_A4 isPortrait", ((Boolean) msCls.getMethod("isPortrait").invoke(a4)).booleanValue());
        Object noMargins = mgCls.getField("NO_MARGINS").get(null);
        assertNotNull("Margins.NO_MARGINS", noMargins);
        Object res = resCls.getConstructor(String.class, String.class, int.class, int.class)
                .newInstance("r1", "300dpi", 300, 300);

        Object paBld = paBldCls.newInstance();
        paBldCls.getMethod("setMediaSize", msCls).invoke(paBld, a4);
        paBldCls.getMethod("setMinMargins", mgCls).invoke(paBld, noMargins);
        paBldCls.getMethod("setResolution", resCls).invoke(paBld, res);
        paBldCls.getMethod("setColorMode", int.class).invoke(paBld, 2);
        Object pa = paBldCls.getMethod("build").invoke(paBld);
        assertNotNull("PrintAttributes.build", pa);
        assertEquals("colorMode", 2L, ((Integer) paCls.getMethod("getColorMode").invoke(pa)).longValue());

        Class<?> ppdCls = Class.forName("android.print.pdf.PrintedPdfDocument");
        Object ppd = ppdCls.getConstructor(android.content.Context.class, paCls).newInstance(null, pa);
        assertTrue("PrintedPdfDocument width > 0", ((Integer) ppdCls.getMethod("getPageWidth").invoke(ppd)).intValue() > 0);
        Object page = ppdCls.getMethod("startPage", int.class).invoke(ppd, 0);
        assertNotNull("PrintedPdfDocument.startPage", page);
        ppdCls.getMethod("finishPage", Class.forName("android.graphics.pdf.PdfDocument$Page")).invoke(ppd, page);
        ppdCls.getMethod("close").invoke(ppd);

        Class<?> pjiCls = Class.forName("android.print.PrintJobInfo");
        Class<?> pjiBldCls = Class.forName("android.print.PrintJobInfo$Builder");
        Object pjiBld = pjiBldCls.getConstructor(pjiCls).newInstance((Object) null);
        pjiBldCls.getMethod("setCopies", int.class).invoke(pjiBld, 3);
        pjiBldCls.getMethod("putAdvancedOption", String.class, String.class).invoke(pjiBld, "opt", "val");
        Object pji = pjiBldCls.getMethod("build").invoke(pjiBld);
        assertNotNull("PrintJobInfo.build", pji);
        assertEquals("copies", 3L, ((Integer) pjiCls.getMethod("getCopies").invoke(pji)).longValue());
        assertEquals("advOpt", "val", pjiCls.getMethod("getAdvancedStringOption", String.class).invoke(pji, "opt"));
    }

    public void testGeminiProviderSecSvcTtsG13G14() throws Throwable {
        Class<?> kspCls = Class.forName("android.security.KeyStoreParameter");
        Class<?> kspBldCls = Class.forName("android.security.KeyStoreParameter$Builder");
        Object kspBld = kspBldCls.getConstructor(android.content.Context.class).newInstance((Object) null);
        kspBldCls.getMethod("setEncryptionRequired", boolean.class).invoke(kspBld, true);
        Object ksp = kspBldCls.getMethod("build").invoke(kspBld);
        assertNotNull("KeyStoreParameter.build", ksp);
        assertTrue("isEncryptionRequired",
                ((Boolean) kspCls.getMethod("isEncryptionRequired").invoke(ksp)).booleanValue());

        Throwable sb = (Throwable) Class.forName("android.security.keystore.StrongBoxUnavailableException")
                .getConstructor(String.class).newInstance("no strongbox");
        assertEquals("StrongBox msg", "no strongbox", sb.getMessage());

        Class<?> condCls = Class.forName("android.service.notification.Condition");
        android.net.Uri cid = android.net.Uri.parse("condition://com.example/rule1");
        assertTrue("Condition.isValidId", ((Boolean) condCls.getMethod("isValidId", android.net.Uri.class, String.class)
                .invoke(null, cid, "com.example")).booleanValue());
        Object cond = condCls.getConstructor(android.net.Uri.class, String.class, int.class)
                .newInstance(cid, "sum", 1);
        assertEquals("Condition.state", 1L, (long) condCls.getField("state").getInt(cond));

        Class<?> zpCls = Class.forName("android.service.notification.ZenPolicy");
        Class<?> zpBldCls = Class.forName("android.service.notification.ZenPolicy$Builder");
        Object zpBld = zpBldCls.newInstance();
        zpBldCls.getMethod("allowAlarms", boolean.class).invoke(zpBld, true);
        zpBldCls.getMethod("allowMedia", boolean.class).invoke(zpBld, false);
        Object zp = zpBldCls.getMethod("build").invoke(zpBld);
        assertNotNull("ZenPolicy.build", zp);
        assertEquals("allowAlarms", 1L, ((Integer) zpCls.getMethod("getPriorityCategoryAlarms").invoke(zp)).longValue());
        assertEquals("allowMedia", 2L, ((Integer) zpCls.getMethod("getPriorityCategoryMedia").invoke(zp)).longValue());

        Class<?> tileCls = Class.forName("android.service.quicksettings.Tile");
        android.os.Parcelable.Creator<?> tileCre = (android.os.Parcelable.Creator<?>) tileCls.getField("CREATOR").get(null);
        android.os.Parcel p = android.os.Parcel.obtain();
        p.writeInt(2);
        android.text.TextUtils.writeToParcel("Wi-Fi", p, 0);
        android.text.TextUtils.writeToParcel("Connected", p, 0);
        android.text.TextUtils.writeToParcel("desc", p, 0);
        p.writeInt(0);
        p.setDataPosition(0);
        Object tile = tileCre.createFromParcel(p);
        p.recycle();
        assertEquals("Tile.getState", 2L, ((Integer) tileCls.getMethod("getState").invoke(tile)).longValue());
        assertEquals("Tile.getLabel", "Wi-Fi", String.valueOf(tileCls.getMethod("getLabel").invoke(tile)));

        assertTrue("Settings.System.canWrite",
                android.provider.Settings.System.class.getMethod("canWrite", android.content.Context.class)
                        .getReturnType() == boolean.class);
        assertNotNull("TextToSpeech.speak(CharSequence,...)",
                android.speech.tts.TextToSpeech.class.getMethod("speak",
                        CharSequence.class, int.class, android.os.Bundle.class, String.class));
    }

    public void testGeminiTextUtilG15G17() throws Throwable {
        Class<?> bfCls = Class.forName("android.text.BidiFormatter");
        Object bf = bfCls.getMethod("getInstance", boolean.class).invoke(null, false);
        assertNotNull("BidiFormatter.getInstance", bf);
        assertFalse("isRtlContext", ((Boolean) bfCls.getMethod("isRtlContext").invoke(bf)).booleanValue());
        assertEquals("unicodeWrap", "hello", bfCls.getMethod("unicodeWrap", String.class).invoke(bf, "hello"));
        assertTrue("isRtl arabic", ((Boolean) bfCls.getMethod("isRtl", String.class).invoke(bf, "\u0645\u0631\u062d\u0628\u0627")).booleanValue());

        Class<?> ptCls = Class.forName("android.text.PrecomputedText");
        Class<?> pCls = Class.forName("android.text.PrecomputedText$Params");
        Class<?> pBldCls = Class.forName("android.text.PrecomputedText$Params$Builder");
        android.text.TextPaint tp = new android.text.TextPaint();
        Object pBld = pBldCls.getConstructor(android.text.TextPaint.class).newInstance(tp);
        pBldCls.getMethod("setBreakStrategy", int.class).invoke(pBld, 1);
        Object params = pBldCls.getMethod("build").invoke(pBld);
        assertNotNull("Params.build", params);
        Object pt = ptCls.getMethod("create", CharSequence.class, pCls).invoke(null, "hello\nworld", params);
        assertNotNull("PrecomputedText.create", pt);
        assertEquals("PrecomputedText.length", 11L, ((Integer) ptCls.getMethod("length").invoke(pt)).longValue());
        assertEquals("paragraphCount", 2L, ((Integer) ptCls.getMethod("getParagraphCount").invoke(pt)).longValue());

        Class<?> ttsCls = Class.forName("android.text.style.TtsSpan");
        Class<?> tbCls = Class.forName("android.text.style.TtsSpan$TextBuilder");
        Object tb = tbCls.getConstructor(String.class).newInstance("123");
        Object ts = tbCls.getMethod("build").invoke(tb);
        assertNotNull("TtsSpan.build", ts);
        assertEquals("TtsSpan.getType", ttsCls.getField("TYPE_TEXT").get(null), ttsCls.getMethod("getType").invoke(ts));
        Object args = ttsCls.getMethod("getArgs").invoke(ts);
        assertNotNull("TtsSpan.getArgs", args);

        android.text.style.BulletSpan bs = new android.text.style.BulletSpan(12);
        assertEquals("BulletSpan.getGapWidth", 12L, ((Integer) android.text.style.BulletSpan.class.getMethod("getGapWidth").invoke(bs)).longValue());
        assertTrue("BulletSpan.getBulletRadius > 0", ((Integer) android.text.style.BulletSpan.class.getMethod("getBulletRadius").invoke(bs)).intValue() > 0);
        android.text.style.QuoteSpan qs = new android.text.style.QuoteSpan();
        assertTrue("QuoteSpan.getStripeWidth > 0", ((Integer) android.text.style.QuoteSpan.class.getMethod("getStripeWidth").invoke(qs)).intValue() > 0);
        assertNotNull("DigitsKeyListener(Locale)",
                android.text.method.DigitsKeyListener.class.getMethod("getInstance", java.util.Locale.class).invoke(null, java.util.Locale.US));

        android.text.SpannableString sp = new android.text.SpannableString("visit example.com now");
        boolean linked = ((Boolean) android.text.util.Linkify.class.getMethod("addLinks",
                android.text.Spannable.class, java.util.regex.Pattern.class, String.class, String[].class,
                android.text.util.Linkify.MatchFilter.class, android.text.util.Linkify.TransformFilter.class)
                .invoke(null, sp, java.util.regex.Pattern.compile("example\\.com"), "https://", new String[] { "https://" }, null, null)).booleanValue();
        assertTrue("Linkify 6-arg", linked);
    }

    public void testGeminiLibcoreG26() throws Throwable {
        assertEquals("Modifier.parameterModifiers", (long) java.lang.reflect.Modifier.FINAL,
                ((Integer) java.lang.reflect.Modifier.class.getMethod("parameterModifiers").invoke(null)).longValue());

        java.security.KeyStore.PasswordProtection pp = java.security.KeyStore.PasswordProtection.class
                .getConstructor(char[].class, String.class, java.security.spec.AlgorithmParameterSpec.class)
                .newInstance("pw".toCharArray(), "PBEWithHmacSHA256AndAES_256", null);
        assertEquals("PasswordProtection.getProtectionAlgorithm", "PBEWithHmacSHA256AndAES_256",
                java.security.KeyStore.PasswordProtection.class.getMethod("getProtectionAlgorithm").invoke(pp));

        java.util.GregorianCalendar gc = new java.util.GregorianCalendar(2020, java.util.Calendar.DECEMBER, 31);
        gc.setFirstDayOfWeek(java.util.Calendar.MONDAY);
        gc.setMinimalDaysInFirstWeek(4);
        assertTrue("isWeekDateSupported", gc.isWeekDateSupported());
        assertEquals("getWeekYear", 2020L, (long) gc.getWeekYear());
        gc.setWeekDate(2020, 53, java.util.Calendar.THURSDAY);
        assertEquals("setWeekDate YEAR", 2020L, (long) gc.get(java.util.Calendar.YEAR));
        assertTrue("CertPathChecker assignable",
                Class.forName("java.security.cert.CertPathChecker").isAssignableFrom(java.security.cert.PKIXCertPathChecker.class));

        javax.net.ssl.SSLParameters sp = new javax.net.ssl.SSLParameters();
        javax.net.ssl.SSLParameters.class.getMethod("setApplicationProtocols", String[].class)
                .invoke(sp, new Object[] { new String[] { "h2", "http/1.1" } });
        String[] protos = (String[]) javax.net.ssl.SSLParameters.class.getMethod("getApplicationProtocols").invoke(sp);
        assertEquals("SSLParameters.getApplicationProtocols len", 2L, (long) protos.length);
        assertEquals("SSLParameters.getApplicationProtocols[0]", "h2", protos[0]);
    }

    public void testGeminiBacklogG16Libcore() throws Throwable {
        java.util.List<java.util.Locale.LanguageRange> ranges = java.util.Locale.LanguageRange.parse("de-DE, en;q=0.8");
        java.util.List<?> filtered = (java.util.List<?>) java.util.Locale.class
                .getMethod("filter", java.util.List.class, java.util.Collection.class)
                .invoke(null, ranges, java.util.Arrays.asList(java.util.Locale.US, java.util.Locale.GERMANY));
        assertEquals("Locale.filter size", 2L, (long) filtered.size());
        assertEquals("Locale.filter[0]", "de-DE", ((java.util.Locale) filtered.get(0)).toLanguageTag());

        Class<?> cbCls = Class.forName("java.util.Calendar$Builder");
        Object cb = cbCls.newInstance();
        cbCls.getMethod("setDate", int.class, int.class, int.class).invoke(cb, 2024, java.util.Calendar.FEBRUARY, 29);
        cbCls.getMethod("setCalendarType", String.class).invoke(cb, "iso8601");
        java.util.Calendar built = (java.util.Calendar) cbCls.getMethod("build").invoke(cb);
        assertEquals("Calendar.Builder YEAR", 2024L, (long) built.get(java.util.Calendar.YEAR));
        assertEquals("Calendar.Builder DAY", 29L, (long) built.get(java.util.Calendar.DAY_OF_MONTH));

        Class<?> zdtCls = Class.forName("java.time.ZonedDateTime");
        Object zdt = java.util.GregorianCalendar.class.getMethod("toZonedDateTime").invoke(built);
        assertNotNull("GregorianCalendar.toZonedDateTime", zdt);
        java.util.GregorianCalendar rt = (java.util.GregorianCalendar) java.util.GregorianCalendar.class
                .getMethod("from", zdtCls).invoke(null, zdt);
        assertEquals("GregorianCalendar.from", built.getTimeInMillis(), rt.getTimeInMillis());

        Class<?> ftCls = Class.forName("java.nio.file.attribute.FileTime");
        Object ft = ftCls.getMethod("fromMillis", long.class).invoke(null, 1700000000000L);
        java.util.zip.ZipEntry ze = new java.util.zip.ZipEntry("entry.txt");
        java.util.zip.ZipEntry.class.getMethod("setLastModifiedTime", ftCls).invoke(ze, ft);
        Object ftOut = java.util.zip.ZipEntry.class.getMethod("getLastModifiedTime").invoke(ze);
        assertEquals("ZipEntry FileTime millis", 1700000000000L, ((Long) ftCls.getMethod("toMillis").invoke(ftOut)).longValue());

        assertEquals("StandardConstants.SNI_HOST_NAME", 0L,
                (long) Class.forName("javax.net.ssl.StandardConstants").getField("SNI_HOST_NAME").getInt(null));
        Class<?> sniCls = Class.forName("javax.net.ssl.SNIHostName");
        Object matcher = sniCls.getMethod("createSNIMatcher", String.class).invoke(null, ".*\\.example\\.com");
        Object sn = sniCls.getConstructor(String.class).newInstance("api.example.com");
        assertTrue("SNIMatcher matches", ((Boolean) Class.forName("javax.net.ssl.SNIMatcher")
                .getMethod("matches", Class.forName("javax.net.ssl.SNIServerName"))
                .invoke(matcher, sn)).booleanValue());

        java.security.cert.CertPathValidatorException cpve = new java.security.cert.CertPathValidatorException("bad");
        assertNotNull("CertPathValidatorException.getReason",
                java.security.cert.CertPathValidatorException.class.getMethod("getReason").invoke(cpve));
        Object pred = java.util.regex.Pattern.class.getMethod("asPredicate")
                .invoke(java.util.regex.Pattern.compile("abc"));
        assertTrue("Pattern.asPredicate",
                ((Boolean) Class.forName("java.util.function.Predicate").getMethod("test", Object.class)
                        .invoke(pred, "123abc456")).booleanValue());
    }

    public void testGeminiViewWebkitG17G20() throws Throwable {
        assertEquals("ViewGroup.getClipChildren exists",
                boolean.class, android.view.ViewGroup.class.getMethod("getClipChildren").getReturnType());
        assertNotNull("View.requireViewById exists",
                android.view.View.class.getMethod("requireViewById", int.class));
        assertNotNull("View.setTransitionName exists",
                android.view.View.class.getMethod("setTransitionName", String.class));
        assertNotNull("ViewPropertyAnimator.getInterpolator exists",
                android.view.ViewPropertyAnimator.class.getMethod("getInterpolator"));
        assertNotNull("LayoutInflater.createView(4) exists",
                android.view.LayoutInflater.class.getMethod("createView",
                        android.content.Context.class, String.class, String.class, android.util.AttributeSet.class));
        assertNotNull("ScaleGestureDetector.setQuickScaleEnabled",
                android.view.ScaleGestureDetector.class.getMethod("setQuickScaleEnabled", boolean.class));
        assertNotNull("ActionMode.setType",
                android.view.ActionMode.class.getMethod("setType", int.class));

        Class<?> dcCls = Class.forName("android.view.DisplayCutout");
        android.graphics.Rect safe = new android.graphics.Rect(0, 48, 0, 0);
        android.graphics.Rect notch = new android.graphics.Rect(100, 0, 200, 48);
        Object dc = dcCls.getConstructor(android.graphics.Rect.class, java.util.List.class)
                .newInstance(safe, java.util.Collections.singletonList(notch));
        assertEquals("safeInsetTop", 48L, ((Integer) dcCls.getMethod("getSafeInsetTop").invoke(dc)).longValue());
        assertEquals("boundingRectTop", notch, dcCls.getMethod("getBoundingRectTop").invoke(dc));

        android.view.accessibility.AccessibilityRecord rec = android.view.accessibility.AccessibilityRecord.obtain();
        android.view.accessibility.AccessibilityRecord.class.getMethod("setScrollDeltaX", int.class).invoke(rec, 15);
        assertEquals("scrollDeltaX", 15L,
                ((Integer) android.view.accessibility.AccessibilityRecord.class.getMethod("getScrollDeltaX").invoke(rec)).longValue());
        rec.recycle();

        android.view.accessibility.AccessibilityEvent ev = android.view.accessibility.AccessibilityEvent.obtain();
        android.view.accessibility.AccessibilityEvent.class.getMethod("setContentChangeTypes", int.class).invoke(ev, 4);
        assertEquals("contentChangeTypes", 4L,
                ((Integer) android.view.accessibility.AccessibilityEvent.class.getMethod("getContentChangeTypes").invoke(ev)).longValue());
        ev.recycle();

        android.view.textservice.TextInfo ti = new android.view.textservice.TextInfo("abc");
        assertEquals("TextInfo.getCharSequence", "abc",
                android.view.textservice.TextInfo.class.getMethod("getCharSequence").invoke(ti));

        Class<?> iciCls = Class.forName("android.view.inputmethod.InputContentInfo");
        android.net.Uri cu = android.net.Uri.parse("content://example/img.png");
        android.content.ClipDescription desc = new android.content.ClipDescription("img", new String[] { "image/png" });
        Object ici = iciCls.getConstructor(android.net.Uri.class, android.content.ClipDescription.class)
                .newInstance(cu, desc);
        assertEquals("InputContentInfo.getContentUri", cu, iciCls.getMethod("getContentUri").invoke(ici));

        assertEquals("WebSettings.getMixedContentMode",
                int.class, android.webkit.WebSettings.class.getMethod("getMixedContentMode").getReturnType());
    }

    public void testGeminiWidgetG21G22() throws Throwable {
        android.widget.RelativeLayout.LayoutParams rlp =
                new android.widget.RelativeLayout.LayoutParams(10, 20);
        rlp.addRule(android.widget.RelativeLayout.CENTER_IN_PARENT);
        assertEquals("getRule(CENTER_IN_PARENT)", (long) android.widget.RelativeLayout.TRUE,
                ((Integer) android.widget.RelativeLayout.LayoutParams.class.getMethod("getRule", int.class)
                        .invoke(rlp, android.widget.RelativeLayout.CENTER_IN_PARENT)).longValue());

        assertEquals("AbsListView.canScrollList", boolean.class,
                android.widget.AbsListView.class.getMethod("canScrollList", int.class).getReturnType());
        assertEquals("ListView.areFooterDividersEnabled", boolean.class,
                android.widget.ListView.class.getMethod("areFooterDividersEnabled").getReturnType());
        assertEquals("SearchView.isIconifiedByDefault", boolean.class,
                android.widget.SearchView.class.getMethod("isIconifiedByDefault").getReturnType());
        assertEquals("ToggleButton.getDisabledAlpha", float.class,
                android.widget.ToggleButton.class.getMethod("getDisabledAlpha").getReturnType());
        assertEquals("ViewFlipper.getFlipInterval", int.class,
                android.widget.ViewFlipper.class.getMethod("getFlipInterval").getReturnType());
        assertEquals("ProgressBar.getMaxHeight", int.class,
                android.widget.ProgressBar.class.getMethod("getMaxHeight").getReturnType());
        assertEquals("TextView.getTextMetricsParams", Class.forName("android.text.PrecomputedText$Params"),
                android.widget.TextView.class.getMethod("getTextMetricsParams").getReturnType());
        assertNotNull("PopupWindow.setOverlapAnchor",
                android.widget.PopupWindow.class.getMethod("setOverlapAnchor", boolean.class));
        assertNotNull("Chronometer.setCountDown",
                android.widget.Chronometer.class.getMethod("setCountDown", boolean.class));
    }

    public void testGeminiGraphicsLocationG22G23() throws Throwable {
        assertEquals("LocationManager.isLocationEnabled", boolean.class,
                android.location.LocationManager.class.getMethod("isLocationEnabled").getReturnType());
        android.location.Location loc = new android.location.Location("gps");
        android.location.Location.class.getMethod("setBearingAccuracyDegrees", float.class).invoke(loc, 4.5f);
        assertTrue("hasBearingAccuracy",
                ((Boolean) android.location.Location.class.getMethod("hasBearingAccuracy").invoke(loc)).booleanValue());
        assertEquals("bearingAcc", 4.5,
                ((Float) android.location.Location.class.getMethod("getBearingAccuracyDegrees").invoke(loc)).doubleValue(), 0.01);

        android.graphics.LightingColorFilter lcf = new android.graphics.LightingColorFilter(0x00FF0000, 0x00001122);
        assertEquals("lcf mul", 0x00FF0000L, ((Integer) android.graphics.LightingColorFilter.class.getMethod("getColorMultiply").invoke(lcf)).longValue());
        assertEquals("lcf add", 0x00001122L, ((Integer) android.graphics.LightingColorFilter.class.getMethod("getColorAdd").invoke(lcf)).longValue());

        android.graphics.ColorMatrix cm = new android.graphics.ColorMatrix();
        cm.setScale(2f, 1f, 1f, 1f);
        android.graphics.ColorMatrixColorFilter cmcf = new android.graphics.ColorMatrixColorFilter(cm);
        android.graphics.ColorMatrix out = new android.graphics.ColorMatrix();
        android.graphics.ColorMatrixColorFilter.class.getMethod("getColorMatrix", android.graphics.ColorMatrix.class).invoke(cmcf, out);
        assertEquals("cm[0]", 2.0, (double) out.getArray()[0], 0.01);

        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(2, 2, android.graphics.Bitmap.Config.ARGB_8888);
        bmp.eraseColor(0xFF112233);
        assertNotNull("Bitmap.getColorSpace", android.graphics.Bitmap.class.getMethod("getColorSpace").invoke(bmp));
        assertNotNull("Bitmap.getColor", android.graphics.Bitmap.class.getMethod("getColor", int.class, int.class).invoke(bmp, 0, 0));
        bmp.recycle();

        android.graphics.Paint paint = new android.graphics.Paint();
        float adv = ((Float) android.graphics.Paint.class.getMethod("getRunAdvance",
                CharSequence.class, int.class, int.class, int.class, int.class, boolean.class, int.class)
                .invoke(paint, "hello", 0, 5, 0, 5, false, 5)).floatValue();
        assertTrue("getRunAdvance > 0", adv > 0f);

        android.graphics.drawable.shapes.ArcShape arc = new android.graphics.drawable.shapes.ArcShape(15f, 90f);
        assertEquals("ArcShape start", 15.0, ((Float) android.graphics.drawable.shapes.ArcShape.class.getMethod("getStartAngle").invoke(arc)).doubleValue(), 0.01);
        assertEquals("ArcShape sweep", 90.0, ((Float) android.graphics.drawable.shapes.ArcShape.class.getMethod("getSweepAngle").invoke(arc)).doubleValue(), 0.01);

        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setCornerRadius(12f);
        assertEquals("gd cornerRadius", 12.0, ((Float) android.graphics.drawable.GradientDrawable.class.getMethod("getCornerRadius").invoke(gd)).doubleValue(), 0.01);

        android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[] { new android.graphics.drawable.ColorDrawable(0xFF0000FF) });
        ld.setId(0, 77);
        assertEquals("LayerDrawable.findIndexByLayerId", 0L,
                ((Integer) android.graphics.drawable.LayerDrawable.class.getMethod("findIndexByLayerId", int.class).invoke(ld, 77)).longValue());

        android.graphics.drawable.StateListDrawable sld = new android.graphics.drawable.StateListDrawable();
        sld.addState(new int[] { android.R.attr.state_enabled }, new android.graphics.drawable.ColorDrawable(0xFF00FF00));
        assertEquals("StateListDrawable.findStateDrawableIndex", 0L,
                ((Integer) android.graphics.drawable.StateListDrawable.class.getMethod("findStateDrawableIndex", int[].class)
                        .invoke(sld, new int[] { android.R.attr.state_enabled })).longValue());
    }

    public void testGeminiMediaMtpTelephonyG24G25() throws Throwable {
        android.media.MediaFormat mf = (android.media.MediaFormat) android.media.MediaFormat.class
                .getMethod("createSubtitleFormat", String.class, String.class)
                .invoke(null, "text/vtt", "en");
        assertNotNull("createSubtitleFormat", mf);
        assertEquals("mime", "text/vtt", mf.getString(android.media.MediaFormat.KEY_MIME));
        assertEquals("type(mime)==4", 4L,
                ((Integer) android.media.MediaFormat.class.getMethod("getValueTypeForKey", String.class)
                        .invoke(mf, android.media.MediaFormat.KEY_MIME)).longValue());

        java.io.File tmp = java.io.File.createTempFile("jbr_thumb", ".png");
        try {
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888);
            b.eraseColor(0xFF00AAFF);
            java.io.FileOutputStream fos = new java.io.FileOutputStream(tmp);
            b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            b.recycle();
            Class<?> szCls = Class.forName("android.util.Size");
            Object sz = szCls.getConstructor(int.class, int.class).newInstance(8, 8);
            android.graphics.Bitmap tb = (android.graphics.Bitmap) android.media.ThumbnailUtils.class
                    .getMethod("createImageThumbnail", java.io.File.class, szCls, android.os.CancellationSignal.class)
                    .invoke(null, tmp, sz, null);
            assertNotNull("createImageThumbnail", tb);
            assertEquals("thumb width", 8L, (long) tb.getWidth());
            tb.recycle();
        } finally {
            tmp.delete();
        }

        Object tts = android.telephony.PhoneNumberUtils.class.getMethod("createTtsSpan", String.class)
                .invoke(null, "+1-555-0100");
        assertNotNull("createTtsSpan", tts);
        String rfc = (String) android.telephony.PhoneNumberUtils.class
                .getMethod("formatNumberToRFC3966", String.class, String.class)
                .invoke(null, "555-0100", "US");
        assertNotNull("formatNumberToRFC3966", rfc);
        assertTrue("rfc tel:", rfc.startsWith("tel:"));

        assertEquals("MtpObjectInfo.getCompressedSizeLong", long.class,
                android.mtp.MtpObjectInfo.class.getMethod("getCompressedSizeLong").getReturnType());
    }

    public void testGeminiBacklogG12G14Fw() throws Throwable {
        assertNotNull("DocumentsContract.isChildDocument",
                android.provider.DocumentsContract.class.getMethod("isChildDocument",
                        android.content.ContentResolver.class, android.net.Uri.class, android.net.Uri.class));
        assertNotNull("DocumentsContract.getDocumentMetadata",
                android.provider.DocumentsContract.class.getMethod("getDocumentMetadata",
                        android.content.ContentResolver.class, android.net.Uri.class));

        assertEquals("RenderScript.getMinorVersion", 0L,
                ((Long) android.renderscript.RenderScript.class.getMethod("getMinorVersion").invoke(null)).longValue());

        assertNotNull("SynthesisCallback.hasStarted",
                android.speech.tts.SynthesisCallback.class.getMethod("hasStarted"));
        assertNotNull("SynthesisCallback.hasFinished",
                android.speech.tts.SynthesisCallback.class.getMethod("hasFinished"));

        assertEquals("DynamicDrawableSpan.ALIGN_CENTER", 2L,
                (long) android.text.style.DynamicDrawableSpan.class.getField("ALIGN_CENTER").getInt(null));

        android.text.style.EasyEditSpan ees = new android.text.style.EasyEditSpan();
        assertTrue("EasyEditSpan default deleteEnabled",
                ((Boolean) android.text.style.EasyEditSpan.class.getMethod("isDeleteEnabled").invoke(ees)).booleanValue());
        android.text.style.EasyEditSpan.class.getMethod("setDeleteEnabled", boolean.class).invoke(ees, false);
        assertFalse("EasyEditSpan setDeleteEnabled(false)",
                ((Boolean) android.text.style.EasyEditSpan.class.getMethod("isDeleteEnabled").invoke(ees)).booleanValue());

        android.text.style.TypefaceSpan tfs = android.text.style.TypefaceSpan.class
                .getConstructor(android.graphics.Typeface.class).newInstance(android.graphics.Typeface.DEFAULT_BOLD);
        assertSame("TypefaceSpan.getTypeface", android.graphics.Typeface.DEFAULT_BOLD,
                android.text.style.TypefaceSpan.class.getMethod("getTypeface").invoke(tfs));

        assertNotNull("AttributeSet.getAttributeNamespace",
                android.util.AttributeSet.class.getMethod("getAttributeNamespace", int.class));
        assertNotNull("InputDevice.hasKeys",
                android.view.InputDevice.class.getMethod("hasKeys", int[].class));
        assertNotNull("Visualizer$MeasurementPeakRms",
                Class.forName("android.media.audiofx.Visualizer$MeasurementPeakRms"));
        assertNotNull("Visualizer.getMeasurementPeakRms",
                android.media.audiofx.Visualizer.class.getMethod("getMeasurementPeakRms",
                        Class.forName("android.media.audiofx.Visualizer$MeasurementPeakRms")));
        assertNotNull("ViewParent.keyboardNavigationClusterSearch",
                android.view.ViewParent.class.getMethod("keyboardNavigationClusterSearch", android.view.View.class, int.class));
        assertNotNull("AudioTrack$OnRoutingChangedListener",
                Class.forName("android.media.AudioTrack$OnRoutingChangedListener"));
    }

    public void testGeminiBacklogG12Telephony() throws Throwable {
        android.net.Uri uri = (android.net.Uri) Class.forName("android.provider.Telephony$Mms$Part")
                .getField("CONTENT_URI").get(null);
        assertEquals("Mms.Part.CONTENT_URI", "content://mms/part", String.valueOf(uri));
    }

    public void testGeminiBacklogG13AndroidSystem() throws Throwable {
        Class<?> refCls = Class.forName("android.system.Int64Ref");
        Object ref = refCls.getConstructor(long.class).newInstance(42L);
        assertEquals("Int64Ref.value", 42L, refCls.getField("value").getLong(ref));

        Class<?> tsCls = Class.forName("android.system.StructTimespec");
        Object ts = tsCls.getConstructor(long.class, long.class).newInstance(100L, 500L);
        assertEquals("StructTimespec.tv_sec", 100L, tsCls.getField("tv_sec").getLong(ts));

        Class<?> osCls = Class.forName("android.system.Os");
        int lo = ((Integer) osCls.getMethod("if_nametoindex", String.class).invoke(null, "lo")).intValue();
        assertTrue("Os.if_nametoindex(lo) >= 0", lo >= 0);

        try {
            osCls.getMethod("getxattr", String.class, String.class).invoke(null, "/data", "user.test");
            fail("Expected ErrnoException ENOTSUP");
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable c = e.getCause();
            assertTrue("ErrnoException", Class.forName("android.system.ErrnoException").isInstance(c));
        }

        Class<?> ocCls = Class.forName("android.system.OsConstants");
        assertEquals("OsConstants.AF_NETLINK", 16L, (long) ocCls.getField("AF_NETLINK").getInt(null));
        assertEquals("OsConstants.O_CLOEXEC", 524288L, (long) ocCls.getField("O_CLOEXEC").getInt(null));
    }

    public void testGeminiC100NoRecursion() throws Throwable {
        android.widget.PopupWindow pw = new android.widget.PopupWindow() {
            @Override
            public boolean isClippingEnabled() { return isClippedToScreen(); }
            @Override
            public void setClippingEnabled(boolean enabled) { setIsClippedToScreen(enabled); }
        };
        pw.setClippingEnabled(false);
        assertFalse("PopupWindow.isClippingEnabled false without recursion", pw.isClippingEnabled());
        pw.setClippingEnabled(true);
        assertTrue("PopupWindow.isClippingEnabled true without recursion", pw.isClippingEnabled());
    }
}
