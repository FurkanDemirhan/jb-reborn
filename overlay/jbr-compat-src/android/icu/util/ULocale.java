/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import libcore.icu.ICU;

/** jbr [compat API 24], hand-written: ULocale over java.util.Locale + libcore.icu (no ICU4J on this platform). */
public final class ULocale implements java.io.Serializable, Comparable<ULocale> {
    public static final ULocale ROOT = new ULocale("");
    public static final ULocale ENGLISH = new ULocale(Locale.ENGLISH);
    public static final ULocale US = new ULocale(Locale.US);
    public static final ULocale UK = new ULocale(Locale.UK);
    public static final ULocale CANADA = new ULocale(Locale.CANADA);
    public static final ULocale CANADA_FRENCH = new ULocale(Locale.CANADA_FRENCH);
    public static final ULocale FRENCH = new ULocale(Locale.FRENCH);
    public static final ULocale FRANCE = new ULocale(Locale.FRANCE);
    public static final ULocale GERMAN = new ULocale(Locale.GERMAN);
    public static final ULocale GERMANY = new ULocale(Locale.GERMANY);
    public static final ULocale ITALIAN = new ULocale(Locale.ITALIAN);
    public static final ULocale ITALY = new ULocale(Locale.ITALY);
    public static final ULocale JAPANESE = new ULocale(Locale.JAPANESE);
    public static final ULocale JAPAN = new ULocale(Locale.JAPAN);
    public static final ULocale KOREAN = new ULocale(Locale.KOREAN);
    public static final ULocale KOREA = new ULocale(Locale.KOREA);
    public static final ULocale CHINESE = new ULocale("zh");
    public static final ULocale SIMPLIFIED_CHINESE = new ULocale("zh_Hans");
    public static final ULocale TRADITIONAL_CHINESE = new ULocale("zh_Hant");
    public static final ULocale CHINA = new ULocale("zh_Hans_CN");
    public static final ULocale PRC = CHINA;
    public static final ULocale TAIWAN = new ULocale("zh_Hant_TW");

    public enum Category { DISPLAY, FORMAT }

    private final Locale mLocale;
    private final String mScript;
    private final TreeMap<String, String> mKeywords;

    public ULocale(String localeID) {
        String id = localeID == null ? "" : localeID;
        TreeMap<String, String> keywords = new TreeMap<String, String>();
        int at = id.indexOf('@');
        if (at >= 0) {
            for (String kv : id.substring(at + 1).split(";")) {
                int eq = kv.indexOf('=');
                if (eq > 0 && eq < kv.length() - 1) keywords.put(kv.substring(0, eq).trim().toLowerCase(Locale.ROOT), kv.substring(eq + 1).trim());
            }
            id = id.substring(0, at);
        }
        String[] p = id.replace('-', '_').split("_", -1);
        String language = p[0], script = "", country = "", variant = "";
        int i = 1;
        if (i < p.length && p[i].length() == 4 && Character.isLetter(p[i].charAt(0))) {
            script = p[i].substring(0, 1).toUpperCase(Locale.ROOT) + p[i].substring(1).toLowerCase(Locale.ROOT);
            i++;
        }
        if (i < p.length) country = p[i++].toUpperCase(Locale.ROOT);
        StringBuilder v = new StringBuilder();
        for (; i < p.length; i++) if (p[i].length() > 0) v.append(v.length() > 0 ? "_" : "").append(p[i]);
        variant = v.toString();
        mScript = script;
        mKeywords = keywords;
        mLocale = build(new Locale(language, country, variant), script, keywords);
    }

    public ULocale(String a, String b) { this(b == null ? a : a + "_" + b); }
    public ULocale(String a, String b, String c) { this(a + "_" + (b == null ? "" : b) + (c == null ? "" : "_" + c)); }

    private ULocale(Locale l) {
        mLocale = l;
        mScript = l.getScript();
        mKeywords = new TreeMap<String, String>();
        for (String key : l.getUnicodeLocaleKeys()) {
            String type = l.getUnicodeLocaleType(key);
            mKeywords.put(toLegacy(key), type.length() == 0 ? "yes" : toLegacyValue(type));
        }
    }

