# Crash triage: QEMU corpus art60 (valid run = art59 + A83, 316/375 clean)

Role: 02-crash-triager, read-only. Sources: `corpus/run-art60.json` (375 rows), `artifacts/logs/corpus-art60-s*` (art59-s1 for plexus, which has no art60 log), `artifacts/scratch/tr26|tr30` (futoshiki EGL), `corpus/apks/*.apk` (read via zip listing, dex strings, and extraction into the session scratchpad only). No builds, no adb/QEMU/docker, no jadx, no git writes.

## Corrections to the brief

- **com.minar.randomix is not failing in art60.** Row: launch ok, fatal false, carried from art59 (no art59/art60 log saved). Its only fatal log is `corpus-art58-s1`, which is from the invalid art58 run (BUILD-LOG 2026-12-14 09:50, stale libart).
- **org.fossify.* are not failing in art60.** notes, calendar, filemanager and gallery are all fatal false (carried from art59). The "Unable to start activity ... SplashActivity: NPE" appears in **three** art58 logs (notes, calendar, filemanager), not two. The same PhoneWindow NPE (`LayoutInflater.from` on null base context, `PhoneWindow.<init>:218` <- `Activity.attach:5089`) appears in about 40 art58 logs, including com.omelan.cofi, which passes in art60 when run fresh. It is an artifact of the invalid art58 image.

## Table

Verdict key: ROM-BUG (fixable in our tree), ENV (QEMU or harness), POLICY (SDK_INT 17 or app minSdk), APP, UNKNOWN (evidence still needed). minSdk from the run record.

| package (minSdk) | verdict | root cause | fix sketch | confidence |
|---|---|---|---|---|
| tech.techlore.plexus (26) | ROM-BUG (api-gap, API 26) | `invoke-interface AnimatorListener.onAnimationStart(Animator,Z)V` missing from our framework interface | Default methods on `Animator.AnimatorListener`, merged into framework dex with the J1 recipe. Section A. | verdict 0.9; fix path 0.5 |
| adb.captain (24) | ROM-BUG (libcore: Signature/OpenSSL provider) | `Signature.getAlgorithm()` returns OpenSSL name `RSA-SHA512`; no `OID.` aliases for SHA-2 RSA OIDs. App dies in `Application.onCreate`. Section B. | (B1) keep requested JCA name in `Signature.getSignature`; (B2) add `Alg.Alias.Signature.OID.*` RSA aliases | origin 0.9; B1 needed 0.85; B1+B2 sufficient 0.6 |
| tk.giesecke.disaster_radio (19) | ENV (harness) + app NPE | `BluetoothAdapter.getDefaultAdapter()` is null because our SystemServer skips Bluetooth when `ro.kernel.qemu=1`, then `startLeScan` NPE | None in ROM. Harness lever only (see notes). | 0.85 |
| com.hexcorp.futoshiki (26) | ENV (QEMU GLES) | GLThread `EglHelper.start -> chooseConfig` -> app `AssertionError`; libEGL "called unimplemented OpenGL ES API" | None | 0.8 |
| org.xolatgames.dima.defense (24) | ENV (QEMU GLES) | libGDX "requires OpenGL ES 2.0"; `ro.opengles.version` unset in the qemu_arm product | Harness probe: set `ro.opengles.version=131072` in the QEMU product. Expect the GLES 2.0 limit after that. | verdict 0.85; gate cause 0.6 |
| io.github.necrashter.natural_revenge (19) | POLICY | libGDX "requires Android API Level 19", SDK_INT=17 by policy | None. Do not raise SDK_INT. | 0.95 |
| com.leestarb.fourthtools (21) | POLICY | okhttp3 `AndroidPlatform.<clinit>` requires SDK 21 ("Expected Android API level 21+ but was 17") | None | 0.95 |
| org.yuttadhammo.BodhiTimer (23) | UNKNOWN (leans SDK-17 policy) | AppCompat inflation of local font-family `res/wP.xml` -> androidx reflection NPE (`Constructor.newInstance` on null) | None yet. Needs the androidx branch taken. Section C. | 0.3 |
| com.drejo.androidvideoplayer.fdroid (29) | UNKNOWN | `Resources.NotFoundException: Font resource ID #0x7f090000 could not be retrieved.` for raw TTF `res/RV.ttf` | Needs a probe of the TTF load path on 4.2.2. Section C. | 0.3 |
| com.pronaycoding.blankee (24) | UNKNOWN (media) | `MediaPlayer error (1, -2147483648)` (UNKNOWN_ERROR) on `.m4a` prepare -> `MediaPlayer.create` returns null -> app NPE in Koin | Needs mediaserver logcat around the prepare. Section C. | 0.3 |
| com.minar.randomix (24) | NOT FAILING in art60 | art59 carried clean; the only fatal log is from invalid art58 | One re-run to confirm (nonblack 1.0 looks like a blank screen) | n/a |
| org.fossify.notes / calendar / filemanager / gallery (26) | NOT FAILING in art60 | art59 carried clean; the NPE is only in invalid art58 | None (re-run only if wanted) | n/a |

