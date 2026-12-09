# 09 — Newer-Android features worth adding to 4.2.2 (backlog, 2026-12-06)

User ask (chat, 2026-12-06): "add stuff from newer android versions that we don't have in 4.2.2". Rules: D-012 (app compat > Holo look > footprint), every item opt-in or headless, cost noted in docs/04. Below = candidates for a GT-I8200 (512 MB RAM class), ranked by value ÷ effort. Already done (AC1–AC62, e.g. TLS/CA, multi-dex, SAF bits, microG, split APKs, QS tile choice, menu-key→recents, reboot menu item, camera2 in progress) is not repeated.

| # | Feature (origin) | What the user gets | Size | Type |
|---|------------------|--------------------|------|------|
| 1 | **Flashlight QS tile + `CameraManager.setTorchMode`** (5.0/6.0) | one-tap torch from Quick Settings; apps that call setTorchMode work | S (Camera1 FLASH_MODE_TORCH, ~150 lines; reuses C50 tile list) | opt-in tile |
| 2 | **Do Not Disturb / priority interruptions** (5.0) | silent mode with exceptions, QS tile, apps' `NotificationManager.getCurrentInterruptionFilter` work | M (NotificationManagerService policy + tile) | opt-in |
| 3 | **Screen recording `screenrecord`** (4.4) | `adb shell screenrecord`, apps' MediaProjection-less recording | L (needs MediaCodec input surface = same blocker as scrcpy, see ADB1 tier 3b) | headless |
| 4 | **Heads-up / lock-screen notifications, notification importance, notification channels UI** (5.0/8.0) | Android-5-style notification behaviour; apps' channels show in Settings | L | opt-in |
| 5 | **Runtime-permission API with an actual Settings switch (AppOps)** (6.0, 4.3) | per-app revoke of location/camera/mic/contacts (apps already see grant-at-install semantics) | L (AppOps core + enforcement hooks) | opt-in |
| 6 | **Battery saver / app standby (light Doze)** (5.0/6.0) | longer idle battery on an old cell | M | opt-in |
| 7 | **Multi-user-less "Smart Lock"-style screen-lock options, Pattern + biometric-free** | small lock-screen QoL | S/M | opt-in |
| 8 | **Chromium WebView APK from A10** (AC9, 5.0+) | modern web content in apps | L (size 60-100 MB, RAM) | optional package |
| 9 | **Scoped bits: `MediaStore.Downloads`, `ACTION_OPEN_DOCUMENT_TREE`, `StorageManager` volumes** (5.0-10) | modern file-picker flows | M | headless |
| 10 | **Colour emoji (Noto)** (4.4/8.0) | emoji render in colour | S size, +~10 MB | optional |
| 11 | **Force-dark / dark theme toggle** (10) | system dark mode for supporting apps | M | opt-in |
| 12 | **Gesture navigation (back-swipe)** (9/10) | edge-swipe back on a 4" screen | M | opt-in |

**Status 2026-12-06:** #1 flashlight = C90 (`AC73`), #2 DND = C91 (`AC74`), #10 emoji = C84/C102 (`AC83`), #9 SAF = C92-C95 (`AC75`), #6 battery saver = C96 (`AC76`), #3 `screenrecord` = C101 (`AC82`), #12 gesture nav = C105 (`AC86`), #11 force-dark = C106 (`AC87`), #4 heads-up notifications = C107 (`AC88`), #7 lock-screen QoL clock/PIN/widgets = audited in `docs/spikes/LOCK1-lockscreen-qol.md` (0 regressions after `C99`). Remaining opt-in / optional items: #5 AppOps, #8 Chromium WebView APK.

Recommended first batch (small, visible, low risk): **#1 flashlight, #10 emoji check, #2 DND**; then #9, #11. #3/#8 are big and tied to other blockers.
Needs the user's pick before work starts (chat): which of the above, in what order.
