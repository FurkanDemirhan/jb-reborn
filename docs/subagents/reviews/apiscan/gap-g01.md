# apiscan gap-g01
summary: 375 items; ADD-REAL 17 (H 1 / M 5 / L 11); ADD-STUB 65 (H 1 / M 12 / L 52); SKIP 293 (SYS 39, MAN 76, TB 41, FONT 11, NOOP 126)

Input: /Volumes/Android-Source/artifacts/scratch/apiscan/gap-g01.json (one entry, kind=members, cls=android.R.attr, 375 `f:` names).
Ids and formats copied from ref/android-10 values/public.xml, attrs.xml and attrs_manifest.xml (each id also matches api/current.txt).

## What these items are
- They are attribute resource ids, not Java constants. Our R.attr comes from framework-res: `values/public.xml` (the id) plus `values/attrs.xml` (the declaration).
- Every one of the 375 A10 ids is already reserved in our public.xml as a `<public-padding>` (generated block, scripts/res-public-ids.py). Zero ids are taken by another name and zero names are unknown. So nothing resolves to a wrong attribute today.
- NoSuchFieldError does not apply. javac inlines android.R.attr values into app bytecode, so apps never read these fields at runtime. What apps depend on is the id in their binary XML and theme items, and those ids already match A10.
- A bare declaration (ADD-STUB) changes no behaviour. Theme and XML lookups go by id, and no code of ours reads these names except the 11 below. ADD-STUB is cheap but low value; do it in one batch.
- Eleven attrs are already declared in our attrs.xml as private 4.2 attributes, with no public line. aapt gives them a local id, not the A10 id. Apps that set e.g. `android:switchStyle` (A10 id 0x0101043f) in their theme never reach our Switch, which reads the local id. A public line at the A10 id fixes it with no new code. These are the only real compat wins in this file.
- Theme-valued attrs (colorSecondary, dialogPreferredPadding, buttonCornerRadius, autofilledHighlight) resolve to "not set" with or without a declaration. A visible value needs our theme styles, which this scan does not cover.
- Id-based lookup is reasoned from the platform resource code. It is not device-tested.

## ADD-REAL
### android.R.attr -> frameworks/base/core/res/res/values/public.xml (+ attrs.xml for the 6 new attrs)   [H 1 / M 5 / L 11]

Public line only (already declared in attrs.xml, consumer already in 4.2):
- switchStyle H 0x0101043f reference: 4.2 Java reads the local id (1 framework file references R.attr.switchStyle); theme-level overrides by apps are dropped today.
- numberPickerStyle M 0x01010524 reference: 4.2 Java reads it.
- preferenceFragmentStyle M 0x01010506 reference: referenced from 4.2 XML/styles only.
- actionModeFindDrawable M 0x0101047a reference: WebView selection action mode (4.2 XML).
- actionModeWebSearchDrawable L 0x0101047b reference: WebView selection action mode (4.2 XML).
- stackViewStyle L 0x0101043e reference: 4.2 Java reads it.
- timePickerStyle L 0x0101049d reference: 4.2 Java reads it.
- bitmap L 0x01010516 reference: 4.2 XML only.
- hotSpotX L 0x01010517 dimension: 4.2 XML only.
- hotSpotY L 0x01010518 dimension: 4.2 XML only.
- selectionDividerHeight L 0x01010598 dimension: 4.2 XML only.

New attrs (declaration + consumer patch):
- layout_marginHorizontal M 0x0101053b dimension and layout_marginVertical M 0x0101053c dimension: consumer is ViewGroup.MarginLayoutParams(Context, AttributeSet) in aosp-art/frameworks/base/core/java/android/view/ViewGroup.java (else branch, about lines 5770-5785). Append both names to `declare-styleable ViewGroup_MarginLayout` (attrs.xml line 2326) after the existing entries, so the indices of the old entries do not move. Sketch (replaces the four left/top/right/bottom reads; precedence follows A10 ViewGroup.java lines 8143-8145):
  ```java
  int h = a.getDimensionPixelSize(R.styleable.ViewGroup_MarginLayout_layout_marginHorizontal, -1);
  int v = a.getDimensionPixelSize(R.styleable.ViewGroup_MarginLayout_layout_marginVertical, -1);
  leftMargin = h >= 0 ? h : a.getDimensionPixelSize(R.styleable.ViewGroup_MarginLayout_layout_marginLeft, 0);
  rightMargin = h >= 0 ? h : a.getDimensionPixelSize(R.styleable.ViewGroup_MarginLayout_layout_marginRight, 0);
  topMargin = v >= 0 ? v : a.getDimensionPixelSize(R.styleable.ViewGroup_MarginLayout_layout_marginTop, 0);
  bottomMargin = v >= 0 ? v : a.getDimensionPixelSize(R.styleable.ViewGroup_MarginLayout_layout_marginBottom, 0);
  ```
  Check: layout_marginHorizontal="8dp" gives leftMargin == rightMargin == 8dp; without the attr nothing changes.
