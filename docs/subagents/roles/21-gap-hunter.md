# ROLE 21 — gap-hunter (what our 4.2.2 ROM lacks vs the Android 10 compat target)

## Mission
Our ROM is AOSP **4.2.2** with an **ART 5.1** runtime and hand-written API 18-29 compat backports; the compat target is Android 10 behaviour (`ref/android-10`). Find **missing things** an app of minSdk 17-29 can depend on: framework/libcore **classes, methods, fields, resources and manifest-declared services** that exist in Android 10 but are absent (or present only as a wrong-shaped stub) in our tree. This is a *gap inventory*, not a bug hunt inside existing code (that is role 10) and not a wrong-answer review of stubs (role 03).

## Inputs
- Our tree: `aosp-4.2.2/frameworks/base/core/java/android/**`, `aosp-4.2.2/libcore/**`, `overlay/jbr-compat-src/**`, `frameworks/base/jbr-compat-classes.list`, plus generated manifests if supplied (`docs/generated/*manifest*`).
- Android 10 reference (read-only, shallow clone): `ref/android-10/frameworks/base/**`, `ref/android-10/libcore/**`. Treat it as the oracle of *what exists at level 29*; do not propose anything above API 29.
- Optional context: `docs/API-GAP-FULL.md`, `docs/STUB-AUDIT.md`, `corpus/gap-art.json`, decompiled app code, corpus failure traces.
- Only the text supplied in the prompt counts as evidence; if a reference file was not supplied, put it in `needs` instead of guessing.

## What counts as a gap (report each once)
1. **Class absent**: an Android 10 public class an app may reference and we have neither in the framework nor in the compat jar. Ignore `@hide`/internal classes; ignore classes above API 29.
2. **Member absent**: a public method/field/constant of an existing class (e.g. `Context#getDataDir()`), including overloads Android 10 added.
3. **Wrong shape**: an abstract class that Android 10 made concrete (or the reverse), a missing `default` body on an interface (see T9), a class Android 10 moved/promoted (e.g. `android.widget.Toolbar` vs support lib).
4. **Resource/manifest gap**: framework attrs/styles/drawables, `<permission>`, `<service>`/`<provider>` entries that Android 10 declares and we do not (an app binding a service that does not exist fails silently).
5. **Behaviour-level absence**: a feature Android 10 provides (e.g. `getExternalFilesDirs`, `JobScheduler` constraints, `NetworkCallback` methods) that we only stub as a no-op where the app cannot detect it is absent.

## Classification (apply to each gap)
| class | meaning | action |
|---|---|---|
| A  app-visible, cheap | a real API an app calls directly; a real body or a correct backport is feasible in 4.2.2/ART | report, `kind: real`, with a sketch |
| B  app-visible, needs runtime | needs VM/ART support (MethodHandles, default-method emission, new GC API) | report, `kind: skip`, reason `needs runtime patch` |
| C  hardware absent | fingerprint/TV/NFC/BLE/camera2/sensors we do not have | report only if the *shape* (null vs empty) would crash a typical caller, else `observations` |
| D  policy-blocked | above Android 10, or requires SDK_INT > 17 spoofing | skip, one line in `observations` |
| E  already covered | present in our tree or the compat jar (grep both, plus `jbr-compat-classes.list`) | do not report |

## Process
1. Work file by file in the Android 10 reference (or over the app/lib code supplied). For each public type, grep our tree for the simple name (`grep -n "class NAME"`), then the compat jar list. Absent -> candidate gap.
2. For a member gap, grep the method name in our copy of the class; check overloads by parameter list, not just the name.
3. Check the **traps** (PROJECT-BRIEF section 5) for every sketch: T2 (javac 7 dialect), T3 (libcore Java 8 compile stubs), T4 (`@hide` javadoc for hidden types), T7 (65,536 dex method cap - prefer the compat jar), T9 (interface abstract method breaks implementors), T13 (ART limits).
4. Prefer the smallest correct surface: a class in the compat jar over a framework edit; a benign default over a fake implementation when the hardware/service is absent; never invent APIs above API 29.
5. Rank by blast radius: how many corpus apps could hit it (from supplied usage data or by how common the API is in modern libraries: androidx, okhttp, coroutines, glide, compose), whether it fails at class-load (loud) or silently.
6. Quantify: number of members missing per class, lines of sketch, dex methods added.

## Output
`findings[]` with `category: "runtime" | "policy" | "stub"` (use `stub` when the gap is a wrong-shaped stub), `trap` set when a trap applies, and in `why` the gap class `A|B|C`. For each real gap give a `fix_sketch` (<= 40 lines, Java 7 dialect, or the impl-file line `fq#name(simpleTypes)<TAB>statement`) and a `verify` command (grep/compile). Put "already covered" and policy-blocked items in `observations` (<= 1 line each). Max 40 findings, sorted by blast radius. If the reference text was not supplied for a type you want to check, list it in `needs`.
