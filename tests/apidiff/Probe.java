import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.regex.Pattern;

/** Calls public API members by reflection with fixed inputs and prints what comes back. The same jar runs on our ROM and on
 *  real Android 10; scripts/api-diff.py compares the two. Only java.* is referenced statically.
 *  args: targets.tsv (class, member, type) and the first index to run. Output: B <i> before a target, R <i> <signature> <result>. */
public class Probe {
    static final Pattern HASH = Pattern.compile("@[0-9a-f]{3,16}\\b");
    static final Set<String> SKIP = new HashSet<String>(Arrays.asList(("wait notify notifyAll join sleep await take lock lockInterruptibly acquire park exit halt "
            + "load loadLibrary gc runFinalization hashCode finalize main run start delete deleteOnExit write writeToFile connect open send getClass "
            + "scheduleAtFixedRate scheduleWithFixedDelay").split(" ")));

    static final Pattern ACTION = Pattern.compile("^(request|start|stop|cancel|register|unregister|release|close|install|uninstall|reboot|shutdown|wipe|launch"
            + "|dispatch|show|dismiss|vibrate|play|record|enable|disable|bind|unbind|kill|perform|execute|submit|enqueue|post|notify|broadcast)([A-Z].*)?$");
    /** more verbs, denied only on android.* classes that can reach a service or hardware */
    static final Pattern DANGER = Pattern.compile("^(select|establish|accept|finish|abandon|read|sync|setMode|send([A-Z].*)?|transfer([A-Z].*)?|setVolume([A-Z].*)?"
            + "|setStreamVolume|buildTransportModeTransform|buildTunnelModeTransform)$");
    static final Pattern PURE = Pattern.compile("^(?!android\\.)|^android\\.(graphics|text|util|os|net\\.Uri)\\b");
    /** getters that differ between devices or runs (or change something): never part of a state dump */
    static final Pattern VOLATILE = Pattern.compile("(?i)^getAnd|time|millis|nanos|uptime|elapsed|created|when|hash|uid|pid|[a-z]Id$|^(get)?id$|thread|density|device|serial|memory|active|running|steal|queued|generation|native");

    /** "sigs" mode: print every public constructor and method of the listed classes, to compare overloads */
    static void sigs(String file) throws Exception {
        BufferedReader in = new BufferedReader(new FileReader(file));
        for (String name; (name = in.readLine()) != null; ) {
            Class<?> c = find(name);
            if (c == null) { emit("N\t" + name); continue; }
            try {
                List<String> out = new ArrayList<String>();
                for (Constructor<?> k : c.getConstructors()) out.add("<init>" + full(k.getParameterTypes()));
                for (Method m : c.getMethods()) if (!m.isBridge() && !m.isSynthetic()) out.add(m.getName() + full(m.getParameterTypes()) + ":" + m.getReturnType().getName());
                for (Constructor<?> k : c.getDeclaredConstructors()) if (Modifier.isProtected(k.getModifiers())) out.add("<init>" + full(k.getParameterTypes()));
                for (Class<?> k = c; k != null; k = k.getSuperclass())   // protected API (onCreate, ...) counts too
                    for (Method m : k.getDeclaredMethods()) if (Modifier.isProtected(m.getModifiers()) && !m.isBridge() && !m.isSynthetic()) out.add(m.getName() + full(m.getParameterTypes()) + ":" + m.getReturnType().getName());
                Collections.sort(out);
                for (String s : out) emit("S\t" + name + "\t" + s);
            } catch (Throwable e) { emit("E\t" + name + "\t" + e.getClass().getSimpleName()); }
        }
        emit("END");
        System.exit(0);
    }

