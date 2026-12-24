/*
 * jbr [compat API 24], hand-written: ICU MessageFormat syntax over java.text.
 * Supported: {0} / {name} arguments, number/date/time (+ styles/patterns), choice, plural (offset, =N, categories, #),
 * selectordinal, select, nested sub-messages, ICU apostrophe quoting (DOUBLE_OPTIONAL).  parse() follows ICU (no plural/select). Not supported: spellout/ordinal/duration styles.
 */
package android.icu.text;

import android.icu.util.ULocale;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.FieldPosition;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MessageFormat extends UFormat {
    private static final long serialVersionUID = 1L;
    private static final int T_TEXT = 0, T_ARG = 1, T_POUND = 2;

    private static final class Node implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        int kind; String text;                        // TEXT
        String name, type, style;                     // ARG
        List<Node> sub = null;                        // unused placeholder for simple types
        List<String> keys; List<List<Node>> bodies;   // plural/select
        double offset;
        java.text.Format custom; boolean hasCustom;  // setFormat/setFormats, by element
    }

    private String mPattern;
    private PluralRules mRules;                       // PluralFormat's own rules
    private NumberFormat mPoundFormat;                // PluralFormat.setNumberFormat
    private Map<String, java.text.Format> mOverrides;  // setFormatByArgument*
    private List<Node> mNodes;
    private Locale mLocale;
    private boolean mNamed;

    public MessageFormat(String pattern) { this(pattern, Locale.getDefault()); }
    public MessageFormat(String pattern, Locale locale) { mLocale = locale; applyPattern(pattern); }
    public MessageFormat(String pattern, ULocale locale) { this(pattern, locale.toLocale()); }

    public void setLocale(Locale locale) { mLocale = locale; }
    public void setLocale(ULocale locale) { mLocale = locale.toLocale(); }
    public Locale getLocale() { return mLocale; }
    public ULocale getULocale() { return ULocale.forLocale(mLocale); }
    public String toPattern() { return mPattern; }
    public boolean usesNamedArguments() { return mNamed; }

    void jbrSetPluralRules(PluralRules rules) { mRules = rules; }
    void jbrSetPoundFormat(NumberFormat format) { mPoundFormat = format; }

    public java.util.Set<String> getArgumentNames() {
        java.util.Set<String> names = new java.util.LinkedHashSet<String>();
        collect(mNodes, names);
        return names;
    }
    private static void collect(List<Node> nodes, java.util.Set<String> names) {
        for (Node n : nodes) {
            if (n.kind != T_ARG) continue;
            names.add(n.name);
            if (n.bodies != null) for (List<Node> body : n.bodies) collect(body, names);
        }
    }
    public void setFormatByArgumentName(String argumentName, java.text.Format newFormat) {
        if (mOverrides == null) mOverrides = new HashMap<String, java.text.Format>();
        mOverrides.put(argumentName, newFormat);
    }
    public void setFormatByArgumentIndex(int argumentIndex, java.text.Format newFormat) { setFormatByArgumentName(Integer.toString(argumentIndex), newFormat); }
    public void setFormatsByArgumentName(Map<String, java.text.Format> newFormats) {
        for (Map.Entry<String, java.text.Format> e : newFormats.entrySet()) setFormatByArgumentName(e.getKey(), e.getValue());
    }
    public void setFormatsByArgumentIndex(java.text.Format[] newFormats) {
        for (int i = 0; i < newFormats.length; i++) setFormatByArgumentIndex(i, newFormats[i]);
    }
    public java.text.Format getFormatByArgumentName(String argumentName) { return mOverrides == null ? null : mOverrides.get(argumentName); }

    public void applyPattern(String pattern) {
        mPattern = pattern; mNamed = false;
        int[] pos = { 0 };
        mNodes = parse(pattern, pos, false, false);
        if (pos[0] < pattern.length()) throw new IllegalArgumentException("Unmatched '}' in pattern: " + pattern);
    }

    public static String autoQuoteApostrophe(String pattern) {
        StringBuilder sb = new StringBuilder();
        int depth = 0; boolean quoted = false;
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '\'') {
                if (i + 1 < pattern.length() && pattern.charAt(i + 1) == '\'') { sb.append("''"); i++; }
                else if (quoted) { sb.append(c); quoted = false; }
                else if (i + 1 < pattern.length() && (pattern.charAt(i + 1) == '{' || pattern.charAt(i + 1) == '}')) { sb.append(c); quoted = true; }
                else sb.append("''");
            } else { if (!quoted) { if (c == '{') depth++; else if (c == '}') depth--; } sb.append(c); }
        }
        return sb.toString();
    }

    // ---- parser ----
    private List<Node> parse(String p, int[] pos, boolean inSub, boolean inPlural) {
        List<Node> out = new ArrayList<Node>(); StringBuilder text = new StringBuilder();
        while (pos[0] < p.length()) {
            char c = p.charAt(pos[0]);
            if (c == '\'') {
                if (pos[0] + 1 < p.length() && p.charAt(pos[0] + 1) == '\'') { text.append('\''); pos[0] += 2; continue; }
                if (pos[0] + 1 < p.length() && (p.charAt(pos[0] + 1) == '{' || p.charAt(pos[0] + 1) == '}' || (inPlural && p.charAt(pos[0] + 1) == '#'))) {
                    pos[0]++;                                   // quoted run up to the next lone apostrophe
                    while (pos[0] < p.length()) {
                        char q = p.charAt(pos[0]);
                        if (q == '\'') { if (pos[0] + 1 < p.length() && p.charAt(pos[0] + 1) == '\'') { text.append('\''); pos[0] += 2; continue; } pos[0]++; break; }
                        text.append(q); pos[0]++;
                    }
                    continue;
                }
                text.append(c); pos[0]++; continue;
            }
            if (c == '{') {
                flush(out, text);
                pos[0]++; out.add(parseArg(p, pos)); continue;
            }
            if (c == '}') { if (inSub) break; throw new IllegalArgumentException("Unmatched '}' in pattern: " + p); }
            if (c == '#' && inPlural) { flush(out, text); Node n = new Node(); n.kind = T_POUND; out.add(n); pos[0]++; continue; }
            text.append(c); pos[0]++;
        }
        flush(out, text);
        return out;
    }

    private static void flush(List<Node> out, StringBuilder sb) {
        if (sb.length() > 0) { Node n = new Node(); n.kind = T_TEXT; n.text = sb.toString(); out.add(n); sb.setLength(0); }
    }

    private static void skipWs(String p, int[] pos) { while (pos[0] < p.length() && Character.isWhitespace(p.charAt(pos[0]))) pos[0]++; }

    private static String token(String p, int[] pos) {
        skipWs(p, pos); int s = pos[0];
        while (pos[0] < p.length()) { char c = p.charAt(pos[0]); if (c == ',' || c == '}' || c == '{' || Character.isWhitespace(c)) break; pos[0]++; }
        return p.substring(s, pos[0]);
    }

    private Node parseArg(String p, int[] pos) {
        Node n = new Node(); n.kind = T_ARG;
        n.name = token(p, pos);
        if (n.name.length() == 0) throw new IllegalArgumentException("Empty argument in pattern: " + p);
        if (!Character.isDigit(n.name.charAt(0))) mNamed = true;
        skipWs(p, pos);
        if (pos[0] < p.length() && p.charAt(pos[0]) == ',') {
            pos[0]++; n.type = token(p, pos); skipWs(p, pos);
            if (pos[0] < p.length() && p.charAt(pos[0]) == ',') {
                pos[0]++; skipWs(p, pos);
                boolean sel = n.type.equals("plural") || n.type.equals("selectordinal") || n.type.equals("select");
                if (sel) {
                    n.keys = new ArrayList<String>(); n.bodies = new ArrayList<List<Node>>();
                    while (true) {
                        skipWs(p, pos);
                        if (pos[0] >= p.length()) throw new IllegalArgumentException("Unterminated argument in pattern: " + p);
                        if (p.charAt(pos[0]) == '}') break;
                        String key = token(p, pos);
                        if (key.startsWith("offset:")) { n.offset = Double.parseDouble(key.substring(7).trim().length() > 0 ? key.substring(7).trim() : token(p, pos)); continue; }
                        skipWs(p, pos);
                        if (pos[0] >= p.length() || p.charAt(pos[0]) != '{') throw new IllegalArgumentException("Expected '{' after " + key + " in pattern: " + p);
                        pos[0]++;
                        List<Node> body = parse(p, pos, true, n.type.startsWith("plural") || n.type.equals("selectordinal"));
                        if (pos[0] >= p.length()) throw new IllegalArgumentException("Unmatched '{' in pattern: " + p);
                        pos[0]++;
                        n.keys.add(key); n.bodies.add(body);
                    }
                } else {                                         // style or pattern up to the closing brace (braces may nest in patterns)
                    int depth = 0, s = pos[0];
                    while (pos[0] < p.length()) {
                        char c = p.charAt(pos[0]);
                        if (c == '{') depth++; else if (c == '}') { if (depth == 0) break; depth--; }
                        pos[0]++;
                    }
                    n.style = p.substring(s, pos[0]).trim();
                }
            }
        }
        skipWs(p, pos);
        if (pos[0] >= p.length() || p.charAt(pos[0]) != '}') throw new IllegalArgumentException("Unmatched '{' in pattern: " + p);
        pos[0]++;
        return n;
    }

    // ---- formatting ----
    public StringBuffer format(Object[] arguments, StringBuffer result, FieldPosition ignore) {
        if (mNamed) throw new IllegalArgumentException("This method is not available in MessageFormat objects that use named argument.");
        Map<String, Object> m = new HashMap<String, Object>();
        if (arguments != null) for (int i = 0; i < arguments.length; i++) m.put(Integer.toString(i), arguments[i]);
        return render(mNodes, m, null, 0, result);
    }

    public StringBuffer format(Map<String, Object> arguments, StringBuffer result, FieldPosition ignore) {
        return render(mNodes, arguments, null, 0, result);
    }

    @SuppressWarnings("unchecked")
    @Override
    public final StringBuffer format(Object arguments, StringBuffer result, FieldPosition pos) {
        if (arguments instanceof Map) return format((Map<String, Object>) arguments, result, pos);
        if (arguments instanceof Object[]) return format((Object[]) arguments, result, pos);
        return format(new Object[] { arguments }, result, pos);
    }

    public static String format(String pattern, Object... arguments) {
        return new MessageFormat(pattern).format(arguments, new StringBuffer(), null).toString();
    }

    public static String format(String pattern, Map<String, Object> arguments) {
        return new MessageFormat(pattern).format(arguments, new StringBuffer(), null).toString();
    }

    private StringBuffer render(List<Node> nodes, Map<String, Object> args, Number pound, double offset, StringBuffer out) {
        for (Node n : nodes) {
            if (n.kind == T_TEXT) out.append(n.text);
            else if (n.kind == T_POUND) out.append(pound == null ? "#" : mPoundFormat != null ? mPoundFormat.format(pound.doubleValue()) : java.text.NumberFormat.getInstance(mLocale).format(pound.doubleValue()));
            else renderArg(n, args, out);
        }
        return out;
    }

    private void renderArg(Node n, Map<String, Object> args, StringBuffer out) {
        if (args == null || !args.containsKey(n.name)) { out.append('{').append(n.name).append('}'); return; }
        Object v = args.get(n.name);
        if (n.hasCustom) { out.append(n.custom != null ? n.custom.format(v) : String.valueOf(v)); return; }
        if (mOverrides != null && mOverrides.get(n.name) != null) { out.append(mOverrides.get(n.name).format(v)); return; }
        if (n.keys != null) {
            if (n.type.equals("select")) {
                String k = String.valueOf(v); int idx = n.keys.indexOf(k);
                if (idx < 0) idx = n.keys.indexOf("other");
                if (idx >= 0) render(n.bodies.get(idx), args, null, 0, out);
                return;
            }
            double d = v instanceof Number ? ((Number) v).doubleValue() : 0;
            int idx = -1;
            for (int i = 0; i < n.keys.size() && idx < 0; i++) {
                String k = n.keys.get(i);
                if (k.startsWith("=")) { try { if (Double.parseDouble(k.substring(1)) == d) idx = i; } catch (NumberFormatException e) { } }
            }
            if (idx < 0) {
                PluralRules r = mRules != null ? mRules : PluralRules.forLocale(mLocale, n.type.equals("selectordinal") ? PluralRules.PluralType.ORDINAL : PluralRules.PluralType.CARDINAL);
                idx = n.keys.indexOf(r.select(d - n.offset));
                if (idx < 0) idx = n.keys.indexOf("other");
            }
            if (idx >= 0) render(n.bodies.get(idx), args, Double.valueOf(d - n.offset), n.offset, out);
            return;
        }
        if (n.type == null) {
            if (v instanceof Number) out.append(java.text.NumberFormat.getInstance(mLocale).format(v));
            else if (v instanceof Date) out.append(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, mLocale).format((Date) v));
            else out.append(String.valueOf(v));
            return;
        }
        String t = n.type, st = n.style == null ? "" : n.style;
        if (t.equals("number")) {
            out.append(typedFormat(n).format(v));
        } else if (t.equals("date") || t.equals("time")) {
            out.append(typedFormat(n).format(v instanceof Date ? (Date) v : new Date(((Number) v).longValue())));
        } else if (t.equals("choice")) {
            out.append(new MessageFormat(new java.text.ChoiceFormat(st).format(((Number) v).doubleValue()), mLocale).format(args, new StringBuffer(), null));
        } else {                                                 // spellout/ordinal/duration and unknown types: plain
            out.append(v instanceof Number ? java.text.NumberFormat.getInstance(mLocale).format(v) : String.valueOf(v));
        }
    }

    /** The formatter of a number, date, time or choice element; null for the others. */
    private java.text.Format typedFormat(Node n) {
        String t = n.type, st = n.style == null ? "" : n.style;
        if (t == null) return null;
        if (t.equals("number")) {
            if (st.equals("")) return java.text.NumberFormat.getInstance(mLocale);
            if (st.equals("integer")) return java.text.NumberFormat.getIntegerInstance(mLocale);
            if (st.equals("currency")) return java.text.NumberFormat.getCurrencyInstance(mLocale);
            if (st.equals("percent")) return java.text.NumberFormat.getPercentInstance(mLocale);
            return new DecimalFormat(st, new java.text.DecimalFormatSymbols(mLocale));
        }
        if (t.equals("date") || t.equals("time")) {
            if (st.length() > 0 && !st.equals("short") && !st.equals("medium") && !st.equals("long") && !st.equals("full")) {
                return new SimpleDateFormat(st, mLocale);
            }
            int style = st.equals("short") ? DateFormat.SHORT : st.equals("long") ? DateFormat.LONG : st.equals("full") ? DateFormat.FULL : DateFormat.MEDIUM;
            return t.equals("date") ? DateFormat.getDateInstance(style, mLocale) : DateFormat.getTimeInstance(style, mLocale);
        }
        return t.equals("choice") ? new java.text.ChoiceFormat(st) : null;
    }

    // ---- jbr [compat API 24]: the formats of the top level arguments ----
    public static class Field extends java.text.Format.Field {
        private static final long serialVersionUID = 1L;
        protected Field(String name) { super(name); }
        public static final Field ARGUMENT = new Field("message argument field");
        @Override protected Object readResolve() throws java.io.InvalidObjectException {
            if (getClass() == Field.class) return ARGUMENT;
            throw new java.io.InvalidObjectException("a subclass of MessageFormat.Field must implement readResolve");
        }
    }

    public MessagePattern.ApostropheMode getApostropheMode() { return MessagePattern.ApostropheMode.DOUBLE_OPTIONAL; }

    private List<Node> arguments() {
        List<Node> out = new ArrayList<Node>();
        for (Node n : mNodes) if (n.kind == T_ARG) out.add(n);
        return out;
    }

    /** As the public ICU classes, not the java.text ones used to render. */
    private java.text.Format formatOf(Node n) {
        if (n.hasCustom) return n.custom;
        if (mOverrides != null && mOverrides.get(n.name) != null) return mOverrides.get(n.name);
        java.text.Format f = typedFormat(n);
        if (f instanceof java.text.NumberFormat && !(f instanceof java.text.ChoiceFormat)) return NumberFormat.wrap((java.text.NumberFormat) f);
        if (f instanceof java.text.SimpleDateFormat) return new android.icu.text.DateFormat((java.text.SimpleDateFormat) f, mLocale);
        return f;
    }

    public java.text.Format[] getFormats() {
        List<Node> args = arguments();
        java.text.Format[] out = new java.text.Format[args.size()];
        for (int i = 0; i < out.length; i++) out[i] = formatOf(args.get(i));
        return out;
    }

    public java.text.Format[] getFormatsByArgumentIndex() {
        if (mNamed) throw new IllegalArgumentException("This method is not available in MessageFormat objects that use alphanumeric argument names.");
        List<java.text.Format> out = new ArrayList<java.text.Format>();
        for (Node n : arguments()) {
            int i = Integer.parseInt(n.name);
            while (out.size() <= i) out.add(null);
            out.set(i, formatOf(n));
        }
        return out.toArray(new java.text.Format[out.size()]);
    }

    public void setFormat(int formatElementIndex, java.text.Format newFormat) {
        List<Node> args = arguments();
        if (formatElementIndex < 0 || formatElementIndex >= args.size()) throw new ArrayIndexOutOfBoundsException(formatElementIndex);
        args.get(formatElementIndex).custom = newFormat;
        args.get(formatElementIndex).hasCustom = true;
    }

    public void setFormats(java.text.Format[] newFormats) {
        for (int i = 0, n = Math.min(newFormats.length, arguments().size()); i < n; i++) setFormat(i, newFormats[i]);
    }

    // ---- jbr [compat API 24]: parsing, as ICU does it: an argument without a format runs up to the next literal ----
    public Map<String, Object> parseToMap(String source, ParsePosition pos) {
        Map<String, Object> out = new HashMap<String, Object>();
        int start = pos.getIndex(), at = start;
        for (int i = 0; i < mNodes.size(); i++) {
            Node n = mNodes.get(i);
            if (n.kind == T_TEXT) {
                if (!source.regionMatches(at, n.text, 0, n.text.length())) return failed(pos, start, at);
                at += n.text.length();
                continue;
            }
            if (n.keys != null) throw new UnsupportedOperationException("Parsing of plural/select/selectordinal argument is not supported.");
            java.text.Format f = n.hasCustom ? n.custom : mOverrides != null && mOverrides.get(n.name) != null ? mOverrides.get(n.name) : typedFormat(n);
            Object value;
            if (f != null) {
                ParsePosition p = new ParsePosition(at);
                value = f.parseObject(source, p);
                if (p.getIndex() == at) return failed(pos, start, at);
                at = p.getIndex();
            } else {
                Node next = i + 1 < mNodes.size() ? mNodes.get(i + 1) : null;
                int end = next != null && next.kind == T_TEXT ? source.indexOf(next.text, at) : source.length();
                if (end < 0) return failed(pos, start, at);
                value = source.substring(at, end);
                at = end;
                if (value.equals("{" + n.name + "}")) continue;
            }
            out.put(n.name, value);
        }
        pos.setIndex(at);
        return out;
    }

    private static Map<String, Object> failed(ParsePosition pos, int start, int at) {
        pos.setIndex(start);
        pos.setErrorIndex(at);
        return null;
    }

    public Map<String, Object> parseToMap(String source) throws java.text.ParseException {
        ParsePosition pos = new ParsePosition(0);
        Map<String, Object> out = parseToMap(source, pos);
        if (pos.getIndex() == 0) throw new java.text.ParseException("MessageFormat parse error!", pos.getErrorIndex());
        return out;
    }

    public Object[] parse(String source, ParsePosition pos) {
        if (mNamed) throw new IllegalArgumentException("This method is not available in MessageFormat objects that use named argument.");
        Map<String, Object> map = parseToMap(source, pos);
        if (map == null) return null;
        int max = -1;
        for (Node n : arguments()) max = Math.max(max, Integer.parseInt(n.name));
        Object[] out = new Object[max + 1];
        for (Map.Entry<String, Object> e : map.entrySet()) out[Integer.parseInt(e.getKey())] = e.getValue();
        return out;
    }

    public Object[] parse(String source) throws java.text.ParseException {
        ParsePosition pos = new ParsePosition(0);
        Object[] out = parse(source, pos);
        if (pos.getIndex() == 0) throw new java.text.ParseException("MessageFormat parse error!", pos.getErrorIndex());
        return out;
    }

    @Override
    public Object parseObject(String source, ParsePosition pos) {
        return mNamed ? parseToMap(source, pos) : parse(source, pos);
    }

    @Override
    public boolean equals(Object o) { return o instanceof MessageFormat && ((MessageFormat) o).mPattern.equals(mPattern) && ((MessageFormat) o).mLocale.equals(mLocale); }

    @Override
    public int hashCode() { return mPattern.hashCode(); }
}