    private static Locale build(Locale plain, String script, TreeMap<String, String> keywords) {
        if (script.length() == 0 && keywords.isEmpty()) return plain;
        try {
            Locale.Builder b = new Locale.Builder().setLanguage(plain.getLanguage()).setScript(script)
                    .setRegion(plain.getCountry()).setVariant(plain.getVariant());
            for (Map.Entry<String, String> e : keywords.entrySet()) {
                String key = toUnicodeLocaleKey(e.getKey()), type = toUnicodeLocaleType(e.getKey(), e.getValue());
                if (key != null && type != null) b.setUnicodeLocaleKeyword(key, type);
            }
            return b.build();
        } catch (java.util.IllformedLocaleException e) {
            return plain;
        }
    }

    public static ULocale forLocale(Locale loc) { return loc == null ? null : new ULocale(loc); }
    /** Android 10 public: the locale for a BCP-47 language tag, parsed like java.util.Locale.forLanguageTag. */
    public static ULocale forLanguageTag(String languageTag) { return new ULocale(Locale.forLanguageTag(languageTag)); }
    public static ULocale getDefault() { return new ULocale(Locale.getDefault()); }
    public static ULocale getDefault(Category category) { return getDefault(); }
    public Locale toLocale() { return mLocale; }
    public String getLanguage() { return mLocale.getLanguage(); }
    public String getCountry() { return mLocale.getCountry(); }
    public String getVariant() { return mLocale.getVariant(); }
    public String getScript() { return mScript; }
    public String getName() { return toString(); }

    public String getBaseName() {
        StringBuilder sb = new StringBuilder(mLocale.getLanguage());
        if (mScript.length() > 0) sb.append('_').append(mScript);
        if (mLocale.getCountry().length() > 0 || mLocale.getVariant().length() > 0) sb.append('_').append(mLocale.getCountry());
        if (mLocale.getVariant().length() > 0) sb.append('_').append(mLocale.getVariant());
        return sb.toString();
    }

    public String toLanguageTag() { return mLocale.toLanguageTag(); }

    // ---- display names (ICU data through java.util.Locale) ----
    public String getDisplayName() { return mLocale.getDisplayName(); }
    /** jbr [compat API 24]: this locale's name written in displayLocale (java.util.Locale naming). */
    public String getDisplayName(ULocale displayLocale) { return mLocale.getDisplayName(displayLocale.toLocale()); }
    public static String getDisplayName(String localeID, String displayLocaleID) { return new ULocale(localeID).getDisplayName(new ULocale(displayLocaleID)); }
    public static String getDisplayName(String localeID, ULocale displayLocale) { return new ULocale(localeID).getDisplayName(displayLocale); }
    public String getDisplayLanguage() { return mLocale.getDisplayLanguage(); }
    public String getDisplayLanguage(ULocale displayLocale) { return mLocale.getDisplayLanguage(displayLocale.mLocale); }
    public static String getDisplayLanguage(String localeID, String displayLocaleID) { return new ULocale(localeID).getDisplayLanguage(new ULocale(displayLocaleID)); }
    public static String getDisplayLanguage(String localeID, ULocale displayLocale) { return new ULocale(localeID).getDisplayLanguage(displayLocale); }
    public String getDisplayCountry() { return mLocale.getDisplayCountry(); }
    public String getDisplayCountry(ULocale displayLocale) { return mLocale.getDisplayCountry(displayLocale.mLocale); }
    public static String getDisplayCountry(String localeID, String displayLocaleID) { return new ULocale(localeID).getDisplayCountry(new ULocale(displayLocaleID)); }
    public static String getDisplayCountry(String localeID, ULocale displayLocale) { return new ULocale(localeID).getDisplayCountry(displayLocale); }
    public String getDisplayScript() { return mLocale.getDisplayScript(); }
    public String getDisplayScript(ULocale displayLocale) { return mLocale.getDisplayScript(displayLocale.mLocale); }
    public static String getDisplayScript(String localeID, String displayLocaleID) { return new ULocale(localeID).getDisplayScript(new ULocale(displayLocaleID)); }
    public static String getDisplayScript(String localeID, ULocale displayLocale) { return new ULocale(localeID).getDisplayScript(displayLocale); }
    public String getDisplayVariant() { return mLocale.getDisplayVariant(); }
    public String getDisplayVariant(ULocale displayLocale) { return mLocale.getDisplayVariant(displayLocale.mLocale); }
    public static String getDisplayVariant(String localeID, String displayLocaleID) { return new ULocale(localeID).getDisplayVariant(new ULocale(displayLocaleID)); }
    public static String getDisplayVariant(String localeID, ULocale displayLocale) { return new ULocale(localeID).getDisplayVariant(displayLocale); }
    // shortcut: no dialect names ("British English") behind java.util.Locale; these give the standard form, needs JNI to uldn for more
    public String getDisplayLanguageWithDialect() { return getDisplayLanguage(); }
    public String getDisplayLanguageWithDialect(ULocale displayLocale) { return getDisplayLanguage(displayLocale); }
    public static String getDisplayLanguageWithDialect(String localeID, String displayLocaleID) { return getDisplayLanguage(localeID, displayLocaleID); }
    public static String getDisplayLanguageWithDialect(String localeID, ULocale displayLocale) { return getDisplayLanguage(localeID, displayLocale); }
    public String getDisplayNameWithDialect() { return getDisplayName(); }
    public String getDisplayNameWithDialect(ULocale displayLocale) { return getDisplayName(displayLocale); }
    public static String getDisplayNameWithDialect(String localeID, String displayLocaleID) { return getDisplayName(localeID, displayLocaleID); }
    public static String getDisplayNameWithDialect(String localeID, ULocale displayLocale) { return getDisplayName(localeID, displayLocale); }

