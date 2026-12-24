/*
 * jbr [compat API 24], hand-written: CLDR cardinal plural categories for the common languages (no CLDR data on this platform).
 * Unknown languages fall back to the English rule (one/other).
 */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public class PluralRules implements java.io.Serializable {
    public static final String KEYWORD_ZERO = "zero", KEYWORD_ONE = "one", KEYWORD_TWO = "two", KEYWORD_FEW = "few",
            KEYWORD_MANY = "many", KEYWORD_OTHER = "other";
    public static final double NO_UNIQUE_VALUE = -0.00123456777;
    public enum PluralType { CARDINAL, ORDINAL }
    /** Everything is "other": the Japanese cardinal rule. */
    public static final PluralRules DEFAULT = new PluralRules("ja", PluralType.CARDINAL);

    private final String mLang;
    private final PluralType mType;

    private PluralRules(String lang, PluralType type) { mLang = lang; mType = type; }
    private java.util.ArrayList<Rule> mRules;    // jbr [compat API 24]: set for rules parsed from a description

    public static PluralRules forLocale(ULocale locale) { return new PluralRules(locale.getLanguage(), PluralType.CARDINAL); }
    public static PluralRules forLocale(Locale locale) { return new PluralRules(locale.getLanguage(), PluralType.CARDINAL); }
    public static PluralRules forLocale(ULocale locale, PluralType type) { return new PluralRules(locale.getLanguage(), type); }
    public static PluralRules forLocale(Locale locale, PluralType type) { return new PluralRules(locale.getLanguage(), type); }
    public static PluralRules createRules(String description) {
        try {
            return parseDescription(description);
        } catch (java.text.ParseException e) {
            return null;
        }
    }

    public String select(double number) {
        if (mRules != null) {
            java.math.BigDecimal d = Double.isNaN(number) || Double.isInfinite(number)
                    ? null : java.math.BigDecimal.valueOf(Math.abs(number)).stripTrailingZeros();
            int v = d == null ? 0 : Math.max(0, d.scale());
            return d == null ? KEYWORD_OTHER : selectParsed(Math.abs(number), v,
                    d.subtract(new java.math.BigDecimal(d.toBigInteger())).movePointRight(v).longValue());
        }
        double n = Math.abs(number);
        boolean isInt = n == Math.floor(n);
        long i = (long) n;
        if (mType == PluralType.ORDINAL) return ordinal(i, isInt);
        String l = mLang;
        if (l.equals("ja") || l.equals("zh") || l.equals("ko") || l.equals("vi") || l.equals("th") || l.equals("id") || l.equals("ms")
                || l.equals("my") || l.equals("lo") || l.equals("km")) return KEYWORD_OTHER;
        if (l.equals("fr")) return n < 2 ? KEYWORD_ONE : (isInt && i % 1000000 == 0 ? KEYWORD_MANY : KEYWORD_OTHER);
        if (l.equals("pt")) return n < 2 ? KEYWORD_ONE : KEYWORD_OTHER;
        if (l.equals("hi") || l.equals("bn") || l.equals("fa") || l.equals("gu") || l.equals("kn") || l.equals("zu")) return (n >= 0 && n <= 1) ? KEYWORD_ONE : KEYWORD_OTHER;
        if (l.equals("ru") || l.equals("uk") || l.equals("be")) {
            if (!isInt) return KEYWORD_OTHER;
            long m10 = i % 10, m100 = i % 100;
            if (m10 == 1 && m100 != 11) return KEYWORD_ONE;
            if (m10 >= 2 && m10 <= 4 && !(m100 >= 12 && m100 <= 14)) return KEYWORD_FEW;
            return KEYWORD_MANY;
        }
        if (l.equals("pl")) {
            if (!isInt) return KEYWORD_OTHER;
            long m10 = i % 10, m100 = i % 100;
            if (i == 1) return KEYWORD_ONE;
            if (m10 >= 2 && m10 <= 4 && !(m100 >= 12 && m100 <= 14)) return KEYWORD_FEW;
            return KEYWORD_MANY;
        }
        if (l.equals("cs") || l.equals("sk")) {
            if (!isInt) return KEYWORD_MANY;
            if (i == 1) return KEYWORD_ONE;
            if (i >= 2 && i <= 4) return KEYWORD_FEW;
            return KEYWORD_OTHER;
        }
        if (l.equals("ar")) {
            if (!isInt) return KEYWORD_OTHER;
            long m100 = i % 100;
            if (i == 0) return KEYWORD_ZERO;
            if (i == 1) return KEYWORD_ONE;
            if (i == 2) return KEYWORD_TWO;
            if (m100 >= 3 && m100 <= 10) return KEYWORD_FEW;
            if (m100 >= 11 && m100 <= 99) return KEYWORD_MANY;
            return KEYWORD_OTHER;
        }
        if (l.equals("he") || l.equals("iw")) {
            if (!isInt) return KEYWORD_OTHER;
            if (i == 1) return KEYWORD_ONE;
            if (i == 2) return KEYWORD_TWO;
            return KEYWORD_OTHER;
        }
        if (l.equals("ro")) {
            if (isInt && i == 1) return KEYWORD_ONE;
            if (!isInt || i == 0 || (i % 100 >= 2 && i % 100 <= 19)) return KEYWORD_FEW;
            return KEYWORD_OTHER;
        }
        if (l.equals("lt")) {
            if (!isInt) return KEYWORD_MANY;
            long m10 = i % 10, m100 = i % 100;
            if (m10 == 1 && !(m100 >= 11 && m100 <= 19)) return KEYWORD_ONE;
            if (m10 >= 2 && !(m100 >= 11 && m100 <= 19)) return KEYWORD_FEW;
            return KEYWORD_OTHER;
        }
        if (l.equals("lv")) {
            if (isInt && i % 10 == 1 && i % 100 != 11) return KEYWORD_ONE;
            if (isInt && (i % 10 == 0 || (i % 100 >= 11 && i % 100 <= 19))) return KEYWORD_ZERO;
            return KEYWORD_OTHER;
        }
        if (l.equals("sl")) {
            if (!isInt) return KEYWORD_FEW;
            long m100 = i % 100;
            if (m100 == 1) return KEYWORD_ONE;
            if (m100 == 2) return KEYWORD_TWO;
            if (m100 == 3 || m100 == 4) return KEYWORD_FEW;
            return KEYWORD_OTHER;
        }
        if (l.equals("ga")) {
            if (!isInt) return KEYWORD_OTHER;
            if (i == 1) return KEYWORD_ONE;
            if (i == 2) return KEYWORD_TWO;
            if (i >= 3 && i <= 6) return KEYWORD_FEW;
            if (i >= 7 && i <= 10) return KEYWORD_MANY;
            return KEYWORD_OTHER;
        }
        if (l.equals("es") || l.equals("it") || l.equals("ca")) {
            if (isInt && i == 1) return KEYWORD_ONE;
            if (isInt && i != 0 && i % 1000000 == 0) return KEYWORD_MANY;
            return KEYWORD_OTHER;
        }
        // en, de, nl, sv, da, nb, no, fi, el, hu, tr, bg, et, eu, ... : one = exactly 1
        return (isInt && i == 1) ? KEYWORD_ONE : KEYWORD_OTHER;
    }

    private String ordinal(long i, boolean isInt) {
        if (mLang.equals("en") && isInt) {
            long m10 = i % 10, m100 = i % 100;
            if (m10 == 1 && m100 != 11) return KEYWORD_ONE;
            if (m10 == 2 && m100 != 12) return KEYWORD_TWO;
            if (m10 == 3 && m100 != 13) return KEYWORD_FEW;
        }
        return KEYWORD_OTHER;
    }

    public String select(double number, int visibleFractionDigits, long fractionDigits) {
        return mRules != null ? selectParsed(Math.abs(number), visibleFractionDigits, fractionDigits) : select(number);
    }

    public Set<String> getKeywords() {
        Set<String> s = new LinkedHashSet<String>();
        String l = mLang;
        if (mRules != null) {
            for (Rule r : mRules) s.add(r.keyword);
            s.add(KEYWORD_OTHER);
        }
        else if (mType == PluralType.ORDINAL) { s.addAll(l.equals("en") ? Arrays.asList(KEYWORD_ONE, KEYWORD_TWO, KEYWORD_FEW, KEYWORD_OTHER) : Arrays.asList(KEYWORD_OTHER)); }
        else if (l.equals("ar")) s.addAll(Arrays.asList(KEYWORD_ZERO, KEYWORD_ONE, KEYWORD_TWO, KEYWORD_FEW, KEYWORD_MANY, KEYWORD_OTHER));
        else if (l.equals("ru") || l.equals("uk") || l.equals("pl") || l.equals("be") || l.equals("cs") || l.equals("sk") || l.equals("lt")) s.addAll(l.equals("cs") || l.equals("sk") ? Arrays.asList(KEYWORD_ONE, KEYWORD_FEW, KEYWORD_MANY, KEYWORD_OTHER) : l.equals("lt") ? Arrays.asList(KEYWORD_ONE, KEYWORD_FEW, KEYWORD_MANY, KEYWORD_OTHER) : Arrays.asList(KEYWORD_ONE, KEYWORD_FEW, KEYWORD_MANY, KEYWORD_OTHER));
        else if (l.equals("ro")) s.addAll(Arrays.asList(KEYWORD_ONE, KEYWORD_FEW, KEYWORD_OTHER));
        else if (l.equals("lv")) s.addAll(Arrays.asList(KEYWORD_ZERO, KEYWORD_ONE, KEYWORD_OTHER));
        else if (l.equals("sl")) s.addAll(Arrays.asList(KEYWORD_ONE, KEYWORD_TWO, KEYWORD_FEW, KEYWORD_OTHER));
        else if (l.equals("ga")) s.addAll(Arrays.asList(KEYWORD_ONE, KEYWORD_TWO, KEYWORD_FEW, KEYWORD_MANY, KEYWORD_OTHER));
        else if (l.equals("he") || l.equals("iw")) s.addAll(Arrays.asList(KEYWORD_ONE, KEYWORD_TWO, KEYWORD_OTHER));
        else if (l.equals("fr") || l.equals("es") || l.equals("it") || l.equals("ca")) s.addAll(Arrays.asList(KEYWORD_ONE, KEYWORD_MANY, KEYWORD_OTHER));
        else if (l.equals("ja") || l.equals("zh") || l.equals("ko") || l.equals("vi") || l.equals("th") || l.equals("id") || l.equals("ms") || l.equals("my") || l.equals("lo") || l.equals("km")) s.add(KEYWORD_OTHER);
        else { s.add(KEYWORD_ONE); s.add(KEYWORD_OTHER); }
        return Collections.unmodifiableSet(s);
    }

    // ---- jbr [compat API 24]: sample values ----
    public double getUniqueKeywordValue(String keyword) {
        java.util.Collection<Double> values = getAllKeywordValues(keyword);
        return values != null && values.size() == 1 ? values.iterator().next() : NO_UNIQUE_VALUE;
    }

    /** The integers that select the keyword, or null when there is no finite set of them. */
    public java.util.Collection<Double> getAllKeywordValues(String keyword) {
        if (!getKeywords().contains(keyword)) return null;
        if (mRules != null) {
            for (Rule r : mRules) {
                if (r.keyword.equals(keyword)) return r.unbounded || r.samples == null ? null : Collections.unmodifiableCollection(r.samples);
            }
            return null;
        }
        // a locale's rules are either a few small numbers or repeat for ever: probe far enough to tell
        java.util.ArrayList<Double> found = new java.util.ArrayList<Double>();
        for (int i = 0; i <= 1000; i++) if (keyword.equals(select(i))) found.add((double) i);
        for (int i : new int[] { 10000, 100000, 100001, 1000000, 1000001, 1000002, 1000011, 2000000 }) {
            if (keyword.equals(select(i))) return null;
        }
        return found.isEmpty() || found.get(found.size() - 1) > 200 ? null : Collections.unmodifiableCollection(found);
    }

    /** Up to 20 integers that select the keyword (the samples written in the description, for parsed rules). */
    public java.util.Collection<Double> getSamples(String keyword) {
        if (!getKeywords().contains(keyword)) return null;
        if (mRules != null) {
            for (Rule r : mRules) {
                if (r.keyword.equals(keyword)) return r.samples == null ? null : Collections.unmodifiableCollection(r.samples);
            }
            return null;
        }
        java.util.ArrayList<Double> found = new java.util.ArrayList<Double>();
        for (int i = 0; i <= 1000 && found.size() < 20; i++) if (keyword.equals(select(i))) found.add((double) i);
        if (found.isEmpty() && keyword.equals(select(1000000))) found.add(1000000.0);
        return found.isEmpty() ? null : Collections.unmodifiableCollection(found);
    }

    // ---- jbr [compat API 24]: the CLDR rule syntax, "one: n mod 10 is 1 and n mod 100 not in 11..19; few: ..." ----
    private static final class Relation implements java.io.Serializable {
        char operand;
        long mod;
        boolean negated, within;
        double[] ranges;    // low, high pairs

        boolean matches(double n, long i, int v, long f, long t) {
            double x = operand == 'n' ? n : operand == 'i' ? i : operand == 'v' ? v
                    : operand == 'w' ? (t == 0 ? 0 : Long.toString(t).length() + v - Long.toString(f).length()) : operand == 'f' ? f : t;
            if (mod != 0) x %= mod;
            boolean hit = false;
            if (within || x == Math.floor(x)) {
                for (int k = 0; k < ranges.length; k += 2) hit |= x >= ranges[k] && x <= ranges[k + 1];
            }
            return hit != negated;
        }
    }

    private static final class Rule implements java.io.Serializable {
        String keyword;
        java.util.ArrayList<java.util.ArrayList<Relation>> or = new java.util.ArrayList<java.util.ArrayList<Relation>>();
        java.util.ArrayList<Double> samples;
        boolean unbounded;
    }

    private String selectParsed(double n, int v, long f) {
        long t = f;
        while (t != 0 && t % 10 == 0) t /= 10;
        for (Rule r : mRules) {
            for (java.util.ArrayList<Relation> and : r.or) {
                boolean all = true;
                for (Relation relation : and) all &= relation.matches(n, (long) n, v, f, t);
                if (all) return r.keyword;
            }
        }
        return KEYWORD_OTHER;
    }

    public static PluralRules parseDescription(String description) throws java.text.ParseException {
        PluralRules result = new PluralRules("", PluralType.CARDINAL);
        result.mRules = new java.util.ArrayList<Rule>();
        Set<String> seen = new LinkedHashSet<String>();
        for (String text : description.trim().toLowerCase(Locale.ROOT).split(";")) {
            text = text.trim();
            if (text.length() == 0) continue;
            int colon = text.indexOf(':');
            if (colon < 0) throw error("missing ':' in rule " + text);
            Rule rule = new Rule();
            rule.keyword = text.substring(0, colon).trim();
            if (!rule.keyword.matches("[a-z]+") || !seen.add(rule.keyword)) throw error("bad or repeated keyword: " + rule.keyword);
            String body = text.substring(colon + 1);
            int at = body.indexOf('@');
            if (at >= 0) {
                parseSamples(body.substring(at), rule);
                body = body.substring(0, at);
            }
            body = body.trim();
            if (body.length() != 0) {
                for (String or : body.split("\\bor\\b")) {
                    java.util.ArrayList<Relation> and = new java.util.ArrayList<Relation>();
                    for (String relation : or.split("\\band\\b", -1)) and.add(parseRelation(relation));
                    rule.or.add(and);
                }
            }
            if (rule.keyword.equals(KEYWORD_OTHER)) {
                if (!rule.or.isEmpty()) throw error("'other' cannot have a condition");
            } else if (rule.or.isEmpty()) {
                throw error("missing condition for " + rule.keyword);
            }
            result.mRules.add(rule);
        }
        return result;
    }

    private static java.text.ParseException error(String message) { return new java.text.ParseException(message, 0); }

    private static Relation parseRelation(String text) throws java.text.ParseException {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "\\s*([nivwft])\\s*(?:(?:mod|%)\\s*(\\d+))?\\s*(is\\s+not|is|not\\s+in|in|not\\s+within|within|!=|=)\\s*([0-9.,\\s]+?)\\s*")
                .matcher(text);
        if (!m.matches()) throw error("unexpected condition: " + text);
        Relation r = new Relation();
        r.operand = m.group(1).charAt(0);
        r.mod = m.group(2) == null ? 0 : Long.parseLong(m.group(2));
        String op = m.group(3);
        r.negated = op.startsWith("not") || op.endsWith("not") || op.equals("!=");
        r.within = op.endsWith("within");
        String[] items = m.group(4).split(",", -1);
        if (op.startsWith("is") && (items.length != 1 || items[0].contains(".."))) throw error("'is' takes one value: " + text);
        r.ranges = new double[items.length * 2];
        for (int k = 0; k < items.length; k++) {
            String item = items[k].trim();
            int dots = item.indexOf("..");
            try {
                r.ranges[2 * k] = Long.parseLong(dots < 0 ? item : item.substring(0, dots).trim());
                r.ranges[2 * k + 1] = dots < 0 ? r.ranges[2 * k] : Long.parseLong(item.substring(dots + 2).trim());
            } catch (NumberFormatException e) {
                throw error("bad number in: " + text);
            }
        }
        return r;
    }

    /** "@integer 0, 2~16, 100, … @decimal ..." : only the integer list is kept. */
    private static void parseSamples(String text, Rule rule) throws java.text.ParseException {
        for (String list : text.split("@")) {
            if (!list.startsWith("integer")) continue;
            rule.samples = new java.util.ArrayList<Double>();
            for (String item : list.substring(7).split(",")) {
                item = item.trim();
                if (item.equals("\u2026") || item.equals("...")) {
                    rule.unbounded = true;
                    continue;
                }
                int tilde = item.indexOf('~');
                try {
                    long low = Long.parseLong(tilde < 0 ? item : item.substring(0, tilde));
                    long high = tilde < 0 ? low : Long.parseLong(item.substring(tilde + 1));
                    for (long x = low; x <= high && rule.samples.size() < 1000; x++) rule.samples.add((double) x);
                } catch (NumberFormatException e) {
                    throw error("bad sample: " + item);
                }
            }
        }
    }
}
