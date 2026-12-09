# block-writer — ok

java.time LocalTime/LocalDateTime tests: construction, constants, second/nano-of-day round-trips, plus/minus wrapping across midnight, with*, truncation, comparisons, ISO and pattern formatting/parsing, invalid inputs.

### questions
- Does the ROM's java.time support ChronoUnit.HALF_DAYS/DAYS truncation on LocalTime? Left out intentionally.
