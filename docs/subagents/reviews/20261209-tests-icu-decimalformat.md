# block-writer — ok

58 tests for android.icu.text.DecimalFormat: constructors, applyPattern/toPattern round trips, prefix/suffix setters and their effect on format/parse, DecimalFormatSymbols get/set (decimal and grouping), decimal-separator-always-shown, multiplier (incl. percent pattern), grouping/scientific formatting, half-even rounding, parse round trips and formatter independence.

### questions
- Does the compat NumberFormat forward format(Object) and parseObject(String) to the wrapped java.text formatter? The tests rely on those inherited methods.
