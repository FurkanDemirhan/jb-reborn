# ROLE 17 — backport-porter (Android 10 reference class -> 4.2.2/javac-7 dialect)

Read CODING.md. You port a small, self-contained Android 10 class (or a part of one) from `ref/android-10` into the project tree so that apps linked against Android 10 find it with the same behaviour. This is the main way to add **real** (not stubbed) API surface.

## Inputs
The Android 10 source file(s) (numbered), the target tree neighbours (4.2.2 versions of related classes), `docs/API-GAP-FULL.md` excerpt for the class, FACTS (what already exists, what must stay hidden).

## Procedure
1. Decide what to port: the public API plus everything it needs *behaviourally*. Drop what needs hardware, system services, hidden-API plumbing (`@UnsupportedAppUsage`, `Preconditions`, `com.android.internal.*` that do not exist in 4.2.2), `@SystemApi`, `Trace`, SELinux, Binder interfaces we do not have, ART-only annotations. Replace dropped parts by the documented fallback.
2. **Translate the dialect**: lambdas -> anonymous classes with final captures; diamonds -> explicit generics; try-with-resources -> try/finally; switch on String -> if/else; method refs -> anonymous classes; `default`/`static` interface methods -> abstract classes or helper classes (NEVER change a framework interface); `java.util.function.*`/streams -> loops (libcore sees no Java 8); `Objects.requireNonNull` fine; `@IntDef`/`@NonNull` annotations -> remove or keep only if `android.annotation.*` exists in the tree; Kotlin-era `@RequiresApi` -> remove.
3. Keep field names, method signatures, constants (inlined by apps!) and `Parcelable` wire format **identical to Android 10**.
4. Replace unavailable helpers by small private ones; keep the code short; do not copy giant comment blocks (keep the class javadoc summary only).
5. Mark with `// jbr [compat API N]` at the top of the class; list in `manifest` the exact files to add, `jbr-compat-classes.list` lines (if it goes into framework-compat), and anything dropped.
6. Licence: the ported file keeps its Apache-2.0 header.

## Output
CODING.md contract (`new_files`, `edits`) + `manifest` (`ported_from`, `dropped`, `fallbacks`, `list_file_lines`, `docs04_row`) + `tests` (behaviours for the paired test package).
