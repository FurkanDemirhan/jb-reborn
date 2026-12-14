# API gap batch 4: implementation result

Scope: tasks A to D from the orchestrator (no list file). Nothing was built, no docker/adb/QEMU was run, git was not touched (no commit, no `scripts/export-patches`). Checks: brace/paren/bracket balance on every touched Java file (script over comment- and string-stripped text), cmp across the two trees, read-back of the changed blocks. javac 7 and doclava have NOT run.

Path legend:
- `{ART}` = `/Volumes/Android-Source/aosp-art/` (canonical)
- `{DAL}` = `/Volumes/Android-Source/aosp-4.2.2/`
- Every edit below is in both trees with the same text. Where the two trees already differed (libcore `FileChannel.java`, both `overlap.list` files), the new block was spliced into each tree, not copied over.

Status legend: **real** = platform behaviour, within the limits noted; **stub-real** = API-shaped with the platform's default value and no stored data behind it; **skipped** = not done, reason given.

## Tasks A to D

| item | status | files | risk |
|---|---|---|---|
| A1 `android.graphics.ColorSpace.Rgb.getEotf()` (returns `DoubleUnaryOperator`) | real: Android 10 parametric curve (`response`), input clamped to [0..1] as A10's public constructors do | `{ART,DAL}frameworks/base/core/java/android/graphics/ColorSpace.java` (Rgb keeps its TransferParameters; TransferParameters ctors store a..g; `getTransferParameters()` returns the stored value instead of null); `{ART,DAL}libcore/luni/src/main/java/java/util/function/DoubleUnaryOperator.java` (new compile stub, `@hide`); `{ART,DAL}libcore/jbr-java8/overlap.list` (+1 line) | Java 7: anonymous class, no lambda. Rgb keeps no primaries or white point, so only the transfer function is real. A null TransferParameters is accepted by the constructor; `getEotf()` then throws NPE when applied (A10 throws in the constructor). ColorSpace.java is generated (see risk 2) |
| A2 `android.graphics.ColorSpace.Rgb.getOetf()` | real: inverse curve (`rcpResponse`), output clamped to [0..1] | same as A1 | same as A1 |
| B1 `java.nio.channels.FileChannel.open(Path, OpenOption...)` | real: delegates to B2 with a HashSet of the options | `{ART,DAL}libcore/luni/src/main/java/java/nio/channels/FileChannel.java` (two static methods before `MapMode`, `@hide` javadoc) | none beyond B2 |
| B2 `FileChannel.open(Path, Set<? extends OpenOption>, FileAttribute<?>...)` | real as far as feasible: no option means READ; READ, WRITE, APPEND, CREATE, CREATE_NEW and TRUNCATE_EXISTING are honoured; IllegalArgumentException for READ+APPEND and APPEND+TRUNCATE_EXISTING; NoSuchFileException when the file is missing without CREATE; FileAlreadyExistsException for CREATE_NEW on an existing file; the channel is closed if the truncate or seek fails. Opened through `new RandomAccessFile(file, "rw" or "r").getChannel()` | same as B1 | shortcuts: APPEND seeks to the end once at open (not before every write); attributes, DELETE_ON_CLOSE, SYNC, DSYNC and SPARSE are ignored; a WRITE-only channel can also read (RandomAccessFile has no write-only mode) |
| B3 compile stubs for the new types | added: `java/nio/file/OpenOption`, `StandardOpenOption` (enum, the 10 constants), `attribute/FileAttribute`, and `FileSystemException`, `FileAlreadyExistsException`, `NoSuchFileException` (the last three are needed because the semantics above throw them; they were not in the task list) | `{ART,DAL}libcore/luni/src/main/java/java/nio/file/{OpenOption,StandardOpenOption,FileSystemException,FileAlreadyExistsException,NoSuchFileException}.java` and `{ART,DAL}libcore/luni/src/main/java/java/nio/file/attribute/FileAttribute.java` (all new, `@hide`) | all seven are in java8.jar (checked by parsing its classes.dex with the parser in `tools/j1/overlap.py`); the overlap lines listed below the table remove the stubs from core.jar at merge time |
| D `android.content.res.Resources.getFont(int)` | already present with the Android signature and a real body; no change | `{ART,DAL}frameworks/base/core/java/android/content/res/Resources.java:1481` (same block in both trees) | the body handles a font-family XML (best weight and upright `<font>` child, then recursion), and a plain .ttf/.otf (copied once to the app cache, then `Typeface.createFromFile`). A font-family XML with no `<font>` child throws NotFoundException; it is not changed to `Typeface.DEFAULT`, and that case was not checked against A10 |

