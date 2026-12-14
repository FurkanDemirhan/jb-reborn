# API gap batch 2: implementation result

Source list: `docs/subagents/reviews/api-gaps-batch2.txt`. Reference: `ref/android-10` (ICU from `ref/android-10/external/icu/android_icu4j`).
Nothing was built, no docker/adb was run, and git was not touched (no commit, no `scripts/export-patches`).

Path legend (every file is changed in both framework trees unless noted):
- `{OV}` = `/Volumes/Android-Source/overlay/jbr-compat-src/` (hand-written compat source; copied to `{ART}` and `{DAL}` byte-identical)
- `{ART}` = `/Volumes/Android-Source/aosp-art/` (ART track, canonical)
- `{DAL}` = `/Volumes/Android-Source/aosp-4.2.2/` (Dalvik track, git jbr-dev)

Status legend: **real** = behaviour matches the platform on this ROM; **stub** = API-shaped, unsupported behaviour is no-op, null, empty or throws (same as a device without the capability); **skipped** = not done, reason given.

## A. Members of existing classes and small classes

| item | status | files | risk |
|---|---|---|---|
| `android.app.job.JobInfo.Builder.setRequiredNetwork(NetworkRequest)` | stub | `{OV}android/app/job/JobInfo.java` | non-null request becomes `NETWORK_TYPE_ANY` (no transport match); null becomes `NETWORK_TYPE_NONE` |
| `android.database.Cursor.getNotificationUri()` | real | `{ART,DAL}frameworks/base/core/java/android/database/Cursor.java` (abstract added); `AbstractCursor` (existing real impl); `CursorWrapper.java` (delegates); `frameworks/base/test-runner/src/android/test/mock/MockCursor.java`; `packages/apps/Mms/src/com/android/mms/SuggestionsProvider.java` (SuggestionsCursor) | `Cursor` is an interface (Java 7, no defaults): every direct implementor was updated. Apps that implement `Cursor` directly without it get AbstractMethodError on the call |
| `android.database.Cursor.setExtras(Bundle)` | real | same set; `CursorWrapper.setExtras` was a no-op and now delegates; `scripts/api-stubgen.impl` has two new rows for the `CursorWrapper` block | same as above |
| `java.lang.annotation.ElementType.TYPE_PARAMETER` | real | `{ART}libcore/luni/src/main/java/java/lang/annotation/ElementType.java` (DAL tree already had it) | `TYPE_USE` ordinal shifts by one (ART track only); no VM path keys on ordinal |
| `android.app.Application.ActivityLifecycleCallbacks.onActivityPreCreated` and the 13 other pre/post methods | stub | `{ART,DAL}frameworks/base/core/java/android/app/Application.java` (abstract on the interface); `frameworks/base/core/java/android/nfc/NfcActivityManager.java` (NO-OP impls, it implements the interface) | not dispatched by the framework; apps that override them get no calls (no regression). Any new implementor must implement all 14 |
| `android.app.ActivityManager.RecentTaskInfo.taskId` / `numActivities` / `topActivity` | real | `{ART,DAL}frameworks/base/core/java/android/app/ActivityManager.java`; `{ART,DAL}frameworks/base/services/java/com/android/server/am/ActivityManagerService.java` (fills them from TaskRecord) | three fields appended to the parcel (both ends are this image). `topActivity` = `tr.realActivity` (root activity, not the top one): shortcut |
| `android.telephony.SmsManager.getSmsManagerForSubscriptionId(int)` | stub | `{ART,DAL}frameworks/opt/telephony/src/java/android/telephony/SmsManager.java` | returns the default instance for any subscription id (one modem) |
| `android.view.SurfaceHolder.lockHardwareCanvas()` | stub | `{ART,DAL}frameworks/base/core/java/android/view/SurfaceHolder.java`; `frameworks/base/core/java/com/android/internal/view/BaseSurfaceHolder.java`; `frameworks/base/core/java/android/view/SurfaceView.java` and `ViewRootImpl.java` (anonymous holders) | returns the software canvas of `lockCanvas()`. `frameworks/base/tools/layoutlib/bridge/src/android/view/SurfaceView.java` has an anonymous `SurfaceHolder` and was NOT updated (host SDK tool, not in the image); it needs the method if layoutlib is ever built |
| `android.renderscript.Allocation.setOnBufferAvailableListener` (+ nested `OnBufferAvailableListener`) | stub | `{ART,DAL}frameworks/base/graphics/java/android/renderscript/Allocation.java` | listener is stored and never called (no IO_INPUT buffer queue) |
| `android.view.textclassifier.TextClassifier.suggestSelection` / `classifyText` / `isDestroyed` | stub | `{OV}android/view/textclassifier/TextClassifier.java` (new overlay replaces the generated stub; keeps every generated member) | abstract on the interface, no implementor; `NO_OP` is still null as before, so `NO_OP.*` still throws NPE |
| `android.graphics.ColorSpace.Rgb.getEotf` / `getOetf` | skipped | - | return `java.util.function.DoubleUnaryOperator` (Java 8). Not in our libcore or `aosp-art/libcore/jbr-java8/java8.jar`; `ColorSpace.java` is a generated file. Needs the Java 8 functional library first |
| `javax.net.ssl.ExtendedSSLSession` (class) | stub | `{ART,DAL}libcore/luni/src/main/java/javax/net/ssl/ExtendedSSLSession.java` (new); `.../javax/net/ssl/SNIServerName.java` (new, real value type, needed by the signature) | no ROM session class extends it, so `instanceof` is false for all sessions; `getRequestedServerNames()` is always empty |
| `java.security.cert.PKIXRevocationChecker` (class) and `.Option` (enum) | stub (Option real) | `{ART,DAL}libcore/luni/src/main/java/java/security/cert/PKIXRevocationChecker.java` (new) | configuration holder only; no provider implements it (`CertPathValidator.getRevocationChecker` is absent) |

