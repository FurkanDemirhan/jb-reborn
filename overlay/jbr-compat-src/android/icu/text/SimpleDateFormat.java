/*
 * jbr [compat API 24], hand-written: android.icu SimpleDateFormat over java.text.SimpleDateFormat.
 * Pattern letters are java.text's; ICU-only letters are not supported (shortcut).
 */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.Date;
import java.util.Locale;

public class SimpleDateFormat extends DateFormat {
    private static final long serialVersionUID = 1L;
    public SimpleDateFormat() { super(new java.text.SimpleDateFormat()); }
    public SimpleDateFormat(String pattern) { super(new java.text.SimpleDateFormat(pattern)); }
    public SimpleDateFormat(String pattern, Locale locale) { super(new java.text.SimpleDateFormat(pattern, locale), locale); }
    public SimpleDateFormat(String pattern, ULocale locale) { this(pattern, locale.toLocale()); }
    private java.text.SimpleDateFormat sdf() { return (java.text.SimpleDateFormat) mFmt; }
    public void applyPattern(String pattern) { sdf().applyPattern(pattern); }
    public String toPattern() { return sdf().toPattern(); }
    public void set2DigitYearStart(Date startDate) { sdf().set2DigitYearStart(startDate); }
    public Date get2DigitYearStart() { return sdf().get2DigitYearStart(); }
    public String toLocalizedPattern() { return sdf().toLocalizedPattern(); }
    public void applyLocalizedPattern(String pattern) { sdf().applyLocalizedPattern(pattern); }
    public DateFormatSymbols getDateFormatSymbols() { return new DateFormatSymbols(sdf().getDateFormatSymbols(), mLocale); }
    protected DateFormatSymbols getSymbols() { return getDateFormatSymbols(); }
    public void setDateFormatSymbols(DateFormatSymbols newFormatSymbols) { sdf().setDateFormatSymbols(newFormatSymbols.jbrSymbols()); }

    protected DateFormat.Field patternCharToDateFormatField(char ch) {
        int i = "GyMdkHmsSEDFwWahKz".indexOf(ch);
        DateFormat.Field[] f = { Field.ERA, Field.YEAR, Field.MONTH, Field.DAY_OF_MONTH, Field.HOUR_OF_DAY1, Field.HOUR_OF_DAY0, Field.MINUTE,
                Field.SECOND, Field.MILLISECOND, Field.DAY_OF_WEEK, Field.DAY_OF_YEAR, Field.DAY_OF_WEEK_IN_MONTH, Field.WEEK_OF_YEAR,
                Field.WEEK_OF_MONTH, Field.AM_PM, Field.HOUR1, Field.HOUR0, Field.TIME_ZONE };
        return i >= 0 ? f[i] : ch == 'L' ? Field.MONTH : ch == 'c' ? Field.DAY_OF_WEEK : null;
    }
}
