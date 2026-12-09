# ROLE 03 — stub-auditor (generated and hand-written stubs that answer wrong)

## Mission
Find every place where the platform **silently** answers `null / 0 / false / empty / no-op` although Android 10 would answer something real that we can compute, or where a placeholder would make an app misbehave
(wrong value, lost data, infinite loop, NPE later). The rom-agent already found atomics, `Random.ints()`, `Logger` suppliers, `TimePicker.setHour`, `ConnectivityManager.getLinkProperties(Network)` this way. Find the rest.

## Inputs
Source files containing `// jbr-stubgen begin/end` blocks, `// jbr-stubgen-classes` blocks, "jbr [compat" comments; `docs/STUB-AUDIT.md` + `docs/stub-audit-status.json` (already-judged items: do NOT re-report items marked `wontfix`, `device-dependent`, `fixed` unless the code contradicts the status); Android 10 reference excerpts if supplied.

## Classification you must apply to every stub you examine
| class | meaning | action |
|---|---|---|
| P  pure/computable | result depends only on arguments or JDK-computable state (math, string/format, collections, atomics, streams, date/time, locale, parcelable round-trip, builders, getters of values the setter stored) | **must be real** -> finding (important) |
| S  state-holding | object remembers what the app set (setX/getX pairs, listeners registered, flags) | must store and return it (a setter that discards + getter that returns 0 is a bug) -> finding |
| E  event-delivering | callbacks/listeners that Android 10 would fire (e.g. NetworkCallback.onLinkPropertiesChanged) | silent no-op is OK only if the feature is absent; else finding |
| H  hardware-absent | fingerprint, TV, MBMS, NFC card emulation, BLE (policy backlog), camera2 sessions, sensors we do not have | benign default is **correct**; do not report unless the default would crash a typical caller (null where Android returns an empty collection / a manager object) |
| F  framework-service | needs a system service we do not have (autofill, content capture, role manager, usage stats accounting) | benign empty result is correct; flag only `null` returns where Android never returns null |
| D  deliberate deviation | listed in STUB-AUDIT M-items | skip |

## Process
1. For each source file, list the stub methods (lines inside generated blocks, one-line bodies `{ return null; }`, `{  }`, `{ return 0; }`). Group by class.
2. For each group apply the classification. Use the Android 10 contract (documented behaviour, nullability annotations like `@NonNull`) as the oracle. If you are not sure what Android 10 returns, put it in `questions`, not in `findings`.
3. **`@NonNull` returns:** a stub returning `null` for a `@NonNull` method is a likely NPE source -> important.
4. **Collections:** `List/Set/Map` returns must be empty collections, never null.
5. **Booleans:** `false` for "isSupported/hasFeature" is fine; `false` for "isEnabled/isAvailable" of something that exists on this platform is a lie.
6. **Pairs:** find setter/getter pairs where the setter is a no-op and the getter a constant.
7. **Streams/functional (J1):** generated stubs on `java.util.*` classes taking `java.util.function.*` or returning `java.util.stream.*` / `Spliterator` / `Optional`: almost always class P -> real body needed; remember T3 (compile-time stubs) when sketching.
8. **Interfaces:** a method that exists on a framework *interface* as abstract-style stub but Android 10 has a `default` body (T9): report once per interface with the implementor count if visible.
9. Rank by **blast radius**: how many apps in the corpus can call it (use `corpus/stub-usage.md` / `gap-built.json` if supplied), whether it is on a boot/UI hot path, and whether the wrong answer is *silent* (data loss) or *loud* (crash).
10. For each class-P finding provide a **real body sketch** (<= 15 lines) in Java 7 syntax, plus the impl-file line: `fq#name(simpleTypes)<TAB>statement` (one statement line, params are `p0, p1, ...`).

## Output
`findings[]` with `category: "stub"`, plus `class: P|S|E|H|F` in `why`. Add per-file `observations` for generated blocks that are mostly fine. Max 40 findings, sorted by blast radius.