- countDown L 0x0101051b boolean: Chronometer.java (count down instead of up). Append to `declare-styleable Chronometer`. Sketch not written.
- min L 0x01010539 integer: ProgressBar.java (range offset, the API 26 meaning). Append to `declare-styleable ProgressBar`. Sketch not written; semantics need care.
- layout_columnWeight L 0x01010459 float and layout_rowWeight L 0x01010458 float: GridLayout.java LayoutParams weight. Append to `declare-styleable GridLayout_Layout`. Sketch not written.

## ADD-STUB
### android.R.attr -> attrs.xml (new declarations) + public.xml (public lines)   [H 1 / M 12 / L 52]

Declaration only. No consumer in our tree, so the value is naming only. Tint modes, enum and flag children are listed below the blocks.

Block A, public.xml. Put these in the hand-written attr block (public.xml lines 2033-2111, next to statusBarColor at line 2045), not in the generated block. The 82 lines cover the 11 ADD-REAL public-only items and all 71 new items. Integration details are in the last section.
```xml
<public type="attr" name="switchStyle" id="0x0101043f" /> <!-- R H decl -->
<public type="attr" name="actionModeFindDrawable" id="0x0101047a" /> <!-- R M decl -->
<public type="attr" name="layout_marginHorizontal" id="0x0101053b" /> <!-- R M new -->
<public type="attr" name="layout_marginVertical" id="0x0101053c" /> <!-- R M new -->
<public type="attr" name="numberPickerStyle" id="0x01010524" /> <!-- R M decl -->
<public type="attr" name="preferenceFragmentStyle" id="0x01010506" /> <!-- R M decl -->
<public type="attr" name="actionModeWebSearchDrawable" id="0x0101047b" /> <!-- R L decl -->
<public type="attr" name="bitmap" id="0x01010516" /> <!-- R L decl -->
<public type="attr" name="countDown" id="0x0101051b" /> <!-- R L new -->
<public type="attr" name="hotSpotX" id="0x01010517" /> <!-- R L decl -->
<public type="attr" name="hotSpotY" id="0x01010518" /> <!-- R L decl -->
<public type="attr" name="layout_columnWeight" id="0x01010459" /> <!-- R L new -->
<public type="attr" name="layout_rowWeight" id="0x01010458" /> <!-- R L new -->
<public type="attr" name="min" id="0x01010539" /> <!-- R L new -->
<public type="attr" name="selectionDividerHeight" id="0x01010598" /> <!-- R L decl -->
<public type="attr" name="stackViewStyle" id="0x0101043e" /> <!-- R L decl -->
<public type="attr" name="timePickerStyle" id="0x0101049d" /> <!-- R L decl -->
<public type="attr" name="backgroundTint" id="0x0101046b" /> <!-- S H new -->
<public type="attr" name="accessibilityHeading" id="0x01010580" /> <!-- S M new -->
<public type="attr" name="accessibilityLiveRegion" id="0x010103ee" /> <!-- S M new -->
<public type="attr" name="autofillHints" id="0x01010556" /> <!-- S M new -->
<public type="attr" name="backgroundTintMode" id="0x0101046c" /> <!-- S M new -->
<public type="attr" name="buttonTint" id="0x0101046f" /> <!-- S M new -->
<public type="attr" name="buttonTintMode" id="0x01010470" /> <!-- S M new -->
<public type="attr" name="checkMarkTint" id="0x010104a7" /> <!-- S M new -->
<public type="attr" name="elevation" id="0x01010440" /> <!-- S M new -->
<public type="attr" name="importantForAutofill" id="0x01010558" /> <!-- S M new -->
<public type="attr" name="progressTint" id="0x01010463" /> <!-- S M new -->
<public type="attr" name="screenReaderFocusable" id="0x01010574" /> <!-- S M new -->
<public type="attr" name="tooltipText" id="0x01010534" /> <!-- S M new -->
<public type="attr" name="accessibilityPaneTitle" id="0x0101057c" /> <!-- S L new -->
<public type="attr" name="accessibilityTraversalAfter" id="0x010104d2" /> <!-- S L new -->
<public type="attr" name="accessibilityTraversalBefore" id="0x010104d1" /> <!-- S L new -->
<public type="attr" name="allowUndo" id="0x010104df" /> <!-- S L new -->
<public type="attr" name="autofilledHighlight" id="0x01010568" /> <!-- S L new -->
<public type="attr" name="buttonCornerRadius" id="0x01010575" /> <!-- S L new -->
<public type="attr" name="checkMarkTintMode" id="0x010104a8" /> <!-- S L new -->
<public type="attr" name="childIndicatorEnd" id="0x010103d4" /> <!-- S L new -->
<public type="attr" name="childIndicatorStart" id="0x010103d3" /> <!-- S L new -->
<public type="attr" name="colorSecondary" id="0x01010530" /> <!-- S L new -->
<public type="attr" name="contextClickable" id="0x010104e7" /> <!-- S L new -->
<public type="attr" name="contextDescription" id="0x0101052e" /> <!-- S L new -->
<public type="attr" name="defaultFocusHighlightEnabled" id="0x01010562" /> <!-- S L new -->
<public type="attr" name="dialogPreferredPadding" id="0x010104d3" /> <!-- S L new -->
<public type="attr" name="drawableTint" id="0x010104d6" /> <!-- S L new -->
<public type="attr" name="drawableTintMode" id="0x010104d7" /> <!-- S L new -->
<public type="attr" name="elegantTextHeight" id="0x0101045d" /> <!-- S L new -->
<public type="attr" name="fastScrollStyle" id="0x010103f7" /> <!-- S L new -->
<public type="attr" name="firstBaselineToTopHeight" id="0x0101057d" /> <!-- S L new -->
<public type="attr" name="focusedByDefault" id="0x01010544" /> <!-- S L new -->
<public type="attr" name="foregroundTint" id="0x0101046d" /> <!-- S L new -->
<public type="attr" name="foregroundTintMode" id="0x0101046e" /> <!-- S L new -->
<public type="attr" name="iconSpaceReserved" id="0x01010561" /> <!-- S L new -->
<public type="attr" name="iconTint" id="0x0101055e" /> <!-- S L new -->
<public type="attr" name="iconTintMode" id="0x0101055f" /> <!-- S L new -->
<public type="attr" name="indeterminateTint" id="0x01010469" /> <!-- S L new -->
<public type="attr" name="indeterminateTintMode" id="0x0101046a" /> <!-- S L new -->
<public type="attr" name="indicatorEnd" id="0x010103d2" /> <!-- S L new -->
<public type="attr" name="indicatorStart" id="0x010103d1" /> <!-- S L new -->
<public type="attr" name="keyboardNavigationCluster" id="0x01010540" /> <!-- S L new -->
<public type="attr" name="lastBaselineToBottomHeight" id="0x0101057e" /> <!-- S L new -->
<public type="attr" name="paddingHorizontal" id="0x0101053d" /> <!-- S L new -->
<public type="attr" name="paddingVertical" id="0x0101053e" /> <!-- S L new -->
<public type="attr" name="progressBackgroundTint" id="0x01010465" /> <!-- S L new -->
<public type="attr" name="progressBackgroundTintMode" id="0x01010466" /> <!-- S L new -->
<public type="attr" name="progressTintMode" id="0x01010464" /> <!-- S L new -->
<public type="attr" name="scrollIndicators" id="0x010104e6" /> <!-- S L new -->
<public type="attr" name="secondaryProgressTint" id="0x01010467" /> <!-- S L new -->
<public type="attr" name="secondaryProgressTintMode" id="0x01010468" /> <!-- S L new -->
<public type="attr" name="showText" id="0x010104ad" /> <!-- S L new -->
<public type="attr" name="thumbTint" id="0x01010471" /> <!-- S L new -->
<public type="attr" name="thumbTintMode" id="0x01010472" /> <!-- S L new -->
<public type="attr" name="tickMark" id="0x0101050a" /> <!-- S L new -->
<public type="attr" name="tickMarkTint" id="0x0101050b" /> <!-- S L new -->
<public type="attr" name="tickMarkTintMode" id="0x0101050c" /> <!-- S L new -->
<public type="attr" name="touchscreenBlocksFocus" id="0x0101048f" /> <!-- S L new -->
<public type="attr" name="trackTint" id="0x010104d9" /> <!-- S L new -->
<public type="attr" name="trackTintMode" id="0x010104da" /> <!-- S L new -->
<public type="attr" name="transition" id="0x010103df" /> <!-- S L new -->
<public type="attr" name="transitionGroup" id="0x01010401" /> <!-- S L new -->
<public type="attr" name="transitionName" id="0x01010400" /> <!-- S L new -->
<public type="attr" name="translationZ" id="0x010103fa" /> <!-- S L new -->
```

