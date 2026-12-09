# block-writer — ok

ContentIntent self-tests: Intent extras/data/flags/filterEquals/clone/fillIn/parseUri/parcel, IntentFilter matching and parcel, ComponentName, ContentValues, UriMatcher, DocumentsContract URI helpers and Path, MediaStore.AUTHORITY_URI.

### questions
- DocumentsContract.isRootUri/isRootsUri take a Context that the implementation ignores; the tests pass null. If the rom-agent prefers, these two tests can be dropped.
