# PROJECT-BRIEF — facts the subagent needs (injected into every prompt)

## 1. What the project is
JB-Reborn: AOSP **4.2.2** base ROM for the Samsung **GT-I8200Q** (Galaxy S3 Mini VE, Marvell PXA988, 1 GB RAM, Vivante GC1000 GPU with GLES 1.1 only on the stock driver,
480x800, armeabi-v7a, kernel 3.4). Goal: run **third-party apps of minSdk 17-29** on it ("maximum compatibility, Android 10 is enough, no matter how niche the app"), while staying light.
Two build trees in `/Volumes/Android-Source`:
- `aosp-4.2.2/` — Dalvik track (legacy/main). Git projects on branch `jbr-dev`; `patches/` is the exported source of truth; `overlay/` holds files that belong to no git project.
- `aosp-art/` — **ART 5.1 track (canonical for new work)**: an APFS clone, git-ignored. Framework/libcore edits are committed in `aosp-4.2.2` and mirrored (copied) into `aosp-art`;
  ART-specific changes live in `scripts/art/patch-art.sh` (A23..A46) and idempotent `scripts/art/fw/aNN_*.py`.
- `ref/android-10/` — Android 10 sources, **read-only reference** (api/current.txt is the compat target).
- Everything builds in a Docker container (Ubuntu 14.04, javac 7) via `scripts/dsh`; never on the macOS host. QEMU (vexpress-a9) runs the app corpus in 4 shards.
- Corpus: `corpus/corpus.json` (375 apps, all minSdk <= 29), results `corpus/run-<tag>.json` (fields: pkg, install, launch, fatal, foreground, cause, focus, native_crash).

## 2. HARD POLICY (never contradict; never suggest changing)
1. `ro.jbr.compat.maxminsdk` **stays 29**. The compat target is third-party apps with minSdk **17-29**.
2. **Nothing above Android 10.** Do not propose APIs, behaviour or libraries newer than API 29 ("after Android 10 things get heavier; the devices are old").
3. `Build.VERSION.SDK_INT` **stays 17** (no early spoof, decision D-006). Apps that hard-require SDK >= 21 (e.g. okhttp 5, FB Lite) are policy-blocked, not bugs. A per-app opt-in is a *user decision*.
4. Priority: **app compatibility > default Holo look > footprint** (D-012). New UI behaviour is opt-in. Every backport needs a `docs/04-backport-and-app-compat.md` entry with its cost.
5. No sudo, no host builds, no downloads of untrusted binaries, no network calls from tools. Never touch EFS/NVM/modem partitions. Flashing needs the user's explicit go-ahead.
6. Publishing to GitHub: separate repos per project, **no sensitive data** (IMEI, passwords, device backups, blobs, API keys, tokens). Nothing is pushed without the user.

## 3. Vocabulary
- **A-numbers** (A23..A55): ART-track patches (`scripts/art/fw/aNN_*.py`). **C-numbers** (C1..C61): Dalvik-track framework change waves. **AC-numbers**: rows in docs/04. **D-xxx**: decisions in docs/06. **M-items**: deliberate deviations in docs/STUB-AUDIT.md.
- **stubgen**: `scripts/api-stubgen*.py` generate "default behaviour" stubs for API 18-29 members between `// jbr-stubgen begin/end` markers; real bodies belong in `scripts/api-stubgen.impl` (`fq#name(simpleTypes)<TAB>statement`). **Generators are currently NOT safe to re-run** (they delete hand-edited bodies).
- **compat jar**: `framework-compat.jar` holds generated/backported classes (list: `frameworks/base/jbr-compat-classes.list`) because `framework.jar` is capped at **65,536 dex methods**.
- **J1**: the Java 8 library (function/stream/time/Optional...) merged into core's dex by D8; libcore *source* only sees tiny **compile-only stubs** of it (listed in `libcore/jbr-java8/overlap.list`).
- **legacy-net**: `libcore/jbr-legacy-net` = the Harmony/OpenSSL JSSE stack (+ `libjbrnet`) used for HTTPS on ART.
- **shim / libjbrdlext**: libc/libm/liblog/NDK stub library preloaded into zygote so apps' native libs find newer symbols.
- **Gemini / device-agent**: another AI agent that flashed and tested the phone. It has been shut down (2026-12-08); flashing now needs the user.

## 4. Where things are (so you can name the right file)
`frameworks/base/core/java/android/...` (framework), `frameworks/base/graphics/...`, `libcore/luni/src/main/java` (Java 8/5.1 libcore), `libcore/libart/...` (ART-specific libcore),
`libcore/dalvik/src/main/java/dalvik/system` (class loaders), `bionic/linker` (linker), `scripts/art/` (ART tooling), `scripts/corpus-*.py|sh` (corpus), `overlay/jbr-compat-src` (hand-written compat classes),
`overlay/vendor/jbr/apps` (bundled apps, Aurora profile), `docs/` (decisions, HANDOFF.md = start here), `publish/` (GitHub export tooling).

## 5. KNOWN TRAPS (check every diff/plan against all of these)
T1  **Hard-coded vtable lengths.** The ART runtime hard-codes the vtable size of `java.lang.Class` (66+2, A36), `java.lang.String` (51+2) and `Object`. Adding ANY new *virtual* method (public/protected/package/private-nonstatic,
    final or not) to those classes makes dex2oat and zygote abort (`Check failed: java_lang_Class.Get() == Class_class`) and leaves an **empty boot.oat** -> the phone does not boot (r181 incident). Static methods are fine. Fix needs a runtime patch + libart rebuild.