    // ---- codes ----
    public static String[] getISOCountries() { return Locale.getISOCountries(); }
    public static String[] getISOLanguages() { return Locale.getISOLanguages(); }
    public String getISO3Country() { try { return mLocale.getISO3Country(); } catch (java.util.MissingResourceException e) { return ""; } }
    public String getISO3Language() { try { return mLocale.getISO3Language(); } catch (java.util.MissingResourceException e) { return ""; } }
    public static String getISO3Country(String localeID) { return new ULocale(localeID).getISO3Country(); }
    public static String getISO3Language(String localeID) { return new ULocale(localeID).getISO3Language(); }

    public static ULocale[] getAvailableLocales() {
        Locale[] l = Locale.getAvailableLocales();
        ULocale[] r = new ULocale[l.length];
        for (int i = 0; i < l.length; i++) r[i] = new ULocale(l[i]);
        return r;
    }

    // ---- layout ----
    public boolean isRightToLeft() {
        String s = addLikelySubtags(this).getScript();
        return s.equals("Arab") || s.equals("Hebr") || s.equals("Thaa") || s.equals("Nkoo") || s.equals("Syrc") || s.equals("Samr") || s.equals("Mand");
    }
    public String getCharacterOrientation() { return isRightToLeft() ? "right-to-left" : "left-to-right"; }
    public String getLineOrientation() { return mScript.equals("Mong") || mScript.equals("Phag") ? "left-to-right" : "top-to-bottom"; }

    /** Adds the most likely script for the few languages whose script is not Latin; enough for ICUCompat/RTL checks. */
    public static ULocale addLikelySubtags(ULocale loc) {
        String l = loc.getLanguage(), s;
        if (l.equals("ar") || l.equals("fa") || l.equals("ur") || l.equals("ps") || l.equals("ug") || l.equals("ku")) s = "Arab";
        else if (l.equals("he") || l.equals("iw") || l.equals("yi")) s = "Hebr";
        else if (l.equals("ru") || l.equals("uk") || l.equals("bg") || l.equals("be") || l.equals("sr") || l.equals("mk") || l.equals("kk")) s = "Cyrl";
        else if (l.equals("el")) s = "Grek";
        else if (l.equals("zh")) s = loc.getCountry().equals("TW") || loc.getCountry().equals("HK") ? "Hant" : "Hans";
        else if (l.equals("ja")) s = "Jpan";
        else if (l.equals("ko")) s = "Kore";
        else if (l.equals("hi") || l.equals("mr") || l.equals("ne")) s = "Deva";
        else if (l.equals("th")) s = "Thai";
        else if (l.length() == 0) return loc;
        else s = "Latn";
        if (loc.mScript.length() > 0) return loc;
        return new ULocale(loc.id(loc.mLocale.getLanguage(), s, loc.mLocale.getCountry()));
    }

