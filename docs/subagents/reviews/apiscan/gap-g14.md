# apiscan gap-g14
summary: 23 items (23 member lists; 218 names, 3 of them scan artifacts); ADD-REAL 18 (H 3 / M 5 / L 10, counted per class section); ADD-STUB 3 (L 3); SKIP 2

Read-only scan. Nothing edited. Not compiled. Every constant value is copied from `ref/android-10/frameworks/base/api/current.txt`. Target paths are relative to `aosp-art/`.

## Read first

1. **Constants are inlined, so they fix no app crash.** javac copies a literal `static final` int or String into the app's own bytecode (JLS 13.1), so an app built against A10 never reads the field at run time. A missing constant therefore does not raise NoSuchFieldError here. The brief's "constants are HIGH" does not hold. The lines below are verified and paste-ready, but they change nothing for apps built normally. Their only run-time readers are framework code and reflection. Priorities here mean how often apps reference the name, not crash risk. The real app-facing gaps are the methods and constructors, listed in "Gaps outside the input".
2. **Patch route.** All targets are AOSP-tree files under `aosp-art/frameworks/base`. I checked that none has a copy in `overlay/jbr-compat-src` or `aosp-art/jbr-compat-src`. Commit on `jbr-dev`, run `scripts/export-patches`, and add one `docs/04` line per change, with its cost. Constants add no methods and no run-time cost. Each new method adds dex, so keep bodies tiny; the framework dex method limit is tight (per the brief). Several target files carry the `api-stubgen` header. Do not re-run `api-stubgen*.py --apply`, because it deletes hand edits.
3. **Scanner artifacts (3 names, not API).** `m:@RequiresPermission` (StatsLog), `m:@android.view.ViewDebug.ExportedProperty` (View) and `m:@FloatRange` (ViewConfiguration) are annotation tokens. The real members behind them are handled below.
4. **Types used by sketches exist in our tree:** `Typeface` (imported in TypefaceSpan and TextAppearanceSpan), `Drawable`, `Canvas`, `InputManager.getInstance()`, `InputManager.deviceHasKeys(int[])` (InputManager.java:577), `mIm` and `RemoteException`, `InputDevice.SOURCE_ANY`, `InputDevice.mId`, `XmlPullParser.getAttributeNamespace(int)` (`libcore/xml/src/main/java/org/xmlpull/v1/XmlPullParser.java:823`), `android.graphics.BlendMode` (`core/java/android/graphics/BlendMode.java`, a compat-stub enum with 29 constants), `SparseArray`.

## ADD-REAL / ADD-STUB

### android.text.TextUtils -> frameworks/base/core/java/android/text/TextUtils.java   [M] ADD-REAL (constants)
- constants:
```
public static final int SAFE_STRING_FLAG_FIRST_LINE = 4;
public static final int SAFE_STRING_FLAG_SINGLE_LINE = 2;
public static final int SAFE_STRING_FLAG_TRIM = 1;
```
- note: `makeSafeForPresentation(String, int, float, int)` already exists at TextUtils.java:1842, but as a pass-through stub that returns `p0` unchanged. It does no control-character removal, trimming or truncation, so these flags do nothing yet. A10 body is TextUtils.java:2222-2300 (about 70 lines). Its dependencies `Html.fromHtml` and `Preconditions` both exist in our tree. Port it as its own item.

### android.text.style.DynamicDrawableSpan -> frameworks/base/core/java/android/text/style/DynamicDrawableSpan.java   [M] ADD-REAL (constant + draw branch)
- constants:
```
public static final int ALIGN_CENTER = 2;
```
(insert after `ALIGN_BASELINE`, line 46)
- methods: none in the input. The constant needs a draw branch. Without it, `ALIGN_CENTER` silently draws as `ALIGN_BOTTOM`. Sketch, inside `draw()` (ours lines 101-104), replacing the single `if`:
```java
if (mVerticalAlignment == ALIGN_BASELINE) {
    transY -= paint.getFontMetricsInt().descent;
} else if (mVerticalAlignment == ALIGN_CENTER) {
    transY = (bottom - top) / 2 - b.getBounds().height() / 2;
}
```
The formula is copied from A10 DynamicDrawableSpan.java:166-169.

