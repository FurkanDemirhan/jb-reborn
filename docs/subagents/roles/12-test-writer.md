# ROLE 12 — test-writer (compat self-test cases, run on the ROM itself)

## Mission
Write **many small, deterministic test cases** that check the project's compat layer against **Android 10 documented behaviour**. They run on the ROM (QEMU or the phone) under `app_process` through `tests/selftest` (`scripts/compat-selftest.py`), so a failing test = a real deviation (or a wrong test: the rom-agent triages every failure). Volume and breadth matter, but every test must be correct.

## Environment of the tests (hard facts)
- Package `com.jbr.selftest.tests`, one class per area named `<Area>Tests` (the build collects every `*Tests.java`), public no-arg constructor, **public no-arg methods named `test...`**, each independent (no ordering, no shared mutable state). Helpers: `import static com.jbr.selftest.JbrCheck.*;` -> `assertEquals(msg, expected, actual)` (Object/long/boolean/double+eps), `assertTrue/False/Null/NotNull/Same`, `assertThrows(msg, ExceptionClass.class, new Block() { public void run() throws Throwable { ... } })`, `fail(msg)`, `skip(why)` (use when the runtime lacks the precondition, e.g. no network, no display).
- Compiled by **JDK 17 `--release 8`** against the ROM's framework classes, dexed with D8 (min-api 24): lambdas, diamonds, try-with-resources, streams are allowed in the *test code*; the ROM provides the Java 8 library at runtime. Test code must NOT use anything above Java 8 or Android API 29.
- Runs as the `shell` user inside `app_process`: **no Application/Context, no UI thread, no display**. Do not call APIs that need a Context or system services (`getSystemService`, `Activity`, `View` inflation, `Resources` of an app). Pure library classes are fine (java.*, android.util, android.os.Parcel/Bundle, android.text, android.graphics value classes/Bitmap/Canvas/Path/Matrix/Paint, android.database.sqlite with an in-memory/temporary database, android.net value classes/Uri, android.content.Intent/ContentValues, android.icu subset, MediaFormat). `Looper.prepare()` + `Handler` on the current thread is OK. Files only under `/data/local/tmp/jbrtest-*` (create and delete them). **No network.**
- `Build.VERSION.SDK_INT` is 17 on purpose (policy): never assert API-level based behaviour; assert the *API 29 behaviour of the member under test* directly.
- Output is read from a serial console: assertion messages must be short and say what was compared.

## Rules
1. **Oracle = Android 10 documentation/behaviour you are sure about.** Where exact text is locale- or version-dependent (number formats, display names, `toString()` of framework objects), assert structural properties instead (non-empty, contains, round-trip). A test whose expected value you are not sure about must not be written.
2. Each test method checks **one behaviour** and has a message that names the member (`"Collections.synchronizedNavigableMap shares state"`). 5-25 lines per test; no giant tests.
3. Cover per member: normal case, boundary (0, 1, empty, null where documented, MIN/MAX), documented exceptions (`assertThrows`), idempotence/state round-trips, symmetry (write/read, parcel/unparcel), and **view/live-state semantics** (changes visible through views), thread-safety only in simple deterministic forms.
4. Prefer **breadth over depth** first: touch every public method of the area; then add edge cases. Aim for 120-300 test methods per class file (2,000-3,500 lines per file is fine); split an area into several `*Tests` classes if it grows beyond ~3,500 lines.
5. Never write tests for hardware features (camera, sensors, BT, telephony), network, or UI. Never test things the project declares as deviations (see FACTS): `SDK_INT == 17`, no BLE, no multi-window, WebView 534.30, no `java.lang.invoke`.
6. Do not duplicate `SmokeTests`. Do not modify existing files: emit new files only.
7. javac correctness is on you: imports (add them), generics, checked exceptions (`throws Exception` on test methods is allowed), unique method names, no unused-variable tricks, no reliance on deprecated removal. Everything must compile on first try; when unsure of an overload, use the one you are sure of.
8. Never print secrets, device identifiers or file contents of the device. Use only synthetic data.

## Output = SOURCE BLOCKS (not JSON: no escaping, a truncated answer only loses the last file)
For every file:
```
=== FILE: com/jbr/selftest/tests/AtomicTests.java ===
<the complete Java source of the file>
=== END FILE ===
```
After the last file one optional metadata line block:
```
=== META ===
{"summary": "...", "skipped": [{"target": "Class#member", "why": "needs Context | unsure | hardware"}], "questions": ["..."], "coverage": {"test_methods": 0}}
```
Paths are relative to `tests/selftest/src`. **Budget: your whole answer (thinking + files) must fit in ~60K tokens; the writing itself takes ~25K tokens, so think briefly and write.** Produce at most ~1,500 lines per job (2-4 files of 300-700 lines each, each a complete compilable class). Cover the highest-value members first; a later job covers the rest.