    public static ULocale minimizeSubtags(ULocale loc) {
        String lang = loc.getLanguage();
        if (lang.length() == 0) return loc;
        String full = ICU.addLikelySubtags(loc.getBaseName());
        ULocale f = new ULocale(full);
        String[][] tries = { { "", "" }, { "", f.getCountry() }, { f.getScript(), "" } };
        for (String[] t : tries) {
            if (new ULocale(ICU.addLikelySubtags(loc.id(lang, t[0], t[1]).split("@")[0])).getBaseName().equals(f.getBaseName())) {
                return new ULocale(loc.id(lang, t[0], t[1]));
            }
        }
        return loc;
    }

    private String id(String language, String script, String country) {
        StringBuilder sb = new StringBuilder(language);
        if (script.length() > 0) sb.append('_').append(script);
        if (country.length() > 0 || getVariant().length() > 0) sb.append('_').append(country);
        if (getVariant().length() > 0) sb.append('_').append(getVariant());
        appendKeywords(sb);
        return sb.toString();
    }

    private void appendKeywords(StringBuilder sb) {
        char sep = '@';
        for (Map.Entry<String, String> e : mKeywords.entrySet()) {
            sb.append(sep).append(e.getKey()).append('=').append(e.getValue());
            sep = ';';
        }
    }

    // ---- canonical forms and fallback ----
    public static String canonicalize(String localeID) { return new ULocale(localeID).toString(); }
    public static ULocale createCanonical(String nonCanonicalID) { return new ULocale(canonicalize(nonCanonicalID)); }

    public ULocale getFallback() {
        String base = getBaseName();
        if (base.length() == 0) return null;
        StringBuilder sb = new StringBuilder(getFallback(base));
        appendKeywords(sb);
        return new ULocale(sb.toString());
    }

    public static String getFallback(String localeID) {
        int at = localeID.indexOf('@');
        String base = at < 0 ? localeID : localeID.substring(0, at), kw = at < 0 ? "" : localeID.substring(at);
        int i = base.lastIndexOf('_');
        while (i > 0 && base.charAt(i - 1) == '_') i--;
        return (i < 0 ? "" : base.substring(0, i)) + kw;
    }

    /** Best available locale for an HTTP Accept-Language list; fallback[0] is set when only a parent locale matched. */
    public static ULocale acceptLanguage(String acceptLanguageList, ULocale[] availableLocales, boolean[] fallback) {
        if (acceptLanguageList == null) throw new NullPointerException();
        final List<ULocale> wanted = new ArrayList<ULocale>();
        final List<Double> weights = new ArrayList<Double>();
        for (String item : acceptLanguageList.split(",")) {
            String[] parts = item.split(";");
            double q = 1;
            for (int i = 1; i < parts.length; i++) {
                String t = parts[i].trim();
                if (t.startsWith("q=")) { try { q = Double.parseDouble(t.substring(2).trim()); } catch (NumberFormatException e) { q = 0; } }
            }
            String tag = parts[0].trim();
            if (tag.length() == 0 || tag.equals("*") || q <= 0) continue;
            int at = 0;
            while (at < weights.size() && weights.get(at) >= q) at++;
            wanted.add(at, new ULocale(tag));
            weights.add(at, q);
        }
        return acceptLanguage(wanted.toArray(new ULocale[wanted.size()]), availableLocales, fallback);
    }

    public static ULocale acceptLanguage(ULocale[] acceptLanguageList, ULocale[] availableLocales, boolean[] fallback) {
        for (ULocale want : acceptLanguageList) {
            boolean parent = false;
            for (ULocale w = want; w != null && w.getBaseName().length() > 0; w = w.getFallback(), parent = true) {
                for (ULocale have : availableLocales) {
                    if (have.getBaseName().equals(w.getBaseName())) {
                        if (fallback != null && fallback.length > 0) fallback[0] = parent;
                        return have;
                    }
                }
            }
        }
        return null;
    }

    public static ULocale acceptLanguage(String acceptLanguageList, boolean[] fallback) { return acceptLanguage(acceptLanguageList, getAvailableLocales(), fallback); }
    public static ULocale acceptLanguage(ULocale[] acceptLanguageList, boolean[] fallback) { return acceptLanguage(acceptLanguageList, getAvailableLocales(), fallback); }

