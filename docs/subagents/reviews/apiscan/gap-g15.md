# apiscan gap-g15
summary: 94 items (189 member names); ADD-REAL 29 (H 3 / M 7 / L 19); ADD-STUB 14 (M 1 / L 13); SKIP 51

Read-only scan. Nothing edited. Not compiled (no build run). Constant values are copied from `ref/android-10/frameworks/base/api/current.txt`. Target paths are relative to `aosp-art/`; `ref/...` paths are relative to the repo root `/Volumes/Android-Source/`.

## Read first

1. **HOLD: three A10 flag values collide with live 4.2.2 bits.** Do not paste these until the 4.2.2-internal bits move:
   - `FLAG_TRANSLUCENT_STATUS` 0x04000000 = 4.2.2 `FLAG_SLIPPERY` (`services/input/InputWindow.h:64`, read at `InputDispatcher.cpp:4402`).
   - `FLAG_TRANSLUCENT_NAVIGATION` 0x08000000 = `FLAG_NEEDS_MENU_KEY` (`InputWindow.h:65`, Java reader `Window.java:757`).
   - `FLAG_LAYOUT_ATTACHED_IN_DECOR` 0x40000000 = `FLAG_SYSTEM_ERROR` (`InputWindow.h:68`, read at `InputDispatcher.cpp:479` and `:1206`).

   Many apps set the translucent-status flag, so pasting these now would change input routing for them. Details are under WindowManager.LayoutParams.
2. **Constants are inlined.** javac copies a literal `static final` int or String into the app's bytecode, so an app built against A10 never reads the field at run time. A missing constant alone does not raise NoSuchFieldError. Constants still cost nothing, so they stay in the list. Priorities mean how often apps touch the name. The real app-facing gaps are the methods, fields that are not constants, and reflection.
3. **Blocked by missing `java.time` and `java.util.function`.** Our tree has neither. Seven methods cannot be declared until someone decides on a backport: four `ZonedDateTime` methods, two `Consumer` methods, one `Function` method. They are listed as SKIP.
4. **Patch route.** Changes go in `aosp-art/frameworks/base` or `aosp-art/libcore`. Some targets are generated stubs. For example, `TextClassifier.java` says a hand-written overlay wins over `api-stubgen-classes.py` output. Check that rule per file before editing. Commit on `jbr-dev`, run `scripts/export-patches`, and add a `docs/04` line with the cost for each change.

## ADD-REAL / ADD-STUB

### android.view.ViewGroup -> frameworks/base/core/java/android/view/ViewGroup.java   [M]
- constants:
  ```java
  public static final int LAYOUT_MODE_CLIP_BOUNDS = 0;
  public static final int LAYOUT_MODE_OPTICAL_BOUNDS = 1;
  ```
  Add them beside the existing `@hide` names `CLIP_BOUNDS` (line 373) and `OPTICAL_BOUNDS` (line 383). Keep those. `setLayoutMode` and `getLayoutMode` already exist (lines 4648 and 4632). The `@ExportedProperty` entry is a scan artifact.

### android.view.ViewParent -> frameworks/base/core/java/android/view/ViewParent.java   [M]
- methods (interface, abstract; javac 7 has no default methods): `boolean canResolveLayoutDirection()`, `boolean isLayoutDirectionResolved()`, `boolean canResolveTextDirection()`, `boolean isTextDirectionResolved()`, `boolean canResolveTextAlignment()`, `boolean isTextAlignmentResolved()`, `int getLayoutDirection()`, `int getTextDirection()`, `int getTextAlignment()`, `android.view.View keyboardNavigationClusterSearch(android.view.View, int)` | M | Return the resolved defaults that A10 returns. | A10: `ref/android-10/frameworks/base/core/java/android/view/ViewRootImpl.java:8112-8155` and `:7032` | sketch:
  - Implementers are `ViewRootImpl` and `ViewGroup` only (grep). Add to `ViewRootImpl.java`:
    ```java
    public boolean canResolveLayoutDirection() { return true; }
    public boolean isLayoutDirectionResolved() { return true; }
    public boolean canResolveTextDirection() { return true; }
    public boolean isTextDirectionResolved() { return true; }
    public boolean canResolveTextAlignment() { return true; }
    public boolean isTextAlignmentResolved() { return true; }
    public int getLayoutDirection() { return View.LAYOUT_DIRECTION_LTR; }
    public int getTextDirection() { return View.TEXT_DIRECTION_FIRST_STRONG; }
    public int getTextAlignment() { return View.TEXT_ALIGNMENT_GRAVITY; }
    public View keyboardNavigationClusterSearch(View currentCluster, int direction) { return null; } // shortcut: no keyboard clusters on 4.2.2
    ```
    The three `View.*` values are public and were checked; A10's hidden `*_RESOLVED_DEFAULT` constants equal them.
  - `ViewGroup` inherits from `View`. In `View.java`, `canResolveLayoutDirection` (11763), `isLayoutDirectionResolved` (11796), `getLayoutDirection` (5945), `getTextDirection` (16874) and `getTextAlignment` (17082) are already public. Four are `private` and must become `public`: `canResolveTextDirection` (16952), `isTextDirectionResolved` (16987), `canResolveTextAlignment` (17165), `isTextAlignmentResolved` (17200). Use the same pattern as the `// jbr [C52]` comment at line 11796. Add one new method to `View`: `public View keyboardNavigationClusterSearch(View currentCluster, int direction) { return null; }`. A10 has it at `View.java:11914`.
  - Cost: 11 new method declarations.

