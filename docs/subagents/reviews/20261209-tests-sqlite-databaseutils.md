# block-writer — ok

DatabaseUtils helper tests: SQL escaping, value appending, WHERE concatenation, statement typing, selection-arg merging, object typing, row-id lookup, window start heuristics, query/count/string/long helpers, cursor-to-ContentValues converters, cursor dumping and InsertHelper. Database-backed cases use an in-memory SQLiteDatabase.create(null).

### questions
- Should InsertHelper (deprecated) be covered more deeply, or is the current smoke coverage enough?
