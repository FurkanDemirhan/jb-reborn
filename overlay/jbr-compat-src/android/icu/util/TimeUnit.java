/* jbr [compat API 24]: the seven time units as their own type, equal to the MeasureUnit constants. */
package android.icu.util;

public class TimeUnit extends MeasureUnit {
    private static final long serialVersionUID = 1L;

    private TimeUnit(MeasureUnit unit) { super(unit); }

    public static TimeUnit SECOND = new TimeUnit(MeasureUnit.SECOND), MINUTE = new TimeUnit(MeasureUnit.MINUTE),
            HOUR = new TimeUnit(MeasureUnit.HOUR), DAY = new TimeUnit(MeasureUnit.DAY), WEEK = new TimeUnit(MeasureUnit.WEEK),
            MONTH = new TimeUnit(MeasureUnit.MONTH), YEAR = new TimeUnit(MeasureUnit.YEAR);

    public static TimeUnit[] values() { return new TimeUnit[] { SECOND, MINUTE, HOUR, DAY, WEEK, MONTH, YEAR }; }
}
