# block-writer — ok

OsParcelEdgeTests covers Parcel buffer state, every read/write pair, Bundle getters/copies/parcel round trips, UserHandle, SystemClock, Build shape, Handler/Looper (HandlerThread for isolation plus one current-thread prepare/post/quit test) and ParcelFileDescriptor pipe/socket/file/parcel paths.

### questions
- Bundle.deepCopy is generated as `return this`; testBundleDeepCopyIsANewInstance is expected to fail until a real body is written.
- ParcelFileDescriptor.createSocketPair/parseMode and the Parcel Size/SizeF/typed-object helpers are covered; if ArrayMap is not on the runtime class path testParcelTypedArrayMap will fail with NoClassDefFoundError rather than an assertion.
