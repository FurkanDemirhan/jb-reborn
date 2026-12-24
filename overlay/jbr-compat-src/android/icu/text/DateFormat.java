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
public class DateFormat extends UFormat {
    private static final long serialVersionUID = 1L;
    public static final int FULL = 0, LONG = 1, MEDIUM = 2, SHORT = 3, DEFAULT = MEDIUM, NONE = -1;
    public enum HourCycle { HOUR_CYCLE_11, HOUR_CYCLE_12, HOUR_CYCLE_23, HOUR_CYCLE_24 }
    final java.text.DateFormat mFmt;
    private DisplayContext mContext = DisplayContext.CAPITALIZATION_NONE;
    // jbr [compat API 24]: Android 10's protected state; getCalendar()/getNumberFormat() return these
    protected Calendar calendar;
    protected NumberFormat numberFormat;
    private final java.util.EnumSet<BooleanAttribute> mAttributes = java.util.EnumSet.allOf(BooleanAttribute.class);
    Locale mLocale = Locale.getDefault();
    DateFormat(java.text.DateFormat f) {
        mFmt = f;
        calendar = new Calendar(f.getCalendar()) { };
        numberFormat = NumberFormat.wrap(f.getNumberFormat());
    }
    DateFormat(java.text.DateFormat f, Locale locale) {
        this(f);
        mLocale = locale;
    }

    public enum BooleanAttribute { PARSE_ALLOW_WHITESPACE, PARSE_ALLOW_NUMERIC, PARSE_MULTIPLE_PATTERNS_FOR_MATCH, PARSE_PARTIAL_LITERAL_MATCH }

    /** shortcut: stored and reported only; parsing is java.text's, which has a single lenient switch. */
    public DateFormat setBooleanAttribute(BooleanAttribute key, boolean value) {
        if (value) mAttributes.add(key);
        else mAttributes.remove(key);
        return this;
    }
    public boolean getBooleanAttribute(BooleanAttribute key) { return mAttributes.contains(key); }

    /** The locale of a calendar java.text cannot name the fields of (Hebrew, Islamic...), else null. */
    private String icuLocale() {
        String type = mFmt.getCalendar() instanceof android.icu.util.JbrIcuCalendar
                ? ((android.icu.util.JbrIcuCalendar) mFmt.getCalendar()).type() : null;
        return type == null ? null : mLocale.toString() + "@calendar=" + type;
    }
    private String pattern() { return ((java.text.SimpleDateFormat) mFmt).toPattern(); }

    public static class Field extends java.text.Format.Field {
        private static final long serialVersionUID = 1L;
        private static final java.util.ArrayList<Field> ALL = new java.util.ArrayList<Field>();
        private final int mCalendarField;
        private final transient java.text.DateFormat.Field mJava;

        protected Field(String name, int calendarField) {
            super(name);
            mCalendarField = calendarField;
            mJava = null;
        }
        private Field(String name, int calendarField, java.text.DateFormat.Field java) {
            super(name);
            mCalendarField = calendarField;
            mJava = java;
            ALL.add(this);
        }
        public static final Field ERA = new Field("era", java.util.Calendar.ERA, java.text.DateFormat.Field.ERA);
        public static final Field YEAR = new Field("year", java.util.Calendar.YEAR, java.text.DateFormat.Field.YEAR);
        public static final Field MONTH = new Field("month", java.util.Calendar.MONTH, java.text.DateFormat.Field.MONTH);
        public static final Field DAY_OF_MONTH = new Field("day of month", java.util.Calendar.DAY_OF_MONTH, java.text.DateFormat.Field.DAY_OF_MONTH);
        public static final Field HOUR_OF_DAY1 = new Field("hour of day1", java.util.Calendar.HOUR_OF_DAY, java.text.DateFormat.Field.HOUR_OF_DAY1);
        public static final Field HOUR_OF_DAY0 = new Field("hour of day0", java.util.Calendar.HOUR_OF_DAY, java.text.DateFormat.Field.HOUR_OF_DAY0);
        public static final Field MINUTE = new Field("minute", java.util.Calendar.MINUTE, java.text.DateFormat.Field.MINUTE);
        public static final Field SECOND = new Field("second", java.util.Calendar.SECOND, java.text.DateFormat.Field.SECOND);
        public static final Field MILLISECOND = new Field("millisecond", java.util.Calendar.MILLISECOND, java.text.DateFormat.Field.MILLISECOND);
        public static final Field DAY_OF_WEEK = new Field("day of week", java.util.Calendar.DAY_OF_WEEK, java.text.DateFormat.Field.DAY_OF_WEEK);
        public static final Field DAY_OF_YEAR = new Field("day of year", java.util.Calendar.DAY_OF_YEAR, java.text.DateFormat.Field.DAY_OF_YEAR);
        public static final Field DAY_OF_WEEK_IN_MONTH = new Field("day of week in month", java.util.Calendar.DAY_OF_WEEK_IN_MONTH, java.text.DateFormat.Field.DAY_OF_WEEK_IN_MONTH);
        public static final Field WEEK_OF_YEAR = new Field("week of year", java.util.Calendar.WEEK_OF_YEAR, java.text.DateFormat.Field.WEEK_OF_YEAR);
        public static final Field WEEK_OF_MONTH = new Field("week of month", java.util.Calendar.WEEK_OF_MONTH, java.text.DateFormat.Field.WEEK_OF_MONTH);
        public static final Field AM_PM = new Field("am pm", java.util.Calendar.AM_PM, java.text.DateFormat.Field.AM_PM);
        public static final Field HOUR1 = new Field("hour1", java.util.Calendar.HOUR, java.text.DateFormat.Field.HOUR1);
        public static final Field HOUR0 = new Field("hour0", java.util.Calendar.HOUR, java.text.DateFormat.Field.HOUR0);
        public static final Field TIME_ZONE = new Field("time zone", -1, java.text.DateFormat.Field.TIME_ZONE);
        public static final Field YEAR_WOY = new Field("year woy", 17, null);
        public static final Field DOW_LOCAL = new Field("dow local", 18, null);
        public static final Field EXTENDED_YEAR = new Field("extended year", 19, null);
        public static final Field JULIAN_DAY = new Field("julian day", 20, null);
        public static final Field MILLISECONDS_IN_DAY = new Field("milliseconds in day", 21, null);
        public static final Field QUARTER = new Field("quarter", -1, null);
        public static final Field AM_PM_MIDNIGHT_NOON = new Field("am pm midnight noon", -1, null);
        public static final Field FLEXIBLE_DAY_PERIOD = new Field("flexible day period", -1, null);