### android.text.style.EasyEditSpan -> frameworks/base/core/java/android/text/style/EasyEditSpan.java   [L] ADD-REAL (constants)
- constants:
```
public static final String EXTRA_TEXT_CHANGED_TYPE = "android.text.style.EXTRA_TEXT_CHANGED_TYPE";
public static final int TEXT_DELETED = 1;
public static final int TEXT_MODIFIED = 2;
```
- note: the class has no `PendingIntent` constructor and no `getPendingIntent()`, `isDeleteEnabled()` or `setDeleteEnabled()` (A10 EasyEditSpan.java:75, 120, 130, 140). The scan did not list them (see Gaps). The constants are inert on their own, since 4.2.2 TextView never dispatches a delete intent.

### android.text.style.QuoteSpan -> frameworks/base/core/java/android/text/style/QuoteSpan.java   [L] ADD-REAL (constants)
- constants:
```
public static final int STANDARD_COLOR = -16776961;
public static final int STANDARD_GAP_WIDTH_PX = 2;
public static final int STANDARD_STRIPE_WIDTH_PX = 2;
```
- note: the values match the existing private `STRIPE_WIDTH` and `GAP_WIDTH` (lines 27-28) and the default `mColor = 0xff0000ff` (line 34). The existing private fields can simply be made public.

### android.text.style.TextAppearanceSpan -> frameworks/base/core/java/android/text/style/TextAppearanceSpan.java   [L] ADD-STUB (method)
- methods: `@Nullable public android.graphics.Typeface getTypeface();` | L | returns the font-resource Typeface. A10 returns null for family-name spans (A10 TextAppearanceSpan.java:216, `mTypeface = null` in the family constructor). Typeface objects only come from font resources, which 4.2.2 cannot load. Our class keeps a family String (line 33). | sketch:
```java
/** jbr [compat stub]: API 26 method. Font-resource Typeface is unsupported on 4.2.2; null matches A10 for family-name spans. */
public Typeface getTypeface() { return null; }
```

### android.text.style.TypefaceSpan -> frameworks/base/core/java/android/text/style/TypefaceSpan.java   [L] ADD-REAL (method)
- methods: `@Nullable public android.graphics.Typeface getTypeface();` | L | returns the Typeface given to the Typeface constructor, and null for the family-name constructor. This matches A10 TypefaceSpan.java:68-92 and 141-142. | sketch:
```java
public Typeface getTypeface() { return mJbrTypeface; }
```
`mJbrTypeface` is set only in the Typeface constructor (line 39), and `Typeface` is imported at line 20.

### android.transition.Transition -> frameworks/base/core/java/android/transition/Transition.java   [L] ADD-STUB (method)
- methods: `public void setMatchOrder(int... matches)` | L | A10 validates the array and stores it for matching (A10 Transition.java:493-506). Our whole class is a compat stub with no matching, so storing it would do nothing. Default behaviour only. | sketch:
```java
public void setMatchOrder(int... p0) {  }
```
- note: the MATCH_* constants already match A10 (ours 1, 2, 3, 4; lines 10-13). This is a generated-stub file, so the edit must go through the patch route.

### android.util.AttributeSet -> frameworks/base/core/java/android/util/AttributeSet.java   [L] ADD-REAL (method, 1 implementer)
- methods: `String getAttributeNamespace(int index)` | L | namespace of the attribute at `index`, or null. A10 declares it as a default method that returns null (A10 AttributeSet.java:84-87). javac 7 has no default methods, so it is abstract here. | sketch:
```java
// AttributeSet.java, interface, next to getAttributeName(int):
public String getAttributeNamespace(int index);
// XmlPullAttributes.java, class XmlPullAttributes implements AttributeSet (line 28):
public String getAttributeNamespace(int index) { return mParser.getAttributeNamespace(index); }
```
- implementers: `XmlBlock.Parser` already has it (XmlBlock.java:177), since `XmlResourceParser extends XmlPullParser, AttributeSet` (XmlResourceParser.java:29). `XmlPullAttributes` is the only other implementer in the framework tree. The layoutlib bridge classes also implement it, but they are not in the framework build. The compile will confirm this.

