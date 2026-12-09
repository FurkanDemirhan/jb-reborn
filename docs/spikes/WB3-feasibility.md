# WB3 Feasibility Report — Android 10 WebView on JB-Reborn (2026-12-06)

Inspection of Android 10 (`android-10.0.0_r47`) Chromium WebView against our live `GT-I8200Q` (JB 4.2.2 + JB-Reborn overlays + `framework-compat.jar`). No ROM files were modified.

## 0. Fetched Sources & Sizes (`artifacts/webview-a10/`, git-ignored)

| Item | Origin / Ref | On-disk size | Notes |
|---|---|---|---|
| `chromium-webview` | `platform/external/chromium-webview` (`android-10.0.0_r47`, sparse `prebuilt/arm/webview.apk`) | `64 MB` (`webview.apk`: `36,134,705 B`) | Prebuilt Chromium 74 APK (`armeabi-v7a`) |
| `frameworks-webview` | `platform/frameworks/webview` (`HEAD` `f030e607`) | `220 KB` (`17` files) | `android-10.0.0_r47` does not exist on this repo; A10 retired it from `default.xml` |
| `ref/android-10/frameworks/base` | Already in workspace (`default.xml`) | — | Contains A10 `android/webkit` (`69` files), `server/webkit` (`7` files), `native/webview` (`16` files) |

Helper analysis outputs stored alongside in `artifacts/webview-a10/`: `analyze_wb3.py`, `native-gap-vs-libc-m-dl.txt`, `native-gap-vs-all-phone-in.txt`, `java-missing-{classes,methods,fields}-{42,51libcore}.txt`.

## 1. `webview.apk` Facts

- **Package & version (`aapt dump badging`):** `com.android.webview`, `versionCode=373018605`, `versionName=74.0.3729.186`
- **SDK levels:** `sdkVersion:'21'`, `targetSdkVersion:'29'`
- **ABI:** `armeabi-v7a` (`readelf -h` on `.so`: `ARM`, `Flags: 0x5000200, Version5 EABI, soft-float ABI`)
- **Size breakdown (`unzip`):**
  - `lib/`: `2` files, `46,150,640 B` uncompressed (`26,352,100 B` compressed):
    - `lib/armeabi-v7a/libwebviewchromium.so`: `46,144,708 B`
    - `lib/armeabi-v7a/libcrashpad_handler_trampoline.so`: `5,932 B`
  - `assets/`: `59` files, `10,101,464 B` uncompressed (`icudtl.dat` `6,355,520 B`, `webview_licenses.notice` `2,244,954 B`, `resources.pak` `343,129 B`, `snapshot_blob_32.bin` `283,668 B`, `natives_blob.bin` `83,217 B`, `chrome_100_percent.pak` `74,127 B`, `stored-locales/*.pak` ~10–26 KB each)
  - `classes.dex`: `1,748,152 B` (`dex\n035\x00`, `2,684` class_defs, `3,786` type_ids, `16,545` method_ids, `8,979` field_ids, `12,184` strings)
  - `res/` + `resources.arsc`: `415` + `1` files (`718,089 B` uncompressed)
- **Important architectural correction vs initial notes (`WB3-webview-a10-lite.md`):**
  - `com.android.webview.chromium.*` Java glue (`WebViewChromiumFactoryProvider`, `WebViewChromiumFactoryProviderForO/OMR1/P/Q`, `DrawGLFunctor`, `GraphicsUtils`, `AwDrawFnImpl`) is compiled **inside `webview.apk`'s `classes.dex`**, not in `frameworks/webview`.
  - Host `4.2.2` `dexdump -f` rejects `classes.dex` (`E/dalvikvm: ERROR: Byte swap + verify failed`), whereas `baksmali` succeeds (`exit 0`). Combined with `minSdkVersion=21`, **ART (`R5+`) is a hard prerequisite**.

## 2. Native Symbol Gap (`nm -D --undefined-only` vs Phone / ROM Libraries)