overlap.list lines added in both trees (7, in this order): `java/util/function/DoubleUnaryOperator.class`, `java/nio/file/OpenOption.class`, `java/nio/file/StandardOpenOption.class`, `java/nio/file/attribute/FileAttribute.class`, `java/nio/file/FileSystemException.class`, `java/nio/file/FileAlreadyExistsException.class`, `java/nio/file/NoSuchFileException.class`. The ART list went from 53 to 60 lines and the DAL list from 38 to 45; the two lists already differed before this batch, and each keeps its own lines.

## C. The 40 table B items (`docs/subagents/reviews/null-return-audit.md`)

Result: 5 done (real or stub-real), 35 skipped. Skips are grouped by reason; each row says which.

| # | item | status | files | risk |
|---|---|---|---|---|
| 1 | `MediaDrm.getProvisionRequest()` | skipped: needs a DRM plugin session; no provisioning exists on this ROM | - | - |
| 2 | `PrecomputedText.create(CharSequence, Params)` | skipped: the generated PrecomputedText keeps no text (`charAt` returns 0), so a returned object would lose the characters | - | - |
| 3 | `Notification.BubbleMetadata.getIntent()` | skipped: no bubble subsystem; the BubbleMetadata getters all return defaults | - | - |
| 4 | `Notification.BubbleMetadata.Builder.build()` | skipped: generated builder, the setters return `this` and keep nothing | - | - |
| 5 | `Notification.MessagingStyle.getUser()` | skipped: the stub constructor is `MessagingStyle(CharSequence) { }`, no user is stored | - | - |
| 6 | `Person.Builder.build()` | skipped: generated builder keeps no state (`Builder() { }`) | - | - |
| 7 | `RemoteInput.Builder.build()` | skipped: the constructor keeps no resultKey (`Builder(String) { }`) | - | - |
| 8 | `ColorSpace.get(Named)` | skipped: needs the 16 named primaries and white points; Rgb keeps neither | - | - |
| 9 | `ColorSpace.getModel()` | stub-real: returns `Model.RGB`; Rgb is the only ColorSpace this ROM builds | `{ART,DAL}frameworks/base/core/java/android/graphics/ColorSpace.java` | an app subclass of ColorSpace would also report RGB |
| 10 | `ImageDecoder.createSource(Resources,int)` | skipped: the decode pipeline is missing (Source is an empty abstract class; no ImageInfo, no header listener) | - | a BitmapFactory-backed Source is the follow-up |
| 11 | `ImageDecoder.createSource(ContentResolver,Uri)` | skipped: as 10 | - | - |
| 12 | `ImageDecoder.createSource(AssetManager,String)` | skipped: as 10 | - | - |
| 13 | `ImageDecoder.createSource(ByteBuffer)` | skipped: as 10 | - | - |
| 14 | `ImageDecoder.createSource(File)` | skipped: as 10 | - | - |
| 15 | `ImageDecoder.createSource(Callable)` | skipped: as 10 | - | - |
| 16 | `ImageDecoder.decodeBitmap(Source, OnHeaderDecodedListener)` | skipped: as 10 | - | - |
| 17 | `ImageDecoder.decodeBitmap(Source)` | skipped: as 10 | - | - |
| 18 | `ImageDecoder.decodeDrawable(Source, OnHeaderDecodedListener)` | skipped: as 10 | - | - |
| 19 | `ImageDecoder.decodeDrawable(Source)` | skipped: as 10 | - | - |
| 20 | `ImageDecoder.DecodeException.getSource()` | skipped: no Source is ever created (see 10 to 15) | - | - |
| 21 | `HardwareBuffer.create(int,int,int,int,long)` | skipped: needs gralloc buffer allocation (a real subsystem) | - | - |
| 22 | `TtsSpan.Builder.build()` | skipped: the builder constructor keeps no type (`Builder(String) { }`) and the TtsSpan constructor keeps no data | - | - |
| 23 | `CaptioningManager.getUserStyle()` | stub-real: returns the platform default preset (WHITE_ON_BLACK) as a new CaptionStyle; the caption settings are not read | `{ART,DAL}frameworks/base/core/java/android/view/accessibility/CaptioningManager.java` | the stub `hasForegroundColor()` and the other `has*()` methods still return false, as before (not in table B) |
| 24 | `TextClassification.Request.Builder.build()` | skipped: the builder constructor keeps no text or range (`Builder(CharSequence,int,int) { }`) | - | - |
| 25 | `TextClassificationManager.createTextClassificationSession(TextClassificationContext)` | skipped: needs a TextClassifier; `TextClassifier.NO_OP` is null and the results it would return are builders that return null | - | - |
| 26 | `TextClassificationManager.getTextClassifier()` | skipped: as 25 | - | - |
| 27 | `TextSelection.Request.Builder.build()` | skipped: as 24 | - | - |
| 28 | `TracingController.getInstance()` | stub-real: returns a controller that never traces (`isTracing` false, `start` no-op, `stop` returns false and writes nothing) | `{ART,DAL}frameworks/base/core/java/android/webkit/TracingController.java` | an app that waits for trace data on the executor will not get it |
| 29 | `Person.toBuilder()` | skipped: the Person stub keeps no fields, so `new Builder(this)` would have nothing to copy | - | - |
| 30 | `AppWidgetProviderInfo.loadIcon(Context,int)` | real: loads `icon` from the provider's package with `PackageManager.getDrawable`; falls back to the application icon, then the default activity icon, as A10 does | `{ART,DAL}frameworks/base/core/java/android/appwidget/AppWidgetProviderInfo.java`; `scripts/api-stubgen.impl` (new row) | density (`p1`) is not applied; the drawable is loaded at the display density |
| 31 | `ColorSpace.adapt(ColorSpace,float[],Adaptation)` | skipped: needs the chromatic adaptation matrices and the Rgb primaries | - | - |
| 32 | `ColorSpace.connect(ColorSpace,ColorSpace)` | skipped: the Connector needs the transform math and the primaries | - | - |
| 33 | `ColorSpace.connect(ColorSpace,ColorSpace,RenderIntent)` | skipped: as 32 | - | - |
| 34 | `ColorSpace.connect(ColorSpace)` | skipped: as 32 | - | - |
| 35 | `ColorSpace.connect(ColorSpace,RenderIntent)` | skipped: as 32 | - | - |
| 36 | `LocaleSpan.getLocales()` | real: `LocaleList` of the span's Locale (`getEmptyLocaleList()` when the locale is null) | `{ART,DAL}frameworks/base/core/java/android/text/style/LocaleSpan.java`; `scripts/api-stubgen.impl` (new row) | - |
| 37 | `ContentCaptureSession.newViewStructure(View)` | skipped: ViewStructure is an abstract class with 59 abstract methods and no implementation in the tree | - | - |
| 38 | `ContentCaptureSession.newVirtualViewStructure(AutofillId,long)` | skipped: as 37 | - | - |
| 39 | `TextView.getTextClassifier()` | skipped: as 25 | - | - |
| 40 | `MediaBrowserService.getCurrentBrowserInfo()` | skipped: the stub keeps no current-browser connection state | - | - |

