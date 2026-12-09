# block-writer — ok

Adler32 self-tests: known RFC 1950 values, zero-run modulo 65521, reference-implementation comparison, range/NPE checking, ByteBuffer (heap, slice/arrayOffset, direct, read-only, window, chunked) and Checksum interface behaviour.

### questions
- Is Block a nested type of JbrCheck or a top-level com.jbr.selftest type? I imported both ways so the file compiles either way.