## B. android.icu

| item | status | files | risk |
|---|---|---|---|
| `android.icu.lang.UCharacter.foldCase` (4 overloads: int/String x boolean/int) | stub | `{OV}android/icu/lang/UCharacter.java` | simple fold approximated as lower(upper(c)); full fold as String upper then lower (not CaseFolding.txt); Turkic option ignored |
| `android.icu.lang.UCharacter.hasBinaryProperty` | stub (partial) | same | answers ALPHABETIC (approx. isLetter), HEX_DIGIT, LOWERCASE, UPPERCASE, WHITE_SPACE via java.lang.Character; other properties return false |
| `android.icu.text.BreakIterator.getAvailableLocales` | real | `{OV}android/icu/text/BreakIterator.java` | java.text's locale list, not ICU's |
| `android.icu.text.Collator.getAvailableLocales` | real | `{OV}android/icu/text/Collator.java` | same |
| `android.icu.text.DateFormat.getAvailableLocales` | real | `{OV}android/icu/text/DateFormat.java` | same |
| `android.icu.text.DateFormat.getCalendar` | stub | same | returns an android.icu Calendar view of the java.util.Calendar (anonymous subclass, protected ctor) |
| `android.icu.text.DecimalFormat.getMinimumIntegerDigits` | real | `{OV}android/icu/text/DecimalFormat.java` | java.text |
| `android.icu.text.DecimalFormat.setCurrency(android.icu.util.Currency)` | real | same | via java.util.Currency |
| `android.icu.text.DecimalFormat.setMaximumSignificantDigits` / `setSignificantDigitsUsed` / `setScientificNotation` / `setRoundingIncrement(double)` / `setRoundingIncrement(java.math.BigDecimal)` | stub | same | accepted and ignored: output differs from ICU when an app uses them. The `android.icu.math.BigDecimal` overload is not provided |
| `android.icu.text.DecimalFormatSymbols.getPlusSign` | stub | `{OV}android/icu/text/DecimalFormatSymbols.java` | returns '+' |
| `android.icu.util.Calendar.getKeywordValuesForLocale` | stub | `{OV}android/icu/util/Calendar.java` | "calendar" gives {"gregorian"}, other keys give empty |
| `android.icu.util.Calendar.isWeekend()` / `isWeekend(Date)` | real | same | weekend = Saturday and Sunday (ICU's per-locale weekend table is not shipped) |
| `android.icu.util.TimeZone.getAvailableIDs` | real | `{OV}android/icu/util/TimeZone.java` | java.util list |
| `android.icu.util.TimeZone.getCanonicalID` | stub | same | no alias canonicalisation: returns id if java.util knows it, else null |
| `android.icu.text.IDNA` and `IDNA.Info` | stub (partial) | `{OV}android/icu/text/IDNA.java` (new) | IDNA2003 via java.net.IDN; `getUTS46Instance`, four label/name conversions, `Info` and the full `Error` enum. `convertTo*`, `convertIDNTo*` and `compare` NOT provided (need UCharacterIterator and StringPrepParseException); failures recorded as DISALLOWED |
| `android.icu.text.NumberingSystem` | stub | `{OV}android/icu/text/NumberingSystem.java` (new) | latn only |
| `android.icu.text.RuleBasedCollator` | stub | `{OV}android/icu/text/RuleBasedCollator.java` (new); `{OV}android/icu/text/Collator.java` (ctor and `mC` made package-private) | rules go to java.text unchanged; ICU-only rule syntax throws |
| `android.icu.text.SimpleDateFormat` | stub | `{OV}android/icu/text/SimpleDateFormat.java` (new) | java.text pattern letters only |
| `android.icu.text.NumberFormat.getAvailableLocales` | skipped | - | needs `NumberFormat.java`, on the avoid list (another agent is editing it) |
| `android.icu.text.NumberFormat.Field` | skipped | - | nested in `NumberFormat.java` (avoid list) |
| `android.icu.util.ULocale.Category`, `forLanguageTag`, `setKeywordValue`, `toLegacyType`, `toUnicodeLocaleType` | skipped | - | need `ULocale.java` (avoid list) |

## C. camera2

| item | status | files | risk |
|---|---|---|---|
| `android.hardware.camera2.CameraConstrainedHighSpeedCaptureSession` | stub | `{OV}android/hardware/camera2/CameraConstrainedHighSpeedCaptureSession.java` (new) | type only; never handed out |
| `CameraCaptureSession.CaptureCallback.onCaptureBufferLost` | stub | `{OV}android/hardware/camera2/CameraCaptureSession.java` | no-op (the CaptureListener subclass keeps its own override) |
| `CameraCaptureSession.StateCallback.onCaptureQueueEmpty` | stub | same | no-op |
| `CameraCaptureSession.finalizeOutputConfigurations` | stub | same | throws UnsupportedOperationException |
| `CameraCaptureSession.getInputSurface` | stub | same | returns null (no reprocessing) |
| `CameraCharacteristics.getAvailableSessionKeys` / `getAvailablePhysicalCameraRequestKeys` | stub | `{OV}android/hardware/camera2/CameraCharacteristics.java` | empty lists |
| `CameraCharacteristics.getPhysicalCameraIds` | stub | same | empty set |
| `CameraDevice.createCaptureSessionByOutputConfigurations` | real | `{OV}android/hardware/camera2/CameraDevice.java` | maps configurations to surfaces, calls createCaptureSession |
| `CameraDevice.createConstrainedHighSpeedCaptureSession` | stub | same | IllegalArgumentException (as for an unadvertised configuration); callback not called |
| `CameraDevice.createReprocessableCaptureSession` / `createReprocessableCaptureSessionByConfigurations` | stub | same | UnsupportedOperationException; callback not called |
| `CameraDevice.createReprocessCaptureRequest` | stub | same | UnsupportedOperationException |
| `TotalCaptureResult.getPhysicalCameraResults` | stub | `{OV}android/hardware/camera2/TotalCaptureResult.java` | empty map |
| `StreamConfigurationMap.getHighResolutionOutputSizes` | stub | `{OV}android/hardware/camera2/params/StreamConfigurationMap.java` | null (documented "none" value); callers that do not null-check will NPE, as on a device without high-res sizes |
| `StreamConfigurationMap.getValidOutputFormatsForInput` | stub | same | empty array |
| `android.hardware.camera2.DngCreator` | stub (partial) | `{OV}android/hardware/camera2/DngCreator.java` (new) | setters record nothing; `writeInputStream` throws UnsupportedOperationException; `writeImage(OutputStream, android.media.Image)` NOT provided (`android.media.Image` is absent) |
| `android.hardware.camera2.params.InputConfiguration` | real | `{OV}android/hardware/camera2/params/InputConfiguration.java` (new) | value type |
| `android.hardware.camera2.params.OutputConfiguration` | stub | `{OV}android/hardware/camera2/params/OutputConfiguration.java` (new) | value type; surface sharing refused (`enableSurfaceSharing` no-op, `addSurface`/`removeSurface` throw); deferred ctor throws; not Parcelable |
| `android.hardware.camera2.params.SessionConfiguration` | stub | `{OV}android/hardware/camera2/params/SessionConfiguration.java` (new) | value type; not Parcelable; no `CameraDevice.createCaptureSession(SessionConfiguration)` overload |

## D. Out of scope or skipped

| item | status | reason |
|---|---|---|
| `java.lang.invoke.MethodHandle`, `MethodHandles`, `MethodHandles.Lookup` | skipped | VM feature, out of scope per the task |

## E. Compile breakers found by the implementor sweep (fixed)

Adding abstract methods to interfaces broke these concrete implementors, so they got the new methods:
- `frameworks/base/core/java/android/nfc/NfcActivityManager.java` (implements `ActivityLifecycleCallbacks`): 14 NO-OP methods.
- `frameworks/base/test-runner/src/android/test/mock/MockCursor.java` (implements `Cursor`; `android.test.runner` is built): `getNotificationUri`, `setExtras` throw like its neighbours.
- `packages/apps/Mms/src/com/android/mms/SuggestionsProvider.java` (`SuggestionsCursor` implements `CrossProcessCursor` directly): delegating `getNotificationUri`, `setExtras`.

Sweep covered `frameworks`, `libcore` and `packages` for `SurfaceHolder`, `ActivityLifecycleCallbacks`, `TextClassifier` and `Cursor`/`CrossProcessCursor`. `CursorWrapper`, `AbstractCursor`, `CrossProcessCursorWrapper` and `ContentCache.CachedCursor` inherit or already implement.

## F. Other changes

- `{ART,DAL}frameworks/base/jbr-compat-classes.list`: 18 new lines (5 camera2 classes, 4 ICU classes, plus `$*` patterns). Both trees identical; file was sorted before and still is.
- `scripts/api-stubgen.impl`: two rows for `CursorWrapper.getNotificationUri()` and `setExtras(Bundle)`, so a generator re-run keeps the real bodies.
- `{ART,DAL}frameworks/base/services/java/com/android/server/am/ActivityManagerService.java`: the two copies differ only in the Zygote import and a safe-mode flag; the same three-line fill was applied to both.

## G. Verification done (no build)

- Every edited or new Java file: brace and paren balance on comment- and string-stripped text (all balanced).
- Declaration count for every added member, per file (each declared once; same-named members in different classes checked).
- Overlay and tree copies compared byte-for-byte (`cmp`).
- Implementor sweep above.
- NOT done: compile (javac/dx), dex method count, boot test, corpus run. `scripts/gap-scan-apk.py` resolves against `artifacts/fwjars` (the last built image), so it cannot confirm these items until a build.

## H. Risks and follow-ups for the orchestrator

1. **Generator overwrite risk (high for camera2):** `overlay/jbr-compat-src/android/hardware/camera2/**` is generated by `scripts/camera2/build-overlay.py` (C74). Re-running it drops the edits to `CameraCaptureSession`, `CameraDevice`, `CameraCharacteristics`, `TotalCaptureResult`, `StreamConfigurationMap` and removes the new camera2 files. Port these into the generator, or re-apply after any run.
2. **Pre/post lifecycle callbacks are not dispatched.** Declared only (no default methods on Java 7). Apps relying on them get no calls.
3. **Silent no-ops:** ICU DecimalFormat significant-digit, scientific, and rounding-increment options are accepted and ignored. Output differs from ICU for apps that use them.
4. **ElementType ordinal:** `TYPE_USE` moved one ordinal up on the ART track only. Nothing in our VM keys on ordinal, but a serialized ordinal would differ.
5. **Parcel change:** `RecentTaskInfo` has three more fields at the end of the parcel. Both ends are in the same image.
6. **`docs/04-backport-and-app-compat.md` entry not written** (CLAUDE.md rule 3 requires one with RAM/size/boot cost). Cost estimate: 0 RAM at boot (classes load on demand); about 18 small framework classes plus 3 libcore classes, a few KB of dex, not measured. Also not done: `docs/BUILD-LOG.md`, `patches/` export, git commit on `jbr-dev`.
7. **Build needed:** the orchestrator should build the framework in the container and check the dex method counts of `framework.jar` and `framework-compat.jar` (new classes are registered in `jbr-compat-classes.list` for that reason).
8. **`tools/layoutlib`** anonymous `SurfaceHolder` needs `lockHardwareCanvas` if layoutlib is ever built.
