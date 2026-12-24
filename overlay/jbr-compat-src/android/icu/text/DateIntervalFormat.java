/* jbr [compat API 24], hand-written: android.icu DateIntervalFormat over libcore.icu.DateIntervalFormat (ICU4C udtitvfmt). */
package android.icu.text;

import android.icu.util.Calendar;
import android.icu.util.DateInterval;
import android.icu.util.TimeZone;
import android.icu.util.ULocale;
import java.text.FieldPosition;
import java.text.ParsePosition;
import java.util.Locale;

public class DateIntervalFormat extends UFormat {
    private static final long serialVersionUID = 1L;
    private final String mSkeleton;
    private final Locale mLocale;
    private java.util.TimeZone mZone = java.util.TimeZone.getDefault();

    private DateIntervalFormat(String skeleton, Locale locale) { mSkeleton = skeleton; mLocale = locale; }
    public static final DateIntervalFormat getInstance(String skeleton) { return getInstance(skeleton, Locale.getDefault()); }
    public static final DateIntervalFormat getInstance(String skeleton, Locale locale) { return new DateIntervalFormat(skeleton, locale); }
    public static final DateIntervalFormat getInstance(String skeleton, ULocale locale) { return getInstance(skeleton, locale.toLocale()); }

    public DateFormat getDateFormat() { return DateFormat.getInstanceForSkeleton(mSkeleton, mLocale); }
    public TimeZone getTimeZone() { return TimeZone.jbrWrap(mZone); }
    public void setTimeZone(TimeZone zone) { mZone = zone.jbrToJava(); }

    public final StringBuffer format(DateInterval dtInterval, StringBuffer appendTo, FieldPosition fieldPosition) {
        return appendTo.append(libcore.icu.DateIntervalFormat.formatSkeleton(mSkeleton, mLocale, mZone, dtInterval.getFromDate(), dtInterval.getToDate()));
    }
    public final StringBuffer format(Calendar fromCalendar, Calendar toCalendar, StringBuffer appendTo, FieldPosition pos) {
        return appendTo.append(libcore.icu.DateIntervalFormat.formatSkeleton(mSkeleton, mLocale, fromCalendar.jbrCalendar().getTimeZone(),
                fromCalendar.getTimeInMillis(), toCalendar.getTimeInMillis()));
    }
    public final StringBuffer format(Object obj, StringBuffer appendTo, FieldPosition fieldPosition) {
        if (!(obj instanceof DateInterval)) throw new IllegalArgumentException("Cannot format given Object (" + (obj == null ? null : obj.getClass().getName()) + ") as a DateInterval");
        return format((DateInterval) obj, appendTo, fieldPosition);
    }
    public Object parseObject(String source, ParsePosition parsePosition) { throw new UnsupportedOperationException("parsing is not supported"); }
}
