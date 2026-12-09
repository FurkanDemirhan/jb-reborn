# block-writer — ok

IcuMeasureFormatTests covers construction, getWidth/getLocale, formatMeasure, formatMeasures (varargs and builder), getUnitDisplayName, format(Object) and parseObject of MeasureFormat.

### questions
- Does the compat MeasureUnit provide wideOne/wideOther/narrowName/shortName for METER and SECOND? The tests only assert structural properties, not exact unit text.
