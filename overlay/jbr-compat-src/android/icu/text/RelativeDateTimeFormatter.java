/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

import android.icu.util.ULocale;

import java.util.Locale;

/**
 * jbr [C52, compat API 24], hand-written subset: "in 3 days" / "3 days ago" / "yesterday".
 * shortcut: English only (any locale); use the ICU data in external/icu4c via JNI if apps need translated output.
 */
public final class RelativeDateTimeFormatter {
    public enum Style { LONG, SHORT, NARROW }
    public enum Direction { LAST_2, LAST, THIS, NEXT, NEXT_2, PLAIN }
    public enum RelativeUnit { SECONDS, MINUTES, HOURS, DAYS, WEEKS, MONTHS, YEARS }
    public enum RelativeDateTimeUnit { YEAR, QUARTER, MONTH, WEEK, DAY, HOUR, MINUTE, SECOND, SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY }
    public enum AbsoluteUnit { SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, DAY, WEEK, MONTH, YEAR, NOW }

    private final Locale mLocale;    // jbr [compat API 24]: the locale getNumberFormat() answers for
    private RelativeDateTimeFormatter(Locale locale) { mLocale = locale; }

    public static RelativeDateTimeFormatter getInstance() { return new RelativeDateTimeFormatter(Locale.getDefault()); }
    public static RelativeDateTimeFormatter getInstance(Locale locale) { return new RelativeDateTimeFormatter(locale); }
    public static RelativeDateTimeFormatter getInstance(ULocale locale) { return new RelativeDateTimeFormatter(locale.toLocale()); }

    public String format(double quantity, Direction direction, RelativeUnit unit) {
        if (direction != Direction.LAST && direction != Direction.NEXT) {
            throw new IllegalArgumentException("direction must be LAST or NEXT");
        }
        String n = quantity == Math.rint(quantity) && !Double.isInfinite(quantity)
                ? java.text.NumberFormat.getInstance(Locale.US).format((long) quantity) : java.text.NumberFormat.getInstance(Locale.US).format(quantity);
        String u = unit.name().toLowerCase(Locale.US);
        if (quantity == 1) u = u.substring(0, u.length() - 1);
        return direction == Direction.NEXT ? "in " + n + " " + u : n + " " + u + " ago";
    }

    public String format(Direction direction, AbsoluteUnit unit) {
        if (unit == AbsoluteUnit.NOW) return "now";
        if (unit == AbsoluteUnit.DAY) {
            switch (direction) {
                case LAST_2: return "2 days ago";
                case LAST: return "yesterday";
                case THIS: return "today";
                case NEXT: return "tomorrow";
                case NEXT_2: return "in 2 days";
                default: return "day";
            }
        }
        String u = unit.name().substring(0, 1) + unit.name().substring(1).toLowerCase(Locale.US);
        if (unit.ordinal() > AbsoluteUnit.SATURDAY.ordinal()) u = u.toLowerCase(Locale.US);
        switch (direction) {
            case LAST: return "last " + u;
            case THIS: return "this " + u;
            case NEXT: return "next " + u;
            default: return u;
        }
    }

    public String formatNumeric(double offset, RelativeDateTimeUnit unit) {
        boolean past = offset < 0 || 1 / offset < 0;
        double n = Math.abs(offset);
        String u = unit.name().toLowerCase(Locale.US);
        if (unit.ordinal() >= RelativeDateTimeUnit.SUNDAY.ordinal()) u = u.substring(0, 1).toUpperCase(Locale.US) + u.substring(1);
        if (n != 1) u += "s";
        String number = java.text.NumberFormat.getInstance(Locale.US).format(n);
        return past ? number + " " + u + " ago" : "in " + number + " " + u;
    }
    public String combineDateAndTime(String relativeDateString, String timeString) { return relativeDateString + ", " + timeString; }
    // every instance here is LONG without capitalization: there is no factory for another
    public Style getFormatStyle() { return Style.LONG; }
    public DisplayContext getCapitalizationContext() { return DisplayContext.CAPITALIZATION_NONE; }
    public NumberFormat getNumberFormat() { return NumberFormat.getInstance(mLocale); }
}
