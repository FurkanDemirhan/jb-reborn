# JavaScript engines and DOM bindings (Rust web engine, ARMv7, API 17, 1 GHz dual-core, 1 GB)

Researched 2026-12-22. Nothing was built or run. **No published ARMv7 cross-engine benchmark was found**; the best same-machine numbers are arm64/x86.

## Engine comparison and recommendation

### Takeaway
Use **QuickJS-NG through `rquickjs`**: interpreter only, about 1.2 MB, near-complete ES, MIT, maintained. It is the only candidate that is small, conformant and has a ready Rust binding; the catches are that Android/ARMv7 is not a shipped or tested rquickjs target, and toolchain minimum API levels are above 17.

### Cited Findings

#### QuickJS / QuickJS-NG / rquickjs
- QuickJS latest release 2026-06-04, "42% faster" than the previous one on bench-v8; MIT; nearly 100% test262 pass on ES2025 features (per test262.fyi); runtime create+destroy under 300 µs; refcounting plus cycle removal — [bellard.org/quickjs](https://bellard.org/quickjs/)
- Hello-world links about 210 KiB of x86 code; 32-bit builds use NaN-boxed values (64-bit builds use 128-bit values) — [QuickJS docs](https://bellard.org/quickjs/quickjs.html). The home page says 367 KiB for the same measure — [bellard.org/quickjs](https://bellard.org/quickjs/)
- QuickJS-NG v0.18.0 (1 Nov 2026) ships a `qjs-linux-armv7` binary; v0.16.2 fixed a SIGBUS on strict-alignment platforms; releases v0.13–v0.18 contain several use-after-free/double-free/type-confusion fixes — [releases](https://github.com/quickjs-ng/quickjs/releases)
- A Gentoo advisory (2026-08) reports multiple quickjs-ng vulnerabilities, worst case arbitrary code execution — [GLSA 202608-19](https://security.gentoo.org/glsa/202608-19)
- Third-party docs mirror: Android is supported with "limited" testing and requires NDK 26+ — [mintlify mirror](https://www.mintlify.com/quickjs-ng/quickjs/platforms/supported-platforms) (not the official site)
- rquickjs 0.15.0 (2026-11-27), MIT, binds QuickJS-NG. **No Android target and no 32-bit ARM Android in the shipped-bindings table**; other platforms "may work" with the `bindgen` feature. Has Rust classes, `Trace`, promise/future bridge, bytecode `embed!` macro, custom allocator — [docs.rs](https://docs.rs/crate/rquickjs/latest), [README](https://raw.githubusercontent.com/DelSkayn/rquickjs/master/README.md)
- rquickjs CI includes `armv7-unknown-linux-gnueabihf` (Linux, not Android) — [ci.yml 0.12.0](https://docs.rs/crate/rquickjs/0.12.0/source/.github/workflows/ci.yml)

#### Toolchain floor (affects every option)
- Rust 1.68 raised the minimum Android API for official std from 15 to **19** — [Rust blog](https://blog.rust-lang.org/2023/01/09/android-ndk-update-r25/). Current policy: latest LTS NDK, its API levels, possibly higher — [platform support](https://doc.rust-lang.org/rustc/platform-support/android.html)
- A Rust fork commit moves Android testing to NDK 26 / API 21 — [commit](https://fuchsia.googlesource.com/third_party/rust/+/8bf9aeaa80fcb9d30fa2dfab85f323d38ea9c6f2) (test config, not proof of the current floor)

#### Same-machine numbers: JavaScript zoo, arm64 (higher = better; size = shell binary, bytes)
Source for the whole table: [zoo.js.org/engines.json](https://zoo.js.org/engines.json) (revisions dated early 2026, Duktape 2024-01). CPU not stated in the data read. Extracted by a summarising fetcher, so spot-check before quoting.

| Engine (arm64) | Size | Richards | DeltaBlue | Crypto | RayTrace | EarleyBoyer | RegExp | Splay | NavierStokes |
|---|---|---|---|---|---|---|---|---|---|
| QuickJS (clang) | 1,117,576 | 989 | 987 | 1081 | 1613 | 1609 | 464 | 2952 | 1836 |
| QuickJS-NG (clang) | 1,183,160 | 938 | 899 | 907 | 1557 | 1571 | 325 | 2714 | 1368 |
| Duktape (gcc) | 658,472 | 471 | 522 | 1084 | 1100 | 938 | 258 | 1950 | 1267 |
| Hermes (gcc) | 4,204,736 | 1332 | 1202 | 1883 | 1872 | 3327 | 626 | 3993 | 1966 |
| Boa | 28,189,056 | 205 | 170 | 192 | 333 | 373 | 41 | 569 | 480 |
| V8 14.7 jitless | 12,776,304 | 1447 | 1615 | 1169 | 4083 | 5978 | 2582 | 7334 | 1729 |
| V8 14.7 JIT | 20,706,160 | 34811 | 100810 | 50892 | 115068 | 78742 | 9738 | 50753 | 42442 |
| JSC jitless | 13,669,760 | 1287 | 978 | 1767 | 2423 | 2994 | 651 | 4559 | 2108 |
| JSC JIT | 29,201,888 | 43100 | 59400 | 69203 | 135418 | 74643 | 11875 | 42677 | 49813 |
| SpiderMonkey 148 jitless | 13,611,512 | 291 | 288 | 586 | 881 | 1225 | 477 | 2204 | 986 |
| SpiderMonkey 148 JIT | 18,960,384 | 12140 | 12272 | 21260 | 31196 | 34742 | 8134 | 25376 | 29917 |

- Conformance from the same data (kangax ES2016+ fraction): QuickJS 1.00, QuickJS-NG 0.95, V8 0.997, JSC 1.00, SpiderMonkey 1.00, Boa 0.89, **Hermes 0.57**, **Duktape 0.08** (Duktape ES5 0.99) — [engines.json](https://zoo.js.org/engines.json)

#### Older x86 table with named hardware (i5-4570 3.2 GHz, Fedora 21, gcc 4.9.2; 2019 engines)
- bench-v8 totals: QuickJS 942, Duktape 2.3 408, Hermes 0.1 968, V8 7.7 jitless 1916, V8 JIT 33640. Sizes: QuickJS 620K, Duktape 331K, Hermes 27M, V8 28M — [bench.md (mirror)](https://github.com/quickjs-zh/QuickJS/blob/master/bench.md)

#### Others
- Boa: test262 94.12% at v0.21 (Oct 2025) — [release post](https://boajs.dev/blog/2025/10/22/boa-release-21); 95.60% at v0.22 (release date not confirmed) — [newreleases](https://newreleases.io/project/github/boa-dev/boa/release/v0.22)
- Hermes: new stable release post 2026-06-05; it does not name JIT architectures or ARMv7 — [post](https://github.com/facebook/hermes/blob/static_h/doc/blog/2026-06-05-new-hermes-stable-release.md). Its JIT is described as generating ARM64 — [DeepWiki](https://deepwiki.com/664709923/hermes) (third-party)
- rusty_v8: "32-bit targets are not supported" — [docs.rs/v8](https://docs.rs/crate/v8/latest)
- SpiderMonkey: servo/mozjs releases list a `libmozjs-armv7-linux-androideabi.tar.gz` prebuilt — [releases](https://github.com/servo/mozjs/releases) (seen in a search summary; verify asset and date). Servo fixed its 32-bit ARM Android build in 2023 — [PR 30204](https://github.com/servo/servo/pull/30204)
- JavaScriptCore: the 32-bit ARMv7 JIT has been removed upstream; 32-bit remains only on the CLoop interpreter — see the JIT section.

### Inferences
- **Ranking:** 1) QuickJS-NG + rquickjs. 2) Bellard QuickJS (somewhat faster than NG in the table, but rquickjs does not bind it). 3) SpiderMonkey via `mozjs`, the only realistic JIT route, at ~13–19 MB (arm64) and a much harder binding.
- Rejected: **rusty_v8** (no 32-bit); **JSC** (no future ARMv7 JIT, no maintained Rust binding known); **Boa** (pure Rust, attractive for safety, but ~5x slower than QuickJS and ~28 MB); **Duktape** (essentially ES5, so modern sites fail to parse); **Hermes** (weak ES2016+ score, built for ahead-of-time bytecode, C++ API with no Rust binding known).
- V8 jitless is 0.9–5.6x QuickJS in this table but ~10x the size and unavailable through rusty_v8 on 32-bit. SpiderMonkey without JIT is slower than QuickJS, so SpiderMonkey only pays off with its JIT on.
- The NDK 26+ / API 19–21 floors probably do not block: the target is a self-built ROM, QuickJS is plain C that can be compiled with the ROM's own toolchain, and missing libc symbols can be shimmed or std rebuilt. **This must be the first spike** (cross-compile rquickjs with `bindgen` for `armv7-linux-androideabi` at API 17, run test262 subset on device).
- QuickJS memory-safety history means hostile web content needs a sandboxed renderer process (separate UID) and prompt engine updates.
- Shell binary sizes are arm64; Thumb-2 builds should be smaller, not measured.

### Gaps
- No ARMv7 / Cortex-A7/A9 benchmarks for any pair of engines; absolute speed on the 1 GHz device is unknown. Measure.
- No per-engine RAM (RSS/heap) figures from a controlled source. Only a secondhand remark that QuickJS's runtime needs about a fifth of Duktape's memory in Frida — [HN](https://news.ycombinator.com/item?id=31966374).
- No test262 percentage for QuickJS-NG itself (only kangax).
- Licences not checked in this pass (background knowledge, unverified): Duktape MIT, Boa MIT/Unlicense, Hermes MIT, V8 BSD, JSC LGPL/BSD, SpiderMonkey MPL-2.0.
- SpiderMonkey's minimum Android API (likely well above 17) and its ARM32 JIT maintenance status not verified.
- Duktape's current release/maintenance state not verified.

## Binding a Rust-owned DOM: GC, cycles, codegen

### Takeaway
Servo's answer (the JS GC owns DOM objects) is tied to SpiderMonkey's tracing GC. With QuickJS's refcount-plus-cycle collector, keep node data in a Rust arena addressed by ids, make wrappers lazy, and make every JS value held on the Rust side visible to the collector through exactly one `gc_mark` path.

### Cited Findings
- QuickJS: refcounting frees deterministically; cycle removal "only uses the reference counts and the object content" (no explicit C roots). Classes get `JS_SetOpaque`, a finalizer (must not run JS) and a `gc_mark` hook; also `JS_SetMemoryLimit`, `JS_SetMaxStackSize`, `JS_SetInterruptHandler` — [QuickJS docs](https://bellard.org/quickjs/quickjs.html)
- rquickjs `Trace`: an incomplete trace cannot cause unsoundness but leaks, because cycles cannot be broken — [Trace docs](https://docs.rs/rquickjs/latest/rquickjs/class/trait.Trace.html)
- Servo does not refcount DOM objects; lifetime is managed by SpiderMonkey's GC, the reflector's finalizer destroys the Rust object, and all DOM-to-DOM references must be traced — [JS: Servo's only GC](https://research.mozilla.org/2014/08/26/javascript-servos-only-garbage-collector/) (2014; current docs call the pointer `Dom<T>`), [current doc](https://third-party-mirror.googlesource.com/servo/+/refs/heads/main/components/script/docs/JS-Servos-only-GC.md), [Servo book: GC and RefCell](https://book.servo.org/design-documentation/script/garbage-collection-and-refcell.html)
- Servo generates binding glue from WebIDL with a Python generator (`components/script/dom/bindings/codegen`) emitting `FooMethods` traits — [dom/mod.rs](https://doc.servo.org/src/script/dom/mod.rs.html)
- A Servo wiki report (2024) calls the SpiderMonkey coupling too tight and proposes a bring-your-own-engine WebIDL layer — [report](https://github.com/servo/servo/wiki/Servo-and-SpiderMonkey-Report)
- Blitz (beta, MIT/Apache-2.0) renders "no-JS websites"; its README states no JavaScript support or plan; `blitz-dom` uses Stylo, Taffy, Parley — [Blitz](https://github.com/DioxusLabs/blitz)

### Inferences (design proposal, not verified by any prototype)
- DOM = Rust arena of nodes (generational ids). A JS wrapper stores only the id and is created on first access; the arena caches it so `a === a` and expandos survive.
- **Cycle trap:** storing listeners, timer callbacks or wrappers in Rust as `Persistent` makes them permanent roots; a listener closing over its own node then leaks the whole page.
- **Fix:** per connected tree (document, or detached subtree root) one hidden "tree holder" JS object owns all wrapper and listener references for that tree and traces each owned reference once; each wrapper holds one reference to its holder. The document holder is rooted by the global. A detached tree with no outside JS reference is then collectable as a unit. Moving a node between trees moves its entries.
- Trace each owned reference **exactly once**: since cycle removal works from refcounts, marking a reference from two objects would corrupt the count. Test this early under QuickJS-NG's debug assertions/GC stress.
- Timers, pending fetches and XHR in flight are roots (held by the event loop), released on completion, `clearTimeout` or navigation. One runtime/context per page, dropped on navigation, bounds any leak.
- Generate bindings from WebIDL at build time (parse the spec IDL, emit Rust glue for only an allow-list of interfaces/members). This is also the cheap way to keep a second engine possible: engine calls live in the generator and one runtime module; do not build an abstract engine trait up front.
- Set memory limit, stack size and interrupt handler from day one (runaway scripts on 1 GB).

### Gaps
- No documented production QuickJS-based browser DOM with a described GC design was found (search on Blitz + QuickJS returned nothing relevant).
- Rust WebIDL tooling not researched; `weedle` (used by wasm-bindgen) is a candidate parser from background knowledge, unverified.
- rquickjs class lifetime rules (`'js`, `JsLifetime`, `Persistent`) not checked.

## Which web APIs first, and Android's JS bridge

### Takeaway
Core order: DOM + events + timers/microtasks, then fetch/XHR, then history/location and storage; the Android bridge (`addJavascriptInterface`, `evaluateJavascript`) is needed as soon as the engine replaces WebView. The local 4.2.2 tree currently only stubs `evaluateJavascript`.

### Cited Findings
- `addJavascriptInterface`: injected objects appear only after the next page (re)load; Java is called on a private background thread; fields are not accessible; apps targeting API 21+ can enumerate methods — Android 10 javadoc, local file `/Volumes/Android-Source/ref/android-10/frameworks/base/core/java/android/webkit/WebView.java` (lines ~1850–1896)
- Apps with targetSdk 17+ expose only public `@JavascriptInterface` methods — [Android WebView guide](https://developer.android.com/guide/webapps/webview)
- `evaluateJavascript`: asynchronous, UI-thread call, callback on UI thread with the script's result — same local javadoc (line ~855)
- The project's 4.2.2 `WebView.evaluateJavascript` runs `loadUrl("javascript:…")` and always passes `null` to the callback — local file `/Volumes/Android-Source/aosp-4.2.2/frameworks/base/core/java/android/webkit/WebView.java` (line ~782)

### Inferences
- Tier 0: `window`/`document`, query and tree mutation, attributes/`classList`/`style`, `textContent`/`innerHTML`, event capture/bubble with `preventDefault`, `DOMContentLoaded`/`load`, `console`.
- Tier 1: `setTimeout`/`setInterval`, `requestAnimationFrame`, promises/microtask checkpoint, `XMLHttpRequest`, `fetch` (+ `URL`, `URLSearchParams`, `FormData`), cookies.
- Tier 2: `location`, `history.pushState`/`popstate`, `localStorage`/`sessionStorage`, forms, `JSON`-adjacent utilities (`TextEncoder`), `MutationObserver`.
- Later: IndexedDB, canvas, workers, WebSocket, custom elements/shadow DOM, WebAssembly (absent from QuickJS as far as known; unverified).
- Bridge: calls from JS must return synchronously, so the JS thread blocks in JNI while Java runs; the engine must live on its own thread per page, never the UI thread. Return `evaluateJavascript` results JSON-encoded as real WebView does (background knowledge; the javadoc read here does not state the format).
- A replacement engine fixes a real compat hole: callbacks would get actual results instead of `null`.

### Gaps
- No usage study was fetched ranking APIs on "simple sites"; the tiers are engineering judgement. Validate with an API-usage log over the app/site corpus.
- WPT/test coverage per API not researched.

## Is a JIT worth it, and keeping one available

### Takeaway
A JIT is worth about 4–60x over the same engine without it on compute-heavy benchmarks (arm64), but costs ~20 MB of binary plus code memory, and only SpiderMonkey (or a hand-integrated V8) could still offer one on ARMv7. Start interpreter-only; keep the option through generated bindings.

### Cited Findings
- arm64, same data set: V8 JIT vs jitless ≈ 24x (Richards), 62x (DeltaBlue), 28x (RayTrace), 4x (RegExp); JSC and SpiderMonkey show similarly large gaps — [engines.json](https://zoo.js.org/engines.json)
- Igalia's 2026 status: WebKit 2.52 is the last with the 32-bit JIT; 2.54+ on 32-bit is CLoop only — [Speaker Deck](https://speakerdeck.com/mariospr/igalia-and-webkit-status-update-and-plans-2026). Conflict: a maintainer says the 2.54 branch predates the removal commit and still has a somewhat broken ARMv7 JIT — [meta-webkit PR 602](https://github.com/Igalia/meta-webkit/pull/602)
- One measurement on ARMv7 (Apple A6X 1.39 GHz, iPad4; 5M-iteration sum loop, single run): CLoop 0.385 s vs JIT 0.045 s, 8.56x — [OrchardLinux issue 130](https://github.com/OrchardLinux/packages/issues/130). A microbenchmark; not representative of pages.
- Hermes' JIT targets ARM64 in the sources found — [DeepWiki](https://deepwiki.com/664709923/hermes), [issue 2187](https://github.com/facebook/hermes/issues/2187)
- rusty_v8 excludes 32-bit — [docs.rs/v8](https://docs.rs/crate/v8/latest)

### Inferences
- For simple sites, load time is dominated by network, parse, style, layout and paint, and by engine start/parse; an interpreter with small footprint is the right trade on 1 GB. Heavy framework apps will be slow on QuickJS; that is the accepted limit (keep system WebView as fallback until measured).
- Cheap speed-ups before any JIT: precompile the engine's own polyfills to bytecode (rquickjs `embed!`), cache bytecode per script (only self-produced; QuickJS-NG documents trust requirements for loading bytecode), do hot DOM work in Rust, ship with `-O2`/LTO.
- "JIT available later" = a SpiderMonkey backend behind the same WebIDL-generated layer. This is a second binding and GC design (tracing, rooting), so treat it as a large rewrite of the glue, not a switch. JSC should not be planned on.
- Decision gate: after the first prototype, run Speedometer-style/bench-v8 and three real target sites on the device; only then consider SpiderMonkey.

### Gaps
- No ARMv7 JIT-vs-interpreter figure for V8 or SpiderMonkey found.
- No data on JIT code-cache memory on 1 GB devices.
- Whether upstream V8 still maintains ARM32 was not established in this pass (the V8 cross-compile doc exists — [v8.dev](https://v8.dev/docs/cross-compile-arm) — but was not read).
