# API gap batch 3: implementation result

Source list: `docs/subagents/reviews/api-gaps-corpus.txt` (CLASS and MEMBER lines merged and sorted by app count, highest first, as the task asks; a class and a member with the same count keep their file order). Exclusions applied: camera2, java.lang.invoke, java.nio.channels (async, socket options, SocketChannel), ICU-engine items.

Nothing was built, no docker/adb was run, git was not touched (no commit, no `scripts/export-patches`). Syntax was checked by inspection and a brace/paren balance script only; javac 7 has NOT run.

Path legend:
- `{OV}` = `/Volumes/Android-Source/overlay/jbr-compat-src/` (hand-written compat source; copied byte-identically to `{ART}frameworks/base/core/java/...` and `{DAL}frameworks/base/core/java/...`; `cmp` verified)
- `{ART}` = `/Volumes/Android-Source/aosp-art/` (ART track, canonical)
- `{DAL}` = `/Volumes/Android-Source/aosp-4.2.2/` (Dalvik track, git jbr-dev)
- Framework files that are byte-identical in both trees were edited in `{ART}` and copied to `{DAL}` (`cmp` verified). The libcore files `java/util/Locale.java`, `javax/net/ssl/SSLParameters.java`, `java/security/cert/CertPathValidator.java`, `java/security/cert/CertPathValidatorException.java` and `java/security/Identity.java` differ between the trees, so each tree was edited separately with the same logic.

Status legend: **real** = behaviour as on the platform, within the limits noted; **stub** = API-shaped, unsupported behaviour is a no-op, null, empty or a failure callback; **skipped** = not done, reason given.

## Top 40 (by app count), then extras

