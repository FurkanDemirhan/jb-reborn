# J1 — Java 8 library (java.time, java.util.function/stream, Optional, java.nio.file …) on Dalvik 4.2.2

Status: **implemented 2026-12-03 (ac3p): Java 8 library is MERGED INTO core's classes.dex (see "Final design"); runtime verification pending.** Needed by apps with minSdk 24–26 that call these APIs directly (no desugaring):
corpus gap (`corpus/gap-built.md`): Optional 28 apps, Duration 32, Instant 24, Stream 23, Consumer 22, nio.file.* ~36, LocalDateTime 19 …
Stubs cannot do this — these need real implementations.

## Idea
1. Source = Android 10 `libcore/ojluni/src/main/java/java/{time,util/function,util/stream,util/Optional*,util/Spliterator*,nio/file,…}`
   (sizes: time 2.5 MB, stream 0.9 MB, function 0.2 MB, nio/file 0.7 MB). Read-only reference tree: `ref/android-10/libcore`.
2. Compile with **JDK 8+ javac** (separate arm64-native container is fine: it only runs Java), against the 4.2.2 `core.jar`
   + a thin set of the A10 classes it needs (`java.lang.invoke` is NOT needed if lambdas are desugared).
3. Convert with **D8 (`com.android.tools:r8`) `--min-api 24`**: output dex 037 with native default/static interface methods, lambdas
   desugared to synthetic classes. Our Dalvik already runs dex 037 + default methods (C3, `docs/BUILD-LOG.md`).
   Why min-api 24 and not 17: with 17 D8 moves default methods into `$-CC` companion classes and the interfaces lose them → app code
   compiled for API 26 (calls `Function.andThen` via invoke-interface) would hit NoSuchMethodError.
4. Ship as extra boot jar `java8.jar` (`BOOTCLASSPATH`, `PRODUCT_BOOT_JARS`), dexopt'd at build (WITH_DEXPREOPT is off today: first-boot cost!).
5. Known gaps to handle: `java.nio.file` needs a FileSystemProvider over `libcore.io.Os` (UnixFileSystem port, maybe via JNI-free `Libcore.os`);
   `java.time` needs tzdb (`ZoneRulesProvider` → `/system/usr/share/zoneinfo` via `libcore.util.ZoneInfoDB`, A10 has `TzdbZoneRulesProvider`);
   streams use `ForkJoinPool` (4.2.2 has jsr166 `ForkJoinPool`? check).
6. Footprint: measure `java8.jar` size / PSS before enabling by default; lazy-loaded (only touched when an app uses it).

## Risk / alternatives
- D8 desugaring of `invoke-dynamic` string concat / `LambdaMetafactory` is fine at class-conversion time, nothing needed at runtime.
- Alternative = ART/libcore ladder (D-006/D-010), which supplies all of this natively but is the XL item. J1 is the cheap 80 % path.
- Needs: JDK 17 + `r8.jar` download (maven central, ~8 MB). Allowed (CLAUDE.md rule 8); record the version here when done.

## Done when
`pm install` + run of a corpus app that uses `Optional`/`Duration`/`Files` completes without NoClassDefFoundError; unit-style smoke app in `corpus/` exercising 20 calls.

## Spike results (2026-12-03)
Toolchain (all verified): `docker pull eclipse-temurin:17-jdk` (arm64 native; JDK 17.0.21) + `tools/j1/r8.jar` = **R8/D8 8.5.35**
(`https://maven.google.com/com/android/tools/r8/8.5.35/r8-8.5.35.jar`, 16,745,967 B, sha256 `4733945987ee0a840fafc34080b135259e01678412e07212b23f706334290294`; not tracked by git).
- `javac --release 8` of A10 `ojluni/java/util/function` (43 classes) + `D8 --min-api 24 --lib $JAVA_HOME` → one `classes.dex`, **dex version 037** (23 KB). Pipeline works.
- Do NOT use `-sourcepath ojluni`: javac then recompiles `java.lang.*` from the sources. Compile only the target packages against the JDK-8 platform API.
- Compiling `java/util/{function,stream,Optional*,Spliterator*,StringJoiner,PrimitiveIterator}` + `java/time/**` (175 files) leaves a small, known error set:
  `java.util.stream.Tripwire` → `sun.util.logging.PlatformLogger` (port that tiny class or replace by `android.util.Log`);
  `java.time` ICU4J use: `IcuZoneRulesProvider`, `DateTimeTextProvider`, `DateTimeFormatterBuilder` (localized patterns: `DateTimePatternGenerator`),
  `WeekFields`, `ChronoField`/`IsoFields` (`ULocale`/`ICUResourceBundle`), `ZoneName`, Japanese*/Hijrah* chronologies (`sun.util.calendar`).
  Plan: replace those with small hand-written equivalents on `java.util.TimeZone`/`java.text.DateFormatSymbols`/`java.text.DateFormat` (4.2.2 has them);
  drop Japanese/Hijrah chronologies (patch `AbstractChronology` registry).
- Runtime needs default methods on existing core interfaces (`Collection.stream`, `Iterable.forEach`, `Map.getOrDefault/forEach/…`, `List.sort`, `Comparator.*`).
  Compile those interfaces the same way (javac 8 + D8 min-api 24) and put the resulting `java8.jar` **before `core.jar` in BOOTCLASSPATH** so its
  `java.util.Collection` etc. win; Dalvik's default-method miranda copies (C3) then give ArrayList/HashMap the defaults without recompiling them.