### android.util.DisplayMetrics -> frameworks/base/core/java/android/util/DisplayMetrics.java   [H] ADD-REAL (constants)
- constants (insert after `DENSITY_XXHIGH`, line 74):
```
public static final int DENSITY_140 = 140;
public static final int DENSITY_180 = 180;
public static final int DENSITY_200 = 200;
public static final int DENSITY_220 = 220;
public static final int DENSITY_260 = 260;
public static final int DENSITY_280 = 280;
public static final int DENSITY_300 = 300;
public static final int DENSITY_340 = 340;
public static final int DENSITY_360 = 360;
public static final int DENSITY_400 = 400;
public static final int DENSITY_420 = 420;
public static final int DENSITY_440 = 440;
public static final int DENSITY_450 = 450;
public static final int DENSITY_560 = 560;
public static final int DENSITY_600 = 600;
public static final int DENSITY_XXXHIGH = 640;
```
- note: H only for `DENSITY_XXXHIGH` (the xxxhdpi bucket). The other buckets are L.

### android.util.TypedValue -> frameworks/base/core/java/android/util/TypedValue.java   [L] ADD-REAL (constants)
- constants (beside `TYPE_NULL`, line 25):
```
public static final int DATA_NULL_EMPTY = 1;
public static final int DATA_NULL_UNDEFINED = 0;
```

### android.view.ActionMode -> frameworks/base/core/java/android/view/ActionMode.java   [L] ADD-REAL (constants)
- constants:
```
public static final int DEFAULT_HIDE_DURATION = -1;
public static final int TYPE_FLOATING = 1;
public static final int TYPE_PRIMARY = 0;
```
- note: `getType()` (line 368) returns 0, and `hide(long)` (line 373) and `setType(int)` (line 388) are no-op stubs. The values are consistent with the stubs. `TYPE_FLOATING` gets no floating behaviour.

### android.view.Display -> frameworks/base/core/java/android/view/Display.java   [M] ADD-REAL (constants)
- constants:
```
public static final int FLAG_PRESENTATION = 8;
public static final int FLAG_PRIVATE = 4;
public static final int FLAG_ROUND = 16;
public static final int INVALID_DISPLAY = -1;
public static final int STATE_DOZE = 3;
public static final int STATE_DOZE_SUSPEND = 4;
public static final int STATE_OFF = 1;
public static final int STATE_ON = 2;
public static final int STATE_ON_SUSPEND = 6;
public static final int STATE_UNKNOWN = 0;
public static final int STATE_VR = 5;
```
- note: `getState()` (line 770) is a stub that returns 0, which is `STATE_UNKNOWN`. So `getState() == STATE_ON` is false for every app. Returning `STATE_ON` for a foreground app is a behaviour decision, so I did not propose it as a sketch. The FLAG_* values are only used by DisplayManager-created displays.

### android.view.HapticFeedbackConstants -> frameworks/base/core/java/android/view/HapticFeedbackConstants.java   [M] ADD-REAL (constants)
- constants:
```
public static final int CLOCK_TICK = 4;
public static final int CONTEXT_CLICK = 6;
public static final int KEYBOARD_PRESS = 3;
public static final int KEYBOARD_RELEASE = 7;
public static final int TEXT_HANDLE_MOVE = 9;
public static final int VIRTUAL_KEY_RELEASE = 8;
```
- note, verified: `PhoneWindowManager.performHapticFeedbackLw` (`aosp-art/frameworks/base/policy/src/com/android/internal/policy/impl/PhoneWindowManager.java`) switches on LONG_PRESS, VIRTUAL_KEY, KEYBOARD_TAP and the SAFE_MODE ids. Its default case returns false. `KEYBOARD_PRESS` = 3 equals `KEYBOARD_TAP` in A10 (api/current.txt:48816), so it already vibrates. The other new ids are silent no-ops with no crash.