        public int getCalendarField() { return mCalendarField; }

        public static Field ofCalendarField(int calendarField) {
            if (calendarField < 0 || calendarField >= java.util.Calendar.FIELD_COUNT + 6) throw new IllegalArgumentException("Calendar field number is out of range");
            for (Field f : ALL) if (f.mCalendarField == calendarField && f != HOUR_OF_DAY1 && f != HOUR1) return f;
            return null;
        }
        @Override protected Object readResolve() throws java.io.InvalidObjectException {
            for (Field f : ALL) if (f.getName().equals(getName())) return f;
            throw new java.io.InvalidObjectException("unknown attribute name");
        }
    }

    public static DateFormat getInstance() { return getDateTimeInstance(SHORT, SHORT, Locale.getDefault()); }
    public static DateFormat getInstance(Calendar cal) { return getInstance(cal, Locale.getDefault()); }
    public static DateFormat getInstance(Calendar cal, Locale locale) {
        DateFormat f = getDateTimeInstance(SHORT, SHORT, locale);
        f.setCalendar(cal);
        return f;
    }
    public static DateFormat getPatternInstance(String skeleton) { return getInstanceForSkeleton(skeleton); }
    public static DateFormat getPatternInstance(String skeleton, Locale locale) { return getInstanceForSkeleton(skeleton, locale); }
    public static DateFormat getPatternInstance(String skeleton, ULocale locale) { return getInstanceForSkeleton(skeleton, locale); }
    public static DateFormat getPatternInstance(Calendar cal, String skeleton, Locale locale) {
        DateFormat f = getInstanceForSkeleton(skeleton, locale);
        f.setCalendar(cal);
        return f;
    }
    public static DateFormat getPatternInstance(Calendar cal, String skeleton, ULocale locale) { return getPatternInstance(cal, skeleton, locale.toLocale()); }

    public static DateFormat getInstanceForSkeleton(String skeleton) { return getInstanceForSkeleton(skeleton, Locale.getDefault()); }
    public static DateFormat getInstanceForSkeleton(String skeleton, ULocale l) { return getInstanceForSkeleton(skeleton, l.toLocale()); }
    public static DateFormat getInstanceForSkeleton(String skeleton, Locale l) {
        return new DateFormat(new java.text.SimpleDateFormat(DateTimePatternGenerator.getInstance(l).getBestPattern(skeleton), l), l);
    }
    public static DateFormat getDateInstance(int style, Locale l) { return new DateFormat(java.text.DateFormat.getDateInstance(style, l), l); }
    public static DateFormat getTimeInstance(int style, Locale l) { return new DateFormat(java.text.DateFormat.getTimeInstance(style, l), l); }
    public static DateFormat getDateTimeInstance(int d, int t, Locale l) { return new DateFormat(java.text.DateFormat.getDateTimeInstance(d, t, l), l); }
    public static DateFormat getDateTimeInstance(int d, int t) { return new DateFormat(java.text.DateFormat.getDateTimeInstance(d, t)); }
    public static DateFormat getDateTimeInstance() { return new DateFormat(java.text.DateFormat.getDateTimeInstance()); }