### android.view.Window -> frameworks/base/core/java/android/view/Window.java   [L]
- constants:
  ```java
  public static final int DECOR_CAPTION_SHADE_AUTO = 0;
  public static final int DECOR_CAPTION_SHADE_LIGHT = 1;
  public static final int DECOR_CAPTION_SHADE_DARK = 2;
  public static final int FEATURE_SWIPE_TO_DISMISS = 11;
  public static final int FEATURE_CONTENT_TRANSITIONS = 12;
  public static final int FEATURE_ACTIVITY_TRANSITIONS = 13;
  public static final String STATUS_BAR_BACKGROUND_TRANSITION_NAME = "android:status:background";
  public static final String NAVIGATION_BAR_BACKGROUND_TRANSITION_NAME = "android:navigation:background";
  ```
- Behaviour: `requestFeature(int)` is `1<<featureId` (line 871), so bits 11-13 are accepted and return true without throwing. The features then do nothing (no swipe, no transitions), which is the harmless default. Do not change `FEATURE_MAX` (line 97). The `DECOR_CAPTION_*` setters are not in this input and were not checked.

### android.view.WindowManager.LayoutParams -> frameworks/base/core/java/android/view/WindowManager.java   [H]
- constants, safe now (no collision found in `WindowManager.java` or `InputWindow.h`):
  ```java
  public static final int FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS = -2147483648;
  public static final int ROTATION_ANIMATION_ROTATE = 0;
  public static final int ROTATION_ANIMATION_CROSSFADE = 1;
  public static final int ROTATION_ANIMATION_JUMPCUT = 2;
  public static final int ROTATION_ANIMATION_SEAMLESS = 3;
  public static final int ROTATION_ANIMATION_CHANGED = 4096;
  public static final int TYPE_DRAWN_APPLICATION = 4;
  public static final int TYPE_PRIVATE_PRESENTATION = 2030;
  public static final int TYPE_ACCESSIBILITY_OVERLAY = 2032;
  public static final int TYPE_APPLICATION_OVERLAY = 2038;
  ```
  The `TYPE_*` values do not collide: our `FIRST_SYSTEM_WINDOW+N` types stop at +28 (2028, `TYPE_RECENTS_OVERLAY`, line 528), and type 4 is unused. `rotationAnimation` already exists as a field (line 1794). Its reader was not checked.
- HOLD (collision, do not paste yet):
  - `FLAG_TRANSLUCENT_STATUS = 67108864` (0x04000000). Collides with `FLAG_SLIPPERY` (`InputWindow.h:64`, `InputDispatcher.cpp:4402`).
  - `FLAG_TRANSLUCENT_NAVIGATION = 134217728` (0x08000000). Collides with `FLAG_NEEDS_MENU_KEY` (`InputWindow.h:65`, `Window.java:757`).
  - `FLAG_LAYOUT_ATTACHED_IN_DECOR = 1073741824` (0x40000000). Collides with `FLAG_SYSTEM_ERROR` (`InputWindow.h:68`, `InputDispatcher.cpp:479` and `:1206`; Java users `AppNotRespondingDialog.java:97`, `StrictModeViolationDialog.java:78`).
  - Verify first (native mirror only, no Java reader found by name): `FLAG_LOCAL_FOCUS_MODE = 268435456` (0x10000000) against native `FLAG_KEEP_SURFACE_WHILE_ANIMATING`, and `FLAG_LAYOUT_IN_OVERSCAN = 33554432` (0x02000000) against native `FLAG_HARDWARE_ACCELERATED_SYSTEM`.
  - The native `layoutParamsFlags` field carries the app's raw flags into InputDispatcher. I did not trace WindowManagerService to confirm the pass-through.
  - Decision needed: move the 4.2.2-internal bits (`InputWindow.h` and the Java constants that use them) to bits that no A10 public flag uses, then paste the A10 values. This needs a native rebuild.

