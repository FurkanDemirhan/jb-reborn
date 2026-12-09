# block-writer — ok

BitSet tests for StreamsUtilBitSetTests: basics, ranges, set algebra, searching, clone/equals/hash/toString, valueOf/toLongArray/toByteArray round-trips, and stream() ordering/semantics.

### questions
- Is java.util.OptionalInt available at runtime (used once by stream().max())? If not, the max test will fail and should be replaced by a toArray check.