    // ---- keywords and extensions ----
    public Iterator<String> getKeywords() {
        return mKeywords.isEmpty() ? null : Collections.unmodifiableSet(mKeywords.keySet()).iterator();
    }
    public static Iterator<String> getKeywords(String localeID) { return new ULocale(localeID).getKeywords(); }
    public String getKeywordValue(String keywordName) { return mKeywords.get(keywordName.toLowerCase(Locale.ROOT)); }
    public static String getKeywordValue(String localeID, String keywordName) { return new ULocale(localeID).getKeywordValue(keywordName); }

    public ULocale setKeywordValue(String keyword, String value) {
        String key = keyword.trim().toLowerCase(Locale.ROOT);
        TreeMap<String, String> m = new TreeMap<String, String>(mKeywords);
        if (value == null || value.length() == 0) m.remove(key); else m.put(key, value.trim());
        StringBuilder sb = new StringBuilder(getBaseName());
        char sep = '@';
        for (Map.Entry<String, String> e : m.entrySet()) {
            sb.append(sep).append(e.getKey()).append('=').append(e.getValue());
            sep = ';';
        }
        return new ULocale(sb.toString());
    }
    public static String setKeywordValue(String localeID, String keyword, String value) { return new ULocale(localeID).setKeywordValue(keyword, value).toString(); }

    public Set<Character> getExtensionKeys() { return mLocale.getExtensionKeys(); }
    public String getExtension(char key) { return mLocale.getExtension(key); }
    public Set<String> getUnicodeLocaleAttributes() { return mLocale.getUnicodeLocaleAttributes(); }
    public Set<String> getUnicodeLocaleKeys() { return mLocale.getUnicodeLocaleKeys(); }
    public String getUnicodeLocaleType(String key) { return mLocale.getUnicodeLocaleType(key); }

    // BCP-47 <-> legacy keyword names (CLDR bcp47/*.xml)
    private static final String[] KEYS = {
        "ca", "calendar", "co", "collation", "cu", "currency", "nu", "numbers", "tz", "timezone", "hc", "hours", "ms", "measure",
        "ka", "colalternate", "kb", "colbackwards", "kc", "colcaselevel", "kf", "colcasefirst", "kk", "colnormalization",
        "kn", "colnumeric", "kr", "colreorder", "ks", "colstrength", "kv", "maxvariable" };
    private static final String[] TYPES = {
        "gregory", "gregorian", "ethioaa", "ethiopic-amete-alem", "islamicc", "islamic-civil", "dict", "dictionary", "gb2312", "gb2312han",
        "phonebk", "phonebook", "trad", "traditional", "true", "yes", "false", "no", "level1", "primary", "level2", "secondary",
        "level3", "tertiary", "level4", "quaternary", "identic", "identical" };

