# block-writer — ok

10 self-test classes for android.util (Size/SizeF, ArrayMap, SparseArray family, TypedValue, Pair, Base64, DisplayMetrics, Log, Patterns, AtomicFile), breadth first over every public member, then edge cases.

### questions
- SparseLongArray source was not supplied; its tests use only the documented Android 10 members (no setValueAt).
- ArrayMap.EMPTY immutability is asserted from the 4.2.2 code shown; Android 10 behaves the same.