Excluded per brief (not triaged): MethodHandles (me.timschneeberger.rootlessjamesdsp, vegabobo.dsusideloader, io.github.wifi_password_manager); "No configs match configSpec" (org.covolunablu.marswallpaper, com.simondalvai.pocketbroomball: EGL config on QEMU); 14 native SIGSEGV apps; no-activity, not-foreground and INSTALL_FAILED_CONTAINER_ERROR rows. Two rows have no launch field (io.github.domi04151309.powerapp, org.jfo.app.makesomenoise, both container errors).

Tally for the 10 in-scope Java-exception failures: 2 ROM-BUG, 3 ENV, 2 POLICY, 3 UNKNOWN.

## A. tech.techlore.plexus: AnimatorListener default methods (API 26)

- **Failing call:** `invoke-interface android.animation.Animator$AnimatorListener.onAnimationStart(Landroid/animation/Animator;Z)V`, from obfuscated `d41.k` (Lottie listener), reached via `LottieAnimationView.setComposition` -> `b41.run`. Log: `artifacts/logs/corpus-art59-s1/tech.techlore.plexus.log:3-4` ("No interface method onAnimationStart(Landroid/animation/Animator;Z)V ... appears in /system/framework/framework.jar").
- **Our tree:** `aosp-art/frameworks/base/core/java/android/animation/Animator.java:245-274` declares only the 1-argument `onAnimationStart/End/Cancel/Repeat`.
- **Android 10:** `ref/android-10/frameworks/base/core/java/android/animation/Animator.java:525-560` adds `default void onAnimationStart(Animator, boolean isReverse) { onAnimationStart(animation); }` and the same default for `onAnimationEnd(Animator, boolean)`.
- **Why not an abstract addition:** about a dozen framework files reference AnimatorListener (LayoutTransition, AnimatorSet, AnimatorListenerAdapter, FragmentManager, ViewPropertyAnimator, ActionBarImpl, ...; some are adapter users, not direct implementors). App listeners that implement only the 1-argument methods would get AbstractMethodError. This matches STUB-AUDIT M7 and HANDOFF.md:211 ("needs real default-method emission").
- **Constraint:** `aosp-art/frameworks/base/Android.mk:250` and `:805` use `-source 1.7 -target 1.7`, so javac 7 cannot write defaults. The runtime is ready: default-method dispatch and invoke-super are in BUILD-LOG (C25 at line 342, the Java 7 source-level entry at 453, invoke-super on defaults at 455).
- **Fix location:** the J1 "Final design" recipe (`docs/spikes/J1-java8-library.md`, `tools/j1/build.sh`, `tools/j1/r8.jar` present), applied to framework.jar instead of core:
  1. Stub source with only the nested interface (4 abstract methods as in our tree plus the 2 defaults).
  2. `javac --release 8` on the stub, then `d8 --min-api 24` (min-api 24 matters: with 17, D8 moves defaults into `$-CC` classes, per the spike).
  3. In the framework build, `zip -d framework.jar 'android/animation/Animator$AnimatorListener.class'`, then merge the d8 classes.dex into the framework classes.dex, as JavaLibrary.mk does for core.