    /** jbr [compat API 24]: java.text's locales. */
    public static Locale[] getAvailableLocales() { return java.text.DateFormat.getAvailableLocales(); }
    /** jbr [compat API 24]: a view of the underlying java.util.Calendar (anonymous subclass: the ctor is protected). */
    public Calendar getCalendar() { return calendar; }

    public final String format(Date d) { return format(d, new StringBuffer(), new FieldPosition(0)).toString(); }
    @Override public StringBuffer format(Object o, StringBuffer to, FieldPosition pos) {
        int start = to.length();
        java.text.Format.Field wanted = pos.getFieldAttribute();
        String icu = icuLocale();
        if (icu != null) {
            long millis = o instanceof Date ? ((Date) o).getTime() : o instanceof Calendar ? ((Calendar) o).getTimeInMillis() : ((Number) o).longValue();
            to.append(android.icu.impl.IcuNative.dateFormat(icu, mFmt.getTimeZone().getID(), pattern(), millis));
            pos.setBeginIndex(0);
            pos.setEndIndex(0);
            DisplayContext.capitalize(mContext, to, start);
            return to;
        }
        if (wanted instanceof Field && ((Field) wanted).mJava != null) {
            FieldPosition p = new FieldPosition(((Field) wanted).mJava);
            mFmt.format(o, to, p);
            pos.setBeginIndex(p.getBeginIndex());
            pos.setEndIndex(p.getEndIndex());
        } else {
            mFmt.format(o, to, pos);
        }
        DisplayContext.capitalize(mContext, to, start);
        return to;
    }
    @Override public Object parseObject(String s, ParsePosition pos) {
        String icu = icuLocale();
        if (icu == null) return mFmt.parseObject(s, pos);
        int[] at = { pos.getIndex(), -1 };
        double millis = android.icu.impl.IcuNative.dateParse(icu, mFmt.getTimeZone().getID(), pattern(), s, at);
        if (at[1] >= 0 || at[0] == pos.getIndex()) {
            pos.setErrorIndex(Math.max(at[1], pos.getIndex()));
            return null;
        }
        pos.setIndex(at[0]);
        return new Date((long) millis);
    }
    public Date parse(String s) throws java.text.ParseException {
        ParsePosition pos = new ParsePosition(0);
        Object d = parseObject(s, pos);
        if (pos.getIndex() == 0) throw new java.text.ParseException("Unparseable date: \"" + s + "\"", pos.getErrorIndex());
        return (Date) d;
    }
    public void setTimeZone(TimeZone tz) { mFmt.setTimeZone(tz.jbrToJava()); }
    public void setContext(DisplayContext c) { if (c.type() == DisplayContext.Type.CAPITALIZATION) mContext = c; }
    public DisplayContext getContext(DisplayContext.Type type) {
        return type == DisplayContext.Type.CAPITALIZATION ? mContext : DisplayContext.CAPITALIZATION_NONE;   // as Android 10
    }
    public void setCalendar(Calendar cal) {
        mFmt.setCalendar(cal.jbrCalendar());
        calendar = cal;
    }
    public TimeZone getTimeZone() { return TimeZone.jbrWrap(mFmt.getTimeZone()); }
    public boolean isLenient() { return mFmt.isLenient(); }
    public boolean isCalendarLenient() { return mFmt.getCalendar().isLenient(); }
    public void setCalendarLenient(boolean lenient) { mFmt.getCalendar().setLenient(lenient); }
    public NumberFormat getNumberFormat() { return numberFormat; }
    public void setNumberFormat(NumberFormat newNumberFormat) {
        newNumberFormat.setParseIntegerOnly(true);
        mFmt.setNumberFormat(newNumberFormat.mFmt);
        numberFormat = newNumberFormat;
    }
    public void setLenient(boolean b) {
        mFmt.setLenient(b);
        setBooleanAttribute(BooleanAttribute.PARSE_ALLOW_NUMERIC, b);
        setBooleanAttribute(BooleanAttribute.PARSE_ALLOW_WHITESPACE, b);
    }

