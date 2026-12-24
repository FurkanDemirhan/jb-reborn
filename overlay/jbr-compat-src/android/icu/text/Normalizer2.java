/* jbr [compat API 24], hand-written: NFC/NFD/NFKC/NFKD over java.text.Normalizer, the rest over ICU4C unorm2. */
package android.icu.text;

import java.text.Normalizer.Form;

public class Normalizer2 {
    public enum Mode { COMPOSE, DECOMPOSE, FCD, COMPOSE_CONTIGUOUS }

    private static final Normalizer2 NFC = new Normalizer2(Form.NFC), NFD = new Normalizer2(Form.NFD),
            NFKC = new Normalizer2(Form.NFKC), NFKD = new Normalizer2(Form.NFKD);
    private final Form mForm;          // null for the instances only ICU4C has
    private final String mName;
    private final Mode mMode;
    private long mHandle;
    private Normalizer2(Form form) {
        mForm = form;
        mName = form == Form.NFC || form == Form.NFD ? "nfc" : "nfkc";
        mMode = form == Form.NFC || form == Form.NFKC ? Mode.COMPOSE : Mode.DECOMPOSE;
    }
    private Normalizer2(String name, Mode mode) {
        mForm = null;
        mName = name;
        mMode = mode;
        handle();    // fails here, as getInstance() does, if the data is missing
    }
    private synchronized long handle() {
        if (mHandle == 0) mHandle = android.icu.impl.IcuNative.normalizer(mName, mMode.ordinal());
        return mHandle;
    }

    /** ICU4C can only load data it was built with, so a custom data stream is rejected. */
    public static Normalizer2 getInstance(java.io.InputStream data, String name, Mode mode) {
        if (data != null) throw new UnsupportedOperationException("Custom normalization data is not supported");
        return new Normalizer2(name, mode);
    }
    public static Normalizer2 getNFKCCasefoldInstance() { return new Normalizer2("nfkc_cf", Mode.COMPOSE); }

    public int getCombiningClass(int c) { return android.icu.impl.IcuNative.combiningClass(c); }
    public boolean hasBoundaryBefore(int c) { return android.icu.impl.IcuNative.hasBoundaryBefore(handle(), c); }
    public boolean hasBoundaryAfter(int c) { return android.icu.impl.IcuNative.hasBoundaryAfter(handle(), c); }
    public boolean isInert(int c) { return android.icu.impl.IcuNative.isInert(handle(), c); }
    public int spanQuickCheckYes(CharSequence s) { return android.icu.impl.IcuNative.spanQuickCheckYes(handle(), s.toString()); }

    public static Normalizer2 getNFCInstance() { return NFC; }
    public static Normalizer2 getNFDInstance() { return NFD; }
    public static Normalizer2 getNFKCInstance() { return NFKC; }
    public static Normalizer2 getNFKDInstance() { return NFKD; }

    public String normalize(CharSequence src) {
        return mForm != null ? java.text.Normalizer.normalize(src, mForm)
                : android.icu.impl.IcuNative.normalize(handle(), src.toString());
    }
    public StringBuilder normalize(CharSequence src, StringBuilder dest) {
        if (dest == src) throw new IllegalArgumentException();
        dest.setLength(0);
        return dest.append(normalize(src));
    }
    public Appendable normalize(CharSequence src, Appendable dest) {
        try {
            return dest.append(normalize(src));
        } catch (java.io.IOException e) {
            throw new android.icu.util.ICUUncheckedIOException(e);
        }
    }
    public StringBuilder normalizeSecondAndAppend(StringBuilder first, CharSequence second) {
        if (first == second) throw new IllegalArgumentException();
        String joined = normalize(first + second.toString());
        first.setLength(0);
        return first.append(joined);
    }
    public StringBuilder append(StringBuilder first, CharSequence second) { return normalizeSecondAndAppend(first, second); }
    public boolean isNormalized(CharSequence s) {
        return mForm != null ? java.text.Normalizer.isNormalized(s, mForm) : normalize(s).equals(s.toString());
    }
    public Normalizer.QuickCheckResult quickCheck(CharSequence s) { return isNormalized(s) ? Normalizer.YES : Normalizer.NO; }

    /** The mapping of one code point, or null when it has none. */
    public String getDecomposition(int c) {
        if (mForm == null) return android.icu.impl.IcuNative.decomposition(handle(), c);
        String s = new String(Character.toChars(c));
        String d = java.text.Normalizer.normalize(s, mForm == Form.NFC ? Form.NFD : mForm == Form.NFKC ? Form.NFKD : mForm);
        return d.equals(s) ? null : d;
    }
    /** The primary composite of a and b, or -1. */
    public int composePair(int a, int b) {
        if (mForm == null && mMode != Mode.COMPOSE && mMode != Mode.COMPOSE_CONTIGUOUS) return -1;
        String s = java.text.Normalizer.normalize(new StringBuilder().appendCodePoint(a).appendCodePoint(b), "nfc".equals(mName) ? Form.NFC : Form.NFKC);
        return s.codePointCount(0, s.length()) == 1 ? s.codePointAt(0) : -1;
    }
}