    public static void main(String[] args) throws Exception {
        if (args[0].equals("sigs")) { sigs(args[1]); return; }
        Locale.setDefault(Locale.US);
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        try { Class.forName("android.os.Looper").getMethod("prepareMainLooper").invoke(null); } catch (Throwable ignored) { }
        if (args.length > 2) {
            BufferedReader h = new BufferedReader(new FileReader(args[2]));
            for (String line; (line = h.readLine()) != null; ) {
                String[] t = line.split("\t");
                HINTS.put(t[0] + "\t" + t[1], t[2]);
            }
        }
        // jbr [AC221]: zygote preloads Typeface; without it Android 10 measures text with no default font and dies natively
        try { Class.forName("android.graphics.Typeface"); } catch (Throwable ignored) { }
        try {   // the system context: lets builders and views that need one be tested
            Class<?> at = Class.forName("android.app.ActivityThread");
            context = at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        } catch (Throwable e) { e.printStackTrace(); }
        BufferedReader in = new BufferedReader(new FileReader(args[0]));
        int from = Integer.parseInt(args[1]), i = 0;
        for (String line; (line = in.readLine()) != null; i++) {
            if (i < from) continue;
            String[] t = line.split("\t");
            emit("B\t" + i);
            java.util.Locale.setDefault(java.util.Locale.US);   // an earlier member may have changed it
            try { probe(i, t[0], t[1], t[2]); }
            catch (OutOfMemoryError e) { Runtime.getRuntime().halt(9); }   // the heap stays full: api-diff.py restarts at the next member
            catch (Throwable e) { emit("R\t" + i + "\t" + t[1] + "\tPROBE-ERROR " + e.getClass().getSimpleName()); }
        }
        emit("END");
        System.exit(0);
    }

    static void emit(String s) { System.out.println(s); System.out.flush(); }

    static Class<?> find(String name) {
        for (String n = name; ; ) {
            try { return Class.forName(n, true, Probe.class.getClassLoader()); }
            catch (ClassNotFoundException e) {
                int d = n.lastIndexOf('.');
                if (d < 0) return null;
                n = n.substring(0, d) + '$' + n.substring(d + 1);
            }
            catch (Throwable e) { return null; }
        }
    }

    static void probe(int i, String cname, String member, String type) throws Exception {
        final Class<?> c = find(cname);
        if (c == null) { emit("R\t" + i + "\t" + member + "\t!NoClass"); return; }
        if (type.equals("field") || type.equals("constant")) {
            String r;
            try {
                Field f = c.getField(member);
                if (Modifier.isStatic(f.getModifiers())) r = show(f.get(null), 0);
                else {   // read it from a fresh instance; twice, like a method
                    String want = HINTS.get(cname + "\t" + member);
                    r = call(c, f, 1, want);
                    if (!r.equals("NORECV") && !r.equals("TIMEOUT") && !r.equals(call(c, f, 1, want))) r = "NONDETERMINISTIC";
                }
            }
            catch (Throwable e) { r = hidden(c, member, true) ? "NORECV" : "!" + e.getClass().getSimpleName(); }
            emit("R\t" + i + "\t" + member + "\t" + r);
            return;
        }
        if (SKIP.contains(member) || ACTION.matcher(member).matches() || (DANGER.matcher(member).matches() && !PURE.matcher(cname).find())) return;
        List<Method> ms = new ArrayList<Method>();
        for (Method m : c.getMethods()) if (m.getName().equals(member) && !m.isBridge() && !m.isSynthetic()) ms.add(m);
        Set<String> seen = new HashSet<String>();
        for (Method m : ms) seen.add(full(m.getParameterTypes()));
        for (Method m : c.getMethods()) if (m.getName().equals(member) && m.isBridge() && fromHiddenClass(m) && seen.add(full(m.getParameterTypes()))) ms.add(m);
        if (ms.isEmpty()) { emit("R\t" + i + "\t" + member + "\t" + (hidden(c, member, false) ? "NORECV" : "!NoMethod")); return; }
        Collections.sort(ms, new Comparator<Method>() {
            public int compare(Method a, Method b) { return a.toString().compareTo(b.toString()); }
        });
        for (Method m : ms) {
            for (int v = 0; v < 2; v++) {
                StringBuilder sig = new StringBuilder(member).append('(');
                for (Class<?> p : m.getParameterTypes()) sig.append(p.getSimpleName()).append(',');
                sig.append(")#").append(v);
                String want = HINTS.get(cname + "\t" + sig);
                String a = call(c, m, v, want);
                if (!a.equals("NORECV") && !a.equals("TIMEOUT") && !a.equals(call(c, m, v, want))) a = "NONDETERMINISTIC";
                emit("R\t" + i + "\t" + sig + "\t" + a);
                if (m.getParameterTypes().length == 0) break;
            }
        }
    }