T2  **javac 7 / `-source 1.5` for the framework and libcore:** no lambdas, no method references, no diamond `<>`, no try-with-resources, no String switch, no `@Override` on interface implementations, no static or default interface methods, anonymous classes may capture only `final` locals/params.
T3  **libcore sees only compile-only stubs of Java 8** (`java.util.function.*`, `stream.*`, `Spliterator(s)`, `Collection.stream()` do not exist at compile time except a few stubs). An *instance* method called on a Java 8 interface must be declared on a stub *interface* (invokeinterface); a static interface method cannot be called at all. Every new stub class must be added to `jbr-java8/overlap.list`.
T4  **Doclava error 110:** a public member whose signature mentions a hidden type needs a **multi-line** `/** ... @hide */` javadoc (single-line `/** @hide */` is not enough). The precheck must include the `out/target/common/docs/api-stubs-timestamp` target.
T5  **Two trees:** every framework/libcore change must exist in `aosp-4.2.2` (committed on `jbr-dev`, exported to `patches/`) and in `aosp-art`. A change in only one is a finding. ART-only changes need an idempotent `scripts/art/fw/aNN_*.py`, not a hand edit.
T6  **Generators are destructive** (`api-stubgen*.py --apply` rewrite ~350 files and delete hand-edited bodies inside `jbr-stubgen` blocks). Any diff that looks like a generator run is a `blocker`. New hand-written classes go to `overlay/jbr-compat-src` AND both trees AND `jbr-compat-classes.list` (by hand).
T7  **dex method cap 65,536** in `framework.jar`; new classes belong in `framework-compat.jar` via the list. Check both counts after big additions.
T8  **Default-behaviour stubs lie:** generated stubs return `null/0/false/{}` — fine for "feature absent", **wrong for pure functions** (atomics, Random streams, Logger suppliers, Insets math...). Any stub of a pure function that answers a constant is a finding; real bodies go to `api-stubgen.impl`.
T9  **Interfaces:** adding an abstract method to a framework interface breaks AOSP implementors (they do not implement it); Java 7 source cannot add defaults. Report such changes as `blocker` unless every implementor is updated.
T10 **Build discipline:** never edit the trees or run generators while a build or precheck runs; never run docker builds concurrently with a QEMU corpus run (mount timeouts); verify every scripted edit landed (`grep`), BSD `sed -i ''` on macOS, zsh does not word-split `$VAR`.
T11 **Boot-critical code:** `system_server`, zygote, `PhoneWindow`, `ContextImpl`, `PackageManagerService`, `installd`, init.rc. A null/exception in a static initialiser or service registration here bricks boot for everyone. `PhoneWindow.requestFeature` flags set before `installDecor` once broke the IME (set them after).
T12 **Images:** an image whose `/framework/arm/boot.oat` is empty must never be flashed. `ro.jbr.compat.maxminsdk` must be 29 in every image (r14/r141 with 99 are void).
T13 **ART specifics:** A45 interpret-only for all /data apks (Quick compiler miscompiles small apps); A46 IMT conflict for default/miranda methods; dex 037/038/039 accepted but **invoke-polymorphic / MethodHandles are not supported** (apps embedding LSPosed HiddenApiBypass cannot run).
T14 **QEMU limits:** GLES 1.x software renderer only (Flutter/libGDX/JUCE/GL apps fail there, test on the phone); no Bluetooth adapter (BT apps NPE in QEMU); MediaPlayer can be null; the corpus VM has no real network unless C29 is on.
T15 **Native:** the 4.2.2 linker has DT_GNU_HASH + sibling-dir DT_NEEDED + `android_update_LD_LIBRARY_PATH`; compile-check native changes (`jbr-make linker libdl` with `JBR_LUNCH=jbr_goldenve3g-eng`) before long image chains. Core dumps must be disabled (`ulimit -c 0`) in container scripts.
T16 **Docs are the memory:** every milestone updates `docs/HANDOFF.md`; every backport has a `docs/04` row with cost; every build failure is logged in `docs/BUILD-LOG.md`; decisions in `docs/06`. A change without its doc row is an `important` finding.
T17 **Secrets:** nothing from `device/`, `vendor/**/proprietary`, `artifacts/device/`, backups, `.mcp.json` tokens, `~/.jbr-*` may enter a repo or a prompt.

## 6. Review heuristics specific to this codebase
- Prefer *real* behaviour for functions whose Android 10 semantics are pure/computable; prefer *benign defaults* for hardware that is absent (fingerprint, TV, MBMS, NFC card emulation...).
- A new `getSystemService` registration must also appear in the class-to-name table in `Context.getSystemServiceName`.
- A cached drawable constant state must hand out the same subclass again (RippleDrawable lesson).
- Anything touching `Resources`, `Typeface`, `Window`, `Notification`, `ContextImpl` is high blast radius: ask "what happens at boot if this throws or returns null?"
- Corpus failures that are **not** ROM bugs: GL apps in QEMU, apps needing BT/camera/GPS hardware in QEMU, HiddenApiBypass apps, SDK_INT>=21 hard gates, harness timing (`NOT-IN-FRONT` with a launcher/settings window).
