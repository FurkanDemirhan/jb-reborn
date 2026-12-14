# Platform theme attributes made resolvable (framework-res, API 18-29)

Date: 2026-12-14. Scope: `values/public.xml`, `values/attrs.xml`, `values/themes.xml` of the framework-res tree, identical in `aosp-4.2.2/` and `aosp-art/` (checked with cmp). Not built (container only), not committed (git untouched).

Problem: apps reference platform attrs added after API 17 as `?android:attr/x` (AppCompat, Material). On 4.2.2 the ids were only padded, so `Resources.Theme.resolveAttribute()` fails ("Attribute not found").

## Method

1. Ranking: `scripts/arsc-platform-attrs.py` (new, standalone resources.arsc parser, no aapt). It reads each APK with zipfile and counts, per (app, style, attr), platform attr ids 0x0101028e-0x010105ff used as a style item key or as a `?android:attr` value. Output: `docs/subagents/reviews/platform-attrs-ranking.md`, 60-app seeded sample (`--seed 20261214`). Cross-check `--all` (375 apps, 0 parse failures): the same non-public ids head the list; ranks move by a few places.
2. Selection: non-public (padded) ids that are theme-level, i.e. Android 10 sets them as an item of a Theme/Base.Theme style, or apps use them as a value. View-only attrs that only appear as style keys are not theme-level and are skipped (see below). The top 60 of the ranking holds only 11 such attrs (12 in the sample), so the list is 33, below the 40-60 target, because the rest of the top 60 is view attributes. The 33 come from ranks 1-190.
3. Ids and formats are taken from `ref/android-10/.../public.xml` and `attrs.xml` (the apply script asserts every id).

## Changes (same edit in both trees)

- `public.xml`: 33 explicit `<public type="attr">` entries (ids identical to Android 10), placed before the generated block. The padding ranges are split around them (16 smaller ranges named `jbr_attr_pad_<hex>`). 10 single-id padding lines in the generated block are removed for the same ids. Padded ids: 512 left (old padded set minus the 33, asserted).
- `attrs.xml`: 32 top-level definitions with the Android 10 formats. The 5 attrs that Android 10 also lists in `declare-styleable Window` are defined before that styleable and referenced in it, as in Android 10. `actionModeShareDrawable` already had a definition (a private 4.2 attr) and keeps it.
- `themes.xml`: dark defaults in `Theme`, light overrides in `Theme.Light`. `Theme.Holo`, `Theme.Holo.Dialog`, `Theme.Holo.Light` (parent `Theme.Light`), `Theme.Holo.Light.DarkActionBar`, `Theme.DeviceDefault*` and the dialog variants inherit them. `actionModeShareDrawable` was already set in five Holo themes, so its values are unchanged.
- Script: `/private/tmp/claude-501/s/565739991146/scratchpad/apply_platform_attrs.py` (applied once per tree; asserts the pre-edit state).

## Table

Theme column: `dark / light` value. "inherits" = no own value, so the parent's value applies (Theme for dark, Theme.Light for light). "375-app run" = apps (of 375) that use the attr as key or value.

