# block-writer — ok

68 test methods for the public API of AtomicMarkableReference (constructor, getters, get(boolean[]), set, compareAndSet, weakCompareAndSet, attemptMark, identity semantics, null handling, instance independence).

### questions
- Confirm whether JbrCheck.Block is an interface so assertThrows could be used for the null-holder case.