`requireViewById`, `Condition.stateToString` and `Policy.prioritySendersToString` (examples in the task) are not in table B, so they were not touched.

## Verification (no build)

- Brace, paren and bracket balance: all 13 touched Java files in both trees are balanced.
- Duplicate members: `getEotf()`, `getOetf()` and `getModel()` are declared once each in ColorSpace; `FileChannel.open` has one 1-argument and one 3-argument declaration per tree.
- cmp across the trees: ColorSpace.java, CaptioningManager.java, TracingController.java, AppWidgetProviderInfo.java, LocaleSpan.java and all seven new stubs are identical. FileChannel.java differs only in text that was already different before this batch; the new block is identical in both.
- Read back: the Rgb section of ColorSpace.java and `FileChannel.open` (ART tree).
- No overlay copy (`overlay/jbr-compat-src`) shadows any edited file.
- All seven overlap classes were found in java8.jar's classes.dex.
- NOT done: javac 7 and dx, doclava, dex method count, boot test, corpus run (`scripts/gap-scan-apk.py` needs a built image).
- NOT done (CLAUDE.md rules 3 and 5): the `docs/04-backport-and-app-compat.md` cost entry and the `docs/BUILD-LOG.md` entry were not written, as in batches 2 and 3.

## Risks and follow-ups

