#!/usr/bin/env python3
"""C45 (user request 2026-12-04): Settings > "JB-Reborn" category for the ROM's opt-in QoL features; first option:
"Menu button opens recent apps" (Settings.System jbr_menu_key_recents, default 0 = stock).
- PhoneWindowManager.interceptKeyBeforeDispatching: with the option on, a menu-key press (not on the keyguard) toggles recent apps.
- ViewConfiguration: with the option on, hasPermanentMenuKey() is false, so action bars show the overflow (3-dot) button like
  4.4+ phones (otherwise apps' menus would become unreachable). Per process: apps pick it up when they restart.
- packages/apps/Settings: JbrSettings fragment (NEW file from overlay/jbr-settings-src) + header in the SYSTEM section.
Apply when no build uses the tree; commit on jbr-dev in frameworks/base and packages/apps/Settings."""
import os, shutil
T = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
M = "jbr [C45]"
def edit(rel, old, new, marker):
    p = T + rel; s = open(p).read()
    if marker in s: print("already:", rel); return
    assert old in s, (rel, old[:70]); open(p, "w").write(s.replace(old, new, 1)); print("patched:", rel)
edit("frameworks/base/policy/src/com/android/internal/policy/impl/PhoneWindowManager.java",
"""        } else if (keyCode == KeyEvent.KEYCODE_MENU) {
            // Hijack modified menu keys for debugging features
""",
"""        } else if (keyCode == KeyEvent.KEYCODE_MENU) {
            // """ + M + """: Settings > JB-Reborn "Menu button opens recent apps" (Android 4.4+ phone behaviour); not on the keyguard
            if (!keyguardOn && Settings.System.getIntForUser(mContext.getContentResolver(),
                    "jbr_menu_key_recents", 0, UserHandle.USER_CURRENT) == 1) {
                if (!down && !canceled) {
                    sendCloseSystemWindows(SYSTEM_DIALOG_REASON_RECENT_APPS);
                    try {
                        IStatusBarService statusbar = getStatusBarService();
                        if (statusbar != null) {
                            statusbar.toggleRecentApps();
                        }
                    } catch (RemoteException e) {
                        Slog.e(TAG, "RemoteException when showing recent apps", e);
                        mStatusBarService = null;
                    }
                }
                return -1;
            }
            // Hijack modified menu keys for debugging features
""", M)
edit("frameworks/base/core/java/android/view/ViewConfiguration.java",
"""            } catch (RemoteException ex) {
                sHasPermanentMenuKey = false;
            }
        }
""",
"""            } catch (RemoteException ex) {
                sHasPermanentMenuKey = false;
            }
        }
        // """ + M + """: menu key remapped to recents (Settings > JB-Reborn) -> apps must show their overflow button
        if (sHasPermanentMenuKey && context != null) {
            try {
                if (android.provider.Settings.System.getInt(context.getContentResolver(), "jbr_menu_key_recents", 0) == 1) {
                    sHasPermanentMenuKey = false;
                }
            } catch (RuntimeException e) {
                // settings provider not available yet (early system_server): keep the hardware default
            }
        }
""", M)
S = "packages/apps/Settings/"
shutil.copy("/Volumes/Android-Source/overlay/jbr-settings-src/JbrSettings.java", T + S + "src/com/android/settings/JbrSettings.java"); print("copied JbrSettings.java")
edit(S + "res/xml/settings_headers.xml",
"""    <!-- Development -->
    <header
        android:id="@+id/development_settings\"""",
"""    <!-- """ + M + """: the ROM's opt-in quality-of-life features -->
    <header
        android:id="@+id/jbr_settings"
        android:fragment="com.android.settings.JbrSettings"
        android:icon="@drawable/ic_settings_display"
        android:title="JB-Reborn" />

    <!-- Development -->
    <header
        android:id="@+id/development_settings\"""", M)
print("C45 applied")