| attr | id | Android 10 definition | default added: Theme / Theme.Light | notes |
|---|---|---|---|---|
| windowElevation | 0x01010490 | `format="dimension"` | 0dp / inherits | A10 default `@dimen/floating_window_z` (no Z in 4.2). 375-app run: 293 apps |
| colorAccent | 0x01010435 | `format="color"` | `@color/holo_blue_light` / `@color/holo_blue_dark` | A10 `accent_device_default_dark`. 281 apps, 565 value refs |
| selectableItemBackgroundBorderless | 0x0101045c | `format="reference"` | `?android:attr/selectableItemBackground` / inherits | A10 maps to `?attr/selectableItemBackground`, resolved in the applying theme. 268 apps, 548 value refs |
| contextPopupMenuStyle | 0x01010501 | `format="reference"` | `?android:attr/popupMenuStyle` / inherits | A10 maps to `?attr/popupMenuStyle`. 157 apps |
| colorControlHighlight | 0x0101042c | `format="color"` | `@color/holo_blue_light` / inherits | A10 `legacy_button_pressed` (absent in 4.2). 269 apps |
| colorControlActivated | 0x0101042a | `format="color"` | `@color/holo_blue_light` / `@color/holo_blue_dark` | Holo accent. 267 apps |
| colorControlNormal | 0x01010429 | `format="color"` | `@color/bright_foreground_holo_dark` / `@color/bright_foreground_holo_light` | text colour for controls. 268 apps |
| colorPrimary | 0x01010433 | `format="color"` | `@color/holo_blue_dark` / inherits | A10 `primary_device_default_dark`. 273 apps |
| colorPrimaryDark | 0x01010434 | `format="color"` | `@color/black` / inherits | A10 `primary_dark_device_default_dark`; same black as statusBarColor. 271 apps |
| colorButtonNormal | 0x0101042b | `format="color"` | `@color/darker_gray` / inherits | A10 `legacy_button_normal` (absent). 266 apps |
| dialogCornerRadius | 0x01010571 | `format="dimension"` | `0dp` / inherits | A10 `config_dialogCornerRadius`; Holo dialogs are square. 233 apps, 463 value refs |
| actionModeShareDrawable | 0x01010479 | `format="reference"` | already set: `@android:drawable/ic_menu_share_holo_dark` / `_light` | was a private 4.2 attr (non-public id); only the public id added. Used by ShareActionProvider.java:175 and webview_copy.xml; values unchanged. 266 apps, 529 value refs |
| textAppearanceListItemSecondary | 0x01010432 | `format="reference"` | `?android:attr/textAppearanceListItemSmall` / inherits | A10 `TextAppearance.DeviceDefault.ListItemSecondary`; Holo's small list text. 146 apps, 93 value refs |
| colorError | 0x01010543 | `format="reference\|color"` | `@color/holo_red_light` / `@color/holo_red_dark` | A10 `error_color_device_default_dark`. 249 apps, 495 value refs |
| actionOverflowMenuStyle | 0x01010444 | `format="reference"` | `?android:attr/popupMenuStyle` / inherits | A10 maps to `?attr/popupMenuStyle`. 2 apps |
| buttonBarPositiveButtonStyle | 0x01010489 | `format="reference"` | `?android:attr/buttonBarButtonStyle` / inherits | A10 maps to `?attr/buttonBarButtonStyle`. 110 apps |
| buttonBarNegativeButtonStyle | 0x0101048b | `format="reference"` | `?android:attr/buttonBarButtonStyle` / inherits | same. 110 apps |
| buttonBarNeutralButtonStyle | 0x0101048a | `format="reference"` | `?android:attr/buttonBarButtonStyle` / inherits | same. 4 apps |
| timePickerDialogTheme | 0x0101049e | `format="reference"` | `?android:attr/alertDialogTheme` / inherits | A10 maps to `?attr/alertDialogTheme`. 178 apps |
| datePickerDialogTheme | 0x010104ac | `format="reference"` | `?android:attr/alertDialogTheme` / inherits | same. 178 apps |
| windowClipToOutline | 0x010104ab | `format="boolean"` | `false` / inherits | A10 false. 106 apps |
| windowLightStatusBar | 0x010104e0 | `format="boolean"` | `false` / inherits | A10 true only in DeviceDefault.Settings. 71 apps |
| windowDrawsSystemBarBackgrounds | 0x01010450 | `format="boolean"` | `false` / inherits | A10 false. 70 apps |
| windowLightNavigationBar | 0x0101056c | `format="boolean"` | `false` / inherits | A10 true only in DeviceDefault.Settings. 52 apps |
| windowTranslucentStatus | 0x010103ef | `format="boolean"` | `false` / inherits | A10 false. 26 apps |
| windowTranslucentNavigation | 0x010103f0 | `format="boolean"` | `false` / inherits | A10 false. 21 apps |
| isLightTheme | 0x01010590 | `format="boolean"` | `false` / `true` | light flag that apps read. 21 apps, 20 value refs |
| windowContentTransitions | 0x010103f8 | `format="boolean"` | `false` / inherits | A10 false. 9 apps |
| windowOverscan | 0x010103cf | `format="boolean"` | `false` / inherits | A10 false. 6 apps |
| windowActivityTransitions | 0x010104cd | `format="boolean"` | `false` / inherits | A10 false. 3 apps |
| colorBackgroundFloating | 0x010104e2 | `format="color"` | `@color/background_dark` / `@color/background_light` | A10 `background_floating_device_default_dark`. Was padded: C26 (CardView) hit the id collision. 191 apps, 189 value refs |
| colorEdgeEffect | 0x010104ce | `format="color"` | `@color/holo_blue_light` / `@color/holo_blue_dark` | A10 DeviceDefault.Settings edge colour. 2 apps (named in the brief) |
| navigationBarDividerColor | 0x0101056d | `format="color"` | `@color/transparent` / inherits | A10 DeviceDefault.Settings divider. 6 apps |

Already resolvable, no change: `statusBarColor` 0x01010451 (248 apps) and `navigationBarColor` 0x01010452 (148 apps) are public and set to `#ff000000` in `Theme`, inherited by the Holo themes. `listPreferredItemHeight*`, `textAppearanceListItem*`, `selectableItemBackground`, `alertDialogTheme`, `buttonBarButtonStyle`, `textColorHighlightInverse` are public already.

## Skipped on purpose