    // jbr [compat API 21-29]: constants, Android 10 values
    public static final String ABBR_GENERIC_TZ = "v";
    public static final String ABBR_MONTH = "MMM";
    public static final String ABBR_MONTH_DAY = "MMMd";
    public static final String ABBR_MONTH_WEEKDAY_DAY = "MMMEd";
    public static final String ABBR_QUARTER = "QQQ";
    public static final String ABBR_SPECIFIC_TZ = "z";
    public static final String ABBR_UTC_TZ = "ZZZZ";
    public static final String ABBR_WEEKDAY = "E";
    public final static int AM_PM_FIELD = 14;
    public final static int AM_PM_MIDNIGHT_NOON_FIELD = 35;
    public final static int DATE_FIELD = 3;
    public static final String DAY = "d";
    public final static int DAY_OF_WEEK_FIELD = 9;
    public final static int DAY_OF_WEEK_IN_MONTH_FIELD = 11;
    public final static int DAY_OF_YEAR_FIELD = 10;
    public final static int DOW_LOCAL_FIELD = 19;
    public final static int ERA_FIELD = 0;
    public final static int EXTENDED_YEAR_FIELD = 20;
    public final static int FLEXIBLE_DAY_PERIOD_FIELD = 36;
    public final static int FRACTIONAL_SECOND_FIELD = 8;
    public static final String GENERIC_TZ = "vvvv";
    public final static int HOUR0_FIELD = 16;
    public final static int HOUR1_FIELD = 15;
    public static final String HOUR24 = "H";
    public static final String HOUR24_MINUTE = "Hm";
    public static final String HOUR24_MINUTE_SECOND = "Hms";
    public static final String HOUR_MINUTE = "jm";
    public static final String HOUR_MINUTE_SECOND = "jms";
    public final static int HOUR_OF_DAY0_FIELD = 5;
    public final static int HOUR_OF_DAY1_FIELD = 4;
    public final static int JULIAN_DAY_FIELD = 21;
    public static final String LOCATION_TZ = "VVVV";
    public final static int MILLISECONDS_IN_DAY_FIELD = 22;
    public final static int MILLISECOND_FIELD = FRACTIONAL_SECOND_FIELD;
    public final static int MINUTE_FIELD = 6;
    public static final String MINUTE_SECOND = "ms";
    public static final String MONTH_DAY = "MMMMd";
    public final static int MONTH_FIELD = 2;
    public static final String MONTH_WEEKDAY_DAY = "MMMMEEEEd";
    public static final String NUM_MONTH = "M";
    public static final String NUM_MONTH_DAY = "Md";
    public static final String NUM_MONTH_WEEKDAY_DAY = "MEd";
    public final static int QUARTER_FIELD = 27;
    public static final int RELATIVE = (1 << 7);
    public static final int RELATIVE_DEFAULT = RELATIVE | DEFAULT;
    public static final int RELATIVE_FULL = RELATIVE | FULL;
    public static final int RELATIVE_LONG = RELATIVE | LONG;
    public static final int RELATIVE_MEDIUM = RELATIVE | MEDIUM;
    public static final int RELATIVE_SHORT = RELATIVE | SHORT;
    public final static int SECOND_FIELD = 7;
    public static final String SPECIFIC_TZ = "zzzz";
    public final static int STANDALONE_DAY_FIELD = 25;
    public final static int STANDALONE_MONTH_FIELD = 26;
    public final static int STANDALONE_QUARTER_FIELD = 28;
    public final static int TIMEZONE_FIELD = 17;
    public final static int TIMEZONE_GENERIC_FIELD = 24;
    public final static int TIMEZONE_ISO_FIELD = 32;
    public final static int TIMEZONE_ISO_LOCAL_FIELD = 33;
    public final static int TIMEZONE_LOCALIZED_GMT_OFFSET_FIELD = 31;
    public final static int TIMEZONE_RFC_FIELD = 23;
    public final static int TIMEZONE_SPECIAL_FIELD = 29;
    public static final String WEEKDAY = "EEEE";
    public final static int WEEK_OF_MONTH_FIELD = 13;
    public final static int WEEK_OF_YEAR_FIELD = 12;
    public static final String YEAR_ABBR_MONTH = "yMMM";
    public static final String YEAR_ABBR_MONTH_DAY = "yMMMd";
    public static final String YEAR_ABBR_MONTH_WEEKDAY_DAY = "yMMMEd";
    public static final String YEAR_ABBR_QUARTER = "yQQQ";
    public final static int YEAR_FIELD = 1;
    public static final String YEAR_MONTH = "yMMMM";
    public static final String YEAR_MONTH_DAY = "yMMMMd";
    public static final String YEAR_MONTH_WEEKDAY_DAY = "yMMMMEEEEd";
    public final static int YEAR_NAME_FIELD = 30;
    public static final String YEAR_NUM_MONTH = "yM";
    public static final String YEAR_NUM_MONTH_DAY = "yMd";
    public static final String YEAR_NUM_MONTH_WEEKDAY_DAY = "yMEd";
    public static final String YEAR_QUARTER = "yQQQQ";
    public final static int YEAR_WOY_FIELD = 18;
}
