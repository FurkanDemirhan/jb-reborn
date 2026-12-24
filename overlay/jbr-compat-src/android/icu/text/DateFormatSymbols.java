/* jbr [compat API 24]: android.icu DateFormatSymbols over java.text.DateFormatSymbols and libcore.icu.LocaleData. */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.Locale;
import libcore.icu.LocaleData;

public class DateFormatSymbols implements Cloneable, java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final int FORMAT = 0, STANDALONE = 1;
    public static final int ABBREVIATED = 0, WIDE = 1, NARROW = 2, SHORT = 3;

    private java.text.DateFormatSymbols mSyms;
    private Locale mLocale;
    private String[] mYearNames, mZodiacNames;
    private final java.util.HashMap<String, String[]> mSet = new java.util.HashMap<String, String[]>();

    public DateFormatSymbols() { this(Locale.getDefault()); }
    public DateFormatSymbols(Locale locale) { mLocale = locale; mSyms = new java.text.DateFormatSymbols(locale); }
    public DateFormatSymbols(ULocale locale) { this(locale.toLocale()); }
    DateFormatSymbols(java.text.DateFormatSymbols syms, Locale locale) { mSyms = syms; mLocale = locale; }
    java.text.DateFormatSymbols jbrSymbols() { return mSyms; }

    public static DateFormatSymbols getInstance() { return new DateFormatSymbols(); }
    public static DateFormatSymbols getInstance(Locale locale) { return new DateFormatSymbols(locale); }
    public static DateFormatSymbols getInstance(ULocale locale) { return new DateFormatSymbols(locale); }
    public static Locale[] getAvailableLocales() { return java.text.DateFormatSymbols.getAvailableLocales(); }

    public String[] getEras() { return mSyms.getEras(); }
    public void setEras(String[] eras) { mSyms.setEras(eras); }
    public String[] getAmPmStrings() { return mSyms.getAmPmStrings(); }
    public void setAmPmStrings(String[] ampms) { mSyms.setAmPmStrings(ampms); }
    public String[] getMonths() { return mSyms.getMonths(); }
    public void setMonths(String[] months) { mSyms.setMonths(months); }
    public String[] getShortMonths() { return mSyms.getShortMonths(); }
    public void setShortMonths(String[] months) { mSyms.setShortMonths(months); }
    public String[] getWeekdays() { return mSyms.getWeekdays(); }
    public void setWeekdays(String[] weekdays) { mSyms.setWeekdays(weekdays); }
    public String[] getShortWeekdays() { return mSyms.getShortWeekdays(); }
    public void setShortWeekdays(String[] weekdays) { mSyms.setShortWeekdays(weekdays); }
    public String[][] getZoneStrings() { return mSyms.getZoneStrings(); }
    public void setZoneStrings(String[][] strings) { mSyms.setZoneStrings(strings); }
    public String getLocalPatternChars() { return mSyms.getLocalPatternChars(); }
    public void setLocalPatternChars(String chars) { mSyms.setLocalPatternChars(chars); }

    public String[] getMonths(int context, int width) {
        String[] set = mSet.get("M" + context + width);
        if (set != null) return set.clone();
        LocaleData d = LocaleData.get(mLocale);
        boolean alone = context == STANDALONE;
        if (width == NARROW) return (alone ? d.tinyStandAloneMonthNames : d.tinyMonthNames).clone();
        if (!alone) return width == WIDE ? getMonths() : getShortMonths();
        return (width == WIDE ? d.longStandAloneMonthNames : d.shortStandAloneMonthNames).clone();
    }

    public void setMonths(String[] months, int context, int width) {
        mSet.put("M" + context + width, months.clone());
        if (context == FORMAT && width == WIDE) setMonths(months);
        if (context == FORMAT && width == ABBREVIATED) setShortMonths(months);
    }

    public String[] getWeekdays(int context, int width) {
        String[] set = mSet.get("E" + context + width);
        if (set != null) return set.clone();
        LocaleData d = LocaleData.get(mLocale);
        boolean alone = context == STANDALONE;
        if (width == NARROW) return (alone ? d.tinyStandAloneWeekdayNames : d.tinyWeekdayNames).clone();
        if (!alone) return width == WIDE ? getWeekdays() : getShortWeekdays();
        return (width == WIDE ? d.longStandAloneWeekdayNames : d.shortStandAloneWeekdayNames).clone();
    }

    public void setWeekdays(String[] weekdays, int context, int width) {
        mSet.put("E" + context + width, weekdays.clone());
        if (context == FORMAT && width == WIDE) setWeekdays(weekdays);
        if (context == FORMAT && width == ABBREVIATED) setShortWeekdays(weekdays);
    }

    // the Gregorian calendar (the only one here) has no cyclic year or zodiac names: null, as ICU returns
    public String[] getYearNames(int context, int width) { return mYearNames == null ? null : mYearNames.clone(); }
    public void setYearNames(String[] yearNames, int context, int width) { if (context == FORMAT && width == ABBREVIATED) mYearNames = yearNames.clone(); }
    public String[] getZodiacNames(int context, int width) { return mZodiacNames == null ? null : mZodiacNames.clone(); }
    public void setZodiacNames(String[] zodiacNames, int context, int width) { if (context == FORMAT && width == ABBREVIATED) mZodiacNames = zodiacNames.clone(); }

    @Override public Object clone() { return copy(); }
    private DateFormatSymbols copy() {
        DateFormatSymbols c = new DateFormatSymbols((java.text.DateFormatSymbols) mSyms.clone(), mLocale);
        c.mSet.putAll(mSet);
        return c;
    }
    @Override public boolean equals(Object o) { return o instanceof DateFormatSymbols && ((DateFormatSymbols) o).mSyms.equals(mSyms); }
    @Override public int hashCode() { return mSyms.hashCode(); }

    // ---- jbr [compat API 24]: wide era and quarter names from the system ICU4C (UDateFormatSymbolType) ----
    private static final int UDAT_ERA_NAMES = 7, UDAT_QUARTERS = 16, UDAT_SHORT_QUARTERS = 17,
            UDAT_STANDALONE_QUARTERS = 18, UDAT_STANDALONE_SHORT_QUARTERS = 19;

    public String[] getEraNames() {
        String[] set = mSet.get("G");
        return set != null ? set.clone() : android.icu.impl.IcuNative.dateSymbols(mLocale.toString(), UDAT_ERA_NAMES);
    }
    public void setEraNames(String[] newEraNames) { mSet.put("G", newEraNames.clone()); }

    public String[] getQuarters(int context, int width) {
        if ((context != FORMAT && context != STANDALONE) || (width != WIDE && width != ABBREVIATED)) return null;
        String[] set = mSet.get("Q" + context + width);
        if (set != null) return set.clone();
        int type = context == FORMAT ? (width == WIDE ? UDAT_QUARTERS : UDAT_SHORT_QUARTERS)
                : (width == WIDE ? UDAT_STANDALONE_QUARTERS : UDAT_STANDALONE_SHORT_QUARTERS);
        return android.icu.impl.IcuNative.dateSymbols(mLocale.toString(), type);
    }
    public void setQuarters(String[] newQuarters, int context, int width) {
        if ((context == FORMAT || context == STANDALONE) && (width == WIDE || width == ABBREVIATED)) {
            mSet.put("Q" + context + width, newQuarters.clone());
        }
    }

    /** Reloads every symbol for the locale. */
    protected void initializeData(ULocale desiredLocale, String type) {
        mLocale = desiredLocale.toLocale();
        mSyms = new java.text.DateFormatSymbols(mLocale);
        mSet.clear();
        mYearNames = null;
        mZodiacNames = null;
    }
}
