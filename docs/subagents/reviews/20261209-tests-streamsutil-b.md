# block-writer — ok

Edge-case self-tests for the A51 stream helpers (Random.ints/longs/doubles determinism and bounds, Arrays.stream/setAll/parallelSetAll/parallelSort/spliterator, BitSet.stream, Pattern.splitAsStream, BufferedReader.lines incl. CRLF across fills and IOException wrapping, ZipFile.stream, PriorityQueue.spliterator) plus general Stream/Optional/Collectors behaviour.

### questions
- Should a RuntimeException (not UncheckedIOException) from BufferedReader.lines() be treated as a deviation to fix?