    private static String toLegacy(String unicodeKey) {
        for (int i = 0; i < KEYS.length; i += 2) if (KEYS[i].equals(unicodeKey)) return KEYS[i + 1];
        return unicodeKey;
    }
    private static String toLegacyValue(String type) {
        if (type.equals("traditio")) return "traditional";
        for (int i = 0; i < TYPES.length; i += 2) if (TYPES[i].equals(type)) return TYPES[i + 1];
        return type;
    }
    private static boolean isAlnum(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!(c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '-')) return false;
        }
        return s.length() > 0;
    }
    public static String toLegacyKey(String keyword) {
        String k = keyword.toLowerCase(Locale.ROOT);
        String r = toLegacy(k);
        return isAlnum(r) ? r : null;
    }
    public static String toUnicodeLocaleKey(String keyword) {
        String k = keyword.toLowerCase(Locale.ROOT);
        for (int i = 1; i < KEYS.length; i += 2) if (KEYS[i].equals(k)) return KEYS[i - 1];
        return k.length() == 2 && isAlnum(k) ? k : null;
    }
    public static String toLegacyType(String keyword, String value) {
        String v = value.toLowerCase(Locale.ROOT);
        return isAlnum(v.replace('_', '-').replace('/', '-')) ? toLegacyValue(v) : null;
    }
    public static String toUnicodeLocaleType(String keyword, String value) {
        String v = value.toLowerCase(Locale.ROOT);
        if (v.equals("traditional") && "co".equals(toUnicodeLocaleKey(keyword))) return "trad";
        for (int i = 1; i < TYPES.length; i += 2) if (TYPES[i].equals(v)) return TYPES[i - 1];
        return isAlnum(v) && v.length() >= 3 ? v : null;
    }

    /** jbr [compat API 24]: java.util.Locale.Builder with ULocale in and out. */
    public static final class Builder {
        private final Locale.Builder mB = new Locale.Builder();

        public Builder() { }

        public Builder setLocale(ULocale locale) {
            try { mB.setLocale(locale.toLocale()); } catch (java.util.IllformedLocaleException e) { throw wrap(e); }
            return this;
        }
        public Builder setLanguageTag(String languageTag) {
            try { mB.setLanguageTag(languageTag); } catch (java.util.IllformedLocaleException e) { throw wrap(e); }
            return this;
        }
        public Builder setLanguage(String language) {
            try { mB.setLanguage(language); } catch (java.util.IllformedLocaleException e) { throw wrap(e); }
            return this;
        }
        public Builder setScript(String script) {
            try { mB.setScript(script); } catch (java.util.IllformedLocaleException e) { throw wrap(e); }
            return this;
        }
        public Builder setRegion(String region) {
            try { mB.setRegion(region); } catch (java.util.IllformedLocaleException e) { throw wrap(e); }
            return this;
        }
        public Builder setVariant(String variant) {
            try { mB.setVariant(variant); } catch (java.util.IllformedLocaleException e) { throw wrap(e); }
            return this;
        }
        public Builder setExtension(char key, String value) {
            try { mB.setExtension(key, value); } catch (java.util.IllformedLocaleException e) { throw wrap(e); }
            return this;
        }
        public Builder setUnicodeLocaleKeyword(String key, String type) {
            try { mB.setUnicodeLocaleKeyword(key, type); } catch (java.util.IllformedLocaleException e) { throw wrap(e); }
            return this;
        }
        public Builder addUnicodeLocaleAttribute(String attribute) {
            try { mB.addUnicodeLocaleAttribute(attribute); } catch (java.util.IllformedLocaleException e) { throw wrap(e); }
            return this;
        }
        public Builder removeUnicodeLocaleAttribute(String attribute) {
            try { mB.removeUnicodeLocaleAttribute(attribute); } catch (java.util.IllformedLocaleException e) { throw wrap(e); }
            return this;
        }
        private static IllformedLocaleException wrap(java.util.IllformedLocaleException e) { return new IllformedLocaleException(e.getMessage(), e.getErrorIndex()); }
        public Builder clear() { mB.clear(); return this; }
        public Builder clearExtensions() { mB.clearExtensions(); return this; }
        public ULocale build() { return forLocale(mB.build()); }
    }

    @Override public String toString() {
        StringBuilder sb = new StringBuilder(getBaseName());
        appendKeywords(sb);
        return sb.toString();
    }
    @Override public boolean equals(Object o) { return o instanceof ULocale && ((ULocale) o).toString().equals(toString()); }
    @Override public int hashCode() { return toString().hashCode(); }
    public int compareTo(ULocale o) { return toString().compareTo(o.toString()); }

    // ---- keyword display names from the device ICU4C ----
    public static String getDisplayKeyword(String keyword) { return getDisplayKeyword(keyword, getDefault(Category.DISPLAY)); }
    public static String getDisplayKeyword(String keyword, String displayLocaleID) {
        return android.icu.impl.IcuNative.displayKeyword(keyword, displayLocaleID);
    }
    public static String getDisplayKeyword(String keyword, ULocale displayLocale) { return getDisplayKeyword(keyword, displayLocale.toString()); }
    public String getDisplayKeywordValue(String keyword) { return getDisplayKeywordValue(keyword, getDefault(Category.DISPLAY)); }
    public String getDisplayKeywordValue(String keyword, ULocale displayLocale) {
        return getDisplayKeywordValue(toString(), keyword, displayLocale.toString());
    }
    public static String getDisplayKeywordValue(String localeID, String keyword, String displayLocaleID) {
        return android.icu.impl.IcuNative.displayKeywordValue(localeID, keyword, displayLocaleID);
    }
    public static String getDisplayKeywordValue(String localeID, String keyword, ULocale displayLocale) {
        return getDisplayKeywordValue(localeID, keyword, displayLocale.toString());
    }
}
