import java.io.*;
import java.lang.reflect.*;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.text.StringCharacterIterator;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.*;

/** Ready-made instances for the interfaces and abstract classes that block the most members. All in-memory: no file, device,
 *  service or thread is opened here. Only types Probe.make() cannot build by itself belong here, or old hints stop matching. */
final class SamplesC {
    private SamplesC() { }

    static final class Task extends RecursiveTask<String> { protected String compute() { return "r"; } }
    static final class Action extends RecursiveAction { protected void compute() { } }
    static final class Completer extends CountedCompleter<String> {
        public void compute() { tryComplete(); }
        public String getRawResult() { return "r"; }
    }
    /** tryAcquire() is not overridden: acquire calls throw instead of blocking */
    static final class Sync extends AbstractQueuedSynchronizer { }
    static final class LongSync extends AbstractQueuedLongSynchronizer { }

    static Object sample(Class<?> t) throws Exception {
        switch (t.getName()) {
            // these three replace a constructor that reads the clock or a random seed: the two systems could never agree
            case "java.util.Date": return new Date(1500000000000L);
            case "java.util.Calendar":
            case "java.util.GregorianCalendar": { GregorianCalendar c = new GregorianCalendar(); c.setTimeInMillis(1500000000000L); return c; }
            case "java.util.Random": return new Random(42);
            case "java.util.SplittableRandom": return new SplittableRandom(42);
            case "java.lang.reflect.Field": return SamplesB.FieldHolder.class.getField("i");
            case "java.lang.reflect.Method": return String.class.getMethod("indexOf", int.class);
            case "java.lang.reflect.Constructor": return String.class.getConstructor(String.class);
            case "java.util.concurrent.ThreadPoolExecutor":
                return new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>());
            case "java.util.concurrent.ForkJoinTask":
            case "java.util.concurrent.RecursiveTask": { Task k = new Task(); k.invoke(); return k; }   // done, so get() cannot block
            case "java.util.concurrent.RecursiveAction": { Action k = new Action(); k.invoke(); return k; }
            case "java.util.concurrent.CountedCompleter": { Completer k = new Completer(); k.invoke(); return k; }
            case "java.util.concurrent.locks.AbstractOwnableSynchronizer":
            case "java.util.concurrent.locks.AbstractQueuedSynchronizer": return new Sync();
            case "java.util.concurrent.locks.AbstractQueuedLongSynchronizer": return new LongSync();
            case "java.util.SortedMap":
            case "java.util.NavigableMap": return new TreeMap<String, String>(map());
            case "java.util.concurrent.ConcurrentMap": return new ConcurrentHashMap<String, String>(map());
            case "java.util.concurrent.ConcurrentNavigableMap": return new ConcurrentSkipListMap<String, String>(map());
            case "java.util.AbstractMap": return new HashMap<String, String>(map());
            case "java.util.Map$Entry": return new AbstractMap.SimpleEntry<String, String>("a", "1");
            case "java.util.Dictionary": return new Hashtable<String, String>(map());
            case "java.util.SortedSet":
            case "java.util.NavigableSet": return new TreeSet<String>(items());
            case "java.util.Queue":
            case "java.util.Deque": return new ArrayDeque<String>(items());
            case "java.util.AbstractList":
            case "java.util.AbstractCollection": return new ArrayList<String>(items());
            case "java.util.Iterator":
            case "java.util.ListIterator": return new ArrayList<String>(items()).listIterator();
            case "java.nio.Buffer": return ByteBuffer.allocate(8);
            case "java.nio.charset.CharsetDecoder": return Charset.forName("UTF-8").newDecoder();
            case "java.nio.charset.CharsetEncoder": return Charset.forName("UTF-8").newEncoder();
            case "java.text.CharacterIterator": return new StringCharacterIterator("Hello World 42");
            case "java.io.Reader": return new StringReader("[\"a\",1]");
            case "java.io.Writer": return new StringWriter();
            case "java.io.InputStream": return new ByteArrayInputStream(new byte[] {1, 2, 3});
            case "java.io.OutputStream": return new ByteArrayOutputStream();

            case "android.util.JsonReader": return cls("android.util.JsonReader").getConstructor(Reader.class).newInstance(new StringReader("[\"a\",1]"));
            case "android.util.JsonWriter": return cls("android.util.JsonWriter").getConstructor(Writer.class).newInstance(new StringWriter());
            case "android.util.AttributeSet": {
                Class<?> pull = cls("org.xmlpull.v1.XmlPullParser");
                Object x = cls("android.util.Xml").getMethod("newPullParser").invoke(null);
                pull.getMethod("setInput", Reader.class).invoke(x, new StringReader("<a id=\"@+id/x\" class=\"c\" style=\"s\" n=\"7\" b=\"true\"/>"));
                pull.getMethod("next").invoke(x);
                return cls("android.util.Xml").getMethod("asAttributeSet", pull).invoke(null, x);
            }
            case "android.os.BaseBundle": {
                Object b = cls("android.os.Bundle").getConstructor().newInstance();
                Method put = b.getClass().getMethod("putString", String.class, String.class);
                put.invoke(b, "Hello World 42", "v");
                put.invoke(b, "", "e");
                return b;
            }
            case "android.text.Spanned":
            case "android.text.Spannable":
            case "android.text.Editable":
                return cls("android.text.SpannableStringBuilder").getConstructor(CharSequence.class).newInstance("Hello World 42");
            case "android.text.Layout": return buildOf(SamplesA.sample(cls("android.text.StaticLayout$Builder")));
            case "android.text.BoringLayout": {
                Class<?> paint = cls("android.text.TextPaint"), align = cls("android.text.Layout$Alignment"), m = cls("android.text.BoringLayout$Metrics");
                Object p = paint.getConstructor().newInstance();
                Object metrics = cls("android.text.BoringLayout").getMethod("isBoring", CharSequence.class, paint).invoke(null, "Hello World 42", p);
                return cls("android.text.BoringLayout").getMethod("make", CharSequence.class, paint, int.class, align, float.class, float.class, m, boolean.class)
                        .invoke(null, "Hello World 42", p, 1000, align.getField("ALIGN_NORMAL").get(null), 1f, 0f, metrics, false);
            }
            case "android.text.method.MovementMethod": return cls("android.text.method.ArrowKeyMovementMethod").getMethod("getInstance").invoke(null);
            case "android.graphics.drawable.shapes.Shape": return cls("android.graphics.drawable.shapes.RectShape").getConstructor().newInstance();
            case "android.graphics.drawable.DrawableContainer$DrawableContainerState": {
                Class<?> d = cls("android.graphics.drawable.Drawable");
                Object list = cls("android.graphics.drawable.LevelListDrawable").getConstructor().newInstance();
                list.getClass().getMethod("addLevel", int.class, int.class, d).invoke(list, 0, 1, Probe.make(d, 1, 1));
                return list.getClass().getMethod("getConstantState").invoke(list);
            }
            case "android.app.Notification$Style": return cls("android.app.Notification$BigTextStyle").getConstructor().newInstance();
            case "android.content.ContentProviderOperation$Builder":
                return cls("android.content.ContentProviderOperation").getMethod("newInsert", cls("android.net.Uri"))
                        .invoke(null, Probe.make(cls("android.net.Uri"), 1, 1));
            case "android.view.textclassifier.TextClassification$Request$Builder":
            case "android.view.textclassifier.TextSelection$Request$Builder":
                return cls(t.getName()).getConstructor(CharSequence.class, int.class, int.class).newInstance("Hello World 42", 0, 5);
            case "android.view.textclassifier.TextClassification$Request":
            case "android.view.textclassifier.TextSelection$Request":
                return buildOf(sample(cls(t.getName() + "$Builder")));
            case "android.media.audiofx.DynamicsProcessing$Config$Builder": return dynamics();   // a value object: no effect is created
            case "android.media.audiofx.DynamicsProcessing$Config": return buildOf(dynamics());
            default: return null;
        }
    }

    static Object dynamics() throws Exception {
        Class<?> i = int.class, z = boolean.class;
        return cls("android.media.audiofx.DynamicsProcessing$Config$Builder").getConstructor(i, i, z, i, z, i, z, i, z)
                .newInstance(0, 2, true, 2, true, 2, true, 2, true);
    }

    static Map<String, String> map() { Map<String, String> m = new HashMap<String, String>(); m.put("b", "2"); m.put("a", "1"); return m; }
    static List<String> items() { return Arrays.asList("b", "a"); }
    static Class<?> cls(String name) throws ClassNotFoundException { return Class.forName(name); }
    static Object buildOf(Object builder) throws Exception { return builder.getClass().getMethod("build").invoke(builder); }
}