### android.view.accessibility.AccessibilityEvent -> frameworks/base/core/java/android/view/accessibility/AccessibilityEvent.java   [M]
- constants (our `TYPE_*` run from 0x1 to 0x200000, so the values below are free):
  ```java
  public static final int CONTENT_CHANGE_TYPE_UNDEFINED = 0;
  public static final int CONTENT_CHANGE_TYPE_SUBTREE = 1;
  public static final int CONTENT_CHANGE_TYPE_TEXT = 2;
  public static final int CONTENT_CHANGE_TYPE_CONTENT_DESCRIPTION = 4;
  public static final int CONTENT_CHANGE_TYPE_PANE_TITLE = 8;
  public static final int CONTENT_CHANGE_TYPE_PANE_APPEARED = 16;
  public static final int CONTENT_CHANGE_TYPE_PANE_DISAPPEARED = 32;
  public static final int TYPE_WINDOWS_CHANGED = 4194304;
  public static final int TYPE_VIEW_CONTEXT_CLICKED = 8388608;
  public static final int TYPE_ASSIST_READING_CONTEXT = 16777216;
  public static final int WINDOWS_CHANGE_ADDED = 1;
  public static final int WINDOWS_CHANGE_REMOVED = 2;
  public static final int WINDOWS_CHANGE_TITLE = 4;
  public static final int WINDOWS_CHANGE_BOUNDS = 8;
  public static final int WINDOWS_CHANGE_LAYER = 16;
  public static final int WINDOWS_CHANGE_ACTIVE = 32;
  public static final int WINDOWS_CHANGE_FOCUSED = 64;
  public static final int WINDOWS_CHANGE_ACCESSIBILITY_FOCUSED = 128;
  public static final int WINDOWS_CHANGE_PARENT = 256;
  public static final int WINDOWS_CHANGE_CHILDREN = 512;
  public static final int WINDOWS_CHANGE_PIP = 1024;
  ```
- `getContentChangeTypes()` is a stub that returns 0 (line 1260). Services therefore see no change types. Acceptable default.

### android.view.accessibility.AccessibilityManager -> frameworks/base/core/java/android/view/accessibility/AccessibilityManager.java   [L]
- constants:
  ```java
  public static final int FLAG_CONTENT_ICONS = 1;
  public static final int FLAG_CONTENT_TEXT = 2;
  public static final int FLAG_CONTENT_CONTROLS = 4;
  ```
- Not in this input: `getRecommendedTimeoutMillis` is a stub that returns 0 (line 558). See Notes.

### android.view.accessibility.AccessibilityNodeInfo -> frameworks/base/core/java/android/view/accessibility/AccessibilityNodeInfo.java   [M]
- constants (our outer class has the 4.2.2 `ACTION_*` ints only up to 0x2000, so 0x4000 and above are free):
  ```java
  public static final int ACTION_COPY = 16384;
  public static final int ACTION_PASTE = 32768;
  public static final int ACTION_CUT = 65536;
  public static final int ACTION_SET_SELECTION = 131072;
  public static final int ACTION_EXPAND = 262144;
  public static final int ACTION_COLLAPSE = 524288;
  public static final int ACTION_DISMISS = 1048576;
  public static final int ACTION_SET_TEXT = 2097152;
  public static final String ACTION_ARGUMENT_COLUMN_INT = "android.view.accessibility.action.ARGUMENT_COLUMN_INT";
  public static final String ACTION_ARGUMENT_EXTEND_SELECTION_BOOLEAN = "ACTION_ARGUMENT_EXTEND_SELECTION_BOOLEAN";
  public static final String ACTION_ARGUMENT_MOVE_WINDOW_X = "ACTION_ARGUMENT_MOVE_WINDOW_X";
  public static final String ACTION_ARGUMENT_MOVE_WINDOW_Y = "ACTION_ARGUMENT_MOVE_WINDOW_Y";
  public static final String ACTION_ARGUMENT_PROGRESS_VALUE = "android.view.accessibility.action.ARGUMENT_PROGRESS_VALUE";
  public static final String ACTION_ARGUMENT_ROW_INT = "android.view.accessibility.action.ARGUMENT_ROW_INT";
  public static final String ACTION_ARGUMENT_SELECTION_END_INT = "ACTION_ARGUMENT_SELECTION_END_INT";
  public static final String ACTION_ARGUMENT_SELECTION_START_INT = "ACTION_ARGUMENT_SELECTION_START_INT";
  public static final String ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE = "ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE";
  public static final String EXTRA_DATA_TEXT_CHARACTER_LOCATION_KEY = "android.view.accessibility.extra.DATA_TEXT_CHARACTER_LOCATION_KEY";
  public static final String EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_LENGTH = "android.view.accessibility.extra.DATA_TEXT_CHARACTER_LOCATION_ARG_LENGTH";
  public static final String EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_START_INDEX = "android.view.accessibility.extra.DATA_TEXT_CHARACTER_LOCATION_ARG_START_INDEX";
  ```