- **`libcrashpad_handler_trampoline.so` (`5,932 B`):**
  - `DT_NEEDED`: `liblog.so`, `libc.so`, `libdl.so`
  - `8` undefined symbols total; `1` outside `{libc,libm,libdl}` (`__android_log_print`); **`0` missing** vs `artifacts/art/in/*-phone.so`.
- **`libwebviewchromium.so` (`46,144,708 B`):**
  - `DT_NEEDED`: `libc.so`, `libdl.so`, `libm.so`, `libandroid.so`, `liblog.so`, `libjnigraphics.so`
  - `389` undefined symbols total:
    - **`19` missing** vs `artifacts/art/in/{libc,libm,libdl}-phone.so`: `ALooper_{acquire,addFd,pollOnce,prepare,release,removeFd}` (6), `ANativeWindow_{acquire,fromSurface,getHeight,getWidth,release}` (5), `AndroidBitmap_{getInfo,lockPixels,unlockPixels}` (3), `__android_log_{print,vprint,write}` (3), `__system_property_read_callback` (1), `android_fdsan_exchange_owner_tag` (1).
    - **`16` missing** vs `artifacts/art/in/*-phone.so` (adds `liblog`, `libcutils`, `libz`, etc., but not `libandroid`/`libjnigraphics`).
    - **`2` missing** vs full `goldenve3g` `/system/lib/{libc,libm,libdl,liblog,libandroid,libjnigraphics}.so` (`libandroid.so` `62,728 B`, `libjnigraphics.so` `5,140 B` confirmed on phone), and **both are weak (`w`) symbols**:
      1. `w __system_property_read_callback` (API 26+ bionic property callback)
      2. `w android_fdsan_exchange_owner_tag` (API 29+ fdsan)
      - Note: `w getauxval` is also weak (`w`).
- **Native verdict:** **`0` strong (`U`) undefined symbols** against JB-Reborn's existing bionic and NDK system libraries. No libc symbol backports are required just to `dlopen("libwebviewchromium.so")`.

## 3. Java API Gap (`webview.apk` `classes.dex` vs `artifacts/fwjars/*.jar`)

Analyzed all `3,786` type refs, `3,631` external method refs, and `318` external field refs in `webview.apk` against `artifacts/fwjars/{core,ext,framework,framework-compat,android.policy,apache-xml,bouncycastle,telephony-common}.jar`. Because `framework-compat.jar` (`C7x`–`C86`) already provides most API 21–28 framework classes, the total unresoved surface is remarkably small:

- **Missing classes: `19` (`23` when replacing `core.jar` with 5.1 `core-libart.jar` alone, due to `org.json` split in 5.1 jars):**
  - `android.webkit.*` (**`4`**): `WebViewDelegate`, `WebViewDelegate$OnTraceEnabledChangeListener`, `JsDialogHelper`, `TokenBindingService`
  - `android.hardware.camera2.*` (**`13`**): `CameraDevice`, `CameraDevice$StateCallback`, `CameraCaptureSession`, `CameraCaptureSession${CaptureCallback,StateCallback}`, `CaptureRequest{,$Builder,$Key}`, `CaptureResult{,$Key}`, `TotalCaptureResult`, `params/{MeteringRectangle,StreamConfigurationMap}` (WebRTC Camera2 path; unused if Camera1 fallback is taken or stubs added to `framework-compat.jar`)
  - `com.google.android.*` (**`2`**): `apps/common/proguard/UsedByNative`, `gms/base/R$drawable` (annotation / optional GMS)
