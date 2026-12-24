# Rust crates for the content pipeline of a small web engine (ARMv7 dual-core 1 GHz, 1 GB RAM)

Research date: 2026-12-22. Versions were read from docs.rs, lib.rs or the project repos on that date.

## 1. Candidate crates per component (maturity, maintenance, licence, conformance, size, 32-bit)

### Takeaway
There is a maintained Rust crate for every stage (html5ever, Stylo, Taffy, Parley/HarfRust/skrifa). The upper layers (Stylo, Taffy, Parley, Blitz) are pre-1.0 and release breaking versions often. I found no published memory, binary-size or compile-time figures on 32-bit ARM for any of them.

### Cited Findings

HTML
- html5ever 0.40.1 (2026-09-14), MIT/Apache, about 7.5K SLoC, 410 KB package. Follows the WHATWG spec, passes all html5lib tokenizer tests and most tree-builder tests. — [lib.rs](https://lib.rs/crates/html5ever)
- lol_html 3.0.3 (2026-10-28), BSD-3-Clause, about 15K SLoC. A streaming rewriter with a CSS-selector API, built to modify HTML with minimal buffering. — [lib.rs](https://lib.rs/crates/lol_html)
- tl 0.7.8 (2024-01-29, no newer release), MIT, 3.5K SLoC. States it does not strictly follow the HTML standard and silently ignores invalid tags. — [lib.rs](https://lib.rs/crates/tl)

CSS parsing and cascade
- cssparser 0.38.0 (2026-09-07), MPL-2.0; required dependencies are only dtoa-short, itoa, smallvec. — [Cargo.toml](https://raw.githubusercontent.com/servo/rust-cssparser/main/Cargo.toml), [docs.rs](https://docs.rs/crate/cssparser/latest)
- selectors 0.44.0 (2026-12-14); depends on cssparser, servo_arc, hashbrown, smallvec and a few others. — [docs.rs](https://docs.rs/crate/selectors/latest). It is published from the Stylo repo, which is MPL-2.0. — [servo/stylo](https://github.com/servo/stylo)
- stylo 0.26.0 (2026-12-14), MPL-2.0, about 120K SLoC (about 236K more in dependencies), 5.5 MB package, depends on rayon; 26 breaking releases listed since April 2024; 0.24.0, 0.25.0 and 0.26.0 all shipped between 2026-11-11 and 2026-12-14. — [lib.rs](https://lib.rs/crates/stylo)
- Stylo is the CSS engine of Servo and Firefox; crate releases are cut when the repo rebases on upstream Stylo. — [servo/stylo](https://github.com/servo/stylo)
- lightningcss 1.0.0-alpha.72 (2026-07-20), MPL-2.0. A parser, transformer and minifier; 10.4 MB source; depends on cssparser 0.37 and parcel_selectors. No cascade is described. — [docs.rs](https://docs.rs/crate/lightningcss/latest), [Cargo.toml](https://raw.githubusercontent.com/parcel-bundler/lightningcss/master/Cargo.toml)
- simplecss 0.2.2 (2025-01-06), MIT/Apache. Skips all at-rules (so no media queries), keeps values as unparsed strings, is case-sensitive, no unicode escapes. — [docs.rs](https://docs.rs/crate/simplecss/latest)

Layout
- Taffy 0.17.0 (2026-12-16), MIT, about 24K SLoC. Features include `block_layout`, `flexbox`, `grid`, `float_layout`, `calc`, `grid_lanes`. Recent releases: 0.15.1 (10-25), 0.16.1 (11-30), 0.17.0 (12-16). — [lib.rs](https://lib.rs/crates/taffy)
- Taffy's README lists Block, Flexbox and Grid as its algorithms. Its own benchmarks (M1 Pro, layout only): 10,000-node nested tree 2.69 ms (Yoga 3.29 ms); 100,000-node deep tree 164 ms (Yoga 2.35 s). — [DioxusLabs/taffy](https://github.com/DioxusLabs/taffy)

Text
- Parley 0.14.0 (2026-12-02), MIT/Apache; uses Fontique (font enumeration/fallback), HarfRust (shaping), Skrifa (fonts), ICU4X (bidi, segmentation). MSRV 1.96. Handles line breaking and bidi. — [linebender/parley](https://github.com/linebender/parley), [docs.rs](https://docs.rs/crate/parley/latest)
- cosmic-text 0.19.0 (2026-04-22), MIT/Apache; harfrust ^0.5, swash, skrifa ^0.40, fontdb; full feature set stated for Linux, macOS, Windows; other platforms may need their own fallback. — [docs.rs](https://docs.rs/crate/cosmic-text/latest)
- HarfRust 0.16.2 (2026-11-27), MIT. Matches HarfBuzz 15.2.0, passes most of its test and fuzz suites, similar speed on common Latin workloads; no Graphite; malformed fonts error instead of falling back. — [harfbuzz/harfrust](https://github.com/harfbuzz/harfrust), [docs.rs](https://docs.rs/crate/harfrust/latest)
- rustybuzz is archived and unmaintained; README says it is 1.5–2x slower than HarfBuzz and recommends HarfRust. — [harfbuzz/rustybuzz](https://github.com/harfbuzz/rustybuzz)
- skrifa 0.50.0 (2026-11-10), MIT/Apache. — [docs.rs](https://docs.rs/crate/skrifa/latest)
- swash 0.2.11 (2026-12-14), MIT/Apache, built on skrifa. — [docs.rs](https://docs.rs/crate/swash/latest)

Toolchain floor (affects every crate)
- Rust 1.68 raised the minimum Android API level from 15 to 19. — [Rust blog](https://blog.rust-lang.org/2023/01/09/android-ndk-update-r25/). Rust's Android testing moved to API 21 / NDK r26. — [rust commit](https://fuchsia.googlesource.com/third_party/rust/+/8bf9aeaa80fcb9d30fa2dfab85f323d38ea9c6f2). The NDK dropped levels below 21 in r26. — [NDK r26 changelog](https://github.com/android/ndk/wiki/Changelog-r26). Current policy is to support the latest LTS NDK. — [rustc book](https://doc.rust-lang.org/rustc/platform-support/android.html)

### Inferences
Comparison and pick per component:

| Component | Pick | Runner-up and why not |
|---|---|---|
| HTML to DOM | html5ever | tl: not spec-compliant, stale. lol_html: no tree, only useful for rewriting/filtering |
| CSS tokenizer | cssparser | none needed |
| Selectors + cascade | Stylo (brings selectors) | own cascade on selectors+cssparser: much more work. simplecss: not web-capable |
| CSS minify/transform | none at runtime | lightningcss is a build tool and would add a second cssparser/selectors copy |
| Block/flex/grid/float | Taffy | no comparable Rust alternative was found |
| Tables | none exists standalone | Blitz table.rs (grid emulation) or own table algorithm |
| Inline/text | Parley | cosmic-text: editor/GUI oriented, pins older harfrust/skrifa (would duplicate them next to Blitz) |
| Shaping / fonts / raster | HarfRust + skrifa (swash if a CPU glyph rasteriser is wanted) | rustybuzz: archived |

- MPL-2.0 (Stylo, cssparser, selectors) is file-level copyleft: modified files of those crates must be published; the rest of the engine is unaffected. MIT/Apache/BSD crates impose attribution only. (General licence knowledge, not from a fetched licence text.)
- Android 4.2.2 is API 17, below Rust's prebuilt-std floor. A 4.2.2 target probably needs an old Rust toolchain (impossible here: Parley needs 1.96) or a custom std build / shim for missing libc symbols. This is the first thing to prove, before any crate choice matters.

### Gaps
- Compile time: no published figures found for any crate.
- 32-bit support: no crate page states it either way; needs a cross-compile.
- Binary size and RSS per crate on ARMv7: none found.
- lib.rs pages for cssparser, selectors, parley, lightningcss, simplecss did not render, so SLoC is missing for them.
- ICU4X data size (pulled in by Parley) was not researched; it may matter for flash/RAM.

## 2. What Blitz and Servo layout really support, and what is missing

### Takeaway
Blitz is a small (about 35K SLoC in blitz-dom) beta that renders many no-JavaScript sites, has floats and grid, emulates tables with grid, and has no JavaScript. Servo is far more complete and released as a library, but its layout crate depends on its script crate (SpiderMonkey), so it is all-or-nothing.

### Cited Findings

Blitz
- Self-described beta: renders many no-JS websites but "there are also still many bugs and missing features". MIT/Apache (stylo_taffy also MPL-2.0). 2,493 commits, 4.7k stars, 163 open issues. No GitHub releases. Stated non-goals include WebRTC, WebSockets, localStorage and similar. — [DioxusLabs/blitz](https://github.com/DioxusLabs/blitz)
- blitz-dom 0.3.0-beta.8 (2026-12-17), about 35K SLoC, on stylo 0.26, taffy 0.17, parley 0.14, markup5ever 0.40, selectors 0.44. HTML parsing, networking, painting and windowing are separate crates. — [lib.rs](https://lib.rs/crates/blitz-dom)
- Last 20 commits span 2026-12-15 to 12-21; 16 of them are by one maintainer (Nico Burns), one by a bot. — [commits API](https://api.github.com/repos/DioxusLabs/blitz/commits?per_page=20)
- CSS status page: supported — block/inline/inline-block/flex/grid, float, clear, relative/absolute/fixed, variables, transitions, animations, 2D transforms, clip-path, masks. Partial — table (emulated with grid), border-collapse, direction, writing-mode, filters, multi-column. Unsupported or unfinished — position: sticky (in progress), overflow: auto, unicode-bidi, subgrid, container queries, anchor positioning, counters, hyphens, line-clamp, scroll snap, 3D transforms, SVG styling properties, will-change, appearance. — [blitz.is/status/css](https://blitz.is/status/css)
- Elements: supported table/tr/td/th/thead/tbody, iframe, canvas, text input, textarea, checkbox, radio, file picker. Not supported: select, password/email/URL inputs, progress, meter, video, audio; page also lists tfoot/col/colgroup/caption as unsupported. — [blitz.is/status/elements](https://blitz.is/status/elements); partly contradicted by current [table.rs](https://raw.githubusercontent.com/DioxusLabs/blitz/main/packages/blitz-dom/src/layout/table.rs), which handles footer groups and col/colgroup widths.
- table.rs: tables are laid out by Taffy's grid; captions ignored; column widths taken from col elements or first-row cells only; a column-spanning cell's width goes to its first column; percentage column widths only work in fixed layout. This is not the CSS auto table algorithm. — [table.rs](https://raw.githubusercontent.com/DioxusLabs/blitz/main/packages/blitz-dom/src/layout/table.rs)
- Roadmap: "Table layout" and line-clamp are 1.0 items; "Table layout (not emulated with CSS Grid)", inline padding/border/margin, vertical text, ruby and JavaScript are backlog. — [issue #119](https://github.com/DioxusLabs/blitz/issues/119)
- Incremental updates exist: nodes carry damage flags; only nodes with construct damage rebuild boxes; damage propagates through layout parents; paint tree and flag clearing walk damaged subtrees. It is a runtime option (`incremental`, default true in code). Layout is still invoked from the root via `taffy::compute_root_layout`. — [resolve.rs](https://raw.githubusercontent.com/DioxusLabs/blitz/main/packages/blitz-dom/src/resolve.rs), [document.rs](https://raw.githubusercontent.com/DioxusLabs/blitz/main/packages/blitz-dom/src/document.rs)
- `parallel-construct` (rayon, off by default) parallelises inline-layout construction with per-thread font contexts. — [resolve.rs](https://raw.githubusercontent.com/DioxusLabs/blitz/main/packages/blitz-dom/src/resolve.rs), [features](https://docs.rs/crate/blitz-dom/latest/features) (the features page shown was for 0.2.4)

Servo
- `servo` crate 0.1.0 published to crates.io 2026-04-13 as an embeddable library; monthly releases may break the API; there is an LTS line (half-yearly upgrades, security fixes); not 1.0. — [Servo blog](https://servo.org/blog/2026/04/13/servo-0.1.0-release/)
- v0.9.0 released 2026-12-11. — [Servo blog](https://servo.org/blog/)
- August 2026: CSS Grid on by default (via Taffy 0.14), incremental-layout dirty roots, about:memory per-document reporting, allocation and binary-size reductions. — [Servo blog](https://servo.org/blog/2026/10/09/august-in-servo/)
- Servo layout has its own table and float code (`table/`, `flow/float.rs`). — [docs.rs table](https://docs.rs/crate/servo-layout/0.3.0/source/table/layout.rs), [docs.rs float](https://docs.rs/crate/servo-layout/0.3.0/source/flow/float.rs)
- components/layout depends on `taffy`, `rayon` and on the `script` crate; parley is not listed. — [layout Cargo.toml](https://raw.githubusercontent.com/servo/servo/main/components/layout/Cargo.toml). The script crate depends on `js` (SpiderMonkey bindings, judging by its mozjs debug features). — [script Cargo.toml](https://raw.githubusercontent.com/servo/servo/main/components/script/Cargo.toml)
- v0.9.0 asset sizes: aarch64 Android AAR 40.3 MB, APK 124.7 MB, aarch64 Linux tar.gz 48.7 MB. No armv7 asset is published in this release. — [releases API](https://api.github.com/repos/servo/servo/releases/latest)
- An armv7-linux-androideabi target appears in a mirror of Servo's Android CI matrix (mirror date unknown). — [mirror](https://third-party-mirror.googlesource.com/servo/+/refs/heads/main/.github/workflows/android.yml). The Servo book documents aarch64 as the default Android target and states no minimum API level. — [Servo book](https://book.servo.org/building/android.html)

### Inferences
- Missing from Blitz for a browser/WebView replacement: a JavaScript engine and the DOM bindings for it, a real table algorithm, sticky/overflow:auto, form controls (select, password), media elements. JavaScript is the largest gap by far; without it this is a document renderer, not a WebView replacement.
- Blitz's bus factor is effectively one maintainer; a fork must be able to stand alone.
- Servo's missing armv7 release binary suggests 32-bit ARM is at best lightly tested.

### Gaps
- No 2026 statement of Servo's table/float completeness or WPT pass rates was retrieved.
- Blitz WPT pass rates were not retrieved.
- Whether Taffy's cache skips clean subtrees inside Blitz's relayout was not confirmed from source.

## 3. DOM storage designs in Rust engines

### Takeaway
Use an arena addressed by generational ids, as current Blitz does (slotmap, index + version). Servo's approach is tied to the SpiderMonkey GC.

### Cited Findings
- Blitz: nodes live in `Box<NodeTree>`, "a slotmap-backed tree of nodes", boxed and pinned so node pointers stay stable. — [document.rs](https://raw.githubusercontent.com/DioxusLabs/blitz/main/packages/blitz-dom/src/document.rs)
- Blitz `NodeId` is a u64: 32-bit slot index + 32-bit version; a stale id resolves to `None` instead of aliasing a new node. — [node_id.rs](https://raw.githubusercontent.com/DioxusLabs/blitz/main/packages/blitz-traits/src/node_id.rs)
- slotmap, thunderdome and generational-arena all provide generational keys that guard against the ABA problem. — [thunderdome](https://github.com/LPGhatguy/thunderdome)
- A generational-indextree html5ever DOM crate exists (generational-arena-dom 0.1.0, July 2023) and appears unmaintained. — [lib.rs](https://lib.rs/crates/generational-arena-dom)

### Inferences
- On 32-bit, 8-byte NodeIds double the link cost versus 4-byte indices (parent + child Vec entries); with ~10k nodes this is small (hundreds of KB at most) compared with computed styles and layout data, so not worth changing.
- If a JS engine is added, the engine's GC must hold node references: wrapper objects storing a NodeId (weak, checked) is the simplest design with an arena; Servo's GC-owned DOM nodes avoid the indirection but bind the DOM to that engine (background knowledge about Servo, not fetched).

### Gaps
- No memory-per-node figures for any of these designs.
- ego-tree / RcDom comparisons were not found in this pass.

## 4. Is Stylo realistic on 1 GB ARMv7? Lighter alternative and its cost

### Takeaway
Yes as far as evidence goes: Firefox still ships Stylo to 32-bit ARM Android, and on two cores Stylo's default runs single-threaded. The cost is several MB of code; exact ARMv7 size and RAM must be measured.

### Cited Findings
- Firefox 144 raised the Android minimum to 8.0 and dropped 32-bit x86, but "32-bit ARM devices will continue to be supported". — [Mozilla blog](https://blog.mozilla.org/futurereleases/2025/09/15/raising-the-minimum-android-version-for-firefox/)
- Stylo code size in Firefox builds (2017, 64-bit): about +3.6 MB of libxul text initially on Linux64, later measured 4.6–5.7 MB; Windows64 DLL +5.6 MB, then 4.2 MB after a fix. No 32-bit or Android figures. — [bug 1328497](https://bugzilla.mozilla.org/show_bug.cgi?id=1328497)
- Default style thread count is max(cores*3/4, 1), capped at 6; a `layout.threads` pref overrides it; if the result is <= 1 no thread pool is created and styling runs on the calling thread. — [global_style_data.rs](https://raw.githubusercontent.com/servo/stylo/main/style/global_style_data.rs)
- Memory design: a rule tree shared between elements, a style sharing cache, and reference-shared style structs. — [Mozilla Hacks](https://hacks.mozilla.org/2017/08/inside-a-super-fast-css-engine-quantum-css-aka-stylo/)
- Firefox found extra heap overhead from per-thread allocator arenas with Stylo (tens to hundreds of KB per style thread in the comments read). — [bug 1397101](https://bugzilla.mozilla.org/show_bug.cgi?id=1397101)

### Inferences
- 2 cores: 2*3/4 = 1 (integer), so sequential by default: no worker stacks or per-thread caches. Parallelism is not a cost on this device, and also not a benefit unless forced to 2.
- Pointer-heavy style data is smaller on 32-bit than in the 64-bit figures usually quoted.
- A budget guess of a few MB of code for Stylo is consistent with the Firefox numbers; against 1 GB RAM this is acceptable. Code pages are file-backed and shared if the engine is a system .so.
- Lighter alternative: cssparser + selectors + an own cascade with only the needed properties (or simplecss for a toy). It saves most of Stylo's ~120K SLoC, but you then write and maintain: cascade origins/layers/specificity, inheritance, var() substitution, calc(), shorthands, media queries, invalidation on DOM/state change, style sharing, animations/transitions. The result would fail many real sites. Not recommended unless a measured spike shows Stylo does not fit.

### Gaps
- No ARMv7 measurement of Stylo size, RSS or style time exists in anything I found.
- Which thread setting Blitz passes to Stylo (its `style_threading` option) was not read; set it to sequential and measure.
- The 2017 Firefox size numbers are old; Stylo has grown since.

## 5. Blitz fork, individual crates, or Servo?

### Takeaway
Recommended: take the individual upstream crates and fork only the Blitz glue (blitz-dom, stylo_taffy, blitz-html), pinned, after a cross-compile/memory spike. Do not take Servo's layout piecemeal; take all of Servo only if SpiderMonkey and its footprint are accepted.

### Cited Findings
- Blitz already integrates exactly the crate set (stylo 0.26, taffy 0.17, parley 0.14, markup5ever 0.40), updated within days of upstream (Taffy 0.17 released 12-16, adopted 12-16). — [lib.rs blitz-dom](https://lib.rs/crates/blitz-dom), [lib.rs taffy](https://lib.rs/crates/taffy), [commits](https://api.github.com/repos/DioxusLabs/blitz/commits?per_page=20)
- Blitz is beta with emulated tables and no JavaScript. — [status](https://blitz.is/status/css), [roadmap](https://github.com/DioxusLabs/blitz/issues/119)
- Servo ships monthly breaking releases plus an LTS line. — [Servo blog](https://servo.org/blog/2026/04/13/servo-0.1.0-release/)
- Servo's layout depends on its script crate, which depends on SpiderMonkey bindings. — [layout](https://raw.githubusercontent.com/servo/servo/main/components/layout/Cargo.toml), [script](https://raw.githubusercontent.com/servo/servo/main/components/script/Cargo.toml)

### Inferences
- Writing our own integration from single crates would repeat ~35K SLoC that blitz-dom already has (Stylo trait glue is the hard part). Forking the glue while keeping the heavy crates as normal pinned dependencies keeps the diff small and upgrades cheap.
- Planned own work on top, in order: (1) JavaScript engine + DOM bindings (decides the DOM API shape, so choose it early), (2) table algorithm, (3) overflow:auto/sticky, forms, (4) relayout performance on 1 GHz.
- Servo is the better choice if web compatibility outweighs footprint and control: it already has JS, real tables and floats. Its risk here is memory on 1 GB, weak 32-bit coverage and a high Android API floor (not measured).
- Go/no-go spike before committing: build blitz-dom + blitz-html + a CPU painter for armv7-linux-androideabi at the lowest reachable API level; record stripped .so size, RSS and style+layout time on 5–10 saved pages. Do the same for Servo only if it builds cheaply.

### Gaps
- No head-to-head Blitz vs Servo memory or speed benchmark found.
- Renderer/paint crates, JS engines, networking and media are outside this note's scope.
