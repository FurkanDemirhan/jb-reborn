# block-writer — ok

StreamsUtilArraysTests covers Arrays setAll/parallelSetAll (all four kinds, NPE, index order, empty), stream overloads for int/long/double/T incl. ranges and bounds, spliterator (array + range) and parallelSort (all primitive families sampled, comparators, ranges, exceptions).

### questions
- Is Arrays.stream/spliterator(T[], start, end) with start > end supposed to throw ArrayIndexOutOfBoundsException (javadoc) or IllegalArgumentException (OpenJDK Spliterators)? The tests currently do not assert it.
