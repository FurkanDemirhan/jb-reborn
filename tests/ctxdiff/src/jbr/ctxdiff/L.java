package jbr.ctxdiff;

import java.io.PrintWriter;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** result writer: area \t call \t result. "B" line = call started (a missing result after it = crash or hang). */
final class L {
    interface C { Object get() throws Throwable; }
    interface V { void run() throws Throwable; }

    static PrintWriter out;
    static String area = "?";
    static final List<String[]> subst = new ArrayList<String[]>();   // {device specific text, token}, longest first
    static android.os.Handler main;

    static synchronized void raw(String s) { out.println(s); out.flush(); android.util.Log.i("CTXDIFF", s); }
    static void res(String call, String r) { raw(area + "\t" + call + "\t" + r); }
    static void t(String call, C c) {
        raw("B\t" + area + "\t" + call);
        String r;
        try { r = norm(s(c.get(), 0)); } catch (Throwable e) { r = "!" + e.getClass().getSimpleName(); }
        res(call, r);
    }
    static void v(String call, final V v) { t(call, new C() { public Object get() throws Throwable { v.run(); return "ok"; } }); }

    /** same, on the main thread */
    static void m(String call, final C c) { t(call, new C() { public Object get() throws Throwable { return onMain(c); } }); }
    static Object onMain(final C c) throws Throwable {
        final Object[] r = new Object[2];
        final CountDownLatch l = new CountDownLatch(1);
        main.post(new Runnable() { public void run() {
            try { r[0] = c.get(); } catch (Throwable e) { r[1] = e; }
            l.countDown();
        } });
        if (!l.await(15, TimeUnit.SECONDS)) return "TIMEOUT";
        if (r[1] != null) throw (Throwable) r[1];
        return r[0];
    }

    static String norm(String s) {
        for (String[] p : subst) s = s.replace(p[0], p[1]);
        s = s.replaceAll("@[0-9a-f]{4,}", "@x").replace("\t", " ").replace("\r", "").replace("\n", "\\n");
        return s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }

    static String s(Object o, int depth) {
        if (o == null) return "null";
        if (o instanceof CharSequence || o instanceof Number || o instanceof Boolean || o instanceof Character || o instanceof Enum) return o.toString();
        if (o instanceof Class) return ((Class<?>) o).getName();
        if (depth > 3) return "..";
        StringBuilder b = new StringBuilder();
        if (o.getClass().isArray()) {
            int n = Array.getLength(o);
            for (int i = 0; i < n && i < 40; i++) b.append(i > 0 ? "," : "").append(s(Array.get(o, i), depth + 1));
            return "[" + b + "]";
        }
        if (o instanceof Collection) {
            for (Object e : (Collection<?>) o) b.append(b.length() > 0 ? "," : "").append(s(e, depth + 1));
            return "[" + b + "]";
        }
        if (o instanceof Map) {
            List<String> l = new ArrayList<String>();
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) l.add(s(e.getKey(), depth + 1) + "=" + s(e.getValue(), depth + 1));
            Collections.sort(l);
            return "{" + l + "}";
        }
        if (o instanceof android.os.BaseBundle) {
            android.os.BaseBundle bb = (android.os.BaseBundle) o;
            List<String> l = new ArrayList<String>();
            for (String k : bb.keySet()) l.add(k + "=" + s(bb.get(k), depth + 1));
            Collections.sort(l);
            return "B" + l;
        }
        if (o instanceof android.content.ComponentName) return ((android.content.ComponentName) o).flattenToShortString();
        String str = o.toString();
        // default Object.toString: only the class tells something
        if (str.startsWith(o.getClass().getName() + "@")) return "<" + o.getClass().getSimpleName() + ">";
        return str;
    }

    static String cls(Object o) { return o == null ? "null" : o.getClass().getName(); }
}
