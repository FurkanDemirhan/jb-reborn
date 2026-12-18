/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.util;

import java.util.Locale;

/** jbr [compat API 24], hand-written: ULocale over java.util.Locale (no ICU4J on this platform). */
public final class ULocale implements java.io.Serializable, Comparable<ULocale> {
    public static final ULocale ROOT = new ULocale("");
    public static final ULocale ENGLISH = new ULocale(Locale.ENGLISH);
    public static final ULocale US = new ULocale(Locale.US);
    private final Locale mLocale;
    private final String mScript;

    public ULocale(String localeID) { this(fromId(localeID)); }
    private ULocale(Locale l) { this(l, ""); }
    private ULocale(Locale l, String script) { mLocale = l; mScript = script == null ? "" : script; }
    private static Locale fromId(String id) {
        if (id == null || id.length() == 0) return new Locale("");
        String[] p = id.replace('-', '_').split("_");
        return p.length == 1 ? new Locale(p[0]) : p.length == 2 ? new Locale(p[0], p[1]) : new Locale(p[0], p[1], p[2]);
    }

    public static ULocale forLocale(Locale loc) { return loc == null ? null : new ULocale(loc); }
    /** Android 10 public: the locale for a BCP-47 language tag, parsed like java.util.Locale.forLanguageTag. */
    public static ULocale forLanguageTag(String languageTag) { return new ULocale(Locale.forLanguageTag(languageTag)); }
    public static ULocale getDefault() { return new ULocale(Locale.getDefault()); }
    public Locale toLocale() { return mLocale; }
    public String getLanguage() { return mLocale.getLanguage(); }
    public String getCountry() { return mLocale.getCountry(); }
    public String getVariant() { return mLocale.getVariant(); }
    public String getScript() { return mScript; }
    public String getName() { return toString(); }
    public String getBaseName() { return toString(); }
    public String toLanguageTag() { return mLocale.toString().replace('_', '-'); }
    /** jbr [compat API 24]: this locale's name written in displayLocale (java.util.Locale naming). */
    public String getDisplayName(ULocale displayLocale) { return mLocale.getDisplayName(displayLocale.toLocale()); }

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
        else if (l.length() == 0) s = "";
        else s = "Latn";
        return new ULocale(loc.mLocale, loc.mScript.length() > 0 ? loc.mScript : s);
    }

    @Override public String toString() { return mLocale.toString(); }
    @Override public boolean equals(Object o) { return o instanceof ULocale && ((ULocale) o).mLocale.equals(mLocale) && ((ULocale) o).mScript.equals(mScript); }
    @Override public int hashCode() { return mLocale.hashCode() * 31 + mScript.hashCode(); }
    public int compareTo(ULocale o) { return toString().compareTo(o.toString()); }
}