| # | item (apps) | status | files | risk |
|---|---|---|---|---|
| 1 | `android.view.PointerIcon.create(Bitmap, float, float)` (167) | real | `{ART,DAL}frameworks/base/core/java/android/view/PointerIcon.java` | low; delegates to the existing `createCustomIcon` |
| 2 | `android.telephony.mbms.ServiceInfo` (113) | real (Parcelable value type) | `{OV}android/telephony/mbms/ServiceInfo.java` (new), `{ART,DAL}frameworks/base/core/java/android/telephony/mbms/ServiceInfo.java`, compat list | no MBMS middleware, so the platform never delivers one; the parcel layout is new (both ends are this image) |
| 3 | `LocationManager.unregisterGnssMeasurementsCallback(GnssMeasurementsEvent.Callback)` (80) | stub (no-op) | `{ART,DAL}frameworks/base/location/java/android/location/LocationManager.java` | `@hide` javadoc on the member, because `GnssMeasurementsEvent` is `@hide`. Extra: `registerGnssMeasurementsCallback` (same type) returns false, so nothing can be registered and the unregister no-op is consistent |
| 4 | `RemoteControlClient.MetadataEditor.addEditableKey(int)` (66) | stub-real (key recorded in a set, nothing delivered) | `{ART,DAL}frameworks/base/media/java/android/media/RemoteControlClient.java` | the set is never read: no user-rating update is sent for the key |
| 5 | `android.view.inspector.PropertyMapper.mapIntEnum` (44) | stub (abstract interface method) | `{OV}android/view/inspector/PropertyMapper.java` (overlay replaces the generated stub in both trees; the generated `mapX` methods and `PropertyConflictException` kept) | no implementor exists in the tree; an app that implements the interface must implement the method (Java 7 interface) |
| 6 | `PropertyMapper.mapIntFlag` (44) | stub | same as 5 | same as 5 |
| 7 | `android.graphics.ColorSpace.Rgb.getEotf` (43) | **skipped** | - | returns `java.util.function.DoubleUnaryOperator`. There is no compile stub in libcore (`DoubleUnaryOperator` is absent; it exists only in `java8.jar` at run time), and `ColorSpace.java` is generated. Needs the stub first |
| 8 | `android.graphics.ColorSpace.Rgb.getOetf` (43) | **skipped** | - | same as 7 |
| 9 | `android.database.Cursor.getNotificationUris()` (42) | real | `{ART,DAL}frameworks/base/core/java/android/database/Cursor.java` (abstract), `AbstractCursor.java` (real), `CursorWrapper.java` (delegate), `frameworks/base/test-runner/src/android/test/mock/MockCursor.java` (throws, like its neighbours), `packages/apps/Mms/src/com/android/mms/SuggestionsProvider.java` (SuggestionsCursor, delegate) | interface change: all four direct implementors in the tree updated (sweep). An app class that implements `Cursor` directly, without extending a framework cursor, gets AbstractMethodError if it is called |
| 10 | `android.database.Cursor.setNotificationUris(ContentResolver, List<Uri>)` (42) | real | same set as 9 | same as 9. AbstractCursor observes every URI with its one self observer; `getNotificationUri()` reports the first |
| 11 | `java.nio.channels.FileChannel.open(Path, OpenOption...)` (32) | **skipped** | - | `OpenOption` and `StandardOpenOption` are not in libcore (`java/nio/file` has only FileSystem, FileSystems and Path). Adding them would be a new compile stub, which the rule does not allow here |
| 12 | `android.content.res.Resources.getFont(int)` (25) | already present, no change | `{ART,DAL}frameworks/base/core/java/android/content/res/Resources.java:1481` | the corpus entry is stale. The existing body loads the font file through `Typeface.createFromFile` |
| 13 | `javax.net.ssl.SNIHostName` (14) | real | `{ART,DAL}libcore/luni/src/main/java/javax/net/ssl/SNIHostName.java` (new) | host name stored in IDN ASCII (`IDN.toASCII`), name type 0. Only the String constructor, as on the platform |
| 14 | `java.util.Locale.LanguageRange` (11) | real (nested class) | `{ART,DAL}libcore/luni/src/main/java/java/util/Locale.java` (appended to the class) | `parse()` checks the q-value syntax only; it does not validate the range letters |
| 15 | `java.util.Locale.lookup(List<LanguageRange>, Collection<String>)` (11) | real | same as 14 | RFC 4647 lookup with truncation at '-', case-insensitive, `*` skipped. `Locale.filter` is not added |
| 16 | `android.app.Notification.Builder.setActions(Action...)` (10) | real | `{ART,DAL}frameworks/base/core/java/android/app/Notification.java` | `@hide` javadoc on the member, because `Notification.Action` is a hidden type (same as the existing `addAction`). Clears then adds the non-null actions |
| 17 | `javax.net.ssl.SNIMatcher` (7) | real (abstract class, type check) | `{ART,DAL}libcore/luni/src/main/java/javax/net/ssl/SNIMatcher.java` (new) | the handshake does not apply matchers |
| 18 | `java.security.Principal.implies(Subject)` (5) | real in `X500Principal` and `Identity`; abstract in the interface | `{ART,DAL}libcore/luni/src/main/java/java/security/Principal.java`, `javax/security/auth/x500/X500Principal.java`, `java/security/Identity.java` | Java 7 has no default methods, so the method is abstract. An app class that implements `Principal` itself gets AbstractMethodError if `implies` is called on it. In-tree implementors: X500Principal (updated) and Identity (updated; its abstract subclasses Signer and IdentityScope need nothing) |
| 19 | `java.security.cert.CertPathValidator.getRevocationChecker()` (5) | stub: throws `UnsupportedOperationException` | `{ART,DAL}libcore/luni/src/main/java/java/security/cert/CertPathValidator.java` | fails closed on purpose: an app that asked for revocation gets an exception, not a checker that skips revocation |
| 20 | `javax.net.ssl.SSLParameters.setServerNames(List)` (5) | stub-real (stored; not sent in ClientHello) | `{ART,DAL}libcore/luni/src/main/java/javax/net/ssl/SSLParameters.java` | extras in the same edit: `getServerNames`, `getSNIMatchers`, `setSNIMatchers` (1 app each) |
| 21 | `android.telephony.SmsManager.sendMultimediaMessage(...)` (4) | stub: the sent intent gets generic failure (1) | `{ART,DAL}frameworks/opt/telephony/src/java/android/telephony/SmsManager.java` (imports Context, Uri, Bundle added) | MMS is never sent; the app gets a failure callback |
| 22 | `android.app.slice.Slice` (3) | stub (API shape; uri, spec and hints kept, sub-items dropped) | `{OV}android/app/slice/Slice.java` (new), `{ART,DAL}frameworks/base/core/java/android/app/slice/Slice.java` | not Parcelable (the platform is); `getItems()` is empty |
| 23 | `android.app.slice.Slice.Builder` (3) | stub (nested in Slice) | same as 22 | `addText`, `addIcon`, `addInt`, `addSubSlice` are no-ops |
| 24 | `android.app.slice.SliceItem` (3) | stub (no instances; getters empty) | `{OV}android/app/slice/SliceItem.java` (new) | none |
| 25 | `android.app.slice.SliceSpec` (3) | real (Parcelable value type; `canRender`, `equals`) | `{OV}android/app/slice/SliceSpec.java` (new) | none |
| 26 | `android.media.audiofx.LoudnessEnhancer` (3) | real shape: AudioEffect subclass with its own effect UUID | `{OV}android/media/audiofx/LoudnessEnhancer.java` (new) | AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER is a null placeholder in the ART tree (left alone; the class uses its own constant). Whether the constructor succeeds depends on the effect library, which I did not check on a device; without it the AudioEffect constructor throws, as on a device that lacks the effect |
| 27 | `android.bluetooth.BluetoothManager.openGattServer(Context, BluetoothGattServerCallback)` (3) | stub: returns null | `{OV}android/bluetooth/BluetoothManager.java` (overlay edited, copied to both trees) | an app that does not null-check gets an NPE; documented in the class (no GATT server on this platform) |
| 28 | `android.telephony.SmsManager.downloadMultimediaMessage(...)` (3) | stub: the downloaded intent gets generic failure | `SmsManager.java` (both trees) | as 21 |
| 29 | `android.telephony.SmsManager.getDefaultSmsSubscriptionId()` (3) | stub-real: returns 0 | `SmsManager.java` (both trees) | one modem only; multi-SIM is not supported |
| 30 | `android.content.ServiceConnection.onNullBinding(ComponentName)` (3) | **skipped** | - | ServiceConnection is an interface with 66 implementing or anonymous-implementing files in the tree (framework and packages). Adding an abstract method means touching all 66 without a build. Apps that override it load fine; an app that calls it on a ServiceConnection-typed reference gets NoSuchMethodError |
| 31 | `android.service.autofill.AutofillService` (2) | stub (abstract; `onBind` returns null) | `{OV}android/service/autofill/AutofillService.java` (new) | never bound on this ROM |
| 32 | `android.service.autofill.Dataset.Builder` (2) | stub (outer `Dataset` also added: the builder cannot exist without it, and it is not in the corpus list) | `{OV}android/service/autofill/Dataset.java` (new) | setters ignored |
| 33 | `android.service.autofill.FillCallback` (2) | stub (no-op) | `{OV}android/service/autofill/FillCallback.java` (new) | never called |
| 34 | `android.service.autofill.FillContext` (2) | real value holder | `{OV}android/service/autofill/FillContext.java` (new) | none |
| 35 | `android.service.autofill.FillRequest` (2) | real value holder (constants too) | `{OV}android/service/autofill/FillRequest.java` (new) | none |
| 36 | `android.service.autofill.FillResponse.Builder` (2) | stub (outer `FillResponse` also added) | `{OV}android/service/autofill/FillResponse.java` (new) | setters ignored |
| 37 | `android.service.autofill.SaveCallback` (2) | stub (no-op) | `{OV}android/service/autofill/SaveCallback.java` (new) | never called |
| 38 | `android.service.autofill.SaveInfo.Builder` (2) | stub (outer `SaveInfo` also added; keeps type and flags) | `{OV}android/service/autofill/SaveInfo.java` (new) | none |
| 39 | `android.service.autofill.SaveRequest` (2) | real value holder | `{OV}android/service/autofill/SaveRequest.java` (new) | none |
| 40 | `java.security.cert.CertPathValidatorException.BasicReason` (2) | real (enum; `Reason` marker interface added) | `{ART,DAL}libcore/luni/src/main/java/java/security/cert/CertPathValidatorException.java` | `CertPathValidatorException.getReason()` (1 app, outside the top 40) is not done |