- `performAction(int)` (line 650) and `performAction(int, Bundle)` (line 673) already exist. I did not check that they return false for unknown ids. Also see the null `AccessibilityAction` constants in Notes.

### android.view.accessibility.AccessibilityNodeProvider -> frameworks/base/core/java/android/view/accessibility/AccessibilityNodeProvider.java   [L]
- constants:
  ```java
  public static final int HOST_VIEW_ID = -1;
  ```

### android.view.inputmethod.EditorInfo -> frameworks/base/core/java/android/view/inputmethod/EditorInfo.java   [L]
- constants:
  ```java
  public static final int IME_FLAG_NO_PERSONALIZED_LEARNING = 16777216;
  ```
  The value 0x01000000 is free in our file.

### android.view.inputmethod.InputConnection -> frameworks/base/core/java/android/view/inputmethod/InputConnection.java   [L]
- constants:
  ```java
  public static final int CURSOR_UPDATE_IMMEDIATE = 1;
  public static final int CURSOR_UPDATE_MONITOR = 2;
  public static final int INPUT_CONTENT_GRANT_READ_URI_PERMISSION = 1;
  ```
  `requestCursorUpdates` (line 35) and `commitContent` (line 39) are present but `@hide`. No method work is needed.

### android.view.inputmethod.InputMethodSession -> frameworks/base/core/java/android/view/inputmethod/InputMethodSession.java   [L]   ADD-STUB
- `void updateCursorAnchorInfo(android.view.inputmethod.CursorAnchorInfo)` | L | IME-side call. The ROM never asks for cursor updates. | sketch: add the abstract method to the interface (line 32 block). The only implementer found is `AbstractInputMethodSessionImpl` (`frameworks/base/core/java/android/inputmethodservice/AbstractInputMethodService.java:90`). Add `public void updateCursorAnchorInfo(android.view.inputmethod.CursorAnchorInfo info) { }`. `CursorAnchorInfo.java` exists in our tree.

### android.view.textclassifier.TextClassifier -> frameworks/base/core/java/android/view/textclassifier/TextClassifier.java   [L]   ADD-STUB
- methods, all abstract in the interface: `void destroy()`, `TextLanguage detectLanguage(TextLanguage.Request)`, `TextLinks generateLinks(TextLinks.Request)`, `int getMaxGenerateLinksTextLength()`, `void onSelectionEvent(SelectionEvent)`, `void onTextClassifierEvent(TextClassifierEvent)`, `ConversationActions suggestConversationActions(ConversationActions.Request)` | L | API 26-29 hooks, and no classifier exists here | A10: `ref/android-10/frameworks/base/core/java/android/view/textclassifier/TextClassifier.java:330` (default `Integer.MAX_VALUE`) | sketch: `getMaxGenerateLinksTextLength()` returns `Integer.MAX_VALUE`. The others follow `classifyText` (line 46): no-op for `void` methods, `null` otherwise. The `TextLanguage.Request`, `TextLinks.Request`, `ConversationActions.Request` and `SelectionEvent` types exist. No implementer exists here because `NO_OP` is null (line 17). Grep again before editing.

### android.view.textclassifier.TextClassifierEvent.Builder -> frameworks/base/core/java/android/view/textclassifier/TextClassifierEvent.java   [L]   ADD-STUB
- `public T setActionIndices(int...)`, `public T setEntityTypes(String...)`, `public T setScores(float...)` | L | Setters only. `build()` returns null in every subclass on this ROM, so no event carries the values. | sketch (inside `public static abstract class Builder<T ...>`, line 51):
  ```java
  @SuppressWarnings("unchecked")
  public T setActionIndices(int... actionIndices) { return (T) this; }
  @SuppressWarnings("unchecked")
  public T setEntityTypes(String... entityTypes) { return (T) this; }
  @SuppressWarnings("unchecked")
  public T setScores(float... scores) { return (T) this; }
  ```

### android.webkit.WebSettings -> frameworks/base/core/java/android/webkit/WebSettings.java   [H]
- constants:
  ```java
  public static final int FORCE_DARK_OFF = 0;
  public static final int FORCE_DARK_AUTO = 1;
  public static final int FORCE_DARK_ON = 2;
  public static final int MENU_ITEM_NONE = 0;
  public static final int MENU_ITEM_SHARE = 1;
  public static final int MENU_ITEM_WEB_SEARCH = 2;
  public static final int MENU_ITEM_PROCESS_TEXT = 4;
  public static final int MIXED_CONTENT_ALWAYS_ALLOW = 0;
  public static final int MIXED_CONTENT_NEVER_ALLOW = 1;
  public static final int MIXED_CONTENT_COMPATIBILITY_MODE = 2;
  ```
