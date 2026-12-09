/*
 * jbr [compat API 24], hand-written: a number with a unit.
 */
package android.icu.util;

public class Measure {
    private final Number mNumber;
    private final MeasureUnit mUnit;
    public Measure(Number number, MeasureUnit unit) {
        if (number == null || unit == null) throw new NullPointerException("Number and MeasureUnit must not be null");
        mNumber = number; mUnit = unit;
    }
    public Number getNumber() { return mNumber; }
    public MeasureUnit getUnit() { return mUnit; }
    @Override public boolean equals(Object o) { return o instanceof Measure && ((Measure) o).mNumber.equals(mNumber) && ((Measure) o).mUnit.equals(mUnit); }
    @Override public int hashCode() { return mNumber.hashCode() * 31 + mUnit.hashCode(); }
    @Override public String toString() { return mNumber + " " + mUnit; }
}
