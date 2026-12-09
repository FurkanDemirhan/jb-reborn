# block-writer — ok

AtomicInteger self-tests: construction, get/set/lazySet, getAndSet, CAS/weakCAS, increment/decrement/add incl. overflow wrap, Number conversions, toString, Java 8 update/accumulate (including argument order and exception safety), serialization, identity equals/hashCode and one deterministic concurrency test.

### questions
- Confirm that java.util.function.IntUnaryOperator/IntBinaryOperator exist at runtime in the ROM so the update/accumulate tests can execute.