- Behaviour: `setMixedContentMode` (line 1411) is a no-op, and `getMixedContentMode` (line 1386) returns 0 (`ALWAYS_ALLOW`). An app that sets `NEVER_ALLOW` reads back `ALWAYS_ALLOW`. See Notes.

### android.webkit.WebView -> frameworks/base/core/java/android/webkit/WebView.java   [L]
- constants:
  ```java
  public static final int RENDERER_PRIORITY_WAIVED = 0;
  public static final int RENDERER_PRIORITY_BOUND = 1;
  public static final int RENDERER_PRIORITY_IMPORTANT = 2;
  ```
  `setRendererPriorityPolicy` (line 2365) is a no-op. That is fine, since this WebView has no renderer process.

### android.webkit.WebViewClient -> frameworks/base/core/java/android/webkit/WebViewClient.java   [H]
- constants:
  ```java
  public static final int ERROR_UNSAFE_RESOURCE = -16;
  public static final int SAFE_BROWSING_THREAT_UNKNOWN = 0;
  public static final int SAFE_BROWSING_THREAT_MALWARE = 1;
  public static final int SAFE_BROWSING_THREAT_PHISHING = 2;
  public static final int SAFE_BROWSING_THREAT_UNWANTED_SOFTWARE = 3;
  public static final int SAFE_BROWSING_THREAT_BILLING = 4;
  ```
  Safe Browsing never fires on this WebView, so these values only matter to comparison code.

### android.webkit.WebViewDatabase -> frameworks/base/core/java/android/webkit/WebViewDatabase.java   [L]
- `public String[] getHttpAuthUsernamePassword(String host, String realm)` | L | Delegate to the provider. The real logic already exists in `WebViewDatabaseClassic`. | sketch: in `WebViewDatabase`, add `{ throw new MustOverrideException(); }`, the same pattern as `hasHttpAuthUsernamePassword` (line 78). `MustOverrideException` exists in `android/webkit`.
- `public void setHttpAuthUsernamePassword(String host, String realm, String username, String password)` | L | Same delegation. | sketch: same stub pattern.
- In `WebViewDatabaseClassic.java` (`final class ... extends WebViewDatabase`, line 35), make the two existing package-private methods `public`: `void setHttpAuthUsernamePassword` (line 415) and `String[] getHttpAuthUsernamePassword` (line 441). Callers in `WebViewClassic` (line 2071) are unchanged.

### android.widget.Adapter -> frameworks/base/core/java/android/widget/Adapter.java   [L]   ADD-STUB
- `CharSequence[] getAutofillOptions()` | L | Autofill only. Apps gate on SDK 26. | A10: default returns null (`current.txt`: `@Nullable public default`) | sketch: add the abstract method to the interface (javac 7 has no defaults). Add `public CharSequence[] getAutofillOptions() { return null; }` to `HeaderViewListAdapter.java` (implements `WrapperListAdapter`, line 32) and to `Spinner.java` `DropDownAdapter` (line 704). `BaseAdapter` gets the real getter (next entry). Grep again for other implementers before editing.

### android.widget.BaseAdapter -> frameworks/base/core/java/android/widget/BaseAdapter.java   [L]
- `public CharSequence[] getAutofillOptions()` and `public void setAutofillOptions(CharSequence... options)` | L | Plain setter and getter pair. The value is kept as given. | A10: `ref/android-10/frameworks/base/core/java/android/widget/BaseAdapter.java:91-100` (verbatim) | sketch:
  ```java
  private CharSequence[] mAutofillOptions;
  public CharSequence[] getAutofillOptions() { return mAutofillOptions; }
  public void setAutofillOptions(CharSequence... options) { mAutofillOptions = options; }
  ```

### android.widget.FrameLayout.LayoutParams -> frameworks/base/core/java/android/widget/FrameLayout.java   [L]
- constants (inside `FrameLayout.LayoutParams`):
  ```java
  public static final int UNSPECIFIED_GRAVITY = -1;
  ```

