# block-writer — ok

AtomicTests covers AtomicInteger/Long/Boolean/Reference, the Integer/Long/Reference array classes, AtomicStampedReference/AtomicMarkableReference and the three field updaters, including the Java 8 getAndUpdate/updateAndGet/getAndAccumulate/accumulateAndGet members and the documented exception cases.

### questions
- Should the self-test harness treat raw-type ClassCastException paths of the field updaters (obj of a foreign class) as testable, or is the constructor-level exception coverage enough?
