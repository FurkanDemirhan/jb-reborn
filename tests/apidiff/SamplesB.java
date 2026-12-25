import java.lang.reflect.Array;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.time.ZoneOffset;
import java.time.zone.ZoneOffsetTransition;
import java.time.zone.ZoneOffsetTransitionRule;
import java.util.ArrayList;
import java.util.Currency;
import java.util.Date;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicIntegerFieldUpdater;
import java.util.concurrent.atomic.AtomicLongFieldUpdater;
import java.util.concurrent.atomic.AtomicReferenceFieldUpdater;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import javax.security.auth.x500.X500Principal;

/**
 * Ready-made instances for the probe (app, security, telephony, mtp, net, location, other classes). Everything by reflection: the probe is compiled
 * against the JDK only. sample() returns null for a class it does not know; prepare() sets the
 * setters a Builder needs before build() works. Written by hand per class, from the Android 10 sources.
 */
final class SamplesB {
    private SamplesB() { }

    /** target of the atomic field updaters */
    public static final class FieldHolder {
        public volatile int i;
        public volatile long l;
        public volatile Object r;
    }

    static Object sample(Class<?> t) throws Exception {
        switch (t.getName()) {
            case "android.app.RemoteAction": return remoteAction();
            case "android.security.KeyPairGeneratorSpec": {
                Object b = keyPairBuilder();
                return b == null ? null : b.getClass().getMethod("build").invoke(b);
            }
            case "android.app.DownloadManager$Request": {
                Class<?> uri = Class.forName("android.net.Uri");
                Object u = uri.getMethod("parse", String.class).invoke(null, "http://example.com/a");
                return Class.forName("android.app.DownloadManager$Request").getConstructor(uri).newInstance(u);
            }
            case "android.telephony.NetworkScanRequest": return networkScanRequest();
            case "android.app.Notification$CarExtender$UnreadConversation": return unreadConversation();
            case "java.util.Currency": return Currency.getInstance("USD");
            case "java.util.regex.Matcher": return Pattern.compile("a").matcher("aa");
            case "java.util.concurrent.ConcurrentHashMap$KeySetView": return ConcurrentHashMap.newKeySet();
            case "java.lang.reflect.Parameter": return String.class.getMethod("indexOf", int.class).getParameters()[0];
            case "java.time.zone.ZoneOffsetTransition":
                return ZoneOffsetTransition.of(LocalDateTime.of(2020, 3, 29, 1, 0), ZoneOffset.UTC, ZoneOffset.ofHours(1));
            case "java.time.zone.ZoneOffsetTransitionRule":
                return ZoneOffsetTransitionRule.of(Month.MARCH, 25, DayOfWeek.SUNDAY, LocalTime.of(1, 0), false,
                        ZoneOffsetTransitionRule.TimeDefinition.UTC, ZoneOffset.UTC, ZoneOffset.UTC, ZoneOffset.ofHours(1));
            case "java.time.temporal.TemporalAmount": return Duration.ofSeconds(7);
            case "java.util.PrimitiveIterator$OfInt": return IntStream.of(2, 1).iterator();
            case "java.util.PrimitiveIterator$OfLong": return LongStream.of(2L, 1L).iterator();
            case "java.util.PrimitiveIterator$OfDouble": return DoubleStream.of(2.0, 1.0).iterator();
            case "java.util.stream.BaseStream": return Stream.of("b", "a");
            case "java.util.stream.Collector": return Collectors.toList();
            case "java.util.stream.Stream$Builder": return Stream.builder();
            case "java.util.stream.IntStream$Builder": return IntStream.builder();
            case "java.util.stream.LongStream$Builder": return LongStream.builder();
            case "java.util.stream.DoubleStream$Builder": return DoubleStream.builder();
            case "java.util.function.BiPredicate":
            case "java.util.function.DoublePredicate":
            case "java.util.function.IntPredicate":
            case "java.util.function.LongPredicate":
            case "java.util.function.BiConsumer":
            case "java.util.function.BiFunction":
            case "java.util.function.Consumer":
            case "java.util.function.DoubleConsumer":
            case "java.util.function.IntConsumer":
            case "java.util.function.LongConsumer":
                return stub(t);
            case "java.util.concurrent.atomic.AtomicIntegerFieldUpdater": return AtomicIntegerFieldUpdater.newUpdater(FieldHolder.class, "i");
            case "java.util.concurrent.atomic.AtomicLongFieldUpdater": return AtomicLongFieldUpdater.newUpdater(FieldHolder.class, "l");
            case "java.util.concurrent.atomic.AtomicReferenceFieldUpdater":
                return AtomicReferenceFieldUpdater.newUpdater(FieldHolder.class, Object.class, "r");
            // android.security.keystore.KeyInfo: its only constructor is @hide, so no public way to make one: null
            // android.app.admin.DnsEvent/ConnectEvent, UiccCardInfo: constructors are @hide; MtpEvent/MtpDeviceInfo: private, JNI only
            // android.app.WallpaperInfo: needs a ResolveInfo of a wallpaper service; java.util.zip.ZipFile: needs a file; Spliterators: skipped
            default: return null;
        }
    }

