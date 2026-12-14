/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

import android.icu.util.Calendar;
import android.icu.util.TimeZone;
import android.icu.util.ULocale;
import java.text.FieldPosition;
import java.text.ParsePosition;
import java.util.Date;
import java.util.Locale;

/** jbr [compat API 24], hand-written: android.icu DateFormat over java.text.SimpleDateFormat; skeletons are mapped to patterns. */
public class DateFormat extends java.text.Format {
    public static final int FULL = 0, LONG = 1, MEDIUM = 2, SHORT = 3, DEFAULT = MEDIUM, NONE = -1;
    public enum HourCycle { HOUR_CYCLE_11, HOUR_CYCLE_12, HOUR_CYCLE_23, HOUR_CYCLE_24 }
    final java.text.DateFormat mFmt;
    DateFormat(java.text.DateFormat f) { mFmt = f; }

    public static DateFormat getInstanceForSkeleton(String skeleton) { return getInstanceForSkeleton(skeleton, Locale.getDefault()); }
    public static DateFormat getInstanceForSkeleton(String skeleton, ULocale l) { return getInstanceForSkeleton(skeleton, l.toLocale()); }
    public static DateFormat getInstanceForSkeleton(String skeleton, Locale l) {
        return new DateFormat(new java.text.SimpleDateFormat(DateTimePatternGenerator.bestPattern(skeleton), l));
    }
    public static DateFormat getDateInstance(int style, Locale l) { return new DateFormat(java.text.DateFormat.getDateInstance(style, l)); }
    public static DateFormat getTimeInstance(int style, Locale l) { return new DateFormat(java.text.DateFormat.getTimeInstance(style, l)); }
    public static DateFormat getDateTimeInstance(int d, int t, Locale l) { return new DateFormat(java.text.DateFormat.getDateTimeInstance(d, t, l)); }
    public static DateFormat getDateTimeInstance(int d, int t) { return new DateFormat(java.text.DateFormat.getDateTimeInstance(d, t)); }
    public static DateFormat getDateTimeInstance() { return new DateFormat(java.text.DateFormat.getDateTimeInstance()); }

    /** jbr [compat API 24]: java.text's locales. */
    public static Locale[] getAvailableLocales() { return java.text.DateFormat.getAvailableLocales(); }
    /** jbr [compat API 24]: a view of the underlying java.util.Calendar (anonymous subclass: the ctor is protected). */
    public Calendar getCalendar() { return new Calendar(mFmt.getCalendar()) { }; }

    public final String format(Date d) { return mFmt.format(d); }
    @Override public StringBuffer format(Object o, StringBuffer to, FieldPosition pos) { return mFmt.format(o, to, pos); }
    @Override public Object parseObject(String s, ParsePosition pos) { return mFmt.parseObject(s, pos); }
    public Date parse(String s) throws java.text.ParseException { return mFmt.parse(s); }
    public void setTimeZone(TimeZone tz) { mFmt.setTimeZone(tz.jbrToJava()); }
    public void setContext(DisplayContext c) { }
    public void setLenient(boolean b) { mFmt.setLenient(b); }
}