```diff
--- /dev/null
+++ b/tools/j1/framework/android/animation/Animator.java
@@
+package android.animation;
+public abstract class Animator {
+    public static interface AnimatorListener {
+        default void onAnimationStart(Animator animation, boolean isReverse) { onAnimationStart(animation); }
+        default void onAnimationEnd(Animator animation, boolean isReverse) { onAnimationEnd(animation); }
+        void onAnimationStart(Animator animation);
+        void onAnimationEnd(Animator animation);
+        void onAnimationCancel(Animator animation);
+        void onAnimationRepeat(Animator animation);
+    }
+}
```

- **Confidence:** verdict 0.9. Fix path 0.5: the merge step and runtime behaviour are unverified (J1 still lists runtime verification as pending). Needs one QEMU run of plexus plus the J1 canaries.

## B. adb.captain: OpenSSL Signature reports its OpenSSL name, and no OID aliases

- **Failing call:** the app's bundled `android.sun.security.x509.X509CertImpl.sign` -> `AlgorithmId.get("RSA-SHA512")` (`artifacts/logs/corpus-art60-s2/adb.captain.log:6, 17-21`). Trace comes from `AdbConnectionManager.generateCertificate` during Hilt init. The app dex contains the string `SHA512withRSA` but no `RSA-SHA512` literal, so the name is produced at runtime.
- **Origin (verified):** `aosp-art/libcore/jbr-legacy-net/src/main/java/org/apache/harmony/xnet/provider/jsse/OpenSSLSignature.java:292-295` `SHA512RSA` calls `super("RSA-SHA512", EngineType.RSA)`. OpenSSLSignature extends `java.security.Signature` (line 36), so the constructor string becomes `getAlgorithm()`.
- **Our Signature (verified):** `aosp-art/libcore/luni/src/main/java/java/security/Signature.java:184-189` (`getSignature`) returns the provider instance unchanged when `spi instanceof Signature`. The requested name is never written to `algorithm` (field is `final`, line 49).
- **Android 10:** `ref/android-10/libcore/ojluni/src/main/java/java/security/Signature.java:388-394` `getInstance(Instance, String algorithm)`: `if (instance.impl instanceof Signature) { sig = (Signature)instance.impl; sig.algorithm = algorithm; }`. The requested name wins. `ref/android-5.1/libcore/luni/src/main/java/java/security/Signature.java:184-185` returns the spi unchanged, which is the 5.1 behaviour we inherited. Real 5.1 never had Signature-subclass providers, because Conscrypt uses SignatureSpi.
- **Structure of the caller:** `ref/android-10/libcore/ojluni/src/main/java/sun/security/x509/X509CertImpl.java:581` is `algId = AlgorithmId.get(sigEngine.getAlgorithm());`. The bundled copy's line numbers (487/523) differ from ojluni (542/565/581), so the bundled code is not identical. This step is inferred, not decompiled.
- **Second gap:** ojluni `AlgorithmId.java:498-566` hard-codes no SHA-256/384/512 RSA names (only SHA512withECDSA etc.). The name must resolve through provider aliases, which ojluni reads from `Alg.Alias.<Type>.OID.<oid>` (lines 586-611, plus an Android-changed plain dotted form). Our provider registers only the plain dotted form (`jbr-legacy-net/.../OpenSSLProvider.java:79-101`, `:113`) and has no `OID.` aliases at all (grep empty). Android 10 registers both forms (`ref/android-10/external/conscrypt/common/src/main/java/org/conscrypt/OpenSSLProvider.java:202-248`; repackaged copy at 252-253). Whether the bundled AlgorithmId has the plain-dotted branch is unknown; if it is the plain JDK version, the `OID.` aliases are required.

