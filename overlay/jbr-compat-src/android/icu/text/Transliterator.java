/*
 * jbr [compat API 24], hand-written: android.icu Transliterator over libcore.icu.Transliterator (ICU4C).
 * Only what the system ICU can build exists: its data has no translit/ rule files, so rule based IDs such as
 * "Any-Latin" or "Latin-ASCII" are rejected with IllegalArgumentException; the built-in ones (NFC/NFD, case, hex,
 * names, Remove with a UnicodeSet filter) work.
 */
package android.icu.text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class Transliterator {
    public static final int FORWARD = 0, REVERSE = 1;

    private final String mId;
    private final libcore.icu.Transliterator mIcu;    // null for createFromRules
    private long mRules;                              // jbr [compat API 24]: handle of a rule based one

    private Transliterator(String id) {
        mId = id;
        try {
            mIcu = new libcore.icu.Transliterator(id);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Illegal ID " + id);
        }
    }

    public static final Transliterator getInstance(String ID) { return new Transliterator(ID); }
    public static Transliterator getInstance(String ID, int dir) { return new Transliterator(dir == REVERSE ? invert(ID) : ID); }

    /** "A-B;C-D/V" reversed is "D-C/V;B-A". */
    private static String invert(String id) {
        List<String> parts = new ArrayList<String>();
        for (String part : id.split(";")) {
            part = part.trim();
            if (part.length() == 0 || part.startsWith("[")) continue;
            int dash = part.indexOf('-'), slash = part.indexOf('/');
            String variant = slash < 0 ? "" : part.substring(slash);
            String body = slash < 0 ? part : part.substring(0, slash);
            String source = dash < 0 ? "Any" : body.substring(0, dash), target = dash < 0 ? body : body.substring(dash + 1);
            parts.add(0, source.equals("Any") && target.startsWith("NF") ? "Any-" + target.replace('C', 'D') : target + "-" + source + variant);
        }
        StringBuilder sb = new StringBuilder();
        for (String p : parts) sb.append(sb.length() > 0 ? ";" : "").append(p);
        return sb.toString();
    }

    public final String getID() { return mId; }
    public final Transliterator getInverse() { return new Transliterator(invert(mId)); }
    public Transliterator[] getElements() {
        if (mIcu == null) return new Transliterator[] { this };
        List<Transliterator> l = new ArrayList<Transliterator>();
        for (String part : mId.split(";")) if (part.trim().length() > 0) l.add(new Transliterator(part.trim()));
        return l.toArray(new Transliterator[l.size()]);
    }

    public final String transliterate(String text) {
        return mIcu != null ? mIcu.transliterate(text) : android.icu.impl.IcuNative.transApply(mRules, text);
    }
    public final void transliterate(Replaceable text) { transliterate(text, 0, text.length()); }
    public final int transliterate(Replaceable text, int start, int limit) {
        if (start < 0 || limit < start || text.length() < limit) return -1;
        char[] c = new char[limit - start];
        text.getChars(start, limit, c, 0);
        String out = transliterate(new String(c));
        text.replace(start, limit, out);
        return start + out.length();
    }

    public static final Enumeration<String> getAvailableIDs() {
        return Collections.enumeration(java.util.Arrays.asList(libcore.icu.Transliterator.getAvailableIDs()));
    }
    private static String[] split(String id) {
        int slash = id.indexOf('/');
        String variant = slash < 0 ? "" : id.substring(slash + 1);
        String body = slash < 0 ? id : id.substring(0, slash);
        int dash = body.indexOf('-');
        return new String[] { dash < 0 ? "Any" : body.substring(0, dash), dash < 0 ? body : body.substring(dash + 1), variant };
    }
    /** which: 0 sources, 1 targets of a source, 2 variants of a source/target pair. */
    private static Enumeration<String> ids(int which, String source, String target) {
        Set<String> s = new LinkedHashSet<String>();
        for (String id : libcore.icu.Transliterator.getAvailableIDs()) {
            String[] p = split(id);
            if (which == 0 || p[0].equalsIgnoreCase(source) && (which == 1 || p[1].equalsIgnoreCase(target))) s.add(p[which]);
        }
        return Collections.enumeration(s);
    }
    public static final Enumeration<String> getAvailableSources() { return ids(0, null, null); }
    public static final Enumeration<String> getAvailableTargets(String source) { return ids(1, source, null); }
    public static final Enumeration<String> getAvailableVariants(String source, String target) { return ids(2, source, target); }

    // ---- jbr [compat API 24]: rules, filters and positions through the system ICU4C ----
    public static class Position {
        public int contextStart, contextLimit, start, limit;

        public Position() { this(0, 0, 0, 0); }
        public Position(int contextStart, int contextLimit, int start) { this(contextStart, contextLimit, start, contextLimit); }
        public Position(int contextStart, int contextLimit, int start, int limit) {
            this.contextStart = contextStart;
            this.contextLimit = contextLimit;
            this.start = start;
            this.limit = limit;
        }
        public Position(Position pos) { set(pos); }
        public void set(Position pos) {
            contextStart = pos.contextStart;
            contextLimit = pos.contextLimit;
            start = pos.start;
            limit = pos.limit;
        }
        @Override public boolean equals(Object obj) {
            if (!(obj instanceof Position)) return false;
            Position pos = (Position) obj;
            return contextStart == pos.contextStart && contextLimit == pos.contextLimit && start == pos.start && limit == pos.limit;
        }
        @Override public int hashCode() { return java.util.Arrays.hashCode(new int[] { contextStart, contextLimit, start, limit }); }
        @Override public String toString() { return "[cs=" + contextStart + ", s=" + start + ", l=" + limit + ", cl=" + contextLimit + "]"; }
        public final void validate(int length) {
            if (contextStart < 0 || start < contextStart || limit < start || contextLimit < limit || length < contextLimit) {
                throw new IllegalArgumentException("Invalid Position {cs=" + contextStart + ", s=" + start + ", l=" + limit
                        + ", cl=" + contextLimit + "}, len=" + length);
            }
        }
    }

    private Transliterator(String id, long rules) {
        mId = id;
        mIcu = null;
        mRules = rules;
    }

    public static final Transliterator createFromRules(String ID, String rules, int dir) {
        return new Transliterator(ID, android.icu.impl.IcuNative.transOpenRules(ID, rules, dir == REVERSE ? REVERSE : FORWARD));
    }

    @Override protected void finalize() throws Throwable {
        try {
            if (mRules != 0) android.icu.impl.IcuNative.transClose(mRules);
            mRules = 0;
        } finally {
            super.finalize();
        }
    }

    /** The C++ Transliterator, for either kind. */
    private long handle() {
        if (mIcu == null) return mRules;
        try {
            java.lang.reflect.Field f = libcore.icu.Transliterator.class.getDeclaredField("peer");
            f.setAccessible(true);
            return f.getLong(mIcu);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    public void filteredTransliterate(Replaceable text, Position index, boolean incremental) {
        index.validate(text.length());
        char[] chars = new char[text.length()];
        text.getChars(0, chars.length, chars, 0);
        String in = new String(chars);
        int[] p = { index.contextStart, index.contextLimit, index.start, index.limit };
        String out = android.icu.impl.IcuNative.transRange(handle(), in, p, incremental);
        // replace only what changed, so that the text outside keeps its attributes
        int head = 0, tail = 0, max = Math.min(in.length(), out.length());
        while (head < max && in.charAt(head) == out.charAt(head)) head++;
        while (tail < max - head && in.charAt(in.length() - 1 - tail) == out.charAt(out.length() - 1 - tail)) tail++;
        if (head + tail != in.length() || in.length() != out.length()) text.replace(head, in.length() - tail, out.substring(head, out.length() - tail));
        index.contextStart = p[0];
        index.contextLimit = p[1];
        index.start = p[2];
        index.limit = p[3];
    }
    public final void finishTransliteration(Replaceable text, Position index) { filteredTransliterate(text, index, false); }

    public String toRules(boolean escapeUnprintable) { return android.icu.impl.IcuNative.transToRules(handle(), escapeUnprintable); }
    public final UnicodeSet getSourceSet() { return new UnicodeSet(android.icu.impl.IcuNative.transSet(handle(), false)); }
    public UnicodeSet getTargetSet() { return new UnicodeSet(android.icu.impl.IcuNative.transSet(handle(), true)); }
    public final int getMaximumContextLength() { return android.icu.impl.IcuNative.transMaxContext(handle()); }
    public final UnicodeFilter getFilter() {
        String pattern = android.icu.impl.IcuNative.transFilter(handle());
        return pattern == null ? null : new UnicodeSet(pattern);
    }
    /** Only UnicodeSet filters can be handed to ICU4C. */
    public void setFilter(UnicodeFilter filter) {
        if (filter != null && !(filter instanceof UnicodeSet)) throw new UnsupportedOperationException("filter must be a UnicodeSet");
        android.icu.impl.IcuNative.transSetFilter(handle(), filter == null ? null : ((UnicodeSet) filter).toPattern(true));
    }

    public static final String getDisplayName(String ID) { return getDisplayName(ID, java.util.Locale.getDefault()); }
    public static String getDisplayName(String id, java.util.Locale inLocale) {
        return android.icu.impl.IcuNative.transDisplayName(id, inLocale.toString());
    }
    public static String getDisplayName(String id, android.icu.util.ULocale inLocale) {
        return android.icu.impl.IcuNative.transDisplayName(id, inLocale.toString());
    }
}
