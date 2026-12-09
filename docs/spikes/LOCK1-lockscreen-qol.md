# Spike LOCK1 — Lock-Screen Widgets, PIN Pad & Timeouts Post-C99 (Measure Only)

> **Scope:** Verification-only audit of Android 4.2.2 Keyguard behavior on `GT-I8200Q` (`<device-serial>`, `480×800`, `hdpi` `1.5x`) after `C99` centered the clock/date view (`AC78`). Zero code modifications made.

---

## 1. Lock-Screen Layout & Clock Alignment (`C99` / `HANDOFF #2`)

- **Default `Keyguard` (`Swipe`, `artifacts/shots/c99-lockscreen-verify.png`):**
  - Clock (`10:35`, `42dp`), date (`SUN, DECEMBER 6`, `14dp`), and charging/owner line (`Charging, 99%`) sit centered horizontally with `includeFontPadding=false` (`C99`).
  - Zero right-shift (`layout_gravity=center_horizontal`) and zero clipping inside the portrait `keyguard_status_area` container; emergency carrier banner remains legible at the bottom.
- **Rotation (`config_enableLockScreenRotation`):**
  - `frameworks/base/core/res/res/values/config.xml:527` sets `config_enableLockScreenRotation = false` (no goldenve3g override). Keyguard remains portrait unless `lockscreen.rot_override` is enabled; `layout-land/keyguard_status_area.xml` was also centered in `C99`.

## 2. Lock-Screen Widget Pager (`KeyguardHostView` / `KeyguardWidgetPager`)

- Verified live on `GT-I8200Q`:
  - `user_setup_complete=1`, `shouldEnableAddWidget()=true`, `kg_enable_camera_default_widget=true` (`frameworks/base/core/res/res/values/bools.xml:18`).
  - **Add-widget page (`+`):** Smooth horizontal swipe in the upper widget container (`y=120`, left-to-right `20 -> 440`) flips cleanly to `keyguard_add_widget` (`artifacts/shots/lock1-pin-widget.png`).
  - **Camera widget page:** Swiping right-to-left (`460 -> 20` at `y=120`) launches `CameraWidgetFrame` (`artifacts/shots/lock1-camera-widget.png`, camera preview/shutter/flash controls active).
  - *Note on single-step synthetic swipes:* `KeyguardWidgetPager` (`PagedView`) requires continuous multi-event motion inside the upper widget frame (`y ≈ 120`); 3-point instant drags in the center are absorbed by `SlidingChallengeLayout`.

## 3. PIN Unlock Layout & Timeouts (`KeyguardPINView` / `KeyguardViewMediator`)

- **Setup & PIN pad alignment (`artifacts/shots/lock1-pin-live.png`):**
  - With a PIN active (`lockscreen.password_type=131072`), `KeyguardHostView` shows `C99`'s centered `10:40 / SUN, DECEMBER 6 / Charged` cleanly above the `KeyguardPINView` bouncer with zero overlap or clipping of the input bar, backspace, `0`, or `⏎` submit button.
  - Touch entry (`1, 2, 3, 4, ⏎` on `NumPadKey` targets) unlocked to `Launcher` cleanly.
  - **Pre-existing minor AOSP `480px` width observation:** On `480px` (`320dp`) width, the secondary sub-labels on keys `7` and `9` (`PQRS` -> `P...`, `WXYZ` -> `W...`) ellipsize slightly inside stock `Widget.Button.NumPadKey` (`keyguard_pin_view.xml`). Not a `C99` regression and readable as-is.
- **Timeouts & Brute-Force Lockout (`artifacts/shots/lock1-pin-lockout.png` & `lock1-confirm-pin.png`):**
  - `KeyguardViewMediator.doKeyguardLaterLocked()` honors `Settings.System.SCREEN_OFF_TIMEOUT` (device `600000 ms`) and `Settings.Secure.LOCK_SCREEN_LOCK_AFTER_TIMEOUT` (stock default `5000 ms`, `KEYGUARD_LOCK_AFTER_DELAY_DEFAULT = 5000`), locking after `power` off without delay or regression.
  - Entering 5 wrong PINs (`1111` × 5) sets `lockscreen.lockoutattemptdeadline` in `/data/system/locksettings.db` (`FAILED_ATTEMPTS_BEFORE_TIMEOUT = 5`) and displays the stock modal `"You have incorrectly typed your PIN 5 times. Try again in 30 seconds."` (`lock1-confirm-pin.png`); unlocking succeeds normally once the 30 s cooldown expires.

## 4. Conclusion

- **Zero regressions from `C99`.** Lock-screen widgets (`+` and Camera), PIN bouncer layout, post-screen-off lock timeout, and 5-attempt 30 s lockout all work as expected. No code changes are required (`docs/09 #7` lock-screen QoL clock/PIN/widget check complete).
