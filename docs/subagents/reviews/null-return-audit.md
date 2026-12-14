# Null-return audit: compat stubs that return null where Android 10 never does

Date: 2026-12-14. Scope: `aosp-art/` canonical framework tree (`frameworks/base` core/java, media/java, graphics/java, opengl, packages; `frameworks/opt/telephony`; `libcore/luni/src/main/java`), checked against `ref/android-10/`. Scanner: `scripts/audit-null-returns.py` (writes JSON only, changes no source). Nothing was built, no docker/adb was run, and git was not touched: all edits are uncommitted working-tree changes.

## Counts

- Scanner hits: **1584** methods whose body is only `return null;` (or a short body whose only return is `return null;`). 62 are not public/protected API and were skipped; `camera2` (102 files) is excluded by rule.
- Public API hits: **1522**, classified against the reference:
  - **real: 209** (A10 has `@NonNull`, javadoc `@return` says non-null, or every A10 return expression is non-null)
  - **not-real: 332** (A10 has `@Nullable` or `@return` says null is possible): keep null
  - **unsure: 981** (435 non-literal A10 return with no annotation or doc; 201 A10 has a null path with no annotation or doc; 311 method missing from the reference; 34 file missing from the reference): not changed
- Fixed: **54** real hits in 30 files. Of the top 60 ranked real hits, 20 had a verifiably safe non-null value and were fixed; the other 40 need real bodies (table B). 34 further safe fixes come from lower ranks.

## Method

1. Scanner finds the stub, then looks up the same class and method in `ref/android-10` (suffix match on the path after `/java/`). Evidence: `@NonNull`/`@Nullable` on the method, the `@return` text of the javadoc, and the return expressions of the A10 body.
2. Fix value per evidence: `""` for String/CharSequence, `new android.os.Bundle()` for Bundle, `android.net.Uri.EMPTY` for Uri, `new android.content.Intent()`, `new java.util.HashSet<String>()`, and a few non-null no-op objects (`new android.graphics.Region()`, `new android.util.Size(0, 0)`, `new android.content.ClipDescription("", new String[0])`). Literals where the A10 body has one (`"UNKNOWN"`). `(T) this` for the generic `TextClassifierEvent.Builder` setters, which return `self()` in A10.
3. Each edit was applied to `aosp-art` and `aosp-4.2.2` at the same relative path. The 30 files are byte-identical across the two trees afterwards. No file is overlay-backed (`overlay/jbr-compat-src`), so no overlay copy needed the same edit.
4. The 7 generated stubs (inside `// jbr-stubgen` blocks) also got a line in `scripts/api-stubgen.impl`, so a generator re-run keeps the fix. Impl table: 322 -> 329 lines.
5. Verification: each edited method was re-parsed (exactly one match, body now `return <value>;`), brace balance checked per file, and the trees compared with a byte comparison.

## Table A: fixed (54)

Rows are in rank order (score: return type, package, name, A10 evidence). Ref paths are under `ref/android-10/`.