Fix sketch:

```diff
--- a/aosp-art/libcore/luni/src/main/java/java/security/Signature.java
+++ b/aosp-art/libcore/luni/src/main/java/java/security/Signature.java
@@
-    final String algorithm;
+    String algorithm;
@@ getSignature(...)
         if (spiAndProvider.spi instanceof Signature) {
             Signature result = (Signature) spiAndProvider.spi;
+            result.algorithm = algorithm;   // Android 10 ojluni Signature.java:391
             if (result.provider == null) {
--- a/aosp-art/libcore/jbr-legacy-net/src/main/java/org/apache/harmony/xnet/provider/jsse/OpenSSLProvider.java
+++ b/aosp-art/libcore/jbr-legacy-net/src/main/java/org/apache/harmony/xnet/provider/jsse/OpenSSLProvider.java
@@ near line 101 (jbr [compat] block)
+        put("Alg.Alias.Signature.OID.1.2.840.113549.1.1.4", "MD5WithRSA");
+        put("Alg.Alias.Signature.OID.1.2.840.113549.1.1.5", "SHA1WithRSA");
+        put("Alg.Alias.Signature.OID.1.2.840.113549.1.1.11", "SHA256WithRSA");
+        put("Alg.Alias.Signature.OID.1.2.840.113549.1.1.12", "SHA384WithRSA");
+        put("Alg.Alias.Signature.OID.1.2.840.113549.1.1.13", "SHA512WithRSA");
```

Alternative B1' (rename the OpenSSLSignature constructors to JCA names and keep the OpenSSL name in a separate evp field) fixes only this provider. B1 is preferred because it matches Android 10 line for line and covers every Signature subclass. Record the patch in `patches/SERIES.md`.

- **Scope:** every OpenSSLSignature subclass has the same problem (`RSA-MD5`, `RSA-SHA1`, `RSA-SHA256`, `RSA-SHA384`, `RSA-SHA512`, `DSA-SHA1`). Only adb.captain shows a failure in the corpus logs ("unrecognized algorithm name" appears only in its logs).
- **Confidence:** origin 0.9; B1 necessary 0.85; B1+B2 sufficient 0.6 (depends on the bundled AlgorithmId). Verify with one adb.captain run.

## C. Other verdicts (evidence notes)

