/*
 * jbr [compat API 24], hand-written: "number + English unit name/abbreviation"; number formatting is localised via java.text.
 */
package android.icu.text;

import android.icu.util.Measure;
import android.icu.util.MeasureUnit;
import android.icu.util.ULocale;
import java.text.FieldPosition;
import java.text.ParsePosition;
import java.util.Locale;

public class MeasureFormat extends UFormat {
    private static final long serialVersionUID = 1L;

    public enum FormatWidth { WIDE, SHORT, NARROW, NUMERIC }

    private final Locale mLocale;
    private final FormatWidth mWidth;
    private final java.text.Format mNumbers;

    private MeasureFormat(Locale locale, FormatWidth width, java.text.Format nf) {
        mLocale = locale; mWidth = width;
        if (nf == null) { java.text.NumberFormat d = java.text.NumberFormat.getInstance(locale); d.setMaximumFractionDigits(3); nf = d; }
        mNumbers = nf;
    }

    public static MeasureFormat getInstance(ULocale locale, FormatWidth width) { return new MeasureFormat(locale.toLocale(), width, null); }
    public static MeasureFormat getInstance(Locale locale, FormatWidth width) { return new MeasureFormat(locale, width, null); }
    public static MeasureFormat getInstance(ULocale locale, FormatWidth width, NumberFormat format) { return new MeasureFormat(locale.toLocale(), width, format); }
    public static MeasureFormat getInstance(Locale locale, FormatWidth width, NumberFormat format) { return new MeasureFormat(locale, width, format); }
    public static MeasureFormat getInstance(ULocale locale, FormatWidth width, java.text.NumberFormat format) { return new MeasureFormat(locale.toLocale(), width, format); }
    public static MeasureFormat getInstance(Locale locale, FormatWidth width, java.text.NumberFormat format) { return new MeasureFormat(locale, width, format); }

    public FormatWidth getWidth() { return mWidth; }
    public NumberFormat getNumberFormat() {
        return mNumbers instanceof NumberFormat ? (NumberFormat) ((NumberFormat) mNumbers).clone() : NumberFormat.wrap((java.text.NumberFormat) mNumbers.clone());
    }
    public static MeasureFormat getCurrencyFormat(ULocale locale) { return getCurrencyFormat(locale.toLocale()); }
    public static MeasureFormat getCurrencyFormat() { return getCurrencyFormat(Locale.getDefault()); }
    public static MeasureFormat getCurrencyFormat(Locale locale) { return new MeasureFormat(locale, FormatWidth.WIDE, NumberFormat.getCurrencyInstance(locale)); }
    public StringBuilder formatMeasurePerUnit(Measure measure, MeasureUnit perUnit, StringBuilder appendTo, FieldPosition pos) {
        return appendTo.append(formatMeasure(measure)).append(mWidth == FormatWidth.WIDE ? " per " : "/")
                .append(mWidth == FormatWidth.WIDE ? perUnit.wideOne.trim() : perSymbol(perUnit));
    }
    /** CLDR en per-unit symbols of time units differ from their stand-alone short names ("m/s", not "m/sec"). */
    private static String perSymbol(MeasureUnit u) {
        if ("duration".equals(u.getType())) {
            String s = u.getSubtype();
            if (s.equals("minute")) return "min";
            if (s.equals("second") || s.equals("hour") || s.equals("day") || s.equals("week") || s.equals("month") || s.equals("year")) return s.substring(0, 1);
        }
        return u.shortName.trim();
    }
    public ULocale getLocale() { return ULocale.forLocale(mLocale); }

    public StringBuilder formatMeasure(Measure m, StringBuilder appendTo) { return appendTo.append(formatMeasure(m)); }

    private String formatMeasure(Measure m) {
        MeasureUnit u = m.getUnit();
        if (u instanceof android.icu.util.Currency) {
            java.text.NumberFormat money = java.text.NumberFormat.getCurrencyInstance(mLocale);
            money.setCurrency(((android.icu.util.Currency) u).toJavaCurrency());
            return money.format(m.getNumber());
        }
        double d = m.getNumber().doubleValue();
        String num = mNumbers.format(m.getNumber());
        switch (mWidth) {
            case WIDE: return num + (d == 1 ? u.wideOne : u.wideOther);
            case NARROW: return num + u.narrowName;
            default: return num + u.shortName;
        }
    }

    public final String formatMeasures(Measure... measures) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < measures.length; i++) { if (i > 0) sb.append(mWidth == FormatWidth.NARROW ? " " : ", "); sb.append(formatMeasure(measures[i])); }
        return sb.toString();
    }

    public StringBuilder formatMeasures(StringBuilder appendTo, FieldPosition fieldPosition, Measure... measures) { return appendTo.append(formatMeasures(measures)); }

    public String getUnitDisplayName(MeasureUnit unit) { return mWidth == FormatWidth.WIDE ? unit.wideOther.trim() : unit.shortName.trim(); }

    @Override
    public StringBuffer format(Object obj, StringBuffer toAppendTo, FieldPosition pos) {
        if (obj instanceof Measure) return toAppendTo.append(formatMeasure((Measure) obj));
        if (obj instanceof Measure[]) return toAppendTo.append(formatMeasures((Measure[]) obj));
        throw new IllegalArgumentException("Cannot format given Object as a Measure");
    }

    @Override
    public Object parseObject(String source, ParsePosition pos) { throw new UnsupportedOperationException(); }
}
