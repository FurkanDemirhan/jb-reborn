/*
 * jbr [compat API 24], hand-written: android.icu SimpleDateFormat over java.text.SimpleDateFormat.
 * Pattern letters are java.text's; ICU-only letters are not supported (shortcut).
 */
package android.icu.text;

import android.icu.util.ULocale;
import java.util.Date;
import java.util.Locale;

public class SimpleDateFormat extends DateFormat {
    public SimpleDateFormat() { super(new java.text.SimpleDateFormat()); }
    public SimpleDateFormat(String pattern) { super(new java.text.SimpleDateFormat(pattern)); }
    public SimpleDateFormat(String pattern, Locale locale) { super(new java.text.SimpleDateFormat(pattern, locale)); }
    public SimpleDateFormat(String pattern, ULocale locale) { this(pattern, locale.toLocale()); }
    private java.text.SimpleDateFormat sdf() { return (java.text.SimpleDateFormat) mFmt; }
    public void applyPattern(String pattern) { sdf().applyPattern(pattern); }
    public String toPattern() { return sdf().toPattern(); }
    public void set2DigitYearStart(Date startDate) { sdf().set2DigitYearStart(startDate); }
    public Date get2DigitYearStart() { return sdf().get2DigitYearStart(); }
}