- **Missing methods on already-present classes: `29` (`28` with 5.1 `core-libart.jar`, which resolves `Unsafe.putByte`):**
  - **Mandatory `android.webkit` provider/glue (`8`):**
    - `WebViewFactory.getLoadedPackageInfo()Landroid/content/pm/PackageInfo;`
    - `WebView$PrivateAccess.super_onDrawVerticalScrollBar(Landroid/graphics/Canvas;Landroid/graphics/drawable/Drawable;IIII)V`
    - `WebView$PrivateAccess.super_startActivityForResult(Landroid/content/Intent;I)V`
    - `WebSettings.getAcceptThirdPartyCookies()Z` and `setAcceptThirdPartyCookies(Z)V`
    - `FindActionModeCallback.setWebView(Landroid/webkit/WebView;)V`
    - `WebResourceResponse.<init>(Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;Ljava/util/Map;Ljava/io/InputStream;)V` and 7-arg `<init>(ZLjava/lang/String;...)V`
  - **Core UI / Media (`8`):**
    - `android.view.ViewParent` nested scrolling (`7` methods: `onStartNestedScroll`, `onNestedScrollAccepted`, `onStopNestedScroll`, `onNestedScroll`, `onNestedPreScroll`, `onNestedFling`, `onNestedPreFling`)
    - `android.media.MediaCodecList.<init>(I)V` (`1`)
  - **API 24–29 runtime-guarded / non-critical (`11`):**
    - `Context.createCredentialProtectedStorageContext()` (N)
    - `ConnectivityManager.{registerDefaultNetworkCallback,registerNetworkCallback}` (N/L)
    - `LinkProperties.{getDnsServers,getPrivateDnsServerName,isPrivateDnsActive}` (L/P)
    - `MenuItem.setContentDescription(CharSequence)` (O), `PointerIcon.create(Bitmap, float, float)` (N)
    - `TextClassifier.{classifyText,suggestSelection}` (O/P)
    - `CameraManager.openCamera(...)` (L)
  - **Core library (`2`):**
    - `org.json.JSONObject.wrap(Object)` (API 19; add in `core` / `compat`)
    - `sun.misc.Unsafe.putByte(Object, long, byte)` (satisfied by 5.1 `core-libart.jar` in ART R4/R5)
- **Missing fields on present classes: `21`:**
  - `1` mandatory: `android.webkit.WebSettings$LayoutAlgorithm.TEXT_AUTOSIZING` (API 19)
  - `20` `android.hardware.camera2.CameraCharacteristics.*` static `Key` fields

## 4. Framework-Side Pieces to Backport

Comparing `aosp-4.2.2/frameworks/base/core/java/android/webkit/` (`107` files, `105` `.java`/`.aidl`) with `ref/android-10/frameworks/base/core/java/android/webkit/` (`69` files, `66` `.java`/`.aidl`): `52` filenames overlap, `14` `.java`/`.aidl` files are new in A10, and `53` are `WebViewClassic`-only.

