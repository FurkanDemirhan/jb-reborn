# block-writer — ok

Two self-test classes: Integer/Long Java 8 members (unsigned arithmetic, exact conversion helpers, sum/max/min, hashCode statics) and Math/Short/Byte/Boolean plus Character.UnicodeBlock lookup, each asserting documented Android 10 behaviour without depending on SDK_INT.

### questions
- Is the selftest compiled against the full framework classes (including @hide members) or against Doclava api-stubs? The unsigned/exact members are @hide in the ROM source.