- View/widget attributes used only as style keys (no value references, no Android 10 theme default, so no theme default is meaningful): `letterSpacing` (189 apps, 5234 keys), `lineHeight` (126), `stateListAnimator` (203), `elevation` (204), `popupElevation` (158; A10 sets no theme item), `overlapAnchor` (266), `touchscreenBlocksFocus` (249), `keyboardNavigationCluster` (249), `breakStrategy` and `hyphenationFrequency` (215), `outlineSpotShadowColor` and `outlineAmbientShadowColor` (118), `windowLayoutInDisplayCutoutMode` (101), `datePickerMode` (109), `calendarTextColor` and `headerMonthTextAppearance`/`headerDayOfMonthTextAppearance`/`headerYearTextAppearance` (108 each), `fontFeatureSettings`, `fontVariationSettings`, `backgroundTint`, `forceDarkAllowed`, `textFontWeight`.
- Transition attrs (`windowEnterTransition` 2 apps, `windowSharedElement*` 5 apps, `windowReturnTransition`, `popupEnterTransition`/`popupExitTransition`, `windowAllowEnter/ReturnTransitionOverlap`, `windowTransitionBackgroundFadeDuration`): A10 defaults are `@transition/move` or `@empty`; 4.2 ships no `res/transition`.
- Low use, and the A10 default needs a ThemeOverlay/DeviceDefault style or an A10-only dimen: `popupTheme` (4 apps), `actionBarTheme` (1 app, named in the brief), `timePickerStyle` (2), `switchStyle` (1), `titleTextAppearance` (2), `subtitleTextAppearance` (1), `ambientShadowAlpha` and `spotShadowAlpha` (1 each), `dialogPreferredPadding` (1).
- Styleable refs: A10 also lists `colorPrimary` in `declare-styleable ActivityTaskDescription` and `colorEdgeEffect` in `EdgeEffect`. Neither styleable exists in our tree, so only the top-level definitions were added.

## Verification

Done (static only):
- All edited XML is well-formed (ElementTree). The `aosp-4.2.2` and `aosp-art` files are byte-identical (cmp).
- Every new id equals the Android 10 public.xml id; the padded set equals the old padded set minus the 33 new ids; no id is both explicit and padded; no public name is duplicated (assertions in the apply script).
- Every new attr has exactly one formatted definition in `attrs.xml` (actionModeShareDrawable keeps its one).
- Theme resolution (script in scratchpad, `check_theme_resolution.py`): all 33 attrs have a value in Theme, Theme.Light, Theme.Holo, Theme.Holo.Light, Theme.Holo.Light.DarkActionBar, Theme.DeviceDefault, Theme.DeviceDefault.Light, Theme.DeviceDefault.Light.DarkActionBar, Theme.Dialog, Theme.Holo.Dialog, Theme.Holo.Light.Dialog. Every `?android:attr` default names an attr set in the same theme. Every `@color` exists. `isLightTheme` is false in dark and true in light families.
- aapt v1 rules, read in `aosp-4.2.2/frameworks/base/tools/aapt/ResourceTable.cpp`: `<public>` ids are explicit (no ordering rule); duplicate ids/names are errors (none); padding entries are named `<name><count>` (unique); a styleable `<attr name=.../>` without a format only references an attr, so the definitions come first.
- Framework Java reads: only `ShareActionProvider.java:175` (`R.attr.actionModeShareDrawable`, value already set in all Holo themes: unchanged).
- Generator check: `scripts/res-public-ids.py --apply` skips ids that are explicit outside its block and keeps the gap lines (all at 0x010105a0 and above), so a re-run would reproduce this state. Not run.

Not done:
- No aapt/framework-res build in the container (the build is the real check: duplicate or unknown names fail there). No device test. No Wikipedia retest.
- No git commit (user: do not touch git). `scripts/export-patches` and the `jbr-dev` commit are pending.
- `docs/04-backport-and-app-compat.md` cost row and a `docs/06` decision line are added (see those files).

## Summary

1. Ranked 60-app sample (seed 20261214) plus a 375-app cross-check; the same non-public ids lead both runs.
2. 33 Android 10 theme attrs (ids identical) are now explicit in aosp-4.2.2 and aosp-art: 32 new definitions plus actionModeShareDrawable, already declared.
3. Only 11 theme-level missing attrs fall in the top 60 (full run); the list is 33, below the 40-60 target, because the top 60 is mostly view style keys.
4. Dark defaults live in Theme, light overrides in Theme.Light; Holo, Holo.Light, DeviceDefault and dialog themes inherit them.
5. public.xml: 33 explicit ids, the padding split into 16 smaller ranges, 10 generated padding lines removed; the other 512 attr ids stay padded.
6. Stock Holo looks are unchanged: no 4.2 Java reads the new names except ShareActionProvider (actionModeShareDrawable, already set).
7. Static checks pass: well-formed XML, ids vs Android 10, byte-identical trees, all targets resolve, colors exist.
8. Skipped: view-only style keys, transition attrs (no transition resources), ThemeOverlay-only and 1-2 app attrs.
9. Not built, not device-tested, not committed; the container aapt build is the next check.
10. Next: build framework-res in the container, retest Wikipedia (BUILD-LOG 2026-12-14), then commit on jbr-dev and run scripts/export-patches.