Block B, attrs.xml. Top-level declarations, placed in the jbr block after statusBarColor (attrs.xml line 5976). Only the 71 new names. The 11 decl names already have their declaration.
```xml
<attr name="layout_marginHorizontal" format="dimension" />
<attr name="layout_marginVertical" format="dimension" />
<attr name="countDown" format="boolean" />
<attr name="layout_columnWeight" format="float" />
<attr name="layout_rowWeight" format="float" />
<attr name="min" format="integer" />
<attr name="backgroundTint" format="color" />
<attr name="accessibilityHeading" format="boolean" />
<attr name="accessibilityLiveRegion" format="integer" />
<attr name="autofillHints" format="string|reference" />
<attr name="backgroundTintMode" format="enum" />
<attr name="buttonTint" format="color" />
<attr name="buttonTintMode" format="enum" />
<attr name="checkMarkTint" format="color" />
<attr name="elevation" format="dimension" />
<attr name="importantForAutofill" format="flag" />
<attr name="progressTint" format="color" />
<attr name="screenReaderFocusable" format="boolean" />
<attr name="tooltipText" format="string" />
<attr name="accessibilityPaneTitle" format="string" />
<attr name="accessibilityTraversalAfter" format="integer" />
<attr name="accessibilityTraversalBefore" format="integer" />
<attr name="allowUndo" format="boolean" />
<attr name="autofilledHighlight" format="reference" />
<attr name="buttonCornerRadius" format="dimension" />
<attr name="checkMarkTintMode" format="enum" />
<attr name="childIndicatorEnd" format="dimension" />
<attr name="childIndicatorStart" format="dimension" />
<attr name="colorSecondary" format="color" />
<attr name="contextClickable" format="boolean" />
<attr name="contextDescription" format="reference" />
<attr name="defaultFocusHighlightEnabled" format="boolean" />
<attr name="dialogPreferredPadding" format="dimension" />
<attr name="drawableTint" format="color" />
<attr name="drawableTintMode" format="enum" />
<attr name="elegantTextHeight" format="boolean" />
<attr name="fastScrollStyle" format="reference" />
<attr name="firstBaselineToTopHeight" format="dimension" />
<attr name="focusedByDefault" format="boolean" />
<attr name="foregroundTint" format="color" />
<attr name="foregroundTintMode" format="enum" />
<attr name="iconSpaceReserved" format="boolean" />
<attr name="iconTint" format="color" />
<attr name="iconTintMode" format="enum" />
<attr name="indeterminateTint" format="color" />
<attr name="indeterminateTintMode" format="enum" />
<attr name="indicatorEnd" format="dimension" />
<attr name="indicatorStart" format="dimension" />
<attr name="keyboardNavigationCluster" format="boolean" />
<attr name="lastBaselineToBottomHeight" format="dimension" />
<attr name="paddingHorizontal" format="dimension" />
<attr name="paddingVertical" format="dimension" />
<attr name="progressBackgroundTint" format="color" />
<attr name="progressBackgroundTintMode" format="enum" />
<attr name="progressTintMode" format="enum" />
<attr name="scrollIndicators" format="flag" />
<attr name="secondaryProgressTint" format="color" />
<attr name="secondaryProgressTintMode" format="enum" />
<attr name="showText" format="boolean" />
<attr name="thumbTint" format="color" />
<attr name="thumbTintMode" format="enum" />
<attr name="tickMark" format="reference" />
<attr name="tickMarkTint" format="color" />
<attr name="tickMarkTintMode" format="enum" />
<attr name="touchscreenBlocksFocus" format="boolean" />
<attr name="trackTint" format="color" />
<attr name="trackTintMode" format="enum" />
<attr name="transition" format="reference" />
<attr name="transitionGroup" format="boolean" />
<attr name="transitionName" format="string" />
<attr name="translationZ" format="dimension" />
```
Enum and flag children (A10 values; add them inside the `<attr>` element):
- tint modes (backgroundTintMode, buttonTintMode, checkMarkTintMode, drawableTintMode, foregroundTintMode, iconTintMode, indeterminateTintMode, progressBackgroundTintMode, progressTintMode, secondaryProgressTintMode, thumbTintMode, tickMarkTintMode, trackTintMode): src_over=3, src_in=5, src_atop=9, multiply=14, screen=15, add=16.
- accessibilityLiveRegion (integer): none=0, polite=1, assertive=2.
- importantForAutofill (flag): auto=0, yes=0x1, no=0x2, yesExcludeDescendants=0x4, noExcludeDescendants=0x8.
- scrollIndicators (flag): none=0x00, top=0x01, bottom=0x02, left=0x04, right=0x08, start=0x10, end=0x20.