### android.view.InputDevice -> frameworks/base/core/java/android/view/InputDevice.java   [L] ADD-REAL (constants + method)
- constants:
```
public static final int SOURCE_BLUETOOTH_STYLUS = 49154;
public static final int SOURCE_CLASS_NONE = 0;
public static final int SOURCE_HDMI = 33554433;
public static final int SOURCE_MOUSE_RELATIVE = 131076;
public static final int SOURCE_ROTARY_ENCODER = 4194304;
public static final int SOURCE_TOUCH_NAVIGATION = 2097152;
```
- methods: `public boolean[] hasKeys(int... keys)` | L | per-device key query. A10 delegates to `InputManager.getInstance().deviceHasKeys(mId, keys)` (A10 InputDevice.java:679-681). Ours has only the device-less `deviceHasKeys(int[])`. The run-time path already exists: `InputManagerService.hasKeys` (line 407) calls the native `nativeHasKeys` (lines 164, 416). | sketch:
```java
// InputManager.java, beside deviceHasKeys(int[]) (line 577):
public boolean[] deviceHasKeys(int deviceId, int[] keyCodes) {
    boolean[] ret = new boolean[keyCodes.length];
    try { mIm.hasKeys(deviceId, InputDevice.SOURCE_ANY, keyCodes, ret); } catch (RemoteException e) { }
    return ret;
}
// InputDevice.java:
public boolean[] hasKeys(int... keys) { return InputManager.getInstance().deviceHasKeys(mId, keys); }
```

### android.view.KeyEvent -> frameworks/base/core/java/android/view/KeyEvent.java   [H] ADD-REAL (constants)
- constants (all verified against A10; none of the values collides with the existing KEYCODE values, whose maximum is 215):
```
public static final int KEYCODE_11 = 227;
public static final int KEYCODE_12 = 228;
public static final int KEYCODE_ALL_APPS = 284;
public static final int KEYCODE_BRIGHTNESS_DOWN = 220;
public static final int KEYCODE_BRIGHTNESS_UP = 221;
public static final int KEYCODE_COPY = 278;
public static final int KEYCODE_CUT = 277;
public static final int KEYCODE_DPAD_DOWN_LEFT = 269;
public static final int KEYCODE_DPAD_DOWN_RIGHT = 271;
public static final int KEYCODE_DPAD_UP_LEFT = 268;
public static final int KEYCODE_DPAD_UP_RIGHT = 270;
public static final int KEYCODE_HELP = 259;
public static final int KEYCODE_LAST_CHANNEL = 229;
public static final int KEYCODE_MEDIA_AUDIO_TRACK = 222;
public static final int KEYCODE_MEDIA_SKIP_BACKWARD = 273;
public static final int KEYCODE_MEDIA_SKIP_FORWARD = 272;
public static final int KEYCODE_MEDIA_STEP_BACKWARD = 275;
public static final int KEYCODE_MEDIA_STEP_FORWARD = 274;
public static final int KEYCODE_MEDIA_TOP_MENU = 226;
public static final int KEYCODE_NAVIGATE_IN = 262;
public static final int KEYCODE_NAVIGATE_NEXT = 261;
public static final int KEYCODE_NAVIGATE_OUT = 263;
public static final int KEYCODE_NAVIGATE_PREVIOUS = 260;
public static final int KEYCODE_PAIRING = 225;
public static final int KEYCODE_PASTE = 279;
public static final int KEYCODE_PROFILE_SWITCH = 288;
public static final int KEYCODE_REFRESH = 285;
public static final int KEYCODE_SLEEP = 223;
public static final int KEYCODE_SOFT_SLEEP = 276;
public static final int KEYCODE_STEM_1 = 265;
public static final int KEYCODE_STEM_2 = 266;
public static final int KEYCODE_STEM_3 = 267;
public static final int KEYCODE_STEM_PRIMARY = 264;
public static final int KEYCODE_SYSTEM_NAVIGATION_DOWN = 281;
public static final int KEYCODE_SYSTEM_NAVIGATION_LEFT = 282;
public static final int KEYCODE_SYSTEM_NAVIGATION_RIGHT = 283;
public static final int KEYCODE_SYSTEM_NAVIGATION_UP = 280;
public static final int KEYCODE_THUMBS_DOWN = 287;
public static final int KEYCODE_THUMBS_UP = 286;
public static final int KEYCODE_TV_ANTENNA_CABLE = 242;
public static final int KEYCODE_TV_AUDIO_DESCRIPTION = 252;
public static final int KEYCODE_TV_AUDIO_DESCRIPTION_MIX_DOWN = 254;
public static final int KEYCODE_TV_AUDIO_DESCRIPTION_MIX_UP = 253;
public static final int KEYCODE_TV_CONTENTS_MENU = 256;
public static final int KEYCODE_TV_DATA_SERVICE = 230;
public static final int KEYCODE_TV_INPUT_COMPONENT_1 = 249;
public static final int KEYCODE_TV_INPUT_COMPONENT_2 = 250;
public static final int KEYCODE_TV_INPUT_COMPOSITE_1 = 247;
public static final int KEYCODE_TV_INPUT_COMPOSITE_2 = 248;
public static final int KEYCODE_TV_INPUT_HDMI_1 = 243;
public static final int KEYCODE_TV_INPUT_HDMI_2 = 244;
public static final int KEYCODE_TV_INPUT_HDMI_3 = 245;
public static final int KEYCODE_TV_INPUT_HDMI_4 = 246;
public static final int KEYCODE_TV_INPUT_VGA_1 = 251;
public static final int KEYCODE_TV_MEDIA_CONTEXT_MENU = 257;
public static final int KEYCODE_TV_NETWORK = 241;
public static final int KEYCODE_TV_NUMBER_ENTRY = 234;
public static final int KEYCODE_TV_RADIO_SERVICE = 232;
public static final int KEYCODE_TV_SATELLITE = 237;
public static final int KEYCODE_TV_SATELLITE_BS = 238;
public static final int KEYCODE_TV_SATELLITE_CS = 239;
public static final int KEYCODE_TV_SATELLITE_SERVICE = 240;
public static final int KEYCODE_TV_TELETEXT = 233;
public static final int KEYCODE_TV_TERRESTRIAL_ANALOG = 235;
public static final int KEYCODE_TV_TERRESTRIAL_DIGITAL = 236;
public static final int KEYCODE_TV_TIMER_PROGRAMMING = 258;
public static final int KEYCODE_TV_ZOOM_MODE = 255;
public static final int KEYCODE_VOICE_ASSIST = 231;
public static final int KEYCODE_WAKEUP = 224;
```
- priority inside the class: H = `KEYCODE_COPY`, `KEYCODE_CUT`, `KEYCODE_PASTE`, `KEYCODE_MEDIA_SKIP_FORWARD`, `KEYCODE_MEDIA_SKIP_BACKWARD`. M = media step and audio-track keys, `KEYCODE_SLEEP`, `KEYCODE_WAKEUP`, `KEYCODE_HELP`, `KEYCODE_REFRESH`, `KEYCODE_VOICE_ASSIST`, the NAVIGATE_* and SYSTEM_NAVIGATION_* keys. L = the rest.
- note: `keyCodeToString()` (line 2800) falls back to a decimal string for codes missing from the table. Add a symbolic name for each new code in `populateKeycodeSymbolicNames()` (lines 647-648), one line each: `names.append(KEYCODE_COPY, "KEYCODE_COPY");`. Nothing in 4.2.2 input generates most of these codes.

