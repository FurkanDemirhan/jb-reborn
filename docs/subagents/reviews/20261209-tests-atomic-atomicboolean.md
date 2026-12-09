# block-writer — ok

AtomicBoolean self-tests: construction/get, compareAndSet/weakCompareAndSet, lazySet, getAndSet, toString, serialization round-trip, and deterministic multi-thread invariants (single CAS winner, single getAndSet false-observer, spin lock).

### questions
- Confirm whether API 29-level AtomicBoolean plain/acquire/opaque accessors exist on this ROM before adding tests for them.