    /** a builder that build() refuses until its required fields are set: set them (same call on both systems) */
    static void prepare(Object builder) throws Exception {
        switch (builder.getClass().getName()) {
            case "android.telephony.data.ApnSetting$Builder":
                set(builder, "setApnName", String.class, "probe.apn");
                set(builder, "setEntryName", String.class, "probe");
                set(builder, "setApnTypeBitmask", int.class, 1);   // TYPE_DEFAULT: build() returns null without a type
                return;
            case "android.app.Notification$Builder":
                set(builder, "setSmallIcon", Class.forName("android.graphics.drawable.Icon"), icon());
                return;
            case "android.net.wifi.WifiNetworkSuggestion$Builder":
            case "android.net.wifi.WifiNetworkSpecifier$Builder":
                set(builder, "setSsid", String.class, "probe-ssid");
                return;
            case "android.content.SyncRequest$Builder": {
                Class<?> account = Class.forName("android.accounts.Account");
                Object a = account.getConstructor(String.class, String.class).newInstance("probe", "com.example");
                builder.getClass().getMethod("setSyncAdapter", account, String.class).invoke(builder, a, "com.example.provider");
                builder.getClass().getMethod("syncOnce").invoke(builder);
                return;
            }
            case "android.app.job.JobInfo$Builder":
                // fill() sets a periodic interval, a minimum latency and an important-while-foreground flag: a mix build() refuses
                set(builder, "setMinimumLatency", long.class, 0L);
                set(builder, "setOverrideDeadline", long.class, 0L);
                set(builder, "setImportantWhileForeground", boolean.class, false);
                return;
            case "android.security.ConfirmationPrompt$Builder":
                set(builder, "setPromptText", CharSequence.class, "Confirm the transfer");
                set(builder, "setExtraData", byte[].class, new byte[] {1, 2, 3});
                return;
            case "android.bluetooth.le.AdvertisingSetParameters$Builder":
                clearFlags(builder);   // fill() sets every flag true: connectable with scannable, anonymous and legacy: refused
                return;
            case "android.net.wifi.p2p.WifiP2pConfig$Builder": {
                Class<?> mac = Class.forName("android.net.MacAddress");
                set(builder, "setDeviceAddress", mac, mac.getMethod("fromString", String.class).invoke(null, "02:00:00:00:00:01"));
                set(builder, "setGroupOperatingFrequency", int.class, 0);
                set(builder, "setNetworkName", String.class, "DIRECT-ab-probe");
                set(builder, "setPassphrase", String.class, "probe-pass");
                return;
            }
            case "android.security.keystore.KeyGenParameterSpec$Builder":
            case "android.security.keystore.KeyProtection$Builder":
                clearFlags(builder);   // fill() turns every flag on: validity and on-body/enrollment combinations the spec refuses
                set(builder, "setUserAuthenticationValidityDurationSeconds", int.class, -1);
                return;
            case "android.content.pm.ShortcutInfo$Builder":
                set(builder, "setShortLabel", CharSequence.class, "probe");
                set(builder, "setIntent", Class.forName("android.content.Intent"), intent());
                return;
            case "android.security.KeyPairGeneratorSpec$Builder":
                set(builder, "setAlias", String.class, "probe-alias");
                set(builder, "setSubject", X500Principal.class, new X500Principal("CN=probe"));
                set(builder, "setSerialNumber", BigInteger.class, BigInteger.ONE);
                set(builder, "setStartDate", Date.class, new Date(1500000000000L));
                set(builder, "setEndDate", Date.class, new Date(1600000000000L));
                return;
            // VisualVoicemailSmsFilterSettings, PictureInPictureParams, MtpObjectInfo, ScanSettings, Calendar.Builder and
            // UnreadConversation.Builder: build() never throws, so there is nothing to prepare
            default: return;
        }
    }

    static Object remoteAction() throws Exception {
        if (Probe.context == null) return null;   // the action needs a PendingIntent, which needs a context
        Class<?> icon = Class.forName("android.graphics.drawable.Icon");
        Class<?> pendingIntent = Class.forName("android.app.PendingIntent");
        return Class.forName("android.app.RemoteAction")
                .getConstructor(icon, CharSequence.class, CharSequence.class, pendingIntent)
                .newInstance(icon(), "Probe title", "Probe description", broadcast());
    }