### android.view.Menu -> frameworks/base/core/java/android/view/Menu.java   [L] ADD-REAL (constant)
- constants:
```
public static final int SUPPORTED_MODIFIERS_MASK = 69647;
```
- note: literal copied from A10 api/current.txt. It is a constant-only change with no behaviour.

### android.view.MenuItem -> frameworks/base/core/java/android/view/MenuItem.java   [L] ADD-STUB (methods)
- methods:
  - `@Nullable public default android.graphics.BlendMode getIconTintBlendMode();` | L | returns null, meaning no BlendMode tint is stored. | `public BlendMode getIconTintBlendMode() { return null; }`
  - `@NonNull public default android.view.MenuItem setIconTintBlendMode(@Nullable android.graphics.BlendMode);` | L | returns `this` and applies no tint, so icons keep their own colours. | `public MenuItem setIconTintBlendMode(BlendMode blendMode) { return this; }`
- sketch (javac 7 has no default methods, so both implementers must get the methods too):
```java
// MenuItem.java, interface (needs import android.graphics.BlendMode too):
public BlendMode getIconTintBlendMode();
public MenuItem setIconTintBlendMode(BlendMode blendMode);
// core/java/com/android/internal/view/menu/MenuItemImpl.java (line 38) and ActionMenuItem.java (line 31):
// add: import android.graphics.BlendMode;
public BlendMode getIconTintBlendMode() { return null; }
public MenuItem setIconTintBlendMode(BlendMode blendMode) { return this; }
```
- note: `BlendMode` exists as a compat-stub enum in our tree. A real version could map the 17 names that `BlendMode` and `PorterDuff.Mode` share onto the existing `setIconTintMode`. I did not do that here.

