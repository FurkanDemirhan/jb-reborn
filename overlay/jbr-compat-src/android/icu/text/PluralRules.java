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

    private final String mLang;
    private final PluralType mType;

    private PluralRules(String lang, PluralType type) { mLang = lang; mType = type; }

    public static PluralRules forLocale(ULocale locale) { return new PluralRules(locale.getLanguage(), PluralType.CARDINAL); }
    public static PluralRules forLocale(Locale locale) { return new PluralRules(locale.getLanguage(), PluralType.CARDINAL); }
    public static PluralRules forLocale(ULocale locale, PluralType type) { return new PluralRules(locale.getLanguage(), type); }
    public static PluralRules forLocale(Locale locale, PluralType type) { return new PluralRules(locale.getLanguage(), type); }
    public static PluralRules createRules(String description) { return new PluralRules("en", PluralType.CARDINAL); }

    public String select(double number) {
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

    public String select(double number, int visibleFractionDigits, long fractionDigits) { return select(number); }

    public Set<String> getKeywords() {
        Set<String> s = new LinkedHashSet<String>();
        String l = mLang;
        if (mType == PluralType.ORDINAL) { s.addAll(l.equals("en") ? Arrays.asList(KEYWORD_ONE, KEYWORD_TWO, KEYWORD_FEW, KEYWORD_OTHER) : Arrays.asList(KEYWORD_OTHER)); }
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

    public double getUniqueKeywordValue(String keyword) { return NO_UNIQUE_VALUE; }
}
