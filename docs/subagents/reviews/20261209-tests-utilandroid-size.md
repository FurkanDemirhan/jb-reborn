# block-writer — ok

Tests for android.util.Size: constructor/accessors (incl. 0, negative, extreme ints), equals contract (same instance, values, null, other types, symmetry, swapped dims), hashCode contract (equal objects, stability, extreme values), toString (basic/zero/negative/extremes, parse round-trip) and parseSize (x and * separators, signs, extremes, null/empty/malformed/overflow exceptions).

### questions
- Is android.util.SizeF present in this tree? If yes a cross-type equals test can be added.