### android.view.MotionEvent -> frameworks/base/core/java/android/view/MotionEvent.java   [M] ADD-REAL (constants)
- constants:
```
public static final int ACTION_BUTTON_PRESS = 11;
public static final int ACTION_BUTTON_RELEASE = 12;
public static final int AXIS_RELATIVE_X = 27;
public static final int AXIS_RELATIVE_Y = 28;
public static final int AXIS_SCROLL = 26;
public static final int BUTTON_STYLUS_PRIMARY = 32;
public static final int BUTTON_STYLUS_SECONDARY = 64;
public static final int CLASSIFICATION_AMBIGUOUS_GESTURE = 1;
public static final int CLASSIFICATION_DEEP_PRESS = 2;
public static final int CLASSIFICATION_NONE = 0;
public static final int FLAG_WINDOW_IS_PARTIALLY_OBSCURED = 2;
```
- note, verified free in our file: ACTION values stop at 10 (`ACTION_HOVER_EXIT`), AXIS values run 0-25 and then 32-47 (AXIS_GENERIC), BUTTON values are 1, 2, 4, 8, 16 (`BUTTON_FORWARD`, line 1192), and the only FLAG values are 1 and `0x80000000`. `getClassification()` (line 3604) returns 0, which matches `CLASSIFICATION_NONE`. The 4.2.2 input path never produces `ACTION_BUTTON_*` events.

### android.view.PointerIcon -> frameworks/base/core/java/android/view/PointerIcon.java   [L] ADD-REAL (constants)
- constants:
```
public static final int TYPE_ALIAS = 1010;
public static final int TYPE_ALL_SCROLL = 1013;
public static final int TYPE_ARROW = 1000;
public static final int TYPE_CELL = 1006;
public static final int TYPE_CONTEXT_MENU = 1001;
public static final int TYPE_COPY = 1011;
public static final int TYPE_CROSSHAIR = 1007;
public static final int TYPE_DEFAULT = 1000;
public static final int TYPE_GRAB = 1020;
public static final int TYPE_GRABBING = 1021;
public static final int TYPE_HAND = 1002;
public static final int TYPE_HELP = 1003;
public static final int TYPE_HORIZONTAL_DOUBLE_ARROW = 1014;
public static final int TYPE_NO_DROP = 1012;
public static final int TYPE_NULL = 0;
public static final int TYPE_TEXT = 1008;
public static final int TYPE_TOP_LEFT_DIAGONAL_DOUBLE_ARROW = 1017;
public static final int TYPE_TOP_RIGHT_DIAGONAL_DOUBLE_ARROW = 1016;
public static final int TYPE_VERTICAL_DOUBLE_ARROW = 1015;
public static final int TYPE_VERTICAL_TEXT = 1009;
public static final int TYPE_WAIT = 1004;
public static final int TYPE_ZOOM_IN = 1018;
public static final int TYPE_ZOOM_OUT = 1019;
```
- note: our class uses the `STYLE_*` names (lines 45-57) with the same numbers. `TYPE_*` is the A10 public name set. Unmapped values fall back to the default arrow through the existing `styleIndex == 0` path in `getSystemIcon` (PointerIcon.java:114-130), so nothing crashes. Per-type icons need resource mapping, which is a separate item.