    /** StringBuilder.length() and friends: public only through a bridge, because the declaring class is package-private */
    static boolean fromHiddenClass(Method m) {
        for (Class<?> k = m.getDeclaringClass().getSuperclass(); k != null; k = k.getSuperclass())
            try { if (!k.getDeclaredMethod(m.getName(), m.getParameterTypes()).isBridge()) return !Modifier.isPublic(k.getModifiers()); }
            catch (NoSuchMethodException ignored) { }
        return false;
    }

    /** protected members exist but cannot be called from here: untested, not missing */
    static boolean hidden(Class<?> c, String name, boolean field) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Member m : field ? k.getDeclaredFields() : (Member[]) k.getDeclaredMethods()) if (m.getName().equals(name)) return true;
        }
        return false;
    }

    static String call(final Class<?> c, final Member m, final int v, final String want) throws InterruptedException {
        final String[] out = {"TIMEOUT"};
        Thread t = new Thread() {
            public void run() { WANT.set(want); out[0] = invoke(c, m, v); }
        };
        t.setDaemon(true);
        t.start();
        t.join(2000);
        return out[0];
    }

    static String invoke(Class<?> c, Member m, int v) {
        String r = invoke0(c, m, v);
        return HOW.get() == null ? r : HOW.get() + "~~" + r;
    }

    static String invoke0(Class<?> c, Member member, int v) {
        try {
            if (member instanceof Field) {
                Object self = make(c, 1, 0);
                if (self == null && WANT.get() != null) { WANT.set(null); self = make(c, 1, 0); }
                return self == null ? "NORECV" : show(((Field) member).get(self), 0);
            }
            Method m = (Method) member;
            Object self = null;
            if (!Modifier.isStatic(m.getModifiers())) {
                self = make(c, 1, 0);
                if (self == null && WANT.get() != null) { WANT.set(null); self = make(c, 1, 0); }
                if (self == null || "stub".equals(HOW.get())) return "NORECV";   // calling our own stand-in would test nothing
            }
            if (m.getName().equals("shuffle") && m.getParameterTypes().length == 1) return "NONDETERMINISTIC";   // unseeded
            String receiver = HOW.get();   // the hint and the "how~~" prefix describe the receiver only, not the arguments
            WANT.set(null);
            Class<?>[] p = m.getParameterTypes();
            Object[] a = new Object[p.length];
            for (int i = 0; i < p.length; i++) a[i] = make(p[i], v, 0);
            if (m.getName().endsWith("Async") || m.getName().startsWith("schedule"))   // a callback that runs later is a race: pass null
                for (int i = 0; i < p.length; i++) if (a[i] instanceof java.lang.reflect.Proxy) a[i] = null;
            HOW.set(receiver);
            String name = m.getName();
            if (self != null && name.equals("writeToParcel") && p.length == 2) return roundTrip(c, self);
            if (self != null && c.getSimpleName().equals("Builder") && name.startsWith("set") && p.length == 1 && m.getReturnType() == c) return built(c, self, m, a);
            Method get = null;
            if (self != null && m.getReturnType() == void.class && name.startsWith("set") && p.length == 1) get = getter(c, name.substring(3), p[0]);
            String before = get == null ? null : show(get.invoke(self), 0);
            SamplesB.CALLS.get().clear();
            Object r = m.invoke(self, a);
            if (get != null) return "set " + show(a[0], 0) + " before " + before + " after " + show(get.invoke(self), 0);
            if (m.getReturnType() == void.class) return (self == null ? "void" : "void " + show(self, 0)) + state(self, a) + calls(a);
            return (r != null && r == self ? "this" : show(r, 0)) + calls(a);
        } catch (InvocationTargetException e) {
            return "!" + e.getCause().getClass().getSimpleName();
        } catch (Throwable e) {
            return "!" + e.getClass().getSimpleName();
        }
    }

    /** does a value given to a Builder setter come out of build()? "nobuild" = build() or the getter is not usable here */
    static String built(Class<?> c, Object builder, Method set, Object[] a) throws Exception {
        set.invoke(builder, a);
        Method build = c.getMethod("build");
        try {
            Object o;
            try { o = build.invoke(builder); if (o == null) throw new IllegalStateException(); }
            catch (InvocationTargetException | IllegalStateException missingRequired) {   // fill every simple setter, then give ours again
                fill(c, builder);
                SamplesA.prepare(builder);
                SamplesB.prepare(builder);
                set.invoke(builder, a);
                o = build.invoke(builder);
            }
            Method g = getter(o.getClass(), set.getName().substring(3), set.getParameterTypes()[0]);
            // no getter of that name (Notification has public fields): compare what the built object shows
            return "built " + show(a[0], 0) + (g == null ? state(o, new Object[0]) : " get " + show(g.invoke(o), 0));
        } catch (Throwable e) { return "nobuild"; }
    }

    static boolean simple(Class<?> t) { return t.isPrimitive() || t.isEnum() || t == String.class || t == CharSequence.class || t == int[].class || t == String[].class; }

    /** jbr [AC221]: what a state dump may read: value types that print the same on both systems */
    static boolean readable(Class<?> t) {
        return simple(t) || t == long[].class || t == float[].class || t == Integer.class || t == Long.class || t == Boolean.class
                || t == List.class || t == Set.class
                || t.getName().matches("android\\.graphics\\.(Rect|RectF|Point|PointF)|android\\.net\\.Uri|android\\.content\\.ComponentName");
    }

    static void fill(Class<?> c, Object self) {
        Method[] ms = c.getMethods();
        Arrays.sort(ms, BY_SIGNATURE);
        for (Method s : ms) {
            Class<?>[] p = s.getParameterTypes();
            if (p.length == 1 && s.getName().startsWith("set") && !Modifier.isStatic(s.getModifiers()) && simple(p[0]))
                try { s.invoke(self, make(p[0], 1, 1)); } catch (Throwable ignored) { }
        }
    }

    /** fill the object through its setters, parcel it, read it back: which getters no longer agree? */
    static String roundTrip(Class<?> c, Object self) throws Exception {
        fill(c, self);
        Method[] ms = c.getMethods();
        Arrays.sort(ms, BY_SIGNATURE);
        Class<?> parcel = Class.forName("android.os.Parcel");
        Object pc = parcel.getMethod("obtain").invoke(null);
        c.getMethod("writeToParcel", parcel, int.class).invoke(self, pc, 0);
        parcel.getMethod("setDataPosition", int.class).invoke(pc, 0);
        Object creator = c.getField("CREATOR").get(null);
        Object copy = Class.forName("android.os.Parcelable$Creator").getMethod("createFromParcel", parcel).invoke(creator, pc);
        StringBuilder lost = new StringBuilder();
        for (Method g : ms) {
            String n = g.getName();
            if (g.getParameterTypes().length != 0 || Modifier.isStatic(g.getModifiers()) || !simple(g.getReturnType()) || g.getReturnType() == void.class
                    || !(n.startsWith("get") || n.startsWith("is") || n.startsWith("has"))) continue;
            try { if (!show(g.invoke(self), 0).equals(show(g.invoke(copy), 0))) lost.append(' ').append(n); }
            catch (Throwable e) { lost.append(' ').append(n).append('!'); }
        }
        return lost.length() == 0 ? "roundtrip ok" : "roundtrip lost" + lost;
    }

    /** visible state after a call: simple getters and public fields of the receiver, plus arguments the call may have written to.
     *  api-diff.py compares only the keys both systems have. */
    static String state(Object self, Object[] args) {
        List<String> out = new ArrayList<String>();
        if (self != null) {
            for (Method g : self.getClass().getMethods()) {
                String n = g.getName();
                if (g.getParameterTypes().length != 0 || Modifier.isStatic(g.getModifiers()) || g.isBridge() || g.getReturnType() == void.class
                        || !readable(g.getReturnType()) || !n.matches("(get|is|has)[A-Z].*|length|size") || VOLATILE.matcher(n).find()) continue;
                try { out.add(n + "=" + show(g.invoke(self), 0)); } catch (Throwable e) { out.add(n + "=!"); }
            }
            for (Field f : self.getClass().getFields())
                if (!Modifier.isStatic(f.getModifiers()) && readable(f.getType()) && !VOLATILE.matcher(f.getName()).find())
                    try { out.add("." + f.getName() + "=" + show(f.get(self), 0)); } catch (Throwable ignored) { }
        }
        for (int i = 0; i < args.length; i++) {
            Object x = args[i];
            if (x == null || x instanceof java.lang.reflect.Proxy) continue;
            if (x.getClass().isArray() || x instanceof Collection || x instanceof Map || x instanceof StringBuilder || x instanceof StringBuffer
                    || x.getClass().getName().matches("android\\.graphics\\.(Rect|RectF|Point|PointF|Matrix)")) out.add("arg" + i + "=" + show(x, 0));
        }
        Collections.sort(out);
        return out.isEmpty() ? "" : section("state", out);
    }

    /** what the call did with the listeners / functions it was given (empty when it never called them) */
    static String calls(Object[] args) {
        for (Object x : args) if (x instanceof java.lang.reflect.Proxy) return section("calls", SamplesB.CALLS.get());
        return "";
    }

    static String section(String tag, Collection<String> items) {
        StringBuilder b = new StringBuilder("\u00a7").append(tag).append('\u00a7');
        String sep = "";
        for (String s : items) { b.append(sep).append(s.replace('\u00a7', '?').replace('\u00a6', '?')); sep = "\u00a6"; }
        return b.toString();
    }

    static Method getter(Class<?> c, String prop, Class<?> type) {
        for (String n : new String[] {"get" + prop, "is" + prop})
            try { Method g = c.getMethod(n); if (g.getReturnType() == type) return g; } catch (NoSuchMethodException ignored) { }
        return null;
    }

    static final ThreadLocal<String> HOW = new ThreadLocal<String>();
    static final Comparator<Object> BY_SIGNATURE = new Comparator<Object>() {
        public int compare(Object a, Object b) {
            int d = arity(a) - arity(b);
            return d != 0 ? d : a.toString().compareTo(b.toString());
        }
        int arity(Object o) { return o instanceof Method ? ((Method) o).getParameterTypes().length : o instanceof Constructor ? ((Constructor<?>) o).getParameterTypes().length : 0; }
    };

    /** how the reference run built the receiver of the call now running: try that first */
    static Object context;
    static final Map<String, String> HINTS = new HashMap<String, String>();
    static final ThreadLocal<String> WANT = new ThreadLocal<String>();

    static boolean unwanted(int depth, String how) { return depth == 0 && WANT.get() != null && !WANT.get().equals(how); }

    /** ready-made instances for interfaces and abstract classes that no factory of their own can give */
    static Object sample(Class<?> t) throws Exception {
        String n = t.getName();
        if (n.equals("android.content.Context")) return context;
        if (n.equals("android.graphics.drawable.Drawable")) return Class.forName("android.graphics.drawable.ColorDrawable").getConstructor(int.class).newInstance(7);
        if (n.equals("android.graphics.ColorSpace$Rgb")) {
            Class<?> named = Class.forName("android.graphics.ColorSpace$Named");
            return Class.forName("android.graphics.ColorSpace").getMethod("get", named).invoke(null, named.getField("SRGB").get(null));
        }
        if (n.equals("java.util.concurrent.CompletionStage")) return Class.forName("java.util.concurrent.CompletableFuture").getMethod("completedFuture", Object.class).invoke(null, "a");
        if (n.equals("java.time.temporal.Temporal") || n.equals("java.time.temporal.TemporalAccessor"))
            return Class.forName("java.time.LocalDateTime").getMethod("of", int.class, int.class, int.class, int.class, int.class).invoke(null, 2020, 1, 2, 3, 4);
        if (n.equals("java.time.temporal.TemporalField")) return Class.forName("java.time.temporal.ChronoField").getField("DAY_OF_MONTH").get(null);
        if (n.equals("java.time.temporal.TemporalUnit")) return Class.forName("java.time.temporal.ChronoUnit").getField("DAYS").get(null);
        if (n.equals("java.util.Spliterator")) return Collection.class.getMethod("spliterator").invoke(Arrays.asList("b", "a"));
        if (n.equals("java.util.Spliterator$OfInt")) return Arrays.class.getMethod("spliterator", int[].class).invoke(null, new int[] {2, 1});
        if (n.equals("java.util.Spliterator$OfLong")) return Arrays.class.getMethod("spliterator", long[].class).invoke(null, new long[] {2, 1});
        if (n.equals("java.util.Spliterator$OfDouble")) return Arrays.class.getMethod("spliterator", double[].class).invoke(null, new double[] {2, 1});
        if (n.equals("java.util.Base64$Encoder")) return Class.forName("java.util.Base64").getMethod("getEncoder").invoke(null);
        if (n.equals("java.util.Base64$Decoder")) return Class.forName("java.util.Base64").getMethod("getDecoder").invoke(null);
        if (n.equals("java.lang.reflect.Executable")) return String.class.getMethod("indexOf", int.class);
        Object ours = SamplesD.sample(t);
        if (ours != null) return ours;
        Object x = SamplesA.sample(t);
        if (x == null) x = SamplesB.sample(t);
        return x != null ? x : SamplesC.sample(t);
    }

    static Object built(int depth, String how, Object o) { if (depth == 0) HOW.set(how); return o; }

    static String full(Class<?>[] p) {
        StringBuilder b = new StringBuilder("(");
        for (Class<?> c : p) b.append(c.getName()).append(',');
        return b.append(')').toString();
    }

    static String names(Class<?>[] p) {
        StringBuilder b = new StringBuilder("(");
        for (Class<?> c : p) b.append(c.getSimpleName()).append(',');
        return b.append(')').toString();
    }

    static Object[] args(Class<?>[] p, int depth) {
        Object[] a = new Object[p.length];
        for (int i = 0; i < p.length; i++) a[i] = make(p[i], 1, depth + 1);
        return a;
    }

    static Object make(Class<?> t, int v, int depth) {
        boolean one = v == 1;
        if (t == int.class || t == Integer.class) return one ? 7 : 0;
        if (t == long.class || t == Long.class) return one ? 7L : 0L;
        if (t == boolean.class || t == Boolean.class) return one;
        if (t == float.class || t == Float.class) return one ? 1.5f : 0f;
        if (t == double.class || t == Double.class) return one ? 1.5 : 0.0;
        if (t == char.class || t == Character.class) return one ? 'Z' : 'a';
        if (t == byte.class || t == Byte.class) return (byte) (one ? 7 : 0);
        if (t == short.class || t == Short.class) return (short) (one ? 7 : 0);
        if (t == String.class || t == CharSequence.class || t == Object.class || t == Comparable.class) return one ? "Hello World 42" : "";
        if (t == Class.class) return String.class;
        if (t.isArray()) {
            int n = one ? 2 : 0;
            Object a = Array.newInstance(t.getComponentType(), n);
            for (int i = 0; i < n && depth < 2; i++) { Object e = make(t.getComponentType(), v, depth + 1); if (e != null) Array.set(a, i, e); }
            return a;
        }
        if (t.isEnum()) { Object[] e = t.getEnumConstants(); return e.length == 0 ? null : e[v % e.length]; }
        List<String> items = one ? Arrays.asList("b", "a") : new ArrayList<String>();
        if (t == List.class || t == Collection.class || t == Iterable.class) return new ArrayList<String>(items);
        if (t == Set.class) return new HashSet<String>(items);
        if (t == Map.class) { Map<String, String> m = new HashMap<String, String>(); if (one) m.put("k", "v"); return m; }
        try {
            Object ready = sample(t);
            if (ready != null) return built(depth, "sample", ready);
            String n = t.getName();
            if (n.equals("android.net.Uri")) return t.getMethod("parse", String.class).invoke(null, "content://auth/dir/1?q=x#frag");
            if (n.equals("android.graphics.Rect")) return t.getConstructor(int.class, int.class, int.class, int.class).newInstance(1, 2, 30, 40);
            if (n.equals("java.nio.charset.Charset")) return java.nio.charset.Charset.forName("UTF-8");
            if (depth > 2 || n.endsWith("FileDescriptor")) return null;   // factories would make pipes or adopt random fds, then block on them
            if (!t.isInterface() && !Modifier.isAbstract(t.getModifiers())) {
                Constructor<?>[] cs = t.getConstructors();
                Arrays.sort(cs, BY_SIGNATURE);
                for (Constructor<?> k : cs) {
                    Class<?>[] p = k.getParameterTypes();
                    if (p.length > 4 || unwanted(depth, "ctor" + names(p))) continue;
                    try { return built(depth, "ctor" + names(p), k.newInstance(args(p, depth))); } catch (Throwable ignored) { }
                }
            }
            Method[] ms = t.getMethods();
            Arrays.sort(ms, BY_SIGNATURE);
            for (Method s : ms) {   // static factory: obtain(), getInstance(), valueOf(x), ...
                Class<?>[] p = s.getParameterTypes();
                if (!Modifier.isStatic(s.getModifiers()) || s.getName().equals("now") || p.length > 3 || !t.isAssignableFrom(s.getReturnType()) || unwanted(depth, s.getName() + names(p))) continue;
                try { Object o = s.invoke(null, args(p, depth)); if (o != null) return built(depth, s.getName() + names(p), o); } catch (Throwable ignored) { }
            }
            Field[] fs = t.getFields();
            Arrays.sort(fs, BY_SIGNATURE);
            for (Field f : fs)   // a public constant of its own type
                if (Modifier.isStatic(f.getModifiers()) && t.isAssignableFrom(f.getType()) && !unwanted(depth, "field " + f.getName()))
                    try { Object o = f.get(null); if (o != null) return built(depth, "field " + f.getName(), o); } catch (Throwable ignored) { }
            Class<?> b = find(t.getName().replace('$', '.') + ".Builder");
            if (b != null) {
                Object builder = make(b, 1, depth + 1);
                if (builder != null) try { return built(depth, "Builder", b.getMethod("build").invoke(builder)); } catch (Throwable ignored) { }
            }
            // last resort, after every real way: a recording stand-in for callbacks
            if (t.isInterface() && CALLBACK.matcher(n).find()) return built(depth, "stub", SamplesB.stub(t));
        } catch (Throwable ignored) { }
        return null;
    }

    static final Pattern CALLBACK = Pattern.compile("^java\\.util\\.function\\.|(Listener|Callback|Watcher)$|^java\\.lang\\.Runnable$"
            + "|^java\\.util\\.(Comparator|Observer|concurrent\\.(Callable|Executor))$|^android\\.util\\.Printer$");

    static String show(Object o, int depth) {
        if (o == null) return "null";
        if (o instanceof String || o instanceof Character) return '"' + clean(o.toString()) + '"';
        if (o instanceof Long && (Long) o > 1700000000000L && (Long) o < 2200000000000L) return "<now>";   // wall clock
        if (o instanceof Number || o instanceof Boolean) return o.toString();
        if (o instanceof Enum) return ((Enum<?>) o).name();
        if (o instanceof Class) return ((Class<?>) o).getName();
        if (o.getClass().getName().contains("Lambda")) return "<lambda>";   // synthetic class names differ between compilers
        if (depth > 2) return "..";
        List<String> parts = new ArrayList<String>();
        if (o.getClass().isArray()) {
            for (int i = 0; i < Array.getLength(o) && i < 20; i++) parts.add(show(Array.get(o, i), depth + 1));
            return Array.getLength(o) + ":" + parts;
        }
        if (o instanceof Map) {
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) parts.add(show(e.getKey(), depth + 1) + "=" + show(e.getValue(), depth + 1));
            Collections.sort(parts);
            return clean(parts.toString());
        }
        if (o instanceof Collection) {
            for (Object e : (Collection<?>) o) parts.add(show(e, depth + 1));
            if (o instanceof Set) Collections.sort(parts);
            return clean(parts.toString());
        }
        try {
            if (o.getClass().getMethod("toString").getDeclaringClass() == Object.class) return "<" + o.getClass().getSimpleName() + ">";
            return clean(o.toString());
        } catch (Throwable e) { return "<toString!" + e.getClass().getSimpleName() + ">"; }
    }

    static String clean(String s) {
        s = HASH.matcher(s).replaceAll("@#").replace('\n', ' ').replace('\t', ' ').replace('\r', ' ');
        return s.length() > 200 ? s.substring(0, 200) : s;
    }
}
