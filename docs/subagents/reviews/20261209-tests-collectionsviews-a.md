# block-writer — ok

CollectionsViewsTests covers empty/singleton/nCopies values, unmodifiable/synchronized/checked views (including navigable views), and the Java 6/7 Collections algorithms. The checked navigable/queue tests assert documented view behaviour; the supplied source shows those wrappers as stubs, so they are expected to be triaged as real deviations.

### questions
- Should the checkedNavigableMap/checkedNavigableSet/checkedQueue stubs be treated as known deviations, or are failing tests for them wanted?
