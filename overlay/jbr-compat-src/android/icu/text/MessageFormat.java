/*
 * jbr [compat API 24], hand-written: ICU MessageFormat syntax over java.text.
 * Supported: {0} / {name} arguments, number/date/time (+ styles/patterns), choice, plural (offset, =N, categories, #),
 * selectordinal, select, nested sub-messages, ICU apostrophe quoting (DOUBLE_OPTIONAL).  Not supported: parse(), spellout/ordinal/duration styles.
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
    }

    private String mPattern;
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
            else if (n.kind == T_POUND) out.append(pound == null ? "#" : java.text.NumberFormat.getInstance(mLocale).format(pound.doubleValue()));
            else renderArg(n, args, out);
        }
        return out;
    }

    private void renderArg(Node n, Map<String, Object> args, StringBuffer out) {
        if (args == null || !args.containsKey(n.name)) { out.append('{').append(n.name).append('}'); return; }
        Object v = args.get(n.name);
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
                PluralRules r = PluralRules.forLocale(mLocale, n.type.equals("selectordinal") ? PluralRules.PluralType.ORDINAL : PluralRules.PluralType.CARDINAL);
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
            java.text.NumberFormat f;
            if (st.equals("")) f = java.text.NumberFormat.getInstance(mLocale);
            else if (st.equals("integer")) f = java.text.NumberFormat.getIntegerInstance(mLocale);
            else if (st.equals("currency")) f = java.text.NumberFormat.getCurrencyInstance(mLocale);
            else if (st.equals("percent")) f = java.text.NumberFormat.getPercentInstance(mLocale);
            else f = new DecimalFormat(st, new java.text.DecimalFormatSymbols(mLocale));
            out.append(f.format(v));
        } else if (t.equals("date") || t.equals("time")) {
            Date d = v instanceof Date ? (Date) v : new Date(((Number) v).longValue());
            int style = st.equals("short") ? DateFormat.SHORT : st.equals("long") ? DateFormat.LONG : st.equals("full") ? DateFormat.FULL : DateFormat.MEDIUM;
            DateFormat f = st.length() > 0 && !st.equals("short") && !st.equals("medium") && !st.equals("long") && !st.equals("full") ? new SimpleDateFormat(st, mLocale)
                    : t.equals("date") ? DateFormat.getDateInstance(style, mLocale) : DateFormat.getTimeInstance(style, mLocale);
            out.append(f.format(d));
        } else if (t.equals("choice")) {
            out.append(new MessageFormat(new java.text.ChoiceFormat(st).format(((Number) v).doubleValue()), mLocale).format(args, new StringBuffer(), null));
        } else {                                                 // spellout/ordinal/duration and unknown types: plain
            out.append(v instanceof Number ? java.text.NumberFormat.getInstance(mLocale).format(v) : String.valueOf(v));
        }
    }

    @Override
    public Object parseObject(String source, ParsePosition pos) { throw new UnsupportedOperationException("MessageFormat.parse is not supported on this platform"); }

    @Override
    public boolean equals(Object o) { return o instanceof MessageFormat && ((MessageFormat) o).mPattern.equals(mPattern) && ((MessageFormat) o).mLocale.equals(mLocale); }

    @Override
    public int hashCode() { return mPattern.hashCode(); }
}
