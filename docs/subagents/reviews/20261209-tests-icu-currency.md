# block-writer — ok

50 tests for android.icu.util.Currency: constants, getInstance(String/Locale/ULocale), code/subtype/toString, symbol/name/display-name, fraction digits, rounding increment, equals/hashCode and serialization round-trip. One test (getNumericCode) records the API 29 behaviour and will fail against the current stub.

### questions
- Currency.getNumericCode() returns 0 in overlay/jbr-compat-src; the USD test expects the ISO numeric code 840 (Android 10) and will fail until it is implemented.