Styleable appends for the new R attrs (append at the end of each block so existing indices do not move):
- `declare-styleable ViewGroup_MarginLayout` (attrs.xml line 2326): layout_marginHorizontal, layout_marginVertical.
- `declare-styleable Chronometer`: countDown.
- `declare-styleable ProgressBar`: min.
- `declare-styleable GridLayout_Layout`: layout_columnWeight, layout_rowWeight.

## SKIP (one line per reason; all stay as public-padding, no change)
- SYS (39): system services, hardware, print, accessibility-service config, HCE, IME, SystemUI, VR, tuner: addPrintersActivity, advancedPrintOptionsActivity, allowEmbedded, apduServiceBanner, canControlMagnification, canPerformGestures, canRecord, canRequestEnhancedWebAccessibility, canRequestFilterKeyEvents, canRequestFingerprintGestures, canRequestTouchExplorationMode, certDigest, country, enableVrMode, fingerprintAuthDrawable, interactiveUiTimeout, isAsciiCapable, languageTag, launchTaskBehindSourceAnimation, launchTaskBehindTargetAnimation, layoutMode, matchOrder, nonInteractiveUiTimeout, persistableMode, recognitionService, relinquishTaskIdentity, requiredAccountType, restrictedAccountType, restrictionType, resumeWhilePausing, secureElementName, sessionService, settingsSliceUri, showForAllUsers, showMetadataInPreview, supportsSwitchingToNextInputMethod, tunerCount, vendor, widgetFeatures.
- MAN (76): manifest or package-level attrs; our 4.2 PackageParser ignores unknown ones, and no app-visible effect on this device: allowAudioPlaybackCapture, appCategory, appComponentFactory, autoRemoveFromRecents, autoVerify, backupInForeground, banner, cantSaveState, category, classLoader, contentAgeHint, contextUri, defaultToDeviceProtectedStorage, directBootAware, documentLaunchMode, externalService, extractNativeLibs, forceUriPermissions, foregroundServiceType, fullBackupContent, fullBackupOnly, hasFragileUserData, identifier, inheritShowWhenLocked, isFeatureSplit, isGame, isSplitRequired, isStatic, isolatedSplits, keySet, lockTaskMode, maxAspectRatio, maxLongVersionCode, maxRecents, minAspectRatio, multiArch, networkSecurityConfig, packageType, persistentWhenFeatureAvailable, recreateOnConfigChanges, requestLegacyExternalStorage, requireDeviceUnlock, requiredFeature, requiredForAllUsers, requiredNotFeature, resizeableActivity, revisionCode, roundIcon, setupActivity, shell, shortcutDisabledMessage, shortcutId, shortcutLongLabel, shortcutShortLabel, showWhenLocked, splitName, ssp, sspPattern, sspPrefix, supportsAssist, supportsLaunchVoiceAssistFromKeyguard, supportsLocalInteraction, supportsMultipleDisplays, supportsPictureInPicture, targetProcesses, targetSandboxVersion, turnScreenOn, use32bitAbi, useAppZygote, useEmbeddedDex, usesCleartextTraffic, version, versionCodeMajor, versionMajor, visibleToInstantApps, zygotePreloadName.
- TB (41): framework Toolbar, ActionBar and SearchView attrs of API 21+. 4.2 has no framework Toolbar, and AppCompat reads its own app: attrs: actionBarPopupTheme, actionBarTheme, buttonGravity, closeIcon, collapseContentDescription, collapseIcon, commitIcon, contentInsetEnd, contentInsetEndWithActions, contentInsetLeft, contentInsetRight, contentInsetStart, contentInsetStartWithNavigation, goIcon, hideOnContentScroll, listMenuViewStyle, logoDescription, maxButtonHeight, navigationContentDescription, navigationIcon, popupTheme, queryBackground, searchHintIcon, searchIcon, searchViewStyle, singleLineTitle, subMenuArrow, submitBackground, subtitleTextAppearance, subtitleTextColor, suggestionRowLayout, textAppearancePopupMenuHeader, titleMargin, titleMarginBottom, titleMarginEnd, titleMarginStart, titleMarginTop, titleTextAppearance, titleTextColor, toolbarStyle, voiceIcon.
- FONT (11): font resources, downloadable fonts, font features; 4.2 has no font-family resource support: font, fontFeatureSettings, fontProviderAuthority, fontProviderCerts, fontProviderPackage, fontProviderQuery, fontStyle, fontVariationSettings, fontWeight, textFontWeight, ttcIndex.
- NOOP (126): feature absent on 4.2 or visual only (no crash, ignored): shadows and outlines (ambientShadowAlpha, spotShadowAlpha, outline*, popupElevation, stateListAnimator, forceHasOverlappingRendering); transitions, scenes and window transitions (exclude*, fragment*Transition*, from*/to*, targetId/targetName, reparent*, transitionOrdering, transitionVisibilityMode, popup*Transition, window*Transition*, windowSharedElement*); A10 DatePicker/TimePicker/CalendarView styling (amPm*, calendarTextColor, datePickerMode, dayOfWeek*, header*, numbers*, timePickerMode, yearList*); autosize TextView (autoSize*); menu shortcut modifiers (alphabeticModifiers, numericModifiers); VectorDrawable and drawable geometry (end, start, endX, endY, startX, startY, fillType, patternPathData, inset, opticalInset*, level, mipMap, mirrorForRtl, offset, resizeClip, tileModeX, tileModeY, fraction, maximumAngle, minimumHorizontalAngle, minimumVerticalAngle); text layout (breakStrategy, fallbackLineSpacing, hyphenationFrequency, justificationMode, letterSpacing, lineHeight, textLocale); view and window extras (defaultHeight, defaultWidth, colorMode, enforceNavigationBarContrast, enforceStatusBarContrast, fadingMode, forceDarkAllowed, nestedScrollingEnabled, nextClusterForward, overlapAnchor, paddingMode, pointerIcon, primaryContentAlpha, secondaryContentAlpha, propertyXName, propertyYName, recycleEnabled, reversible, rotationAnimation, splitTrack, startDelay, thumbPosition, windowBackgroundFallback, windowContentTransitionManager, windowLayoutInDisplayCutoutMode, windowSplashscreenContent, windowSwipeToDismiss).

