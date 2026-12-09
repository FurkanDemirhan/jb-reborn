# block-writer — ok

LangNumbersIntegerTests covers the public java.lang.Integer API: constants/TYPE, constructors, Number conversions, equals/hashCode, compare/compareTo, parseInt/valueOf (incl. overflow and invalid radix), toString (incl. radix fallback), binary/hex/octal, all bit-twiddling methods, decode, getInteger system properties and the Java 8 statics hashCode/sum/max/min.

### questions
- Are @hide framework members (compareUnsigned, parseUnsignedInt, ...) visible to the selftest classpath? If yes a follow-up file can cover them.
