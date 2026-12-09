# block-writer — ok

ArrayMap public-API tests: empty map, capacity, put/get, null key/value, colliding hashes, indexed access, removals, views, equals/hashCode/toString.

### questions
- Does the selftest process target a high SDK (so keyAt(size) throws ArrayIndexOutOfBoundsException)? If yes, upper-bound exception tests can be added.
