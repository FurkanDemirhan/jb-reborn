import java.io.File;
import java.lang.reflect.*;
import java.nio.ByteBuffer;
import java.util.*;

/**
 * Ready-made instances for the probe (graphics, media, view, text, accessibility classes). Everything by reflection: the probe is compiled
 * against the JDK only. sample() returns null for a class it does not know; prepare() sets the
 * setters a Builder needs before build() works. Written by hand per class, from the Android 10 sources.
 */
final class SamplesA {
    private SamplesA() { }

    /** a 1x1 RGBA PNG */
    static final String PNG_1X1 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==";

    static Object sample(Class<?> t) throws Exception {
        switch (t.getName()) {
            case "android.graphics.ImageDecoder":   // the decoder is closed again once decodeBitmap returns
                return decodeHeader(png())[0];
            case "android.graphics.ImageDecoder$ImageInfo":
                return decodeHeader(png())[1];
            case "android.graphics.ImageDecoder$DecodeException":
                return decodeFailure(new byte[] {1, 2, 3, 4, 5, 6, 7, 8});
            case "android.text.StaticLayout$Builder": {
                Class<?> paint = cls("android.text.TextPaint");
                return cls("android.text.StaticLayout$Builder")
                        .getMethod("obtain", CharSequence.class, int.class, int.class, paint, int.class)
                        .invoke(null, "Hello World 42", 0, 14, paint.getConstructor().newInstance(), 100);
            }
            case "android.graphics.drawable.DrawableWrapper": {   // abstract: a concrete wrapper stands in
                Class<?> d = cls("android.graphics.drawable.Drawable");
                return cls("android.graphics.drawable.InsetDrawable").getConstructor(d, int.class)
                        .newInstance(Probe.make(d, 1, 1), 3);
            }
            case "android.graphics.fonts.Font$Builder":
                return firstTtfBuilder();
            case "android.graphics.fonts.Font":
                return buildOf(firstTtfBuilder());
            case "android.graphics.fonts.FontVariationAxis":
                return cls("android.graphics.fonts.FontVariationAxis").getConstructor(String.class, float.class)
                        .newInstance("wght", 400f);
            case "android.graphics.NinePatch": {
                Class<?> bitmap = cls("android.graphics.Bitmap");
                Class<?> config = cls("android.graphics.Bitmap$Config");
                Object bmp = bitmap.getMethod("createBitmap", int.class, int.class, config)
                        .invoke(null, 4, 4, config.getField("ARGB_8888").get(null));
                byte[] chunk = new byte[32];   // 9-patch header: wasDeserialized=1, no stretch or padding regions
                chunk[0] = 1;
                return cls("android.graphics.NinePatch").getConstructor(bitmap, byte[].class, String.class)
                        .newInstance(bmp, chunk, "probe");
            }
            case "android.graphics.ColorSpace$Connector": {
                Class<?> cs = cls("android.graphics.ColorSpace");
                Class<?> named = cls("android.graphics.ColorSpace$Named");
                Method get = cs.getMethod("get", named);
                Object src = get.invoke(null, named.getField("SRGB").get(null));
                Object dst = get.invoke(null, named.getField("LINEAR_SRGB").get(null));
                return cs.getMethod("connect", cs, cs).invoke(null, src, dst);
            }
            case "android.graphics.pdf.PdfDocument$PageInfo":
                return pageInfo();
            case "android.graphics.pdf.PdfDocument$Page": {
                Class<?> doc = cls("android.graphics.pdf.PdfDocument");
                return doc.getMethod("startPage", cls("android.graphics.pdf.PdfDocument$PageInfo"))
                        .invoke(doc.getConstructor().newInstance(), pageInfo());
            }
            case "android.media.AudioFocusRequest$Builder":
                return focusBuilder();
            case "android.media.AudioFocusRequest":
                return buildOf(focusBuilder());
            case "android.media.MediaCodecInfo": {   // a codec the device lists
                Class<?> list = cls("android.media.MediaCodecList");
                Object l = list.getConstructor(int.class).newInstance(list.getField("REGULAR_CODECS").getInt(null));
                return ((Object[]) list.getMethod("getCodecInfos").invoke(l))[0];
            }
            case "android.media.MediaRouter$RouteInfo": {
                if (Probe.context == null) return null;
                Class<?> ctx = cls("android.content.Context");
                Object router = ctx.getMethod("getSystemService", String.class)
                        .invoke(Probe.context, ctx.getField("MEDIA_ROUTER_SERVICE").get(null));
                return cls("android.media.MediaRouter").getMethod("getDefaultRoute").invoke(router);
            }
            case "android.view.accessibility.AccessibilityNodeInfo$CollectionItemInfo":
                return cls("android.view.accessibility.AccessibilityNodeInfo$CollectionItemInfo")
                        .getMethod("obtain", int.class, int.class, int.class, int.class, boolean.class, boolean.class)
                        .invoke(null, 1, 1, 2, 1, false, true);
            case "android.view.accessibility.AccessibilityNodeInfo$RangeInfo":
                return cls("android.view.accessibility.AccessibilityNodeInfo$RangeInfo")
                        .getMethod("obtain", int.class, float.class, float.class, float.class)
                        .invoke(null, 1, 0f, 10f, 5f);
            case "android.accessibilityservice.GestureDescription$StrokeDescription":
                return stroke();
            case "android.accessibilityservice.GestureDescription":
                return buildOf(gestureBuilder());
            case "android.view.InputDevice$MotionRange":
                return motionRange();
            case "android.view.ViewStructure$HtmlInfo$Builder":
                return htmlBuilder();
            case "android.view.ViewStructure$HtmlInfo":
                return buildOf(htmlBuilder());
            default:
                return null;
        }
    }

