# 03 — Source strategy, disk budget, patch workflow

## 1. Trees

| Tree | Path | Purpose | Depth | Writable |
|------|------|---------|-------|----------|
| AOSP 4.2.2 | `aosp-4.2.2/` | the tree we build and modify | `--depth=1`, deepen per project on demand | yes |
| Android 10 reference | `ref/android-10/` | read code to port from | `--depth=1` + partial clone, **trimmed project list** | no (mounted RO) |
| **ART ladder references** (pending user OK) | `ref/android-5.1/`, `ref/android-7.1/` | `art`, `libcore`, `bionic`, `build`, `dalvik`, `frameworks/base` slices for the staged runtime port | `--depth=1`, only those projects, same rules as A10 | no |
| Optional: LineageOS/CM 10.1 pieces | `ref/cm-10.1/<repo>` | see how others patched 4.2.x (device-independent bits only) | single repos, depth 1 | no |

Base tag: **`android-4.2.2_r1.2`** (latest 4.2.2 tag as far as known — confirm with
`git ls-remote --tags https://android.googlesource.com/platform/manifest | grep 4.2.2`).
A10 tag: pin to the newest **`android-10.0.0_r*`** (candidate `android-10.0.0_r47`, confirm first).

## 2. Commands (to run in Phase 1 after the user's go-ahead)

`repo` runs on the **macOS host** (modern repo needs Python 3; the container's Python 2 is only for the build).

```bash
# --- AOSP 4.2.2 (build tree)
mkdir -p /Volumes/Android-Source/aosp-4.2.2 && cd /Volumes/Android-Source/aosp-4.2.2
repo init -u https://android.googlesource.com/platform/manifest \
  -b android-4.2.2_r1.2 --depth=1 --no-clone-bundle
repo sync -c --no-tags --no-clone-bundle --optimized-fetch -j8

# --- Android 10 reference (shallow + only what we need)
mkdir -p /Volumes/Android-Source/ref/android-10 && cd /Volumes/Android-Source/ref/android-10
repo init -u https://android.googlesource.com/platform/manifest \
  -b android-10.0.0_r47 --depth=1 --partial-clone --clone-filter=blob:limit=5M --no-clone-bundle
repo sync -c --no-tags --no-clone-bundle -j8 \
  frameworks/base libcore external/conscrypt external/boringssl external/okhttp \
  external/icu external/sqlite external/freetype external/libpng external/zlib \
  external/expat external/libxml2 bionic art system/core \
  packages/apps/DocumentsUI packages/apps/PackageInstaller packages/providers/MediaProvider
```

Notes:
- Combining `--depth` with `--partial-clone` is **not confirmed** to be supported by repo; spike P1.1 tests it. Fallback:
  `--depth=1` only, then `git sparse-checkout` inside `frameworks/base` to drop `docs/`, `tests/`, `cmds/`, `apex/`.
- The reference project list is **grown on demand** (add a project, sync just that one). It is recorded in
  `manifests/a10-ref-projects.txt` so the tree is reproducible.
- To read history of one file in a shallow clone: `git fetch --deepen=200` in that project only.

## 3. Disk budget (estimates — measure and replace with real numbers)

| Item | Estimate |
|------|----------|
| AOSP 4.2.2 working tree + shallow `.repo` | 10–15 GB |
| `out/` for one target (named volume) | 15–25 GB per target; ×2 if x86 test target is also built |
| ccache | 30 GB cap |
| Android 10 reference (trimmed, shallow) | 4–10 GB |
| Test corpus APKs + analysis output | 3–5 GB |
| Colima VM disk image (holds `out/`, ccache, images) | 200 GB cap (sparse) |
| **Total on this Mac** | **≈ 100–150 GB of the 504 GB free** |

Space-saving rules: depth 1 everywhere, `--no-tags`, `-c`, `--no-clone-bundle`, never sync A10 without a project list,
`git gc --prune=now` after large syncs, drop old `out/` per target.

## 4. Patch workflow (our changes are patches)

1. In each touched project: `git checkout -b jbr-dev` (once), commit with a prefix: `[build]`, `[compat]`, `[sec]`,
   `[backport A10:<path>]`, `[fix]`.
2. `scripts/export-patches` (to write) runs `repo forall -c 'git format-patch …'` into
   `patches/<project-path>/NNNN-*.patch` and refreshes `patches/SERIES.md` (order + reason + A10 source file).
3. `scripts/apply-patches` re-applies the series onto a fresh sync (reproducibility test every milestone).
4. A top-level git repo at `/Volumes/Android-Source` tracks `docs/ docker/ scripts/ patches/ manifests/ corpus/*.md`
   only (`.gitignore` excludes `aosp-4.2.2/`, `ref/`, `artifacts/`, big corpus files).

## 5. Rules for using the Android 10 reference

- Read, understand, then **re-implement the smallest slice** against 4.2.2 APIs. Do not paste whole classes whose
  dependencies drag in half of Android 10.
- Each backport patch header states: A10 source path + commit/tag, what was dropped, what was adapted.
- **Exception:** the ART/libcore ladder (D-006, D-010) imports whole components, one generation rung at a time, each rung logged in `patches/SERIES.md`.
- Licence hygiene: AOSP is Apache-2.0; keep headers intact. Kernel/GPL parts are device-phase concerns.
- Prefer **data and library refreshes** (CA bundle, tzdata/ICU data, fonts, sqlite/freetype/libpng security fixes)
  over code transplants: biggest value for least weight.
