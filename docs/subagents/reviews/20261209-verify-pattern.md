# fix-verifier — ok

The test is correct: Android 10's splitAsStream is matcher-based and therefore honours CASE_INSENSITIVE. The ROM stub delegates to split(), which loses the flag (aXbxc -> 2 parts is exactly the case-sensitive result). Minimal fix: build the stream from matcher(p0) and drop trailing empty parts.

### observations
- split(CharSequence,int) also delegates to Splitter with the raw pattern string, so it probably ignores flags too; Splitter.java is needed to confirm the root cause.
- The body is inside a jbr-stubgen block; to survive a generator re-run it should also be recorded in scripts/api-stubgen.impl (T6/T8).

### needs
- aosp-art/libcore/luni/src/main/java/java/util/regex/Splitter.java