Rank 41 is `android.icu.text.Transliterator` (2 apps): an ICU engine item, excluded by the task. Nothing else from the list was touched.

## Compat list and doclava

- `{ART,DAL}frameworks/base/jbr-compat-classes.list`: 20 lines added (sorted, verified; both trees identical). Entries: `android/app/slice/{Slice,Slice$*,SliceItem,SliceSpec,SliceSpec$*}.class`, `android/media/audiofx/LoudnessEnhancer.class`, `android/service/autofill/{AutofillService,Dataset,Dataset$*,FillCallback,FillContext,FillRequest,FillResponse,FillResponse$*,SaveCallback,SaveInfo,SaveInfo$*,SaveRequest}.class`, `android/telephony/mbms/{ServiceInfo,ServiceInfo$*}.class`. `PropertyMapper` was already listed.
- doclava (error 110/111): every new class is `@hide`, so its members are not public API. Public members of public classes use only public types, except: `LocationManager` register/unregister and `Notification.Builder.setActions` (their `@hide` javadoc is in place).

## Verification done (no build)

- Brace/paren balance on all 70 touched Java files in both trees (script over comment- and string-stripped text): all balanced.
- Each added member is declared exactly once per file (grep counts, both trees).
- Framework files that were SAME before the edit: copied from ART to DAL and `cmp`-verified. Overlay copies `cmp`-verified in both trees. libcore new files `cmp`-verified.
- Direct `Cursor` / `CrossProcessCursor` implementors (sweep): CursorWrapper, MockCursor, AbstractCursor (abstract), Mms SuggestionsCursor. All updated. Other matches were LoaderCallbacks<Cursor>, which do not implement Cursor.
- `Principal` implementors: X500Principal, Identity (abstract, and its abstract subclasses). Updated.
- `PropertyMapper` implementors: none.
- Helpers checked present in both trees: `Parcel.writeSerializable/readSerializable`, `String.getBytes(Charset)`, `IDN.toASCII`, `AudioEffect(UUID,UUID,int,int)` / `checkStatus` / `getParameter(int,int[])`, `Subject.getPrincipals`, `IntFunction`, `android.graphics.drawable.Icon`, `CancellationSignal`, `PKIXRevocationChecker`, `Locale.ENGLISH`.
- NOT done: javac 7 / dx compile, framework dex method count, doclava, boot test, corpus run (`scripts/gap-scan-apk.py` resolves against the last built image, so it cannot confirm these items until a build).

