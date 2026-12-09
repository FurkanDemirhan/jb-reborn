# block-writer — ok

63 tests for PriorityQueue: core queue/constructor/iterator/serialization contracts plus the A51 spliterator() (SIZED|SUBSIZED|NONNULL, not SORTED/DISTINCT/ORDERED, tryAdvance/forEachRemaining/trySplit).

### questions
- Iterator.remove in this Harmony implementation decrements the index after removeAt, so testIteratorRemoveAllEmptiesQueue may expose a real skip bug - please triage.
