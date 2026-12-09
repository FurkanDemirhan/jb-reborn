# block-writer — ok

Three test classes for the OsParcel area: Parcel read/write pairs (scalars, arrays, writeValue, containers, typed objects, Size/SizeF, Serializable, Bundle, exceptions, marshall/appendFrom/fd), Bundle typed getters + copy semantics, and UserHandle/SystemClock/Build/ParcelFileDescriptor/Looper-Handler.

### questions
- Parcel.writePersistableBundle is a no-op and readPersistableBundle returns null in the supplied source - is that an intended M-item? If not, a round-trip test should be added.
- Bundle.deepCopy() returns 'this' in the supplied source; two tests assert real deep-copy semantics and are expected to fail until it is implemented.
