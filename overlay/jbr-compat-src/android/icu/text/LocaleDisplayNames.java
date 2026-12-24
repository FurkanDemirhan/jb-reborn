/* jbr [compat API 24], hand-written: names come from java.util.Locale (ICU4C display names); no dialect names. */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public abstract class LocaleDisplayNames {
    public enum DialectHandling { STANDARD_NAMES, DIALECT_NAMES }

    public static class UiListItem {
        public final ULocale minimized, modified;
        public final String nameInDisplayLocale, nameInSelf;
        public UiListItem(ULocale minimized, ULocale modified, String nameInDisplayLocale, String nameInSelf) {
            this.minimized = minimized; this.modified = modified;
            this.nameInDisplayLocale = nameInDisplayLocale; this.nameInSelf = nameInSelf;
        }
        public static Comparator<UiListItem> getComparator(final Comparator<Object> comparator, final boolean inSelf) {
            return new Comparator<UiListItem>() {
                public int compare(UiListItem a, UiListItem b) {
                    return inSelf ? comparator.compare(a.nameInSelf, b.nameInSelf) : comparator.compare(a.nameInDisplayLocale, b.nameInDisplayLocale);
                }
            };
        }
        @Override public boolean equals(Object o) {
            if (!(o instanceof UiListItem)) return false;
            UiListItem u = (UiListItem) o;
            return u.minimized.equals(minimized) && u.modified.equals(modified) && u.nameInDisplayLocale.equals(nameInDisplayLocale) && u.nameInSelf.equals(nameInSelf);
        }
        @Override public int hashCode() { return modified.hashCode(); }
        @Override public String toString() { return "{" + minimized + ", " + modified + ", " + nameInDisplayLocale + ", " + nameInSelf + "}"; }
    }

    LocaleDisplayNames() { }

    public static LocaleDisplayNames getInstance(ULocale locale) { return new Impl(locale, DialectHandling.STANDARD_NAMES, DisplayContext.CAPITALIZATION_NONE); }
    public static LocaleDisplayNames getInstance(Locale locale) { return getInstance(ULocale.forLocale(locale)); }
    public static LocaleDisplayNames getInstance(ULocale locale, DialectHandling dialectHandling) {
        return new Impl(locale, dialectHandling, DisplayContext.CAPITALIZATION_NONE);
    }
    public static LocaleDisplayNames getInstance(ULocale locale, DisplayContext... contexts) {
        DialectHandling dialect = DialectHandling.STANDARD_NAMES;
        DisplayContext caps = DisplayContext.CAPITALIZATION_NONE;
        for (DisplayContext c : contexts) {
            if (c == DisplayContext.DIALECT_NAMES) dialect = DialectHandling.DIALECT_NAMES;
            else if (c.type() == DisplayContext.Type.CAPITALIZATION) caps = c;
        }
        return new Impl(locale, dialect, caps);
    }
    public static LocaleDisplayNames getInstance(Locale locale, DisplayContext... contexts) { return getInstance(ULocale.forLocale(locale), contexts); }

    public abstract ULocale getLocale();
    public abstract DialectHandling getDialectHandling();
    public abstract DisplayContext getContext(DisplayContext.Type type);
    public abstract String localeDisplayName(ULocale locale);
    public abstract String localeDisplayName(Locale locale);
    public abstract String localeDisplayName(String localeId);
    public abstract String languageDisplayName(String lang);
    public abstract String scriptDisplayName(String script);
    public abstract String regionDisplayName(String regionCode);
    public abstract String variantDisplayName(String variant);
    // jbr [compat API 24]: locale keyword names from the system ICU4C
    public String keyDisplayName(String key) { return android.icu.impl.IcuNative.displayKeyword(key, getLocale().toString()); }
    public String keyValueDisplayName(String key, String value) {
        return android.icu.impl.IcuNative.displayKeywordValue("@" + key + "=" + value, key, getLocale().toString());
    }
    public abstract List<UiListItem> getUiListCompareWholeItems(Set<ULocale> localeSet, Comparator<UiListItem> comparator);
    public List<UiListItem> getUiList(Set<ULocale> localeSet, boolean inSelf, Comparator<Object> collator) {
        return getUiListCompareWholeItems(localeSet, UiListItem.getComparator(collator, inSelf));
    }

    private static final class Impl extends LocaleDisplayNames {
        private final ULocale mLocale;
        private final DialectHandling mDialect;
        private final DisplayContext mCapitalization;
        Impl(ULocale locale, DialectHandling dialect, DisplayContext capitalization) { mLocale = locale; mDialect = dialect; mCapitalization = capitalization; }

        private String fix(String name) {
            StringBuffer sb = new StringBuffer(name);
            DisplayContext.capitalize(mCapitalization, sb, 0);
            return sb.toString();
        }
        public ULocale getLocale() { return mLocale; }
        public DialectHandling getDialectHandling() { return mDialect; }
        public DisplayContext getContext(DisplayContext.Type type) {
            return type == DisplayContext.Type.CAPITALIZATION ? mCapitalization
                    : type == DisplayContext.Type.DIALECT_HANDLING ? (mDialect == DialectHandling.DIALECT_NAMES ? DisplayContext.DIALECT_NAMES : DisplayContext.STANDARD_NAMES)
                    : type == DisplayContext.Type.DISPLAY_LENGTH ? DisplayContext.LENGTH_FULL : DisplayContext.SUBSTITUTE;
        }
        public String localeDisplayName(ULocale locale) { return fix(locale.getDisplayName(mLocale)); }
        public String localeDisplayName(Locale locale) { return localeDisplayName(ULocale.forLocale(locale)); }
        public String localeDisplayName(String localeId) { return localeDisplayName(new ULocale(localeId)); }
        public String languageDisplayName(String lang) {
            // "root" and "mul_..." style ids are not languages: ICU returns them unchanged
            return lang.equals("root") || lang.indexOf('_') >= 0 ? lang : fix(new Locale(lang).getDisplayLanguage(mLocale.toLocale()));
        }
        public String scriptDisplayName(String script) {
            return script.length() == 4 ? fix(new ULocale("und_" + script).getDisplayScript(mLocale)) : script;
        }
        public String regionDisplayName(String regionCode) { return fix(new Locale("", regionCode).getDisplayCountry(mLocale.toLocale())); }
        public String variantDisplayName(String variant) { return fix(new Locale("", "", variant).getDisplayVariant(mLocale.toLocale())); }
        public List<UiListItem> getUiListCompareWholeItems(Set<ULocale> localeSet, Comparator<UiListItem> comparator) {
            List<UiListItem> l = new ArrayList<UiListItem>();
            for (ULocale u : localeSet) {
                l.add(new UiListItem(ULocale.minimizeSubtags(u), u, fix(u.getDisplayName(mLocale)), fix(u.getDisplayName(u))));
            }
            Collections.sort(l, comparator);
            return l;
        }
    }
}
