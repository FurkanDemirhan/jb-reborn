# block-writer — ok

Tests for android.icu.text.Collator: constants, factories, compare/equals consistency, strength (primary/secondary/tertiary case+accent), decomposition round trip, clone independence, Comparator sorting, documented exceptions.

### questions
- Does the subset expose a public ULocale(String) constructor? I used new ULocale("en_US") for getInstance(ULocale).
