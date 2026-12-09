# block-writer — ok

StreamsUtilRandomTests: 80+ self-tests for Random stream methods (ints/longs/doubles, size and origin/bound overloads, exceptions, determinism, overflow ranges) plus core Random behaviour (nextInt/long/boolean/bytes/double/float/Gaussian, setSeed).

### questions
- Should the Random stream tests also assert cross-method equality with nextInt/nextLong/nextDouble, or is that an implementation detail?
