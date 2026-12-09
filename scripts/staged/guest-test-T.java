import java.util.*;
import java.util.stream.*;
public class T {
    // repro of dubrowgn.wattz (Kotlin-style read-only collections over Java 8 Collection/List with default methods)
    static abstract class KAbs implements java.util.Collection<Object> {
        public abstract int sz();
        public final boolean add(Object o) { throw new UnsupportedOperationException(); }
        public final boolean addAll(java.util.Collection<?> c) { throw new UnsupportedOperationException(); }
        public final void clear() { throw new UnsupportedOperationException(); }
        public final boolean remove(Object o) { throw new UnsupportedOperationException(); }
        public final boolean removeAll(java.util.Collection<?> c) { throw new UnsupportedOperationException(); }
        public final boolean retainAll(java.util.Collection<?> c) { throw new UnsupportedOperationException(); }
        public boolean contains(Object o) { return false; }
        public boolean containsAll(java.util.Collection<?> c) { return c.isEmpty(); }
        public boolean isEmpty() { return sz() == 0; }
        public int size() { return sz(); }
        public Object[] toArray() { return new Object[0]; }
        public <X> X[] toArray(X[] a) { return a; }
    }
    static abstract class KList extends KAbs implements java.util.List<Object> {
        public final void add(int i, Object o) { throw new UnsupportedOperationException(); }
        public final boolean addAll(int i, java.util.Collection<?> c) { throw new UnsupportedOperationException(); }
        public final Object remove(int i) { throw new UnsupportedOperationException(); }
        public final Object set(int i, Object o) { throw new UnsupportedOperationException(); }
        public int indexOf(Object o) { return -1; }
        public int lastIndexOf(Object o) { return -1; }
        public java.util.Iterator<Object> iterator() { return java.util.Collections.emptyList().iterator(); }
        public java.util.ListIterator<Object> listIterator() { return java.util.Collections.emptyList().listIterator(); }
        public java.util.ListIterator<Object> listIterator(int i) { return listIterator(); }
        public java.util.List<Object> subList(int a, int b) { return java.util.Collections.emptyList(); }
    }
    static final class KImpl extends KList { public int sz() { return 0; } public Object get(int i) { throw new IndexOutOfBoundsException(); } }

