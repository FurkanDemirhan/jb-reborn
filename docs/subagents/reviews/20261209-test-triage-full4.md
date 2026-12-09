# test-triager — ok

Triaged the r25 self-test failures. Most non-crash failures are wrong test expectations (fixed-point TypedValue scaling, Uri authority encoding, UriMatcher first-match, path segments, stream sizes). A smaller set looks like real compat bugs: unbalanced SQLiteQueryBuilder WHERE clauses, missing Spliterator.tryAdvance, non-finite Random.nextGaussian, CASE_INSENSITIVE ignored by splitAsStream, Bundle.deepCopy returning this, and a sign-extended TypedValue mantissa. The CRASH lines are the known ART OffsetDateTime/toInstant native crash.

### observations
- Several failing test classes contain multiple independent bad assumptions; group fixes are listed by root cause rather than one verdict per method.
- The CRASH lines are all the same ART OffsetDateTime/toInstant issue and should not be counted against app compatibility.

### questions
- Should ClassLoader(null) be supported on this ROM? The NPE groups 25 tests and the implementation was not supplied.
- Is Base64.decode supposed to reject non-alphabet characters, or ignore them?

### needs
- implementation sources for TypedValue, SQLiteQueryBuilder, Bundle, ClassLoader/DelegateLastClassLoader, Spliterator/primitive streams, Random, Pattern, Collator, Currency, Base64