### android.widget.MediaController.MediaPlayerControl -> frameworks/base/core/java/android/widget/MediaController.java   [M]
- `int getAudioSessionId()` | M | Interface method apps implement. | sketch: add `int getAudioSessionId();` to the interface. Implementers in our tree (grep): `VideoView.java` and `webkit/HTML5VideoFullScreen.java`.
  - `VideoView.java:722` returns 0 today. Change it to `return mMediaPlayer != null ? mMediaPlayer.getAudioSessionId() : 0;`. The field is at line 77, and `MediaPlayer.getAudioSessionId` exists in `frameworks/base/media/java`.
  - `HTML5VideoFullScreen.java` (line 36) needs a new method: `public int getAudioSessionId() { return 0; } // shortcut: HTML5 video has no MediaPlayer session`.

### android.widget.RemoteViews -> frameworks/base/core/java/android/widget/RemoteViews.java   [L]
- constants:
  ```java
  public static final String EXTRA_SHARED_ELEMENT_BOUNDS = "android.widget.extra.SHARED_ELEMENT_BOUNDS";
  ```

### android.widget.TextView -> frameworks/base/core/java/android/widget/TextView.java   [M]
- constants:
  ```java
  public static final int AUTO_SIZE_TEXT_TYPE_NONE = 0;
  public static final int AUTO_SIZE_TEXT_TYPE_UNIFORM = 1;
  ```
  The auto-size setters are no-ops (lines 9127 and 9132), and the getters return 0 or an empty array (lines 8980-8995). Text therefore does not shrink. Real uniform auto-size is separate work and is not in this input.

### java.lang.Byte / Character / Double / Float / Integer / Long / Short -> libcore/luni/src/main.4.2.2/java/java/lang/<Name>.java   [L]
- Each class needs one constant, values from `current.txt`:
  ```java
  // Byte.java
  public static final int BYTES = 1;
  // Character.java
  public static final int BYTES = 2;
  // Double.java
  public static final int BYTES = 8;
  // Float.java
  public static final int BYTES = 4;
  // Integer.java
  public static final int BYTES = 4;
  // Long.java
  public static final int BYTES = 8;
  // Short.java
  public static final int BYTES = 2;
  ```
  These are compile-time constants, so apps inline them (see Read first, item 2).

### java.lang.Class -> libcore/luni/src/main.4.2.2/java/java/lang/Class.java   [L]   (REPLACE stub)
- `public String toGenericString()` | L | The stub at line 1481 returns null. A10 never returns null. | A10: `ref/android-10/libcore/ojluni/src/main/java/java/lang/Class.java:300` (full algorithm; `getTypeParameters` exists at line 1153) | sketch (minimum non-null): `public String toGenericString() { return toString(); } // shortcut: no modifiers or type parameters; upgrade by porting A10 Class.java:300`.

### java.lang.annotation.Repeatable -> libcore/luni/src/main.4.2.2/java/java/lang/annotation/Repeatable.java   [L]   NEW FILE
- type: A10 verbatim, `ref/android-10/libcore/ojluni/src/main/java/java/lang/annotation/Repeatable.java`:
  ```java
  @Documented
  @Retention(RetentionPolicy.RUNTIME)
  @Target(ElementType.ANNOTATION_TYPE)
  public @interface Repeatable { Class<? extends Annotation> value(); }
  ```
  `Documented`, `Retention`, `RetentionPolicy`, `Target`, `ElementType` and `Annotation` exist in our `lang/annotation/`. The runtime does not unwrap containers, so this is a marker type only.

### java.lang.reflect.AnnotatedElement -> libcore/luni/src/main.4.2.2/java/java/lang/reflect/AnnotatedElement.java   [M]
- `<T extends Annotation> T getDeclaredAnnotation(Class<T>)`, `<T extends Annotation> T[] getDeclaredAnnotationsByType(Class<T>)`, `<T extends Annotation> T[] getAnnotationsByType(Class<T>)` | M | A10 has interface defaults. javac 7 has none, so each implementer needs the code. | A10: `ref/android-10/libcore/ojluni/src/main/java/java/lang/reflect/AnnotatedElement.java` | sketch: implement in `Class.java`, `Package.java` and `reflect/AccessibleObject.java` (which covers `Method`, `Field` and `Constructor`):
  ```java
  public <T extends Annotation> T getDeclaredAnnotation(Class<T> annotationClass) {
      for (Annotation a : getDeclaredAnnotations()) {
          if (a.annotationType() == annotationClass) return annotationClass.cast(a);
      }
      return null;
  }
  ```
  The two `...ByType` methods collect matches into a `java.util.ArrayList<T>`, then copy them into `(T[]) java.lang.reflect.Array.newInstance(annotationClass, n)`. `shortcut: no @Repeatable container unwrapping (A10 does it)`.

