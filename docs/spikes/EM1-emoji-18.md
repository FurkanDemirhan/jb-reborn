# Spike EM1 — Emoji 18.0 on 4.2.2 (2026-12-06; user ask: "modern Emoji 18.0")

Facts: Unicode/Emoji 18.0 is released (Sept 2026 per Emojipedia/Unicode); Google's Noto Color Emoji font is updated independently and already covers it. Noto 3D (Pixel 11) is a separate, non-free-to-ship-here design; we use the classic flat Noto Color Emoji.

## What 4.2.2 can and cannot do
| Layer | State | Needed |
|-------|-------|--------|
| Font format | Noto Color Emoji ships as **CBDT/CBLC (PNG bitmaps)** (~10 MB) or COLRv1 (smaller, vector). 4.2.2's FreeType/Skia have **no colour-bitmap glyph support** (4.4 added CBDT). | FreeType ≥ 2.5 with PNG + Skia `SkFontHost_FreeType` colour glyph path (BGRA strikes) = **AC14-style library refresh + Skia patch** |
| Text layout | 4.2.2 `TextLayout` uses HarfBuzz-old only for complex scripts; emoji sequences (ZWJ families, skin tones, flags, keycaps, tag sequences) are not shaped. Android 5.0 solved this with **Minikin** (libs/minikin, ~3k lines, needs HarfBuzz-ng + ICU 5x). | Either backport Minikin (large) or a small "emoji sequence collapse" pass in `TextLayout`/`Paint` that maps sequences to the font's GSUB result glyph via HarfBuzz-ng only for emoji runs (medium, opt-in) |
| Unicode data | ICU 4.x in 4.2.2: new emoji code points are unassigned (line breaking/grapheme clusters wrong) | ICU data refresh (AC6) or a targeted `Character`/grapheme table patch |
| Apps | Most apps render through TextView/Canvas -> same stack; WebView uses its own | covered by the above |
| Size/RAM | font 10 MB in /system; glyph cache per strike | measure with C79 overlay |

## Plan (rungs)
E1: FreeType/Skia colour bitmap glyphs, single-code-point emoji from Noto Color Emoji 18.0 (visible win: ordinary emoji in colour).
E2: sequence handling (ZWJ/skin tone/flag/keycap) via HarfBuzz-ng GSUB for emoji runs or Minikin backport.
E3: ICU/grapheme data for Emoji 18.0 code points (cursor/backspace correctness).
Each rung opt-in-able via the font file being present; default Holo UI unchanged. Not started; E1 needs the AC14 library refresh first (freetype).

---
## Update 2026-12-06 — user: "make Emoji 18.0 fully work"; measured facts and chosen design (EM2)
Facts: `artifacts/emoji/emoji-test.txt` = Unicode **Emoji 18.0** (Date 2026-04-30; 3,966 fully-qualified sequences). `artifacts/emoji/NotoColorEmoji.ttf` = Noto Color Emoji **v2.057 (noto-emoji 2026-09-11)**, CBDT/CBLC single 109-ppem PNG strike, 4,046 glyphs, 1,510 cmap entries, GSUB (ligature lookups for sequences), **10.7 MB** (OFL, `artifacts/emoji/NotoEmoji-LICENSE`; source github.com/googlefonts/noto-emoji 2D/fonts). 4.2.2's FreeType is pre-2.5 (no CBDT), its Skia/hwui have no colour-glyph path.

