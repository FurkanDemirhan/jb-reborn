# Plan: our own web engine in Rust, replacing WebView and the browser

> **Superseded 2026-12-22 (D-029):** the browser and WebView will be Cromite, see [CROMITE.md](CROMITE.md). Kept for reference.

Status: **plan only** (2026-12-22). Implementation goes into a **separate repo** (`jbr-web`), written by subagents.
Language: **Rust** (replaces the earlier Goose idea: official ARMv7 Android target and existing browser crates).
Evidence and sources for every choice: [reports/Rust web engine for old Android.md](../reports/Rust%20web%20engine%20for%20old%20Android.md);
raw notes in `research_notes/`. Target: GT-I8200 (ARMv7, 1 GB RAM, GLES 2.0, Android 4.2.2).

## 1. What this can and cannot be

- The thing replaced is **not Chromium**: the ROM's WebView is the 2012 WebKit with V8's JIT (`libwebcore.so` 7.2 MB).
- The new engine wins on modern web standards, current TLS and memory safety. It will **not** be smaller by default (Stylo alone is
  several MB of code), its RAM cost is unmeasured, and without a JIT, heavy script **may run slower** than today.
- So it is **opt-in** (per app, and for the browser) with stock WebKit as the fallback.
- The stock Browser does **not** get it for free: it casts to the private `WebViewClassic` (10 source files). Budget Browser
  changes or a new small browser app.
- Not chosen: Android 10's Chromium WebView (real compatibility, much heavier; the owner ruled it out as too heavy).

## 2. Choices

| job | use |
|---|---|
| HTML to DOM | html5ever |
| CSS, selectors, cascade | cssparser + Stylo (pin versions; MPL-2.0) |
| block, flex, grid, float | Taffy |
| glue between those | **fork Blitz** (`blitz-dom`, `stylo_taffy`, `blitz-html`); crates stay pinned upstream. Not Servo (API 29, needs SpiderMonkey) |
| DOM storage | generational arena |
| painting | our display list, replayed on Android's hardware `Canvas` (no wgpu: needs GLES 3; no clipPath until API 18) |
| text | Android `Paint` first, behind a trait; Parley + HarfRust if complex scripts or web fonts fail (Blitz uses Parley, so price the swap) |
| images | zune-jpeg, png, image-webp, decoded straight into `Bitmap` at display size |
| network | ureq (threads, no tokio) + rustls with `ring`, ChaCha20 first; **update the ROM's CA store** |
| JavaScript | QuickJS-NG via rquickjs (no JIT); DOM wrappers by id, callbacks traced by the GC |
| Java bridge | `jni`, `cargo-ndk` |
| process split | parsing, layout, decoding, script in an `isolatedProcess` service; network, cookies, origin checks outside |

We write ourselves: the glue, tables, DOM bindings, the WebView API surface and the browser app.

## 3. Build and optimise

- Stable Rust, `thumbv7neon-linux-androideabi`, NDK **API 21** wrapper, prebuilt std. No old-toolchain pin, no `build-std`.
  Works only because of the ROM's backported libc symbols; upstream does not test it.
- Built in the x86_64 container, dependencies vendored, `--frozen`; installed as a prebuilt `.so` + jar (4.2.2 has no Rust build support).
- In order: `lto="fat"` + `codegen-units=1`; one cdylib, narrow exports, stripped; `opt-level="s"` overall, `3` on hot crates;
  packed relocations (not RELR); PGO collected on ARM. `panic="unwind"`, caught at every Java entry and worker thread.
- Keep dlmalloc (project rule). Save RAM with arenas, one shared font cache, byte budgets for images and tiles, `onTrimMemory`.
- Speed: relayout only damaged subtrees, scroll cached tiles, single-threaded style. No hand-written NEON (nightly-only on ARM32).
- Every optimisation gets a before/after number in `docs/OPTIMIZATION-LOG.md`.

## 4. Gates, in order. No engine code before gates 1-3 pass

| gate | test on the GT-I8200 | stop or change course if |
|---|---|---|
| 1 Rust runs | a Java app loads a `std` library: threads, caught panic, TLS handshake with `ring`, call `signal`; run `scripts/native-gap.py` on it | missing symbols cannot be supplied |
| 2 footprint | Blitz on 5-10 saved pages: library size, private memory, style+layout time, vs stock WebView | over 120 MB per page or far worse than stock |
| 3 paint | replay a long article on Canvas and scroll | frames regularly over 16 ms |
| 4 JavaScript | rquickjs builds, passes a test262 subset, runs 3 target sites, vs stock V8 | target sites unusable |
| 5 embedding | a second `WebViewProvider` loads, scrolls, follows links, returns a script result | needs private `WebViewClassic` behaviour |

**Gate 1: GO (2026-12-22).** Load + 7/7 checks pass on the GT-I8200; `libgate1.so` 1.0 MB, no missing strong symbol
(`jbr-web/docs/GATE1.md`). Open: rustls 0.23.49 marks the `ring` provider deprecated, re-pick the provider before engine code.

Gate 1 catch: `signal` comes from `libjbrdlext.so` (AC91), which is on the ART build only and resolves only in zygote-started app
processes. Test from an app, never as an `adb shell` binary. The 16 ms / 3 sites / 5-10 pages numbers are proposals.

## 5. Repo and subagents

```
jbr-web/  crates/{dom,style,layout,paint,net,script,embed}/  android/  tools/shot/  third_party/  tests/
```

- **One** subagent does gate 1 alone. Modules in parallel (max 5, one directory each) only after gates 1-3.
- The integrator writes each module's interface first. Every task names its test; html5lib-tests, reftests (PNG) and a WPT subset are
  tracked like our API tracker.
- Hostile input: size limits, fuzz the parsers on the host, same-origin checks in the host process, TLS checking never optional.

## 6. ROM gaps found on the way (independent of the engine)

- `WebView.evaluateJavascript` always hands the callback `null`.
- Old TLS setup and 2013 root certificates.