### java.net.URLClassLoader -> libcore/luni/src/main.4.2.2/java/java/net/URLClassLoader.java   [M]   ADD-STUB
- `public void close() throws IOException` | M | `try`-with-resources on a URLClassLoader currently gets NoSuchMethodError. | A10: `ref/android-10/libcore/ojluni/src/main/java/java/net/URLClassLoader.java:286` (closes jars through `ucp.closeLoaders()`; our class has no `ucp`) | sketch: `public void close() throws IOException { } // shortcut: JarFiles opened by URLJarHandler (line 240, final JarFile jf) stay open; upgrade by tracking and closing them`. Check that `IOException` is imported.

### android.view.autofill.AutofillManager -> frameworks/base/core/java/android/view/autofill/AutofillManager.java   [L]   ADD-STUB
- `getAvailableFieldClassificationAlgorithms()` (non-null List) | `getDefaultFieldClassificationAlgorithm()` | `getNextAutofillId()` | `isFieldClassificationEnabled()` | `notifyViewClicked(View)`. Sketch: return `new java.util.ArrayList<String>()`, `null`, `null`, `false`, and a no-op, in that order.
- Not added (SKIP here): `getUserData()` and `setUserData(UserData)`. `android.service.autofill.UserData` is absent from our tree.
- The class already reports autofill as disabled (`AutofillManager.java:18`). `AutofillId.java` exists.

### BootstrapMethodError -> libcore/luni/src/main.4.2.2/java/java/lang/BootstrapMethodError.java   [L]   ADD-STUB   NEW FILE
- constructors (A10 `current.txt:59186-59190`), sketch:
  ```java
  public class BootstrapMethodError extends LinkageError {
      public BootstrapMethodError() { }
      public BootstrapMethodError(String s) { super(s); }
      public BootstrapMethodError(String s, Throwable cause) { super(s, cause); }
      public BootstrapMethodError(Throwable cause) { super(); initCause(cause); }
  }
  ```
  ART 5.1 never throws it (no invokedynamic). The class only has to exist so that catch clauses resolve.

### NIO.2 exceptions -> libcore/luni/src/main.4.2.2/java/java/nio/channels/<Name>.java   [L]   ADD-STUB   NEW FILES
- `AcceptPendingException`, `AlreadyBoundException`, `ReadPendingException`, `WritePendingException`, `ShutdownChannelGroupException` extend `IllegalStateException`. `IllegalChannelGroupException` extends `IllegalArgumentException`. `InterruptedByTimeoutException` extends `java.io.IOException`. Superclasses from `ref/android-10/libcore/ojluni/src/main/java/java/nio/channels/`.
- Sketch, same pattern for each: `public class AcceptPendingException extends IllegalStateException { public AcceptPendingException() { } }`. I did not check the A10 constructor list for these; the sketch uses no-arg only.
- Only the NIO.2 channels we lack can throw them. The point is that catch clauses resolve.

## SKIP (one line per class)

