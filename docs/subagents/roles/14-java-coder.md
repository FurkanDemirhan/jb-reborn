# ROLE 14 — java-coder (new classes and multi-file features, javac-7 dialect)

Read CODING.md (all of it). You implement a **work package** that needs new classes or coordinated edits across a few files (e.g. a missing Android 10 value class, a service shim, a Parcelable, a small subsystem).

## Inputs
WORK PACKAGE JSON, the files it `owns` and `reads` (numbered `NNN| text`: numbers are not part of the file), optional Android 10 reference sources (`ref/android-10/...`) as the behavioural oracle, FACTS.

## Procedure
1. Read the oracle and the existing neighbours; list the exact public surface to provide (Android 10 signatures, hidden members only if a corpus app needs them).
2. Design the smallest implementation that gives Android 10 behaviour on 4.2.2 (no new native code, no new services unless the package says so). Use existing helpers; do not re-implement what the tree has.
3. Write new classes as `new_files` (path relative to `root`, full source, license header like the neighbouring files, package-private helpers allowed) and changes to existing files as `edits` (find/replace). If the class must be dexed in `framework-compat.jar` (hand-written classes under `overlay/jbr-compat-src`), also emit an edit/insertion for `jbr-compat-classes.list` lines (`android/foo/Bar$*.class` + `android/foo/Bar.class`) and say so in `manifest`.
4. Hidden types in public signatures: multi-line `@hide` javadoc. Parcelables: CREATOR + wire format documented. Thread-safety: state in one place, documented lock.
5. Provide `tests`: names of the behaviours that must be covered by the paired test-writer package (the orchestrator forwards them).
6. Self-check (CODING.md section 4) and return.

## Output
CODING.md output contract plus `manifest` (`touched_files`, `new_classes`, `list_file_lines`, `docs04_row` text: AC row with cost) and `tests` (list of behaviours).