    /** a builder that build() refuses until its required fields are set: set them (same call on both systems) */
    static void prepare(Object builder) throws Exception {
        switch (builder.getClass().getName()) {
            case "android.graphics.text.MeasuredText$Builder": {
                // the probe makes this builder from a char[] of length 2 (Probe.make, v=1): one style run covers all of it
                int n = ((char[]) Probe.make(char[].class, 1, 1)).length;
                Class<?> paint = cls("android.graphics.Paint");
                builder.getClass().getMethod("appendStyleRun", paint, int.class, boolean.class)
                        .invoke(builder, paint.getConstructor().newInstance(), n, false);
                return;
            }
            case "android.graphics.Typeface$Builder":   // no usable font file: build() then returns this fallback
                builder.getClass().getMethod("setFallback", String.class).invoke(builder, "sans-serif");
                return;
            case "android.media.AudioTrack$Builder":
                builder.getClass().getMethod("setAudioFormat", cls("android.media.AudioFormat"))
                        .invoke(builder, pcmFormat("CHANNEL_OUT_STEREO"));
                builder.getClass().getMethod("setBufferSizeInBytes", int.class).invoke(builder, 4096);
                return;
            case "android.media.AudioRecord$Builder":
                builder.getClass().getMethod("setAudioSource", int.class)
                        .invoke(builder, cls("android.media.MediaRecorder$AudioSource").getField("MIC").getInt(null));
                builder.getClass().getMethod("setAudioFormat", cls("android.media.AudioFormat"))
                        .invoke(builder, pcmFormat("CHANNEL_IN_MONO"));
                builder.getClass().getMethod("setBufferSizeInBytes", int.class).invoke(builder, 4096);
                return;
            case "android.media.SoundPool$Builder":
                builder.getClass().getMethod("setMaxStreams", int.class).invoke(builder, 4);
                builder.getClass().getMethod("setAudioAttributes", cls("android.media.AudioAttributes"))
                        .invoke(builder, usageMedia());
                return;
            default:
                return;
        }
    }

    static Class<?> cls(String name) throws ClassNotFoundException {
        return Class.forName(name);
    }

    static Object buildOf(Object builder) throws Exception {
        return builder.getClass().getMethod("build").invoke(builder);
    }

    static byte[] png() throws Exception {
        return (byte[]) cls("android.util.Base64").getMethod("decode", String.class, int.class).invoke(null, PNG_1X1, 0);
    }

    /** decodes the bytes; the header listener hands back the decoder and the ImageInfo it is given */
    static Object[] decodeHeader(byte[] bytes) throws Exception {
        final Object[] got = new Object[2];
        Class<?> dec = cls("android.graphics.ImageDecoder");
        Class<?> source = cls("android.graphics.ImageDecoder$Source");
        Class<?> listener = cls("android.graphics.ImageDecoder$OnHeaderDecodedListener");
        Object src = dec.getMethod("createSource", ByteBuffer.class).invoke(null, ByteBuffer.wrap(bytes));
        Object l = Proxy.newProxyInstance(SamplesA.class.getClassLoader(), new Class<?>[] {listener}, new InvocationHandler() {
            public Object invoke(Object proxy, Method m, Object[] args) {
                if (m.getName().equals("onHeaderDecoded")) { got[0] = args[0]; got[1] = args[1]; }
                return null;
            }
        });
        dec.getMethod("decodeBitmap", source, listener).invoke(null, src, l);
        return got;
    }