- android.view.ViewDebug: SKIP scan artifact. `flagMapping`, `indexMapping` and `mapping` are elements of nested annotations, not members (3 items).
- android.view.ViewTreeObserver: SKIP needs `java.util.function.Consumer`, which is absent. Becomes ADD-STUB (no-op add and remove) once a Consumer decision is made (2 items).
- android.view.autofill.AutofillValue: SKIP no autofill service on this ROM, so no AutofillValue is ever created. Parcel plumbing is not worth it (3 items).
- android.view.inputmethod.InputMethodManager: SKIP annotation artifact `@RequiresPermission` (1 item).
- android.view.textclassifier.ConversationAction: SKIP annotation artifact `@FloatRange` (1 item).
- android.view.textclassifier.ConversationActions.Message: SKIP `getReferenceTime` returns `java.time.ZonedDateTime`, absent (1 item).
- android.view.textclassifier.ConversationActions.Message.Builder: SKIP `setReferenceTime(ZonedDateTime)`, absent (1 item).
- android.view.textclassifier.ConversationActions.Request: SKIP annotation artifact `@IntRange` (1 item).
- android.view.textclassifier.TextClassification: SKIP annotation artifacts `@FloatRange` and `@IntRange` (2 items).
- android.view.textclassifier.TextClassification.Request: SKIP `getReferenceTime` takes `ZonedDateTime`, absent. `@IntRange` is an artifact (2 items).
- android.view.textclassifier.TextClassification.Request.Builder: SKIP `setReferenceTime(ZonedDateTime)`, absent (1 item).
- android.view.textclassifier.TextLanguage: SKIP annotation artifacts (2 items).
- android.view.textclassifier.TextLinks: SKIP `apply(...)` takes `java.util.function.Function`, absent (1 item).
- android.view.textclassifier.TextLinks.TextLink: SKIP annotation artifact `@FloatRange` (1 item).
- android.view.textclassifier.TextSelection: SKIP annotation artifacts (2 items).
- android.view.textclassifier.TextSelection.Request: SKIP annotation artifact `@IntRange` (1 item).
- android.widget.AbsListView: SKIP annotation artifact `@ExportedProperty` (1 item).
- android.widget.NumberPicker: SKIP annotation artifact `@FloatRange` (1 item).
- android.widget.ProgressBar: SKIP annotation artifact `@ExportedProperty` (1 item).
- android.widget.ToggleButton: SKIP annotation artifact `@FloatRange` (1 item).
- android.widget.ViewFlipper: SKIP annotation artifact `@IntRange` (1 item).
- dalvik.bytecode.Opcodes: SKIP dex-tool constants 250-255 for invoke-polymorphic, invoke-custom and method-handle opcodes. ART 5.1 does not execute them (6 items).
- java.awt.font.NumericShaper and NumericShaper.Range: SKIP AWT class, not part of the Android app API. Covers `getRangeSet` and the nested `Range` (2 items).
- java.lang.annotation.Native: SKIP `SOURCE`-retention annotation, never present in class files (1 item).
- java.net.ProtocolFamily, SocketOption, StandardProtocolFamily, StandardSocketOptions: SKIP NIO.2 socket types. Their only consumers are channel `setOption` methods, which we lack (4 items).
- java.nio.channels.AsynchronousByteChannel, AsynchronousChannel, AsynchronousChannelGroup, AsynchronousFileChannel, AsynchronousServerSocketChannel, AsynchronousSocketChannel, CompletionHandler: SKIP async I/O needs native or thread support we lack (7 items).
- java.nio.channels.MembershipKey, MulticastChannel, NetworkChannel: SKIP multicast and NIO.2 interfaces. No channel here implements them (3 items).
- java.nio.channels.spi.AsynchronousChannelProvider: SKIP provider SPI for async channels (1 item).
- java.nio.channels.DatagramChannel, ServerSocketChannel, SocketChannel `setOption`: SKIP needs `java.net.SocketOption` (skipped), plus overrides in each abstract channel (3 items).
- java.security.DomainLoadStoreParameter: SKIP KeyStore domain config needs a keystore backend (1 item).
- java.security.KeyStore.Entry.Attribute, KeyStore.Entry.getAttributes, PKCS12Attribute: SKIP PKCS12 attribute bag, niche. Entry has several implementers (3 items).
- java.security.Principal.implies: SKIP JAAS Subject policy. The interface has many implementers (1 item).
- java.security.cert.CertPathChecker, PKIXReason, CertPathBuilder.getRevocationChecker: SKIP PKIX revocation is not implemented here (3 items).

## Notes (found while checking, not in the input, not edited)

1. **Wrong stub value.** `AccessibilityManager.getRecommendedTimeoutMillis` returns 0 (`AccessibilityManager.java:558`). A10 returns at least `originalTimeout` (`ref/android-10/frameworks/base/core/java/android/view/accessibility/AccessibilityManager.java:895-910`). Fix: `return originalTimeout;`. This matches A10 here, since the UI-timeout settings do not exist on 4.2.2.
2. **Null constants.** Every `AccessibilityNodeInfo.AccessibilityAction` constant is `null` (`AccessibilityNodeInfo.java:1986` onward, for example `ACTION_CLICK`, `ACTION_COLLAPSE`). Any app that uses them gets null. The fix needs real `AccessibilityAction` objects.
3. **Security-relevant stub.** `WebSettings.setMixedContentMode` (line 1411) is a no-op, and `getMixedContentMode` (line 1386) returns 0 (`ALWAYS_ALLOW`). An app that sets `NEVER_ALLOW` reads back `ALWAYS_ALLOW`. The minimal fix stores the value and returns it. Enforcement is still missing, and that should be documented. `setForceDark` is also a no-op, which is harmless.
4. **Null singleton.** `TextClassifier.NO_OP` is null (`TextClassifier.java:17`). A10's `NO_OP` is an object (`ref/android-10/frameworks/base/core/java/android/view/textclassifier/TextClassifier.java:166`).
5. **Blocked types.** `java.time.ZonedDateTime` blocks 4 methods, `java.util.function.Consumer` blocks 2, and `Function` blocks 1. A backport decision would unblock these seven.
6. **Not verified.** Nothing was built, compiled or run in QEMU or the corpus. The dex method budget is tight. This set adds roughly 50 method declarations across framework and libcore, so check the budget before a build.
7. **libcore tree.** `libcore/JavaLibrary.mk` reads `src/main/java`, but `Class.java` exists only under `main.4.2.2` and `libart`. Most of the `java/*` files exist in both `main` and `main.4.2.2`. Confirm which copy is compiled before editing libcore. The paths above use `main.4.2.2`.