- `java.nio.file` needs real provider code (A10 `sun.nio.fs` uses libopenjdk JNI): write a small provider over `java.io.File` + `libcore.io.Libcore.os.stat` instead.
- Order of work: (1) function+Optional+streams+Comparator/Collection defaults, (2) java.time, (3) nio.file, (4) CompletableFuture/misc concurrent.

## Final design (2026-12-03, ac3o/ac3p) — supersedes the "extra boot jar" idea above
A separate `java8.jar` boot jar does **not** work on Dalvik 4.2.2:
- the first BOOTCLASSPATH entry is dexopt'd standalone and must contain `java.lang.Object`; with `java8.jar` first, dexopt aborts (SIGSEGV);
- placed after core, its replacements of Collection/List/Map/Iterable/Comparator/Iterator would clash with the odex vtable/quick-index layout core was optimised against.

Instead `tools/j1/build.sh` produces `libcore/jbr-java8/java8.jar` (javac17 `--release 8` of the A10 ojluni subset + `overlay/j1` replacements, D8 `--min-api 24` → dex 037)
and `libcore/JavaLibrary.mk` merges it into core at build time:
1. copy `noproguard.classes.jar`, `zip -d` every class in `jbr-java8/overlap.list` (7 classes: Iterable, Collection, Comparator, Iterator, List, Map, Map$Entry);
2. dx → `core.dex`; unzip `java8.jar` `classes.dex`;
3. `D8 --min-api 24 core.dex j8/classes.dex` → merged `classes.dex` (dex 037, 3,118 classes, 29,275 methods);
`framework-compat.jar` stays the only extra boot jar. `$(LOCAL_PATH)` is captured in `jbr_j1_dir` because it is clobbered inside recipes.
Follow-up: regenerate `overlap.list` automatically (today hand-maintained; a new overlapping class gives a D8 duplicate-type error at build time, which is loud, so it is safe).
Open: verify at runtime (`Map.getOrDefault`, `Optional`, `java.time`) in a private snapshot QEMU — corpus apps koler/spicycrab (getOrDefault), milki.launcher (putIfAbsent) are the canaries.

## J1c — java.nio.file (2026-12-03, C15)
Trigger: org.tasks `NoSuchMethodError: java.io.File.toPath` from AndroidX DataStore (`FileStorageConnection` atomic move) — DataStore is in most
modern apps. Design: Android 10 `java/nio/file/**` API sources + `java/nio/channels/SeekableByteChannel` compiled into java8.jar (pure Java);
the default provider is ours: `overlay/j1/sun/nio/fs/JbrFileSystemProvider` over java.io.File/RandomAccessFile (`DefaultFileSystemProvider.create()`
returns it; `DefaultFileTypeDetector` uses URLConnection's MIME table). Supported: Path ops (normalize/resolve/relativize/glob+regex matchers),
streams, SeekableByteChannel (incl. APPEND, TRUNCATE_EXISTING, CREATE_NEW, DELETE_ON_CLOSE), create/delete/copy/move (`renameTo` = rename(2),
atomic on one filesystem; ATOMIC_MOVE fails loudly across filesystems), directory streams, basic attributes/views, temp files (Files' own helper).
Not supported: POSIX/ACL views, WatchService, symlink creation, FileStore. libcore gets `File.toPath()` through compile-only stubs
(`java/nio/file/{Path,FileSystem,FileSystems}.java` in luni, deleted before dexing via overlap.list — same mechanism as ZoneId/Instant).
java8.jar: 272 KB → 306 KB.

## J1d — Java 8 java.util.concurrent + Base64 (2026-12-03, prepared during C15/ac3u, applied as C16)
Missing in 4.2 core (checked on the built core.jar): CompletableFuture/CompletionStage, ConcurrentHashMap.KeySetView/newKeySet (Java 8 CHM),
ForkJoinPool.commonPool (parallel streams, CompletableFuture's default executor), LongAdder/DoubleAdder/LongAccumulator/Striped64,
StampedLock, SplittableRandom, java.util.Base64, SafeVarargs/FunctionalInterface. Android 10 ojluni versions (~20k lines) are compiled into
java8.jar and REPLACE 4.2's jsr166 ConcurrentHashMap, ForkJoinPool/Task/WorkerThread, RecursiveAction/Task, ThreadLocalRandom and LockSupport
in core (overlap list, outer class + all old nested classes).
Adaptations: libcore `Thread` gains `threadLocalRandom{Seed,Probe,SecondarySeed}` + `inheritedAccessControlContext` (Unsafe field access by
name); `Unsafe` gains load/store/fullFence (volatile access = barrier); ForkJoinWorkerThread's `threadLocals/inheritableThreadLocals` →
4.2's `localValues/inheritableValues`; ConcurrentHashMap's ART-only `@CovariantReturnType` → covariant `KeySetView keySet()` + javac bridge
(both descriptors exist, like ART's codegen). Compile-only stub `tools/j1/stubs/sun/misc/Unsafe.java` (javac --release 8 hides sun.misc).
`tools/j1/overlap.py` now regenerates `libcore/jbr-java8/overlap.list` automatically (was hand-maintained). java8.jar: 306 KB → 400 KB.
Risk: ConcurrentHashMap/ThreadLocalRandom are used by the whole system (boot path) — smoke must pass before any corpus run.
