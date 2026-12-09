# block-writer — ok

OsParcelTests covers Parcel primitive/array/container/parcelable/typed/serializable/exception round trips plus the API 18-29 compat members (writeBoolean, Size/SizeF, typed object/array map/sparse array, parcelable list), Bundle typed getters/defaults/parceling, UserHandle, SystemClock, Build constants, ParcelFileDescriptor pipe/socketpair/open/parseMode and one Handler/Looper/Message test on the current thread.

### questions
- Does the self-test runner run each test method on the same thread? The single Looper test quits the looper it prepares, so any later test on that thread must not call Looper.prepare().
- Should the PersistableBundle stubs (writePersistableBundle no-op, readPersistableBundle null) be reported as deviations and tested later once real?