Chosen design (cheaper and safer than upgrading FreeType+Skia+hwui and backporting Minikin): **"emoji sprites"**
1. Build-time generator (`scripts/emoji/build-emoji-assets.py`, fontTools): from the font + emoji-test.txt 18.0 produce a compact asset `emoji18.bin` = sorted index of all emoji sequences (UTS#51 incl. ZWJ, skin tones, flags, keycaps, tag sequences) -> PNG sprite (resized to 64 px, palette-quantised; target ≈ 3-4 MB instead of 10.7 MB) + a verification report (every sequence in emoji-test.txt must resolve).
2. Runtime in `libandroid_runtime`/hwui text path: a grapheme-cluster scanner finds emoji clusters in a run, measures them as one ~1.17 em advance (so `Paint.measureText`, line breaking and `TextView` cursor/selection stay consistent), and draws the sprite with `drawBitmap` (works in software and hwui; sprites decoded lazily into a small LRU, ≈1-2 MB RAM). Fallback: no asset present -> unchanged behaviour (default Holo UI untouched, D-012).
3. Data correctness: ICU 4.x does not know new code points -> grapheme/line-break rules for emoji clusters come from our own scanner (UTS#51 `\p{RGI_Emoji}`-style table generated from emoji-test.txt), not from ICU.
Rungs: E1 generator + asset + `emoji-test` coverage report (offline, no device) -> E2 native scanner + draw/measure hooks in `TextLayout`/hwui -> E3 TextView editing (cursor, backspace removes a whole cluster) + keyboard/IME check -> E4 WebView text (needs Chromium; WebKit WebView falls back to its own font) .

### E1 results (2026-12-06, `scripts/emoji/build-emoji-assets.py`, offline)
- **Coverage: 3,963 / 3,963 fully-qualified Emoji 18.0 sequences resolve (HarfBuzz shaping with ccmp/liga) to exactly one CBDT glyph** of Noto Color Emoji v2.057 (3,955 unique glyphs). Report: `artifacts/emoji/coverage.txt`, map `artifacts/emoji/sequences.tsv` (sequence -> glyph). So the *data* for "fully work" is complete; what remains is the renderer (E2-E3).
- Sprite asset size (sampled 1/8): original CBDT PNGs ≈ 10.4 MB; resized 64x64 + 64-colour PNG ≈ **5.2 MB**, 48x48 ≈ 4.1 MB; a custom container (RGBA4444/zlib or WebP-lossless is not available on 4.2.2: PNG/zlib it is) is the next optimisation. Visual quality check of 64 colours is still to be done by eye.

### E3 & E4 results (2026-12-06, `C102`, `AC83`, `framework.jar`)
- **E3 (cluster-aware cursor & deletion in `EditText` / `TextView`):**
  - Added `EmojiSprites.findClusterRange` / `offsetBefore` / `offsetAfter` / `clusterStartAt` (paired regional-indicator flags, ZWJ sequences, skin-tone modifiers, keycaps, copyright/registered).
  - Wired into `TextUtils.getOffsetBefore/After` (fixes `BaseKeyListener` `KEYCODE_DEL`/`KEYCODE_FORWARD_DEL`, `Layout.getOffsetForHorizontal` trailing neighbor, and line boundaries), `TextLine.getOffsetBeforeAfter` (fixes `Selection.moveLeft`/`moveRight` and arrow keys), `Layout.getOffsetAtStartOf` (fixes mid-cluster tap snapping), and `BaseInputConnection.deleteSurroundingText(1, 0)` (what AOSP `LatinIME` actually sends on Backspace for `targetSdk >= 16`).
- **E4 (`Canvas.drawText` in custom views / WebKit status):**
  - Wired `Paint.measureText` + `Paint.getTextWidths` (exact `EmojiSprites.width(ascent())` on first UTF-16 char, `0` on trailing chars of cluster) and `Canvas.drawText(char[]/String/CharSequence)` (draws sprites at `y - 0.80*side .. y + 0.20*side`, preserving `LEFT`/`CENTER`/`RIGHT` `Paint.Align` and paint alpha, fast-path bailout when `mayContain` is false).
  - **WebKit WebView check (`external/webkit/Source/WebCore/platform/graphics/android/fonts/FontAndroid.cpp`):** verified that WebKit draws via C++ `SkCanvas::drawPosText` + `HarfbuzzSkia` + PUA `EmojiFont`, bypassing Java `Canvas.drawText`/`TextLine` entirely — so WebKit WebView continues to use its own C++ Skia path until a Chromium-backed WebView is ported.
- **Verified on `<device-serial>` (`EmojiProbe`):**
  - `Selection.moveRight` / `moveLeft` across `"a👨‍👩‍👧‍👦b🇹🇷🇺🇸1️⃣👍🏽99z"` hit exact cluster boundaries `[0, 1, 12, 13, 17, 21, 24, 28, 29, 30, 31]` (plain digits `99` step normally); 2px horizontal hit-test sweep returned 0 mid-cluster offsets.
  - `KEYCODE_DEL` (4 presses), `KEYCODE_FORWARD_DEL`, and `EditableInputConnection.deleteSurroundingText(1, 0)` (3 presses) each deleted full `👍🏽`, `🇹🇷`, `1️⃣`, `👨‍👩‍👧‍👦` clusters atomically.
  - `Paint.measureText` (`41.748` per sprite), `getTextWidths` (`[41.748, 0, ...]`), and `Canvas.drawText` (`String`/`char[] Center`/`SpannableStringBuilder`) rendered sharp color sprites (`artifacts/shots/c102-canvas-emojis.png`).
  - `persist.jbr.emoji=0` fell back cleanly to stock surrogate cursor stepping.