1. Build first. The likeliest javac 7 failures: overload resolution of `FileChannel.open` with the generic varargs (`Set<? extends OpenOption>` plus `FileAttribute<?>...`), and the anonymous `DoubleUnaryOperator` classes in ColorSpace.Rgb.
2. Generator overwrite. `scripts/api-stubgen-classes.py` regenerates ColorSpace.java, CaptioningManager.java and TracingController.java, and it does not read `scripts/api-stubgen.impl`. A re-run would reset the Rgb constructor state, getEotf/getOetf, getModel, the CaptionStyle values and the TracingController body. Table A's ColorSpace fixes (getName and the others) have the same problem. Overlay copies would survive, as PropertyMapper and TextClassifier do (batches 2 and 3). The AppWidgetProviderInfo and LocaleSpan bodies are safe: `api-stubgen.py` reads their impl rows.
3. Shortcuts with a known limit (in code comments): FileChannel APPEND at open only; attributes and DELETE_ON_CLOSE/SYNC/DSYNC/SPARSE ignored; WRITE-only channel can read; CaptionStyle `has*()` still false; TracingController writes nothing.
4. No interface changes and no new abstract methods on existing types in this batch (the batch 2 and 3 Cursor and Principal risks do not apply here).
5. `tools/j1/overlap.py` writes `aosp-4.2.2/libcore/jbr-java8/overlap.list`. Re-running it rewrites the DAL list from the core classes and drops the lines added here unless they are regenerated.
6. Table A's ColorSpace fixes and this batch's ColorSpace edits both depend on the generator being off (see 2).

## Summary

1. A: ColorSpace.Rgb.getEotf/getOetf are real (A10 parametric curve); TransferParameters and Rgb constructors now keep their values.
2. B: FileChannel.open (both overloads) honours the Java 7 open flags; 7 compile stubs (6 new, plus DoubleUnaryOperator), overlap lines added.
3. B shortcuts: APPEND seeks once at open, attributes ignored, WRITE-only channel can read.
4. C: 5 of the 40 table B items done (ColorSpace.getModel, CaptioningManager.getUserStyle, TracingController.getInstance, AppWidgetProviderInfo.loadIcon, LocaleSpan.getLocales).
5. C: 35 skipped. ImageDecoder (11, needs a decode pipeline), builders with no stored state (7), ColorSpace named/adapt/connect (6, needs primaries), TextClassifier NO_OP chain (3), ViewStructure (2), and 6 others that need a subsystem or state.
6. D: Resources.getFont(int) already present and real; no change.
7. No interface changes; no abstract methods added to existing types.
8. Nothing compiled: javac 7 and doclava have not run; expect the first build to show any error.
9. Generator risk: ColorSpace, CaptioningManager and TracingController are regenerated by api-stubgen-classes.py; overlay copies would be safer.
10. Docs not updated (docs/04 and BUILD-LOG, CLAUDE.md rules 3 and 5). Not checked: javac 7 compile, A10 behaviour for empty font families.
