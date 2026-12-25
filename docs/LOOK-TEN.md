# Second look "Ten": Android 10 design, as light as Holo

User request, 2026-12-25: "we keep holo mode but we would give a second mode, that would make it look like Android 10 Design But lightweight as Android holo".

## Rules
- **Holo stays the default.** The look is one switch: Settings > JB-Reborn > Look (Holo / Ten light / Ten dark). Switched off, nothing changes: no extra memory, no slower start.
- **Look of Android 10, cost of Holo:** flat colours, one accent colour, round corners, own simple line icons, Roboto weights that are already there. **No** live shadows (a 1 px line or a pre-drawn nine-patch edge instead), no blur, no large bitmaps, no per-frame colour work. Ripple only where it already exists cheaply.
- Third-party apps keep the theme they ask for: AppCompat and Material apps bring their own look; `Theme.Holo` stays Holo. Only `Theme.DeviceDefault`, `Theme.Material` (maps to Holo today) and the system's own apps follow the switch.
- Drawings are our own or from AOSP (Apache-2.0); no Google fonts or trademarks (Product Sans, Google logo).

## Limits to prove with `tests/perf/measure.sh` (Ten against Holo on the same build)
Scrolling median 16.5 ms and janky frames within noise; cold starts within 3 %; SystemUI private dirty at most +1 MB, other processes +0.2 MB; phone start +0.3 s at most; system image at most +3 MB.

## Order
1. Mechanism: how the switch selects other framework resources without copying them into every process (styles chosen at theme resolution, or a framework overlay package with idmap as 4.2's AssetManager already knows), live or after a restart of the system interface.
2. Framework: colours, styles, buttons, switches, check boxes, dialogs, lists, tabs, action bar, text fields, progress, dark and light.
3. System interface: notification shade with cards and a row of round quick settings, status bar icons, volume panel at the side, power menu, recents, lock screen, gesture bar, rotation suggestion.
4. Apps: Settings, launcher (round icons, app drawer by swipe up), then Contacts, Phone, Messaging, Clock, Calculator, Calendar, Files.
5. Media notifications with the cover's colour (one small colour count per new cover, not per frame).
