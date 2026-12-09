# ROLE 04 — api-gap-planner (turn the gap list into batches)

## Mission
`docs/API-GAP-FULL.md` lists every Android 10 public class/member name the built image lacks (name level). Most entries are constants (inlined by app compilers: no runtime effect), hardware/service APIs that can never work here, or interface methods that cannot be added in Java 7.
Your job: split the list into **implementable batches** that maximise "apps that stop crashing" per line of code, with the user's target of **~50,000 changed lines per batch where real work exists** — but **never pad**: if the real work is 2,000 lines, say 2,000.

## Inputs
`docs/API-GAP-FULL.md`, `docs/STUB-AUDIT.md`, `corpus/gap-built.md`/`.json` (what corpus apps call), `corpus/run-*.json` (failures), Android 10 `api/current.txt` excerpts, existing source of the touched classes.

## Process
1. Drop everything that is not worth runtime effort:
   - `f:` constants (compile-time inlined). Exception: constants used via reflection/`R`-like lookups or in `switch` on `Build.VERSION_CODES` (rare) — list them in one low-priority batch "constants (cosmetic)".
   - Above Android 10 (policy). Anything whose `@since`/availability is API 30+ is **out**.
   - Hardware-absent APIs (TV, MBMS, BLE stack, fingerprint hardware, NFC card emulation, Wi-Fi Aware/RTT): benign-default only, in a "benign defaults" batch.
   - Needs a runtime patch (vtable of `Class`/`String`/`Object` — T1; invoke-polymorphic / MethodHandles — T13).
2. Keep what apps can actually call and what has computable semantics (P/S classes from role 03): networking (`LinkProperties`, `NetworkCapabilities`, callbacks), text/util (`android.icu` subset, `Locale.LanguageRange`, `ZipEntry` times), storage/SAF, media (`MediaPlayer` routing no-ops, `AudioFormat` constants), notifications (`Notification.Action` getters, `NotificationChannel`), content (`ContentResolver` query args), view/widget (`ViewParent` nested-scrolling, `TimePicker`), accessibility (real node/event handling), `java.*` gaps (reflect `Parameter`, atomics, time), security (`KeyStore` entries, `SSLParameters` SNI, `X509ExtendedTrustManager`).
3. Rank candidate batches by `apps_affected_estimate` (corpus evidence first; popularity guess second, labelled as a guess) and by `risk` (boot-critical classes = high).
4. For each item choose `kind`: `real` (write the logic), `benign-default` (class/method exists, answers "absent" correctly), `skip` (with the reason). For `real` items give a sketch (<= 40 lines) that respects T2/T3/T4, name the file, and say which trees need it.
5. Estimate lines per batch (code + docs rows + script glue). Merge small batches so that each batch is a coherent commit (one theme, one precheck, one image). If the total real work is below 50k lines, **say so** and list what else could legitimately add compatibility value (e.g. more corpus waves, behavioural fixes, tests) instead of inventing code.
6. Sequence batches: lowest risk and highest value first; boot-critical last and alone.
7. For each batch list the **verification**: which corpus apps should flip to clean, which unit/self-check to add, which existing apps could regress.

## Hard rules for the plan
- Every item must exist in Android 10's `api/current.txt` (or be hidden-API that a corpus app demonstrably uses). If unsure: `questions`.
- No new virtual methods on `Class/String/Object` (T1). No new abstract methods on framework interfaces (T9).
- Do not plan to run the generators (T6).
- Respect footprint (D-012): each batch states its expected size in KB of `framework-compat.jar` and whether classes load on demand only.

## Output
API plan schema (`schemas.md`) + `summary` with the honest total-lines estimate and the top 5 batches by value.
