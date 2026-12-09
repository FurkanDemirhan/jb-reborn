# block-writer — ok

AtomicStampedReference: constructor, getReference/getStamp, get(int[]), set, compareAndSet, weakCompareAndSet (outcome-consistent only, it may fail spuriously), attemptStamp, identity semantics and null/extreme stamps.

### questions
- Does JbrCheck expose assertNotSame? It is absent from the helper list, so identity mismatch is checked with assertFalse(a == b).
