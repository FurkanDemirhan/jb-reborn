# block-writer — ok

61 tests for Pattern: splitAsStream (real in A51), split limit semantics, flags, quote, matches, matcher basics and serialization.

### questions
- Confirm Android 10 splitAsStream keeps trailing empty strings (JDK does) - the A51 impl via Arrays.stream(split()) drops them; a test could be added once decided.
