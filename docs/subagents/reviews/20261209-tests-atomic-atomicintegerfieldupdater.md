# block-writer — ok

Tests for AtomicIntegerFieldUpdater public API: construction checks, get/set/lazySet, CAS/weak CAS, arithmetic, Java 8 update/accumulate members, object-type checks and deterministic concurrency.

### questions
- Does assertThrows match exception subclasses or require the exact class? Tests use IllegalArgumentException for the constructor checks and ClassCastException for object checks, which is what the code throws exactly.
