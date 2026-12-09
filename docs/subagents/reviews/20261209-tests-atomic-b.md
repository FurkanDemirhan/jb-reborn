# block-writer — ok

Atomic edge-case self-tests: boundary/wrap values, identity CAS semantics, documented exceptions, holder round trips, Java 8 update/accumulate members on scalar, array and field-updater classes.

### questions
- Should field tests with equals-based identity (AtomicReference/AtomicMarkableReference/AtomicStampedReference) be extended to holder-array aliasing cases?