### android.view.View -> frameworks/base/core/java/android/view/View.java   [H] ADD-REAL (constants; 4 DRAG_FLAG lines on HOLD)
- constants:
```
public static final int ACCESSIBILITY_LIVE_REGION_ASSERTIVE = 2;
public static final int ACCESSIBILITY_LIVE_REGION_NONE = 0;
public static final int ACCESSIBILITY_LIVE_REGION_POLITE = 1;
public static final int AUTOFILL_FLAG_INCLUDE_NOT_IMPORTANT_VIEWS = 1;
public static final String AUTOFILL_HINT_CREDIT_CARD_EXPIRATION_DATE = "creditCardExpirationDate";
public static final String AUTOFILL_HINT_CREDIT_CARD_EXPIRATION_DAY = "creditCardExpirationDay";
public static final String AUTOFILL_HINT_CREDIT_CARD_EXPIRATION_MONTH = "creditCardExpirationMonth";
public static final String AUTOFILL_HINT_CREDIT_CARD_EXPIRATION_YEAR = "creditCardExpirationYear";
public static final String AUTOFILL_HINT_CREDIT_CARD_NUMBER = "creditCardNumber";
public static final String AUTOFILL_HINT_CREDIT_CARD_SECURITY_CODE = "creditCardSecurityCode";
public static final String AUTOFILL_HINT_EMAIL_ADDRESS = "emailAddress";
public static final String AUTOFILL_HINT_NAME = "name";
public static final String AUTOFILL_HINT_PASSWORD = "password";
public static final String AUTOFILL_HINT_PHONE = "phone";
public static final String AUTOFILL_HINT_POSTAL_ADDRESS = "postalAddress";
public static final String AUTOFILL_HINT_POSTAL_CODE = "postalCode";
public static final String AUTOFILL_HINT_USERNAME = "username";
public static final int AUTOFILL_TYPE_DATE = 4;
public static final int AUTOFILL_TYPE_LIST = 3;
public static final int AUTOFILL_TYPE_NONE = 0;
public static final int AUTOFILL_TYPE_TEXT = 1;
public static final int AUTOFILL_TYPE_TOGGLE = 2;
public static final int DRAG_FLAG_OPAQUE = 512;
public static final int FOCUSABLE_AUTO = 16;
public static final int IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS = 4;
public static final int IMPORTANT_FOR_AUTOFILL_AUTO = 0;
public static final int IMPORTANT_FOR_AUTOFILL_NO = 2;
public static final int IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS = 8;
public static final int IMPORTANT_FOR_AUTOFILL_YES = 1;
public static final int IMPORTANT_FOR_AUTOFILL_YES_EXCLUDE_DESCENDANTS = 4;
public static final int SCROLL_AXIS_HORIZONTAL = 1;
public static final int SCROLL_AXIS_NONE = 0;
public static final int SCROLL_AXIS_VERTICAL = 2;
public static final int SCROLL_INDICATOR_BOTTOM = 2;
public static final int SCROLL_INDICATOR_END = 32;
public static final int SCROLL_INDICATOR_LEFT = 4;
public static final int SCROLL_INDICATOR_RIGHT = 8;
public static final int SCROLL_INDICATOR_START = 16;
public static final int SCROLL_INDICATOR_TOP = 1;
public static final int SYSTEM_UI_FLAG_IMMERSIVE = 2048;
public static final int SYSTEM_UI_FLAG_IMMERSIVE_STICKY = 4096;
public static final int SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR = 16;
public static final int SYSTEM_UI_FLAG_LIGHT_STATUS_BAR = 8192;
public static final int TEXT_DIRECTION_FIRST_STRONG_LTR = 6;
public static final int TEXT_DIRECTION_FIRST_STRONG_RTL = 7;
```
- priority inside the class: H = the four `SYSTEM_UI_FLAG_*` lines. M = the two `TEXT_DIRECTION_FIRST_STRONG_*` lines. L = the rest.
- note, immersive: `setSystemUiVisibility` (View.java:16192) stores the bits and passes them on. Nothing in the 4.2.2 policy acts on the new bits, so apps using immersive mode still get the normal bars. The constants do not change that. Mapping immersive to the existing `HIDE_NAVIGATION | FULLSCREEN` in PhoneWindowManager is a separate behaviour item. I did not verify that mapping.
- note, text direction: `setTextDirection` (line 16844) stores the raw value in its 3-bit field, so 6 and 7 fit. `PFLAG2_TEXT_DIRECTION_FLAGS` (line 1938) is only indexed for the XML attribute, which carries 0-5. Whether resolution handles 6 and 7 is not checked.
- note, AUTOFILL_* and the IMPORTANT_FOR_AUTOFILL_* values: `setImportantForAutofill`, `setAutofillHints` and `setFocusable(int)` are all empty compat stubs (View.java:19281-19388), so these values have no behaviour behind them. The same applies to `setAccessibilityLiveRegion(int)` (line 19281).
- **HOLD, do not paste yet (value conflict, see Gaps 1):** `DRAG_FLAG_GLOBAL_URI_READ = 1`, `DRAG_FLAG_GLOBAL_URI_WRITE = 2`, `DRAG_FLAG_GLOBAL_PERSISTABLE_URI_PERMISSION = 64`, `DRAG_FLAG_GLOBAL_PREFIX_URI_PERMISSION = 128`. Our `DRAG_FLAG_GLOBAL` is 1 (View.java:3098), and A10 uses 256.

