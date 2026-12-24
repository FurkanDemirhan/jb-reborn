/* jbr [compat API 24], ported from Android 10: tick (100 ns) conversions. */
package android.icu.util;

public final class UniversalTimeScale {
    public static final int JAVA_TIME = 0, UNIX_TIME = 1, ICU4C_TIME = 2, WINDOWS_FILE_TIME = 3, DOTNET_DATE_TIME = 4,
            MAC_OLD_TIME = 5, MAC_TIME = 6, EXCEL_TIME = 7, DB2_TIME = 8, UNIX_MICROSECONDS_TIME = 9, MAX_SCALE = 10;
    public static final int UNITS_VALUE = 0, EPOCH_OFFSET_VALUE = 1, FROM_MIN_VALUE = 2, FROM_MAX_VALUE = 3,
            TO_MIN_VALUE = 4, TO_MAX_VALUE = 5, EPOCH_OFFSET_PLUS_1_VALUE = 6;

    private static final long MICRO = 10, MILLI = 10000, SECOND = 10000000, DAY = SECOND * 86400;
    // per scale: units, epoch offset (ticks), to-min, to-max, from-min, from-max
    private static final long[][] SCALES = {
        { MILLI, 621355968000000000L, -9223372036854774999L, 9223372036854774999L, -984472800485477L, 860201606885477L },
        { SECOND, 621355968000000000L, Long.MIN_VALUE, Long.MAX_VALUE, -984472800485L, 860201606885L },
        { MILLI, 621355968000000000L, -9223372036854774999L, 9223372036854774999L, -984472800485477L, 860201606885477L },
        { 1, 504911232000000000L, -8718460804854775808L, Long.MAX_VALUE, Long.MIN_VALUE, 8718460804854775807L },
        { 1, 0, Long.MIN_VALUE, Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE },
        { SECOND, 600527520000000000L, Long.MIN_VALUE, Long.MAX_VALUE, -982389955685L, 862284451685L },
        { SECOND, 631139040000000000L, Long.MIN_VALUE, Long.MAX_VALUE, -985451107685L, 859223299685L },
        { DAY, 599265216000000000L, Long.MIN_VALUE, Long.MAX_VALUE, -11368793L, 9981605L },
        { DAY, 599265216000000000L, Long.MIN_VALUE, Long.MAX_VALUE, -11368793L, 9981605L },
        { MICRO, 621355968000000000L, -9223372036854775804L, 9223372036854775804L, -984472800485477580L, 860201606885477580L },
    };

    private UniversalTimeScale() { }

    private static long[] scale(int timeScale) {
        if (timeScale < JAVA_TIME || timeScale >= MAX_SCALE) throw new IllegalArgumentException("scale out of range: " + timeScale);
        return SCALES[timeScale];
    }

    public static long from(long otherTime, int timeScale) {
        long[] s = scale(timeScale);
        if (otherTime < s[4] || otherTime > s[5]) throw new IllegalArgumentException("otherTime out of range: " + otherTime);
        return (otherTime + s[1] / s[0]) * s[0];
    }

    /** Universal time to the given scale, rounding half away from zero. */
    public static long toLong(long universalTime, int timeScale) {
        long[] s = scale(timeScale);
        if (universalTime < s[2] || universalTime > s[3]) throw new IllegalArgumentException("universalTime out of range: " + universalTime);
        long units = s[0], half = units / 2, offset = s[1] / units;
        long offsetP1 = units == 1 ? offset : offset + 1, offsetM1 = units == 1 ? offset : offset - 1;
        if (universalTime < 0) {
            return universalTime < Long.MIN_VALUE + half ? (universalTime + half) / units - offsetP1 : (universalTime - half) / units - offset;
        }
        return universalTime > Long.MAX_VALUE - half ? (universalTime - half) / units - offsetM1 : (universalTime + half) / units - offset;
    }

    public static long getTimeScaleValue(int scale, int value) {
        long[] s = scale(scale);
        long offset = s[1] / s[0];
        switch (value) {
            case UNITS_VALUE: return s[0];
            case EPOCH_OFFSET_VALUE: return offset;
            case FROM_MIN_VALUE: return s[4];
            case FROM_MAX_VALUE: return s[5];
            case TO_MIN_VALUE: return s[2];
            case TO_MAX_VALUE: return s[3];
            case EPOCH_OFFSET_PLUS_1_VALUE: return s[0] == 1 ? offset : offset + 1;
            default: throw new IllegalArgumentException("value out of range: " + value);
        }
    }

    // jbr [compat API 24]: the android.icu.math.BigDecimal forms
    public static android.icu.math.BigDecimal bigDecimalFrom(double otherTime, int timeScale) {
        return bigDecimalFrom(new android.icu.math.BigDecimal(String.valueOf(otherTime)), timeScale);
    }
    public static android.icu.math.BigDecimal bigDecimalFrom(long otherTime, int timeScale) {
        return bigDecimalFrom(android.icu.math.BigDecimal.valueOf(otherTime), timeScale);
    }
    public static android.icu.math.BigDecimal bigDecimalFrom(android.icu.math.BigDecimal otherTime, int timeScale) {
        long[] s = scale(timeScale);
        return otherTime.add(android.icu.math.BigDecimal.valueOf(s[1] / s[0])).multiply(android.icu.math.BigDecimal.valueOf(s[0]));
    }
    public static android.icu.math.BigDecimal toBigDecimal(long universalTime, int timeScale) {
        return toBigDecimal(android.icu.math.BigDecimal.valueOf(universalTime), timeScale);
    }
    public static android.icu.math.BigDecimal toBigDecimal(android.icu.math.BigDecimal universalTime, int timeScale) {
        long[] s = scale(timeScale);
        return universalTime.divide(android.icu.math.BigDecimal.valueOf(s[0]), android.icu.math.BigDecimal.ROUND_HALF_UP)
                .subtract(android.icu.math.BigDecimal.valueOf(s[1] / s[0]));
    }
}