| # | class.method(params) | what Android 10 returns (reference) | fix applied (return value) | files |
|---|---|---|---|---|
| 1 | `MediaDrm.KeyRequest.getDefaultUrl()` -> `String` | A10 @NonNull, `frameworks/base/media/java/android/media/MediaDrm.java:1022` | `return "";` | `frameworks/base/core/java/android/media/MediaDrm.java` |
| 2 | `MediaDrm.MediaDrmStateException.getDiagnosticInfo()` -> `String` | A10 @NonNull, `frameworks/base/media/java/android/media/MediaDrm.java:292` | `return "";` | `frameworks/base/core/java/android/media/MediaDrm.java` |
| 3 | `MediaDrm.ProvisionRequest.getDefaultUrl()` -> `String` | A10 @NonNull, `frameworks/base/media/java/android/media/MediaDrm.java:1022` | `return "";` | `frameworks/base/core/java/android/media/MediaDrm.java` |
| 4 | `ColorSpace.getName()` -> `String` | A10 @NonNull, `frameworks/base/graphics/java/android/graphics/ColorSpace.java:925` | `return "";` | `frameworks/base/core/java/android/graphics/ColorSpace.java` |
| 5 | `ImageDecoder.ImageInfo.getMimeType()` -> `String` | A10 @NonNull, `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:586` | `return "";` | `frameworks/base/core/java/android/graphics/ImageDecoder.java` |
| 6 | `TextSelection.Request.getText()` -> `CharSequence` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextSelection.java:239` | `return "";` | `frameworks/base/core/java/android/view/textclassifier/TextSelection.java` |
| 7 | `InputContentInfo.getContentUri()` -> `android.net.Uri` | A10 @NonNull, `frameworks/base/core/java/android/view/inputmethod/InputContentInfo.java:163` | `return android.net.Uri.EMPTY;` | `frameworks/base/core/java/android/view/inputmethod/InputContentInfo.java` |
| 8 | `MediaCodecInfo.getCanonicalName()` -> `String` | A10 @NonNull, `frameworks/base/media/java/android/media/MediaCodecInfo.java:117` | `return "";` | `frameworks/base/media/java/android/media/MediaCodecInfo.java` + `scripts/api-stubgen.impl` |
| 9 | `RoleManager.createRequestRoleIntent(String)` -> `android.content.Intent` | A10 @NonNull, `frameworks/base/core/java/android/app/role/RoleManager.java:201` | `return new android.content.Intent();` | `frameworks/base/core/java/android/app/role/RoleManager.java` |
| 10 | `InputContentInfo.getDescription()` -> `android.content.ClipDescription` | A10 @NonNull, `frameworks/base/core/java/android/view/inputmethod/InputContentInfo.java:178` | `return new android.content.ClipDescription("", new String[0]);` | `frameworks/base/core/java/android/view/inputmethod/InputContentInfo.java` |
| 11 | `TextClassification.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextClassification.java:273` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/TextClassification.java` |
| 12 | `TextClassification.Request.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextClassification.java:273` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/TextClassification.java` |
| 13 | `TextLinks.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextLinks.java:133` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/TextLinks.java` |
| 14 | `TextSelection.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextSelection.java:120` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/TextSelection.java` |
| 15 | `TextSelection.Request.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextSelection.java:120` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/TextSelection.java` |
| 16 | `BasicPermission.getActions()` -> `String` | A10 body never returns null: "", `libcore/ojluni/src/main/java/java/security/BasicPermission.java:44` | `return "";` | `libcore/luni/src/main/java/java/security/BasicPermission.java` |
| 17 | `ImageDecoder.ImageInfo.getSize()` -> `android.util.Size` | A10 @NonNull, `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:578` | `return new android.util.Size(0, 0);` | `frameworks/base/core/java/android/graphics/ImageDecoder.java` |
| 18 | `AccessibilityNodeInfo.TouchDelegateInfo.getRegionAt(int)` -> `android.graphics.Region` | A10 @NonNull, `frameworks/base/core/java/android/view/accessibility/AccessibilityNodeInfo.java:5093` | `return new android.graphics.Region();` | `frameworks/base/core/java/android/view/accessibility/AccessibilityNodeInfo.java` |
| 19 | `WebView.getSafeBrowsingPrivacyPolicyUrl()` -> `android.net.Uri` | A10 @NonNull, `frameworks/base/core/java/android/webkit/WebView.java:1511` | `return android.net.Uri.EMPTY;` | `frameworks/base/core/java/android/webkit/WebView.java` + `scripts/api-stubgen.impl` |
| 20 | `AccessibilityServiceInfo.capabilityToString(int)` -> `String` | A10 body never returns null: "CAPABILITY_CAN_CONTROL_MAGNIFICATION"; "CAPABILITY_CAN_PERFORM_GESTURES"; "CAPABILITY_CAN_REQUEST_ENHANCED_WEB_ACCESSIBILITY", `frameworks/base/core/java/android/accessibilityservice/AccessibilityServiceInfo.java:1119` | `return "UNKNOWN";` | `frameworks/base/core/java/android/accessibilityservice/AccessibilityServiceInfo.java` + `scripts/api-stubgen.impl` |
| 21 | `TextSelection.getEntity(int)` -> `String` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextSelection.java:92` | `return "";` | `frameworks/base/core/java/android/view/textclassifier/TextSelection.java` |
| 22 | `MediaCas.PluginDescriptor.getName()` -> `String` | A10 @NonNull, `frameworks/base/media/java/android/media/MediaCas.java:218` | `return "";` | `frameworks/base/core/java/android/media/MediaCas.java` |
| 23 | `MediaCasStateException.getDiagnosticInfo()` -> `String` | A10 @NonNull, `frameworks/base/media/java/android/media/MediaCasStateException.java:105` | `return "";` | `frameworks/base/core/java/android/media/MediaCasStateException.java` |
| 24 | `MediaSession2.getId()` -> `String` | A10 @NonNull, `frameworks/base/media/apex/java/android/media/MediaSession2.java:158` | `return "";` | `frameworks/base/core/java/android/media/MediaSession2.java` |
| 25 | `MediaSession2.ControllerInfo.getPackageName()` -> `String` | A10 @NonNull, `frameworks/base/media/apex/java/android/media/MediaSession2.java:677` | `return "";` | `frameworks/base/core/java/android/media/MediaSession2.java` |
| 26 | `Session2Token.getPackageName()` -> `String` | A10 @NonNull, `frameworks/base/media/apex/java/android/media/Session2Token.java:205` | `return "";` | `frameworks/base/core/java/android/media/Session2Token.java` |
| 27 | `TextLanguage.Request.getText()` -> `CharSequence` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextLanguage.java:243` | `return "";` | `frameworks/base/core/java/android/view/textclassifier/TextLanguage.java` |
| 28 | `VoiceInteractor.Prompt.getVisualPrompt()` -> `CharSequence` | A10 @NonNull, `frameworks/base/core/java/android/app/VoiceInteractor.java:846` | `return "";` | `frameworks/base/core/java/android/app/VoiceInteractor.java` |
| 29 | `VoiceInteractor.Prompt.getVoicePromptAt(int)` -> `CharSequence` | A10 @NonNull, `frameworks/base/core/java/android/app/VoiceInteractor.java:831` | `return "";` | `frameworks/base/core/java/android/app/VoiceInteractor.java` |
| 30 | `IpSecAlgorithm.getName()` -> `String` | A10 @NonNull, `frameworks/base/core/java/android/net/IpSecAlgorithm.java:166` | `return "";` | `frameworks/base/core/java/android/net/IpSecAlgorithm.java` |
| 31 | `Build.Partition.getFingerprint()` -> `String` | A10 @NonNull, `frameworks/base/core/java/android/os/Build.java:1151` | `return "";` | `frameworks/base/core/java/android/os/Build.java` |
| 32 | `Build.Partition.getName()` -> `String` | A10 @NonNull, `frameworks/base/core/java/android/os/Build.java:1145` | `return "";` | `frameworks/base/core/java/android/os/Build.java` |
| 33 | `DataRemovalRequest.getPackageName()` -> `String` | A10 @NonNull, `frameworks/base/core/java/android/view/contentcapture/DataRemovalRequest.java:88` | `return "";` | `frameworks/base/core/java/android/view/contentcapture/DataRemovalRequest.java` |
| 34 | `TextLinks.Request.getText()` -> `CharSequence` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextLinks.java:115` | `return "";` | `frameworks/base/core/java/android/view/textclassifier/TextLinks.java` |
| 35 | `MediaPlayer.getDrmPropertyString(String)` -> `String` | A10 @NonNull, `frameworks/base/media/java/android/media/MediaPlayer.java:4965` | `return "";` | `frameworks/base/media/java/android/media/MediaPlayer.java` + `scripts/api-stubgen.impl` |
| 36 | `MediaSession2.ControllerInfo.getConnectionHints()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/media/apex/java/android/media/MediaSession2.java:692` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/media/MediaSession2.java` |
| 37 | `Session2Token.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/media/apex/java/android/media/Session2Token.java:231` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/media/Session2Token.java` |
| 38 | `Connection.stateToString(int)` -> `String` | A10 body never returns null: "ACTIVE"; "DIALING"; "DISCONNECTED", `frameworks/base/telecomm/java/android/telecom/Connection.java:2066` | `return "UNKNOWN";` | `frameworks/base/core/java/android/telecom/Connection.java` |
| 39 | `ConversationActions.Message.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/ConversationActions.java:222` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/ConversationActions.java` |
| 40 | `ConversationActions.Request.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/ConversationActions.java:222` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/ConversationActions.java` |
| 41 | `TextLanguage.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextLanguage.java:121` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/TextLanguage.java` |
| 42 | `TextLanguage.Request.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextLanguage.java:121` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/TextLanguage.java` |
| 43 | `DevicePolicyManager.getEndUserSessionMessage(ComponentName)` -> `CharSequence` | A10 @NonNull, `frameworks/base/core/java/android/app/admin/DevicePolicyManager.java:10319` | `return "";` | `frameworks/base/core/java/android/app/admin/DevicePolicyManager.java` + `scripts/api-stubgen.impl` |
| 44 | `DevicePolicyManager.getShortSupportMessage(ComponentName)` -> `CharSequence` | A10 @NonNull, `frameworks/base/core/java/android/app/admin/DevicePolicyManager.java:9016` | `return "";` | `frameworks/base/core/java/android/app/admin/DevicePolicyManager.java` + `scripts/api-stubgen.impl` |
| 45 | `DevicePolicyManager.getStartUserSessionMessage(ComponentName)` -> `CharSequence` | A10 @NonNull, `frameworks/base/core/java/android/app/admin/DevicePolicyManager.java:10304` | `return "";` | `frameworks/base/core/java/android/app/admin/DevicePolicyManager.java` + `scripts/api-stubgen.impl` |
| 46 | `TextClassifierEvent.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextClassifierEvent.java:358` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/TextClassifierEvent.java` |
| 47 | `TextLinks.Request.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextLinks.java:133` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/TextLinks.java` |
| 48 | `TextLinks.TextLink.getExtras()` -> `android.os.Bundle` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextLinks.java:133` | `return new android.os.Bundle();` | `frameworks/base/core/java/android/view/textclassifier/TextLinks.java` |
| 49 | `AccessibilityService.MagnificationController.getMagnificationRegion()` -> `android.graphics.Region` | A10 @NonNull, `frameworks/base/core/java/android/accessibilityservice/AccessibilityService.java:1074` | `return new android.graphics.Region();` | `frameworks/base/core/java/android/accessibilityservice/AccessibilityService.java` |
| 50 | `ColorSpace.Connector.getRenderIntent()` -> `android.graphics.ColorSpace.RenderIntent` | A10 javadoc: never null / empty if none, `frameworks/base/graphics/java/android/graphics/ColorSpace.java:3735` | `return android.graphics.ColorSpace.RenderIntent.PERCEPTUAL;` | `frameworks/base/core/java/android/graphics/ColorSpace.java` |
| 51 | `TextToSpeechService.onGetFeaturesForLanguage(String,String,String)` -> `Set<String>` | A10 body never returns null: new HashSet<String>(), `frameworks/base/core/java/android/speech/tts/TextToSpeechService.java:248` | `return new java.util.HashSet<String>();` | `frameworks/base/core/java/android/speech/tts/TextToSpeechService.java` |
| 52 | `TextClassifierEvent.Builder.setEventIndex(int)` -> `T` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextClassifierEvent.java:567` | `return (T) this;` | `frameworks/base/core/java/android/view/textclassifier/TextClassifierEvent.java` |
| 53 | `TextClassifierEvent.Builder.setExtras(Bundle)` -> `T` | A10 @NonNull, `frameworks/base/core/java/android/view/textclassifier/TextClassifierEvent.java:641` | `return (T) this;` | `frameworks/base/core/java/android/view/textclassifier/TextClassifierEvent.java` |
| 54 | `Condition.newId(Context)` -> `android.net.Uri.Builder` | A10 body never returns null: new Uri.Builder()
                .scheme(Condition.SCHEME)
                .authority(context.getPackageName()), `frameworks/base/core/java/android/service/notification/Condition.java:220` | `return new android.net.Uri.Builder();` | `frameworks/base/core/java/android/service/notification/Condition.java` |

## Table B: top-60 ranked real hits NOT fixed (40), with reason

Each needs a real body (constructor arguments, a real service, or a copy of the A10 logic), not a no-op value. Not applied in this pass.

| method | A10 evidence | reference | reason |
|---|---|---|---|
| `MediaDrm.getProvisionRequest()` | A10 @NonNull | `frameworks/base/media/java/android/media/MediaDrm.java:1192` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `PrecomputedText.create(CharSequence,Params)` | A10 @NonNull | `frameworks/base/core/java/android/text/PrecomputedText.java:364` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `Notification.BubbleMetadata.getIntent()` | A10 @NonNull | `frameworks/base/core/java/android/app/Notification.java:8598` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `Notification.BubbleMetadata.Builder.build()` | A10 @NonNull | `frameworks/base/core/java/android/app/Notification.java:1759` | builder `build()`: needs real constructor arguments (no no-op value) |
| `Notification.MessagingStyle.getUser()` | A10 @NonNull | `frameworks/base/core/java/android/app/Notification.java:7024` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `Person.Builder.build()` | A10 @NonNull | `frameworks/base/core/java/android/app/Person.java:276` | builder `build()`: needs real constructor arguments (no no-op value) |
| `RemoteInput.Builder.build()` | A10 @NonNull | `frameworks/base/core/java/android/app/RemoteInput.java:362` | builder `build()`: needs real constructor arguments (no no-op value) |
| `ColorSpace.get(Named)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ColorSpace.java:1403` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ColorSpace.getModel()` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ColorSpace.java:950` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.createSource(Resources,int)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:887` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.createSource(ContentResolver,Uri)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:910` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.createSource(AssetManager,String)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:932` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.createSource(ByteBuffer)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:994` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.createSource(File)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:1034` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.createSource(Callable)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:1055` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.decodeBitmap(Source,OnHeaderDecodedListener)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:1834` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.decodeBitmap(Source)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:1944` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.decodeDrawable(Source,OnHeaderDecodedListener)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:1730` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.decodeDrawable(Source)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:1815` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ImageDecoder.DecodeException.getSource()` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ImageDecoder.java:727` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `HardwareBuffer.create(int,int,int,int,long)` | A10 @NonNull | `frameworks/base/core/java/android/hardware/HardwareBuffer.java:160` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `TtsSpan.Builder.build()` | A10 body never returns null: new TtsSpan(mType, mArgs) | `frameworks/base/core/java/android/text/style/TtsSpan.java:543` | builder `build()`: needs real constructor arguments (no no-op value) |
| `CaptioningManager.getUserStyle()` | A10 @NonNull | `frameworks/base/core/java/android/view/accessibility/CaptioningManager.java:130` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `TextClassification.Request.Builder.build()` | A10 @NonNull | `frameworks/base/core/java/android/view/textclassifier/TextClassification.java:518` | builder `build()`: needs real constructor arguments (no no-op value) |
| `TextClassificationManager.createTextClassificationSession(TextClassificationContext)` | A10 @NonNull | `frameworks/base/core/java/android/view/textclassifier/TextClassificationManager.java:162` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `TextClassificationManager.getTextClassifier()` | A10 @NonNull | `frameworks/base/core/java/android/view/textclassifier/TextClassificationManager.java:91` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `TextSelection.Request.Builder.build()` | A10 @NonNull | `frameworks/base/core/java/android/view/textclassifier/TextSelection.java:197` | builder `build()`: needs real constructor arguments (no no-op value) |
| `TracingController.getInstance()` | A10 @NonNull | `frameworks/base/core/java/android/webkit/TracingController.java:62` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `Person.toBuilder()` | A10 body never returns null: new Builder(this) | `frameworks/base/core/java/android/app/Person.java:61` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `AppWidgetProviderInfo.loadIcon(Context,int)` | A10 @NonNull | `frameworks/base/core/java/android/appwidget/AppWidgetProviderInfo.java:335` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ColorSpace.adapt(ColorSpace,float[],Adaptation)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ColorSpace.java:1301` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ColorSpace.connect(ColorSpace,ColorSpace)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ColorSpace.java:1194` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ColorSpace.connect(ColorSpace,ColorSpace,RenderIntent)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ColorSpace.java:1219` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ColorSpace.connect(ColorSpace)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ColorSpace.java:1250` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ColorSpace.connect(ColorSpace,RenderIntent)` | A10 @NonNull | `frameworks/base/graphics/java/android/graphics/ColorSpace.java:1272` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `LocaleSpan.getLocales()` | A10 @NonNull | `frameworks/base/core/java/android/text/style/LocaleSpan.java:112` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ContentCaptureSession.newViewStructure(View)` | A10 @NonNull | `frameworks/base/core/java/android/view/contentcapture/ContentCaptureSession.java:478` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `ContentCaptureSession.newVirtualViewStructure(AutofillId,long)` | A10 @NonNull | `frameworks/base/core/java/android/view/contentcapture/ContentCaptureSession.java:511` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `TextView.getTextClassifier()` | A10 @NonNull | `frameworks/base/core/java/android/widget/TextView.java:12371` | object return: no verifiably safe no-op value in this tree (needs real body) |
| `MediaBrowserService.getCurrentBrowserInfo()` | A10 body never returns null: new RemoteUserInfo(mCurConnection.pkg, mCurConnection.pid, mCurConnection.uid) | `frameworks/base/media/java/android/service/media/MediaBrowserService.java:540` | object return: no verifiably safe no-op value in this tree (needs real body) |

## Caveats

- **Classifier bug found and fixed during the run:** the first pass treated `View.onCreateInputConnection` as real because "non-null" appeared in the description. The doc check now reads only `@return`. The first run gave real=209 and not-real=368; the corrected run gives 209 / 332 / 981.
- Corpus usage (dex scan of 375 APKs) matches class descriptors and method names as plain tokens, so common names match many apps. It only breaks ties in the ranking and is not evidence of a call.
- Nothing was compiled (no build was requested). The `(T) this` casts are unchecked and compile with a warning under javac 7 only if the generic bound allows it; check on the next framework build.
- Stubs not in the table are unchanged, including the 332 not-real and 981 unsure hits. The 981 unsure need a per-class review before any change.
- Added file: `scripts/audit-null-returns.py`. Changed: 30 framework files in both trees, `scripts/api-stubgen.impl`.

## Summary

1. Scanner found 1584 stub hits; 1522 are public API (62 non-public skipped, camera2 excluded by rule).
2. Reference check: 209 real, 332 not-real (A10 documents null), 981 unsure.
3. Fixed 54 real hits in 30 files (`aosp-art` and `aosp-4.2.2`, byte-identical afterwards).
4. Top 60 ranked real hits: 20 fixed; 40 need real bodies (table B).
5. Value types: `""` and `"UNKNOWN"` for strings, `new Bundle()` for extras, `Uri.EMPTY`, `new Intent()`, empty HashSet, `new Region()`, `new Size(0,0)`, `(T) this` for builders.
6. Generated stubs (7) also updated in `scripts/api-stubgen.impl` so a generator run keeps the fixes.
7. Verified by re-parse, brace balance and byte comparison; not compiled (no build run).
8. A first-pass doc-check bug (description text read as a return promise) was found and fixed; the classification above is from the corrected run.
9. Corpus usage is only a tie-breaker (token match), not evidence of calls.
10. Not committed: `scripts/audit-null-returns.py` is new; the framework edits are uncommitted. Commit and `scripts/export-patches` are left to the user.
