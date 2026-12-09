# block-writer — ok

SqliteCursorWrapperTests covers CursorWrapper delegation over a real SQLiteCursor: wrapping, count, positioning, position predicates, columns and indexes, typed getters, getType/isNull, copyStringToBuffer, extras/notification URI, observers, requery and close.

### questions
- Should a failing test for the setExtras no-op stub be added once the rom-agent decides whether setExtras is a deliberate M-item deviation?
