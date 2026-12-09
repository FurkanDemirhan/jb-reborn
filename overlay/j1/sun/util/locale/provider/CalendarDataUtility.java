/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package sun.util.locale.provider;

import java.text.DateFormatSymbols;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * jbr [J1b]: calendar field names for java.time, taken from java.text.DateFormatSymbols (the locale-provider framework of
 * OpenJDK / ICU4J of Android 10 does not exist here).  Style codes follow java.util.Calendar: 1 SHORT, 2 LONG, 4 NARROW,
 * 0x8000 = stand-alone flag (same names as format).
 */
public final class CalendarDataUtility {
    private CalendarDataUtility() { }

    private static String[] names(int field, int style, Locale locale) {
        DateFormatSymbols s = DateFormatSymbols.getInstance(locale);
        int base = style & 0x7fff;
        switch (field) {
            case java.util.Calendar.ERA:
                return s.getEras();
            case java.util.Calendar.MONTH: {
                String[] m = base == 1 ? s.getShortMonths() : s.getMonths();
                return m;
            }
            case java.util.Calendar.DAY_OF_WEEK: {
                String[] d = base == 1 ? s.getShortWeekdays() : s.getWeekdays();   // index 1 = Sunday
                return d;
            }
            case java.util.Calendar.AM_PM:
                return s.getAmPmStrings();
            default:
                return null;
        }
    }

    private static String narrow(String s) {
        return s == null || s.isEmpty() ? s : s.substring(0, s.offsetByCodePoints(0, 1));
    }

    public static String retrieveJavaTimeFieldValueName(String id, int field, int value, int style, Locale locale) {
        String[] n = names(field, style, locale);
        if (n == null) return null;
        int idx = field == java.util.Calendar.MONTH || field == java.util.Calendar.ERA || field == java.util.Calendar.AM_PM ? value : value;
        if (idx < 0 || idx >= n.length) return null;
        String r = n[idx];
        if (r == null || r.isEmpty()) return null;
        return (style & 0x7fff) == 4 ? narrow(r) : r;
    }

    public static Map<String, Integer> retrieveJavaTimeFieldValueNames(String id, int field, int style, Locale locale) {
        if ((style & 0x7fff) == 4) return null;      // narrow names may collide ("J", "S"): callers fetch them one by one
        String[] n = names(field, style, locale);
        if (n == null) return null;
        Map<String, Integer> m = new HashMap<String, Integer>();
        for (int i = 0; i < n.length; i++) {
            if (n[i] != null && !n[i].isEmpty()) m.put(n[i], i);
        }
        return m.isEmpty() ? null : m;
    }
}
