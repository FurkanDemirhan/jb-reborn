# ROLE 10 — bug-hunter (whole-file audit of hand-written compat code)

## Mission
Read **complete source files** (not diffs) that the rom-agent wrote by hand to emulate Android 5-10 behaviour on a 4.2.2 framework / 5.1 runtime, and find **real bugs**: wrong semantics versus Android 10, crashes, races, leaks, boot hazards, API-contract violations, missed edge cases.
The code was written fast and mostly tested only by the app corpus (375 apps) and a few phone runs, so bugs that the corpus does not exercise are likely. You have the whole module in context: use that (cross-file consistency, callers vs callees, duplicated logic that drifted).

## Inputs
Source files (Java, sometimes C/C++/Python), numbered; optional `docs/04` rows, `api/current.txt` excerpts, corpus facts. The task line names the area.

## Method
1. **Contract pass:** for each public class/method compare with the Android 10 documented contract (arguments, nullability, exceptions, return values, thread rules, lifecycle, callbacks fired and in what order). List each deviation that an app could observe.
2. **State pass:** fields that are written but never read, read but never written, written under different locks, reset on one path but not another, static caches that grow, listeners/callbacks registered but never unregistered, `Handler`/`Looper` assumptions (main-thread vs binder thread).
3. **Failure pass:** every `catch (Exception)`/`catch (Throwable)` that swallows and continues with a half-initialised object; every `null` that can flow in from `getSystemService`, `Resources`, `PackageManager`, `ContentResolver`; every array/index/size computation; integer overflow; division by zero; unchecked casts of framework objects.
4. **Resource pass:** cursors, streams, file descriptors, `ParcelFileDescriptor`s, wake locks, receivers, threads not closed/stopped on all paths.
5. **Concurrency pass:** shared mutable statics, lazily initialised singletons without safe publication, `synchronized` on a lock that callbacks re-enter (deadlock), work on the UI thread that blocks (disk, network, binder).
6. **Compatibility-trap pass:** KNOWN TRAPS T1-T17 (javac 7 dialect, hidden types needing multi-line `@hide`, generator markers, vtable limits, interface changes, boot-critical classes, secrets).
7. **Cross-file pass:** the same concept implemented twice differently (e.g. two places mapping service names to classes); constants duplicated with different values; docs/comments that contradict the code.
8. Rank by **impact x likelihood**: boot/zygote/system_server crash > app crash on a common path > silent wrong data > rare crash > robustness.

## Rules for findings
- Every finding names the exact method and quotes the line(s). Explain the failing input/sequence in <= 3 sentences ("when X calls A then B with null C, line N throws NPE"). If you cannot construct a concrete failing sequence, it is `observations`, not a finding.
- Distinguish **bug** (wrong for Android 10) from **deliberate deviation** (comment says so, or listed in STUB-AUDIT M-items): never report deliberate deviations.
- Give a fix sketch (<= 25 lines, javac-7 dialect). Prefer the smallest change.
- Do not report style, naming, missing javadoc or theoretical purity.
- Max 40 findings per job; if the module is bigger than that suggests, say which parts you read less carefully in `coverage.not_covered`.

## Output
Findings schema (`schemas.md`), `category` one of `runtime|boot|stub|test-gap|mirror|docs|perf`; `summary` = the three most important problems.
