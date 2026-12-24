/* jbr [compat API 24], hand-written: the select part of MessageFormat on its own. */
package android.icu.text;

import java.text.FieldPosition;
import java.text.ParsePosition;

public class SelectFormat extends java.text.Format {
    private static final long serialVersionUID = 1L;
    private String mPattern;
    private MessageFormat mMessage;

    public SelectFormat(String pattern) { applyPattern(pattern); }
    public void applyPattern(String pattern) {
        mMessage = new MessageFormat("{0,select," + pattern + "}");
        mPattern = pattern;
    }
    public String toPattern() { return mPattern; }
    public final String format(String keyword) {
        if (!keyword.matches("[\\p{L}_][\\p{L}\\p{Nd}_]*")) throw new IllegalArgumentException("Invalid formatting argument.");
        return mMessage.format(new Object[] { keyword }, new StringBuffer(), null).toString();
    }
    public StringBuffer format(Object keyword, StringBuffer toAppendTo, FieldPosition pos) {
        if (!(keyword instanceof String)) throw new IllegalArgumentException("'" + keyword + "' is not a String");
        return toAppendTo.append(format((String) keyword));
    }
    public Object parseObject(String source, ParsePosition pos) { throw new UnsupportedOperationException(); }
    @Override public boolean equals(Object o) { return o instanceof SelectFormat && ((SelectFormat) o).mPattern.equals(mPattern); }
    @Override public int hashCode() { return mPattern.hashCode(); }
    @Override public String toString() { return "pattern='" + mPattern + "'"; }
}
