# block-writer — ok

58 tests for AtomicReference: constructors, get/set/lazySet, identity-based compareAndSet and weakCompareAndSet, getAndSet, toString, the Java 8 update/accumulate methods (result, argument order, null handling, exception leaves value unchanged), deterministic contention outcomes and serialization round-trip.

### questions
- JbrCheck has no assertInstanceOf; 'instanceof Serializable' is asserted with assertTrue instead.