1. **`frameworks/base/core/java/android/webkit/` (required subset — keep `WebViewClassic` as toggleable fallback per D-012):**
   - **New classes to add/adapt (`~4–5` essential out of `14` new files):**
     - `WebViewDelegate.java` (`253` lines in A10, incl. `OnTraceEnabledChangeListener`): bridges Chromium's `WebViewChromiumFactoryProvider` to HWUI GL functors, resources/assets, tracing, and `ActivityThread.currentApplication()`.
       - *Key 4.2.2 adaptation:* A10 calls `RecordingCanvas.drawGLFunctor2(long, Runnable)` and `ViewRootImpl.invokeFunctor(long, boolean)`; **4.2.2 already has `HardwareCanvas.callDrawGLFunction(int)`, `ViewRootImpl.detachFunctor(int)`, and `OpenGLRenderer::callDrawGLFunction(Functor*, Rect&)`** (`32-bit` pointer cast to `int` on ARMv7). Q-only `drawWebViewFunctor(Canvas, int)` (`SDK_INT >= 29`) can throw/stub since M74 selects `DrawGLFunctor` when `SDK_INT < 29`.
       - `addWebViewAssetPath(Context)` can map `WebViewFactory.getLoadedPackageInfo().applicationInfo.sourceDir` via 4.2.2 `AssetManager` / `ResourcesManager` equivalent.
     - `JsDialogHelper.java` (`6,915 B`), `LegacyErrorStrings.java` (`3,778 B`), `FindAddress.java` (`21,265 B`): small self-contained helpers used directly by `WebViewDelegate` / Chromium UI dialogs.
     - Optional / stub if `WebViewFactoryProvider` interface references it directly: `TokenBindingService.java` (1 small abstract class; M74 calls it only via interface return type `getTokenBindingService()`, plus `TracingController` / `ServiceWorkerController` already in `fwjars` or small abstract interfaces).
   - **Existing `android/webkit` files to extend (`~6` core files):**
     - `WebViewFactory.java`: add `getLoadedPackageInfo()`, `WebViewDelegate` construction, and loading `com.android.webview.chromium.WebViewChromiumFactoryProvider` (`create(WebViewDelegate)` or `new WebViewChromiumFactoryProvider(WebViewDelegate)`) from the installed/system `webview.apk` (`PathClassLoader` + native library path) gated behind our JB-Reborn setting / property.
     - `WebViewFactoryProvider.java` (`182` lines in A10 vs `102` in `4.2.2`) & `WebViewProvider.java` (`487` lines vs `380` in `4.2.2`): sync `Statics` and provider interface methods required by `WebViewChromiumFactoryProvider`.
     - `WebView.java` (`PrivateAccess` `super_onDrawVerticalScrollBar`, `super_startActivityForResult`), `WebSettings.java` (`TEXT_AUTOSIZING`, `get/setAcceptThirdPartyCookies`), `WebResourceResponse.java`, `FindActionModeCallback.java`.
   - **Not needed for single-provider Chromium WebView (skip unless multi-provider APK switching is desired):** the `6` A10 `services/core/java/com/android/server/webkit/*.java` files (`WebViewUpdateService*`), `IWebViewUpdateService.aidl`, `WebViewZygote.java`, `WebViewProviderInfo/Response`.
2. **`frameworks/base/core/java/android/view/` & `framework-compat` (`~3` targets):**
   - Nested scrolling methods on `ViewParent` / `ViewGroup` (`7` methods, can delegate/no-op in 4.2.2 `ViewGroup` initially) + `JSONObject.wrap` + `MediaCodecList(int)` + minor `Camera2` constants/classes in `framework-compat.jar`.
3. **Native platform support (`libwebviewchromium_plat_support.so`):**
   - A10 `ref/android-10/frameworks/base/native/webview/plat_support/` has `16` files (`13` code/headers); the legacy `platform/frameworks/webview/chromium/plat_support/` has `8` files (`draw_gl_functor.cpp`, `graphics_utils.cpp`, `graphic_buffer_impl.cpp`, `jni_entry_point.cpp` + 3 headers).
   - **Critical 4.2.2 finding:** `draw_gl_functor.cpp` (registering `com/android/webview/chromium/DrawGLFunctor` JNI) compiles cleanly against 4.2.2 `utils/Functor.h` and `private/hwui/DrawGlInfo.h` (`OpenGLRenderer::callDrawGLFunction`), **but `graphics_utils.cpp` fails on 4.2.2 Skia** because `SkCanvas::captureCanvasState()` / `SkCanvasStateUtils::ReleaseCanvasState()` do not exist in `aosp-4.2.2/external/skia`. Software WebView canvases will need a minimal `SkBitmap` lock bridge or `AwDrawSWFunctionTable` fallback alongside the GL functor path.

## 5. Summary Verdict

**Feasible once ART (R5/R6) lands.** On the native side there are **zero** hard missing bionic/NDK symbols (`0` strong undefined; only `2` weak symbols). On the Java side, `framework-compat.jar` already shrinks the gap to **`4` webkit classes, `8` webkit methods, `1` webkit field, and `~10` `ViewParent`/`MediaCodecList`/`JSONObject` framework additions**, plus a **`libwebviewchromium_plat_support.so`** port (using 4.2.2's existing HWUI `Functor` pipeline and adapting SW `SkCanvasStateUtils`). RAM/vRAM budget on `512 MB` + Vivante GC1000 GLES2 remains the runtime risk for W0/W1 measurement.