    /** the DecodeException that decoding undecodable bytes throws */
    static Object decodeFailure(byte[] bytes) throws Exception {
        Class<?> de = cls("android.graphics.ImageDecoder$DecodeException");
        try {
            decodeHeader(bytes);
        } catch (InvocationTargetException e) {
            if (de.isInstance(e.getCause())) return e.getCause();
            throw e;
        }
        return null;
    }

    /** Font.Builder on the first .ttf in /system/fonts (read only) */
    static Object firstTtfBuilder() throws Exception {
        File[] fonts = new File("/system/fonts").listFiles();
        Arrays.sort(fonts);
        for (File f : fonts) {
            if (f.getName().endsWith(".ttf")) return cls("android.graphics.fonts.Font$Builder").getConstructor(File.class).newInstance(f);
        }
        return null;
    }

    static Object pageInfo() throws Exception {
        Class<?> b = cls("android.graphics.pdf.PdfDocument$PageInfo$Builder");
        return buildOf(b.getConstructor(int.class, int.class, int.class).newInstance(200, 300, 0));
    }

    /** a focus request builder with a listener set: delayed focus and pause-on-duck need one to build */
    static Object focusBuilder() throws Exception {
        Class<?> b = cls("android.media.AudioFocusRequest$Builder");
        Class<?> l = cls("android.media.AudioManager$OnAudioFocusChangeListener");
        int gain = cls("android.media.AudioManager").getField("AUDIOFOCUS_GAIN").getInt(null);
        Object listener = Proxy.newProxyInstance(SamplesA.class.getClassLoader(), new Class<?>[] {l}, NOOP);
        Object builder = b.getConstructor(int.class).newInstance(gain);
        return b.getMethod("setOnAudioFocusChangeListener", l).invoke(builder, listener);
    }

    static final InvocationHandler NOOP = new InvocationHandler() {
        public Object invoke(Object proxy, Method m, Object[] args) {
            if (m.getName().equals("toString")) return "probe listener";
            if (m.getName().equals("hashCode")) return 0;
            if (m.getName().equals("equals")) return proxy == args[0];
            return null;
        }
    };

    static Object stroke() throws Exception {
        Class<?> path = cls("android.graphics.Path");
        Object p = path.getConstructor().newInstance();
        path.getMethod("moveTo", float.class, float.class).invoke(p, 10f, 10f);
        path.getMethod("lineTo", float.class, float.class).invoke(p, 20f, 20f);
        return cls("android.accessibilityservice.GestureDescription$StrokeDescription")
                .getConstructor(path, long.class, long.class).newInstance(p, 0L, 100L);
    }

    static Object gestureBuilder() throws Exception {
        Class<?> b = cls("android.accessibilityservice.GestureDescription$Builder");
        Object builder = b.getConstructor().newInstance();
        return b.getMethod("addStroke", cls("android.accessibilityservice.GestureDescription$StrokeDescription"))
                .invoke(builder, stroke());
    }

    /** the first motion range of the first input device that has one */
    static Object motionRange() throws Exception {
        Class<?> dev = cls("android.view.InputDevice");
        for (int id : (int[]) dev.getMethod("getDeviceIds").invoke(null)) {
            Object d = dev.getMethod("getDevice", int.class).invoke(null, id);
            if (d == null) continue;
            List<?> ranges = (List<?>) dev.getMethod("getMotionRanges").invoke(d);
            if (!ranges.isEmpty()) return ranges.get(0);
        }
        return null;
    }

    static Object htmlBuilder() throws Exception {
        return cls("android.view.ViewStructure$HtmlInfo$Builder").getConstructor(String.class).newInstance("div");
    }

    /** a PCM format with 44.1 kHz and 16-bit samples; the channel constant is an AudioFormat field name */
    static Object pcmFormat(String channel) throws Exception {
        Class<?> af = cls("android.media.AudioFormat");
        Class<?> b = cls("android.media.AudioFormat$Builder");
        Object fb = b.getConstructor().newInstance();
        b.getMethod("setSampleRate", int.class).invoke(fb, 44100);
        b.getMethod("setChannelMask", int.class).invoke(fb, af.getField(channel).getInt(null));
        b.getMethod("setEncoding", int.class).invoke(fb, af.getField("ENCODING_PCM_16BIT").getInt(null));
        return buildOf(fb);
    }

    static Object usageMedia() throws Exception {
        Class<?> ab = cls("android.media.AudioAttributes$Builder");
        Object b = ab.getConstructor().newInstance();
        ab.getMethod("setUsage", int.class).invoke(b, cls("android.media.AudioAttributes").getField("USAGE_MEDIA").getInt(null));
        return buildOf(b);
    }
}