## Risks and follow-ups for the orchestrator

1. **Build first.** Compile `frameworks/base` and `libcore` (javac 7) and run the doclava API check. Most likely failures, in order: the two Locale and SSLParameters edits (each tree edited by hand), LoudnessEnhancer (AudioEffect internals), Slice and autofill stubs (many new types, imports checked by reading only).
2. **Generator overwrite.** `scripts/api-stubgen-classes.py` rewrites `jbr-compat-classes.list` from its own list, so the 20 lines above are lost on a re-run. Re-append them after any generator run. The overlay copies survive (overlay wins), including the PropertyMapper overlay.
3. **Cursor and Principal are interface changes.** App classes that implement `Cursor` or `Principal` directly (not through a framework base class) get AbstractMethodError only if the new method is called on them. The ROM itself is covered.
4. **CLAUDE.md rule 3** needs a `docs/04-backport-and-app-compat.md` entry with the RAM/size/boot cost, and `docs/BUILD-LOG.md` needs an entry after the build. Neither was written here (outside the output file). Cost estimate: about 30 small framework and libcore classes, a few KB of dex, zero RAM at boot (classes load on demand). Not measured.
5. **`{ART}libcore/luni/src/main.4.2.2/`** (a stale copy that contains `Identity.java` and `X500Principal.java`) is not referenced by any `Android.mk` and was left untouched.
6. Skipped items still open: ColorSpace.Rgb.getEotf/getOetf (needs a `DoubleUnaryOperator` compile stub), FileChannel.open (needs `OpenOption`/`StandardOpenOption` compile stubs), ServiceConnection.onNullBinding (needs an implementor sweep over 66 files). Resources.getFont needs nothing (already present).
