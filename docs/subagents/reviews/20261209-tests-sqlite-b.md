# block-writer — ok

Sqlite edge-case self-tests: SQLiteDatabase CRUD/transactions/compiled statements, on-disk persistence, DatabaseUtils, ContentValues, MatrixCursor/MergeCursor/CursorWrapper and SQLiteQueryBuilder (incl. the compat additions), plus an FTS3 test that skips when the module is absent.

### questions
- Does JbrCheck.skip() throw (so the trailing return is dead) or return normally?
- Is JbrCheck.Block a nested type with a 'void run() throws Throwable' method?
