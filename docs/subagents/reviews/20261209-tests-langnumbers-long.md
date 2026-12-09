# block-writer — ok

Long self-tests: constants, parsing/formatting, unsigned operations, bit twiddling, boxing cache, getLong properties.

### questions
- Long.decode("0x") is tested as throwing NumberFormatException; the supplied implementation appears to accept it and return 0.
