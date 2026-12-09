# block-writer — ok

Tests for the public API of dalvik.system.DelegateLastClassLoader: constructors and parent handling, boot-class-first delegation, parent fallback, resolve flag, missing-class exceptions, and library-search-path construction.

### questions
- Is Block a static nested type of JbrCheck (used indirectly via assertThrows in other files)? This file uses try/catch and does not reference Block.