    static Object keyPairBuilder() throws Exception {
        if (Probe.context == null) return null;   // the builder refuses a null context
        Object b = Class.forName("android.security.KeyPairGeneratorSpec$Builder")
                .getConstructor(Class.forName("android.content.Context")).newInstance(Probe.context);
        prepare(b);
        return b;
    }

    static Object networkScanRequest() throws Exception {
        Class<?> ras = Class.forName("android.telephony.RadioAccessSpecifier");
        Object spec = ras.getConstructor(int.class, int[].class, int[].class).newInstance(1, new int[] {1}, null);
        Object specs = Array.newInstance(ras, 1);
        Array.set(specs, 0, spec);
        ArrayList<String> plmns = new ArrayList<String>();
        plmns.add("310260");
        return Class.forName("android.telephony.NetworkScanRequest")
                .getConstructor(int.class, specs.getClass(), int.class, int.class, boolean.class, int.class, ArrayList.class)
                .newInstance(0, specs, 5, 60, true, 1, plmns);
    }

    static Object unreadConversation() throws Exception {
        Class<?> b = Class.forName("android.app.Notification$CarExtender$UnreadConversation$Builder");
        Object builder = b.getConstructor(String.class).newInstance("Probe participant");
        b.getMethod("addMessage", String.class).invoke(builder, "Hello World 42");
        b.getMethod("setLatestTimestamp", long.class).invoke(builder, 1000L);
        return b.getMethod("build").invoke(builder);
    }

    /** the calls made to stubs by the probe call now running; a set, so call order and count do not matter */
    static final ThreadLocal<java.util.Set<String>> CALLS = new ThreadLocal<java.util.Set<String>>() {
        protected java.util.Set<String> initialValue() { return new java.util.concurrent.ConcurrentSkipListSet<String>(); }
    };

    /** an object for a functional interface: records the call and answers false, 0 or null (an Executor runs the task inline) */
    static Object stub(Class<?> iface) {
        // bound here, on the probe thread: pool threads report to it too, and a task left over from an earlier call cannot pollute a later one
        final java.util.Set<String> mine = CALLS.get();
        return Proxy.newProxyInstance(SamplesB.class.getClassLoader(), new Class<?>[] {iface}, new InvocationHandler() {
            public Object invoke(Object proxy, Method m, Object[] args) {
                if (m.getName().equals("toString")) return "stub";
                if (m.getName().equals("hashCode")) return 0;
                if (m.getName().equals("equals")) return proxy == args[0];
                StringBuilder call = new StringBuilder(m.getName()).append('(');
                if (args != null) for (Object x : args) call.append(Probe.show(x, 1)).append(',');
                mine.add(call.append(')').toString());
                if (m.getName().equals("execute") && args != null && args.length == 1 && args[0] instanceof Runnable) ((Runnable) args[0]).run();
                Class<?> r = m.getReturnType();
                if (r == boolean.class) return false;
                if (r == int.class) return 0;
                if (r == long.class) return 0L;
                if (r == double.class) return 0.0;
                return null;
            }
        });
    }

    /** every boolean setter back to false: the plain state of a builder, which build() accepts */
    static void clearFlags(Object builder) throws Exception {
        for (Method m : builder.getClass().getMethods())
            if (m.getName().startsWith("set") && m.getParameterTypes().length == 1 && m.getParameterTypes()[0] == boolean.class)
                m.invoke(builder, false);
    }

    static void set(Object target, String name, Class<?> type, Object value) throws Exception {
        target.getClass().getMethod(name, type).invoke(target, value);
    }

    static Object icon() throws Exception {
        return Class.forName("android.graphics.drawable.Icon").getMethod("createWithResource", String.class, int.class).invoke(null, "android", 17301543);
    }

    static Object intent() throws Exception {
        return Class.forName("android.content.Intent").getConstructor(String.class).newInstance("x");
    }

    /** jbr [AC221]: the probe runs as uid shell, so a PendingIntent must be made in the shell's package, not "android" */
    static Object shell() throws Exception {
        return Class.forName("android.content.Context").getMethod("createPackageContext", String.class, int.class)
                .invoke(Probe.context, "com.android.shell", 0);
    }

    /** a broadcast PendingIntent through the system context (only called when there is one) */
    static Object broadcast() throws Exception {
        return Class.forName("android.app.PendingIntent")
                .getMethod("getBroadcast", Class.forName("android.content.Context"), int.class, Class.forName("android.content.Intent"), int.class)
                .invoke(null, shell(), 0, intent(), 0);
    }
}