    static class K { final Class<?> c; K(Class<?> c) { this.c = c; } }
    interface F {
        default Object create(Class<?> c) { throw new UnsupportedOperationException("create(Class) default"); }
        default Object create(Class<?> c, String extras) { return create(c); }
        default Object create(K k, String extras) { return create(k.c, extras); }
    }
    static class Impl implements F {
        @Override public Object create(Class<?> c, String extras) { return "impl(" + c.getSimpleName() + "," + extras + ")"; }
    }
    interface G { default String who() { return "G"; } }
    interface Plugin { default boolean enabled(String cfg) { return cfg != null; } default String pname() { return "plugin"; } }
    interface Collector extends Plugin { String collect(); }
    static abstract class Base implements Collector { public String toString() { return "Base"; } }
    static class Short extends Base { public String collect() { return "short"; } }
    static class Direct implements Collector { public String collect() { return "direct"; } }
    interface Fac { default Object make(Class<?> c) { return "make:" + c.getSimpleName(); } default Object make(Class<?> c, Object extras) { return make(c); } }
    static class FacImpl implements Fac { }
    static class P implements G { public String who() { return "P>" + G.super.who(); } }
    static void t(String name, java.util.concurrent.Callable<Object> c) {
        try { System.out.println("OK   " + name + " = " + c.call()); } catch (Throwable e) { System.out.println("FAIL " + name + " : " + e); }
    }
    public static void main(String[] a) {
        final F f = new Impl();
        t("overload create(Class,String)", () -> f.create(String.class, "x"));
        t("overload create(K,String)", () -> f.create(new K(Integer.class), "y"));
        t("anon override", () -> new F() { public Object create(Class<?> c, String e) { return "anon:" + c.getSimpleName(); } }.create(new K(Long.class), "z"));
        t("invoke-super default", () -> new P().who());
        final Collector sc = new Short();
        t("inherited default via sub-interface (abstract base)", () -> sc.enabled("x") + "/" + sc.pname());
        final Plugin dp = new Direct();
        t("inherited default via sub-interface (direct)", () -> dp.enabled("y") + "/" + dp.pname());
        final Short sv = new Short();
        t("invoke-virtual default on class", () -> sv.enabled(null) + "/" + sv.collect());
        final Fac fi = new FacImpl();
        t("default calling overloaded default", () -> fi.make(String.class, 1));
        final java.util.List<Object> lst = new java.util.ArrayList<Object>(); lst.add(1);
        t("ArrayList.removeIf", () -> lst.removeIf(o -> false) + "/" + lst);
        t("ArrayList.forEach/spliterator", () -> lst.spliterator().estimateSize());
        final Map<String,Integer> m = new HashMap<>(); m.put("a", 1);
        t("Map.getOrDefault", () -> m.getOrDefault("b", 42));
        t("Map.putIfAbsent", () -> m.putIfAbsent("c", 3) + "/" + m.get("c"));
        t("Map.computeIfAbsent", () -> m.computeIfAbsent("d", k -> 4));
        t("List.sort+stream", () -> { List<Integer> l = new ArrayList<>(Arrays.asList(3, 1, 2)); l.sort(Comparator.naturalOrder()); return l.stream().map(i -> i * 10).collect(Collectors.toList()); });
        t("Iterable.forEach", () -> { StringBuilder b = new StringBuilder(); Arrays.asList("x", "y").forEach(b::append); return b; });
        t("Optional", () -> Optional.ofNullable(null).orElse("empty"));
        t("IntStream.sum", () -> IntStream.rangeClosed(1, 100).sum());
        t("LocalDate", () -> java.time.LocalDate.of(2026, 12, 3).plusDays(30));
        t("Duration", () -> java.time.Duration.ofMinutes(90));
        t("Instant.now", () -> java.time.Instant.now());
        t("ZonedDateTime", () -> java.time.ZonedDateTime.now(java.time.ZoneId.of("Europe/Istanbul")));
        t("DateTimeFormatter", () -> java.time.format.DateTimeFormatter.ISO_LOCAL_DATE.format(java.time.LocalDate.of(2026, 1, 2)));
        t("String.join", () -> String.join(",", "a", "b"));
        // ---- J1c java.nio.file
        t("nio Files.write/readAllBytes", () -> { java.nio.file.Path p = java.nio.file.Paths.get("/data/local/tmp/t/nio.txt"); java.nio.file.Files.write(p, "hello".getBytes()); return new String(java.nio.file.Files.readAllBytes(p)); });
        t("nio File.toPath + exists", () -> new java.io.File("/data/local/tmp/t").toPath().resolve("nio.txt").toFile().exists());
        t("nio atomic move", () -> { java.nio.file.Path pa = java.nio.file.Paths.get("/data/local/tmp/t/a.tmp"), pb = java.nio.file.Paths.get("/data/local/tmp/t/b.txt"); java.nio.file.Files.write(pa, new byte[]{1,2,3}); java.nio.file.Files.move(pa, pb, java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING); return java.nio.file.Files.size(pb); });
        t("nio newDirectoryStream", () -> { int n = 0; try (java.nio.file.DirectoryStream<java.nio.file.Path> ds = java.nio.file.Files.newDirectoryStream(java.nio.file.Paths.get("/data/local/tmp/t"))) { for (java.nio.file.Path x : ds) n++; } return n; });
        t("nio normalize/relativize", () -> java.nio.file.Paths.get("/a/b/../c/./d").normalize() + " | " + java.nio.file.Paths.get("/a/b").relativize(java.nio.file.Paths.get("/a/c/d")));
        // ---- J1d concurrency / Base64
        t("CHM computeIfAbsent/newKeySet", () -> { java.util.concurrent.ConcurrentHashMap<String,Integer> m2 = new java.util.concurrent.ConcurrentHashMap<>(); m2.computeIfAbsent("k", k -> 7); java.util.Set<String> ks = java.util.concurrent.ConcurrentHashMap.newKeySet(); ks.add("x"); return m2 + " " + ks + " " + m2.mappingCount(); });
        t("CompletableFuture.supplyAsync", () -> java.util.concurrent.CompletableFuture.supplyAsync(() -> 21).thenApply(x -> x * 2).get(5, java.util.concurrent.TimeUnit.SECONDS));
        t("parallel stream (common pool)", () -> IntStream.range(0, 10000).parallel().filter(i -> i % 3 == 0).count());
        t("LongAdder", () -> { java.util.concurrent.atomic.LongAdder la = new java.util.concurrent.atomic.LongAdder(); for (int i = 0; i < 1000; i++) la.increment(); return la.sum(); });
        t("ThreadLocalRandom.nextInt(a,b)", () -> { int v = java.util.concurrent.ThreadLocalRandom.current().nextInt(5, 10); return v >= 5 && v < 10; });
        t("Base64 round trip", () -> new String(java.util.Base64.getDecoder().decode(java.util.Base64.getEncoder().encodeToString("jbr!".getBytes()))));
        t("StampedLock", () -> { java.util.concurrent.locks.StampedLock sl = new java.util.concurrent.locks.StampedLock(); long st = sl.tryOptimisticRead(); return sl.validate(st); });
        t("Throwable 4-arg ctor (writableStackTrace=false)", () -> new RuntimeException("x", null, false, false) { }.getStackTrace().length);
        t("ZonedDateTime (zone rules fix)", () -> java.time.ZonedDateTime.of(2026, 7, 1, 12, 0, 0, 0, java.time.ZoneId.of("Europe/Istanbul")).getOffset());
        t("Date.toInstant / TimeZone.toZoneId", () -> new java.util.Date(0).toInstant() + " " + java.util.TimeZone.getTimeZone("Asia/Tokyo").toZoneId());
        t("HTTPS f-droid.org (TLS 1.2 + CA store)", () -> { javax.net.ssl.HttpsURLConnection c = (javax.net.ssl.HttpsURLConnection) new java.net.URL("https://f-droid.org/").openConnection(); c.setConnectTimeout(15000); c.setReadTimeout(15000); int code = c.getResponseCode(); return code + " " + c.getCipherSuite(); });
        t("HTTPS api.github.com", () -> { javax.net.ssl.HttpsURLConnection c = (javax.net.ssl.HttpsURLConnection) new java.net.URL("https://api.github.com/").openConnection(); c.setConnectTimeout(15000); c.setReadTimeout(15000); return c.getResponseCode() + " " + c.getCipherSuite(); });
        t("regex named group (C17)", () -> { java.util.regex.Matcher mx = java.util.regex.Pattern.compile("(?<y>\\d{4})-(?<m>\\d\\d)").matcher("x 2026-12 y"); return mx.find() ? mx.group("y") + "/" + mx.group("m") + " start=" + mx.start("m") : "nomatch"; });
        t("Locale.Builder (C23)", () -> new java.util.Locale.Builder().setLanguage("tr").setRegion("TR").build());
        t("Charset Cp850 alias (C23)", () -> java.nio.charset.Charset.forName("Cp850").name());
        t("GCMParameterSpec AES/GCM (C24)", () -> { javax.crypto.spec.SecretKeySpec k = new javax.crypto.spec.SecretKeySpec(new byte[16], "AES"); javax.crypto.Cipher c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding"); c.init(javax.crypto.Cipher.ENCRYPT_MODE, k, new javax.crypto.spec.GCMParameterSpec(128, new byte[12])); byte[] ct = c.doFinal("jbr".getBytes()); c.init(javax.crypto.Cipher.DECRYPT_MODE, k, new javax.crypto.spec.GCMParameterSpec(128, new byte[12])); return new String(c.doFinal(ct)) + " ct=" + ct.length; });
        t("AndroidKeyStore provider (C24)", () -> java.security.KeyStore.getInstance("AndroidKeyStore"));
        t("Kotlin-style AbstractList over Java 8 List (wattz repro)", () -> new KImpl().size() + " stream=" + new KImpl().stream().count());
        // ---- C26 / J1e
        t("CharSequence.chars (J1e)", () -> "abc".chars().sum() + " sb=" + new StringBuilder("xy").codePoints().count());
        t("ThreadLocal.withInitial (J1e)", () -> ThreadLocal.withInitial(() -> "init").get());
        t("ClassValue (J1e)", () -> new ClassValue<String>() { protected String computeValue(Class<?> c) { return c.getSimpleName(); } }.get(String.class));
        t("UncheckedIOException (J1e)", () -> new java.io.UncheckedIOException(new java.io.IOException("x")).getCause().getMessage());
        t("Type.getTypeName (J1e)", () -> ((java.lang.reflect.Type) String.class).getTypeName());
        t("Method.getParameterCount (J1e)", () -> String.class.getMethod("substring", int.class, int.class).getParameterCount());
        t("BigInteger.longValueExact (J1e)", () -> java.math.BigInteger.TEN.longValueExact());
        t("Stream.takeWhile/dropWhile/toList (J1e, Java 9/16)", () -> { Stream<Integer> st = Stream.of(1, 2, 3, 4, 1);
            Object tw = Stream.class.getMethod("takeWhile", java.util.function.Predicate.class).invoke(st, (java.util.function.Predicate<Integer>) x -> x < 3);
            Object dw = Stream.class.getMethod("dropWhile", java.util.function.Predicate.class).invoke(Stream.of(1, 2, 3, 4, 1), (java.util.function.Predicate<Integer>) x -> x < 3);
            return Stream.class.getMethod("toList").invoke(tw) + " " + Stream.class.getMethod("toList").invoke(dw); });
        t("InputStream.transferTo (J1e, Java 9)", () -> { java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            Object n = java.io.InputStream.class.getMethod("transferTo", java.io.OutputStream.class).invoke(new java.io.ByteArrayInputStream("hello".getBytes()), o); return n + " " + o; });
        t("Thread.threadId (J1e, Java 19)", () -> Thread.class.getMethod("threadId").invoke(Thread.currentThread()).equals(Thread.currentThread().getId()));
        t("regex ${name} replacement (C26)", () -> "2026-12".replaceAll("(?<y>\\d{4})-(?<m>\\d\\d)", "${m}/${y}"));
        t("Charset Cp437 round trip (C26)", () -> { java.nio.charset.Charset c = java.nio.charset.Charset.forName("Cp437"); return c.name() + " " + new String("\u00e9\u2591".getBytes(c), c); });
        // ---- C27 / C28
        t("DatagramSocket as Closeable (C27)", () -> { java.io.Closeable c = new java.net.DatagramSocket(); c.close(); return "closed"; });
        t("Socket/ZipFile/Scanner are Closeable (C27)", () -> (java.io.Closeable.class.isAssignableFrom(java.net.Socket.class) && java.io.Closeable.class.isAssignableFrom(java.util.zip.ZipFile.class) && java.io.Closeable.class.isAssignableFrom(java.util.Scanner.class)));
        t("conscrypt name is the platform SSL socket (C28)", () -> { Class<?> c = Class.forName("com.android.org.conscrypt.OpenSSLSocketImpl");
            java.net.Socket raw = new java.net.Socket("f-droid.org", 443);
            javax.net.ssl.SSLSocket s = (javax.net.ssl.SSLSocket) ((javax.net.ssl.SSLSocketFactory) javax.net.ssl.SSLSocketFactory.getDefault()).createSocket(raw, "f-droid.org", 443, true);
            if (!c.isInstance(s)) return "NOT instance: " + s.getClass();
            c.getDeclaredMethod("setUseSessionTickets", boolean.class).invoke(s, true);
            c.getMethod("setHostname", String.class).invoke(s, "f-droid.org");
            c.getMethod("setAlpnProtocols", byte[].class).invoke(s, new byte[] { 8, 'h', 't', 't', 'p', '/', '1', '.', '1' });
            s.startHandshake();
            String cn = ((java.security.cert.X509Certificate) s.getSession().getPeerCertificates()[0]).getSubjectX500Principal().getName();
            Object alpn = c.getMethod("getAlpnSelectedProtocol").invoke(s); s.close(); return cn + " alpn=" + alpn; });
        t("GCM default nonce = 12 bytes (C29)", () -> { javax.crypto.Cipher c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding"); c.init(javax.crypto.Cipher.ENCRYPT_MODE, new javax.crypto.spec.SecretKeySpec(new byte[16], "AES")); return c.getIV().length; });
        t("GCM + AAD known answer vs JDK (C29)", () -> { javax.crypto.Cipher c = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
            c.init(javax.crypto.Cipher.ENCRYPT_MODE, new javax.crypto.spec.SecretKeySpec(new byte[16], "AES"), new javax.crypto.spec.GCMParameterSpec(128, new byte[12]));
            c.updateAAD("aad".getBytes()); byte[] ct = c.doFinal("jbr".getBytes()); StringBuilder sb = new StringBuilder(); for (byte b : ct) sb.append(String.format("%02x", b));
            String hex = sb.toString(); boolean tamper = false;
            try { c.init(javax.crypto.Cipher.DECRYPT_MODE, new javax.crypto.spec.SecretKeySpec(new byte[16], "AES"), new javax.crypto.spec.GCMParameterSpec(128, new byte[12])); c.updateAAD("bad".getBytes()); c.doFinal(ct); } catch (javax.crypto.BadPaddingException e) { tamper = true; }
            return (hex.equals("69eaa83b12fcf20ebba3b4bbf9a863f01da1fa") ? "match" : "MISMATCH " + hex) + " tamper-detected=" + tamper; });
        // ---- C30 (J1f)
        t("Stream.of + sorted (J1f)", () -> Stream.of(3, 1, 2).sorted().map(String::valueOf).collect(Collectors.joining(",")));
        t("Arrays.stream / setAll direct (C30)", () -> { int[] arr = new int[4]; Arrays.setAll(arr, i -> i * i); return Arrays.stream(arr).sum() + " " + Arrays.stream(new String[] { "x", "y" }).count(); });
        System.out.println("DONE");
    }
}