- **tk.giesecke.disaster_radio (ENV):** `DevicesFragment$3.doInBackground` (`DevicesFragment.java:220`) calls `startLeScan` on a null `BluetoothAdapter`. Our `SystemServer.java:327-337` skips `BluetoothManagerService` when `SystemProperties.get("ro.kernel.qemu").equals("1")` (line 330). The QEMU kernel is assumed to set `qemu=1` (standard for the emulator cmdline; not verified in our logs). The phone is not affected. The app also has no null check, so it would fail on any device without Bluetooth. Harness lever: a private QEMU build with the skip disabled, to test whether the app then passes.
- **com.hexcorp.futoshiki (ENV):** `GLSurfaceView$EglHelper.start` -> `m6.chooseConfig` -> app `AssertionError` (`artifacts/logs/corpus-art60-s2/com.hexcorp.futoshiki.log:2-10`). `artifacts/scratch/tr26/com.hexcorp.futoshiki.log` shows `E/libEGL: called unimplemented OpenGL ES API`. HANDOFF.md:204 says the QEMU image only has the GLES 1.x software renderer.
- **org.xolatgames.dima.defense (ENV):** `d0.n: libGDX requires OpenGL ES 2.0` from `o.j.<init>` (`corpus-art60-s3` log lines 15-16). `ro.opengles.version` is unset in `aosp-4.2.2/device/jbr/qemu_arm`, `overlay/device/jbr/qemu_arm` and `aosp-art/device/jbr/qemu_arm`. `ActivityManagerService.java:1600` reads it (default GL_ES_VERSION_UNDEFINED=0, `ConfigurationInfo.java:76`). The phone product sets 131072 (`aosp-art/device/samsung/goldenve3g/goldenve3g.mk:116`). Setting it in QEMU would only pass a version gate (libGDX's exact check is obfuscated, unverified); GLES 2.0 is still absent.
- **io.github.necrashter.natural_revenge (POLICY):** `o.b.H` (`AndroidLauncher.onCreate`) throws "libGDX requires Android API Level 19 or later" with minSdk 19 on SDK_INT 17.
- **com.leestarb.fourthtools (POLICY):** `okhttp3 ... AndroidPlatform.<clinit>(AndroidPlatform.kt:153)` throws IllegalStateException "Expected Android API level 21+ but was 17" (minSdk 21).
- **org.yuttadhammo.BodhiTimer (UNKNOWN):** NPE in an obfuscated androidx `f.l` (`Constructor.newInstance` on null) during AppCompat `setContentView` (log lines 15-35). The font is a local family (`res/wP.xml` has `font-family`, `fontWeight`, `fontStyle`, no `fontProviderAuthority`). Our `graphics/java/android/graphics/FontFamily.java:29-34` has a public no-arg constructor, and `addFontWeightStyle` is absent from it. The BodhiTimer dex references `addFontWeightStyle`. **Caveat:** 281 corpus apks reference `addFontWeightStyle` and 256 of them launch cleanly, so this is not a general ROM font gap. Needs: which androidx branch runs on SDK 17, and the obfuscated class identity.
- **com.drejo.androidvideoplayer.fdroid (UNKNOWN):** `Resources$NotFoundException` thrown from the library font loader for resource 0x7f090000 (log lines 31-34, inside `PlayerView.<init>`). The font is `res/RV.ttf` (3316 bytes, valid TrueType header `00 01 00 00`). No `font-family` XML is in `res/*.xml`, and no `fontProvider` attributes are used. An earlier downloadable-font hypothesis is wrong. Needs: a probe of `Typeface.createFromFile` / cache copy on the extracted TTF on 4.2.2. minSdk 29 is also relevant.
- **com.pronaycoding.blankee (UNKNOWN, media):** Koin "Could not create instance" -> `MediaPlayer.isPlaying()` on null (log lines 10-13 and 108). Earlier runs log `E/MediaPlayer error (1, -2147483648)` (UNKNOWN_ERROR) on `.m4a` assets. Our tree builds SoftAAC2 (`frameworks/av/media/libstagefright/codecs/aacdec`, registered in `omx/SoftOMXPlugin.cpp`), so a missing decoder is unlikely. `BOARD_USES_GENERIC_AUDIO := true` in the qemu BoardConfig. No runtime AudioFlinger/AudioTrack error lines appear in saved logs. Needs: mediaserver logcat (AudioFlinger, AudioTrack, AwesomePlayer, OMXCodec) around the failing prepare. The app's null dereference of `MediaPlayer.create` is an app defect once media fails.

## Evidence still needed

1. BodhiTimer: which androidx branch runs on SDK 17, plus its log tags (`adb logcat -s` on the androidx tags) in a re-run.
2. drejo: TTF load path logs and a `Typeface.createFromFile` probe on `res/RV.ttf`.
3. blankee: mediaserver lines during prepare.
4. randomix: one re-run (art60 row is carried from art59).
5. plexus: art60 log was not saved, so the art59 log is used. Same failure in the art60 row.

## Not checked / risks

- Nothing built or run. The bundled `X509CertImpl`/`AlgorithmId` in adb.captain was read as strings only, not decompiled, so the B2 necessity depends on its alias handling.
- libGDX and androidx checks are inferred from messages because the classes are obfuscated.
- The plexus framework fix changes the framework dex; it needs a full framework rebuild and a corpus regression run.