## Integration (for whoever applies this; nothing was edited here)
1. Block A goes in the hand-written block (public.xml 2033-2111). The generated block (2112-2755, scripts/res-public-ids.py) reads public.xml minus its own block, so a hand-written line makes the generator stop padding that id. Run the generator as a dry run first, then with --apply.
2. Of the 82 public ids, 43 sit in generated padding (regenerated by the step above). The other 39 sit in hand-written padding ranges at public.xml 2035-2053 (jbr_attr_pad_010103d0, _010103eb, _010103f1, _010103f9, pad2, _01010436, pad3b2, _0101045d, _0101047a, _0101048c, _01010491, _0101049f, _010104ad). Those ranges are not regenerated, so split them by hand and remove the target ids. Check with grep that no id is left in both a `<public>` and a `<public-padding>`.
3. The 11 public-only items change their numeric id in our framework (local id to A10 id). Rebuild framework-res and everything that depends on it inside the container. Not checked: whether any prebuilt artefact in the tree was compiled against the old local ids.
4. Cost: about 82 `<public>` and 71 `<attr>` entries (resources only), plus about 82 static int fields in R$attr. No methods. Constants cost nothing against the dex method limit.
5. Verify after build: `android/R$attr` has switchStyle = 0x0101043f, and a theme item `android:switchStyle` reaches the Switch. For layout_marginHorizontal, a layout test. Nothing was device-tested.
6. Keep this in the decision log if applied (docs/06): declaration-only ADD-STUB has no runtime effect, and the 11 public-only items are the only behaviour change.

## Not verified
- Ids and formats: taken from ref/android-10 files, not from a device or a built android.jar.
- Consumer checks: "reads R.attr" is a text grep in aosp-art (core, graphics, policy, packages). Counts were not reviewed file by file.
- Behaviour claims (id-based lookups, javac inlining of android.R.attr) are reasoned, not tested.
