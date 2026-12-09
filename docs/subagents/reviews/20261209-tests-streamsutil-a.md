# block-writer — ok

Wrote StreamsUtilTests covering Random.ints/longs/doubles overloads, Arrays spliterator/setAll/parallelSetAll/stream, BitSet.stream, Pattern.splitAsStream, BufferedReader.lines, ZipFile.stream, PriorityQueue.spliterator and general Stream/Optional/Collectors behaviour.

### questions
- Is JbrCheck.Block available through import static com.jbr.selftest.JbrCheck.*? I used a local Thrower helper to avoid depending on it.