### android.view.ViewConfiguration -> frameworks/base/core/java/android/view/ViewConfiguration.java   [L] ADD-REAL (value fix to an existing stub, no constants)
- methods: `public static float getAmbiguousGestureMultiplier()` | L | the method exists but returns 0 (line 759). A10 returns `AMBIGUOUS_GESTURE_MULTIPLIER = 2f` (A10 ViewConfiguration.java:300 and 965-967). Nothing in our tree calls it, but an app that does gets 0. | sketch:
```java
public static float getAmbiguousGestureMultiplier() { return 2f; }   // was "return 0;"; A10 value
```
- scanner note: the input token `m:@FloatRange` is the annotation, not the method. The method is already present.

## SKIP (one line per class: reason)
- android.util.StatsLog: system-only. `logBinaryPushStateChanged` requires DUMP and PACKAGE_USAGE_STATS, which third-party apps cannot hold, and it is backed by statsd. Our compat class already exists with stub bodies that return false (StatsLog.java:9-13), so nothing needs adding. The `m:@RequiresPermission` token is an annotation.
- android.view.SurfaceHolder.Callback2: `surfaceRedrawNeededAsync` is an A10 default method. Our SurfaceView never calls it, javac 7 cannot add a default method, and an abstract method would break every implementer. Niche, so SKIP.

## Gaps outside the input (found while checking; not added)
1. **DRAG_FLAG_GLOBAL value conflict (decision needed; highest impact here).** Our `View.DRAG_FLAG_GLOBAL` is 1 (View.java:3098). A10 is 256 (A10 api/current.txt:50695), and 1 is its `DRAG_FLAG_GLOBAL_URI_READ`. `DragState` tests the bit at lines 213 and 314 using our value. So an app compiled against A10 that passes `DRAG_FLAG_GLOBAL` (inlined as 256) appears to get a local-only drag. Fix direction: set `DRAG_FLAG_GLOBAL = 256` and update `DragState`. That changes the meaning for apps compiled against 4.2.2, so it needs a decision in docs/06. I did not run it.
2. **`ViewConfiguration.getAmbiguousGestureMultiplier()` returns 0.** The one-line fix is in the item above.
3. **`EasyEditSpan` constructor and methods missing.** `EasyEditSpan(PendingIntent)`, `getPendingIntent()`, `isDeleteEnabled()` and `setDeleteEnabled(boolean)` are absent (A10 EasyEditSpan.java:75, 120, 130, 140). A call throws NoSuchMethodError. The scan checked only constants for this class.
4. **`Display.getState()` returns 0 (STATE_UNKNOWN)** at Display.java:770. Any app that compares it with STATE_ON gets false.
5. **`TextUtils.makeSafeForPresentation` is a pass-through stub** (TextUtils.java:1842). Control characters and newlines reach the caller untouched. The real port is roughly 70 lines (A10 lines 2222-2300).
6. **Scanner: annotated lines.** Lines that begin with an annotation are parsed as method names. That produced the 3 fake names above. I spot-checked 16 View getters from that list (for example `getElevation`, `getZ`, `isFocusedByDefault`, `getSolidColor`, `isKeyboardNavigationCluster`, `getImportantForAutofill`), and all 16 exist in our View. The scanner should strip leading annotations before matching `m:` names. The scanner also does not check constructors or methods the input omits. Gap 3 is one example.
7. **Compat stubs.** Many View methods exist only as empty compat stubs. New constants next to them change no behaviour. This matches the `jbr [compat stub]` policy, but it limits what these constants can do.

## Not done
- No edit to any source file, no compile, no test run. Read-only scan as briefed.
- The `m:` values were checked against A10 `api/current.txt` (public API), not against hidden or system APIs.
