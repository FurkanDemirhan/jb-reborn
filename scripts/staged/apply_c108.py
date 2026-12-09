#!/usr/bin/env python3
"""C108 (docs/04 AC89, PW1 P1): Eliminate screen-OFF Wi-Fi SDIO (mmc2) &
unused magnetometer polling (input7) idle wakeups on GT-I8200Q.
- WifiStateMachine.java: mirror setSuspendOptimizations(true/false) and driver
  unload/delayed-stop to SystemProperties sys.jbr_wifi_ps ("1"/"0") (compiled
  into framework-compat.jar per jbr-compat-classes.list).
- goldenve3g/init.pxa988.rc + configs/wifi/{jbr_wifi_pm.sh,mef.conf,mef_off.conf}:
  stock prebuilt wpa_supplicant ignores DRIVER SETSUSPENDMODE 1, leaving SD8787
  delay_to_ps=1000ms and no firmware MEF filter. On sys.jbr_wifi_ps=1/0, toggle
  mlanutl pscfg (0 5 0 0 10 20 1 <-> 0 1 0 0 10 1000 1), MEF filter (drop
  01:00:5e & 33:33 IPv4/IPv6 multicast in sleep), and interface multicast flag.
- PowerManagerService.java (DisplayBlankerImpl): set /sys/class/input/input7/poll
  ("magnetic_sensor") to 0 when blanking display and restore 200 when unblanking,
  eliminating 5 Hz idle input_polled_device_work with zero screen-on regression.
Apply when no build runs; commit on jbr-dev in frameworks/base and device/samsung/goldenve3g."""
import os

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
FB = R + "/aosp-4.2.2/frameworks/base/"
DEV = R + "/aosp-4.2.2/device/samsung/goldenve3g/"

MEF_CONF = """mefcfg={
\tCriteria=2
\tNumEntries=2
\tmef_entry_0={
\t\tmode=5
\t\taction=0
\t\tfilter_num=1
\t\tRPN=Filter_0
\t\tFilter_0={
\t\t\ttype=0x41
\t\t\trepeat=1
\t\t\tbyte=01:00:5e
\t\t\toffset=0
\t\t}
\t}
\tmef_entry_1={
\t\tmode=5
\t\taction=0
\t\tfilter_num=1
\t\tRPN=Filter_0
\t\tFilter_0={
\t\t\ttype=0x41
\t\t\trepeat=1
\t\t\tbyte=33:33
\t\t\toffset=0
\t\t}
\t}
}
"""

MEF_OFF_CONF = """mefcfg={
\tCriteria=15
\tNumEntries=0
}
"""

JBR_WIFI_PM_SH = """#!/system/bin/sh
# jbr [C108]: Marvell SD8787 Wi-Fi screen-off/screen-on power management
# Stock wpa_supplicant ignores DRIVER SETSUSPENDMODE 1, leaving delay_to_ps=1000ms
# and no firmware multicast filtering (MEF).
/system/bin/ip link show wlan0 >/dev/null 2>&1 || exit 0
case "$1" in
  1)
    /system/bin/mlanutl wlan0 pscfg 0 5 0 0 10 20 1 >/dev/null 2>&1
    /system/bin/mlanutl wlan0 mefcfg /system/etc/wifi/mef.conf >/dev/null 2>&1
    /system/bin/ip link set dev wlan0 multicast off >/dev/null 2>&1
    /system/bin/ip link set dev p2p0 multicast off >/dev/null 2>&1
    ;;
  0)
    /system/bin/ip link set dev p2p0 multicast on >/dev/null 2>&1
    /system/bin/ip link set dev wlan0 multicast on >/dev/null 2>&1
    /system/bin/mlanutl wlan0 mefcfg /system/etc/wifi/mef_off.conf >/dev/null 2>&1
    /system/bin/mlanutl wlan0 pscfg 0 1 0 0 10 1000 1 >/dev/null 2>&1
    ;;
esac
exit 0
"""


def write_new(path, content, mode=None):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if os.path.exists(path) and open(path).read() == content:
        if mode is not None:
            os.chmod(path, mode)
        print("already:", os.path.relpath(path, R))
        return
    open(path, "w").write(content)
    if mode is not None:
        os.chmod(path, mode)
    print("wrote:", os.path.relpath(path, R))


def patch_file(path, marker, edits):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.relpath(path, R))
        return
    for old, new in edits:
        assert s.count(old) == 1, (os.path.relpath(path, R), old[:60], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.relpath(path, R))


def main():
    write_new(DEV + "configs/wifi/mef.conf", MEF_CONF)
    write_new(DEV + "configs/wifi/mef_off.conf", MEF_OFF_CONF)
    write_new(DEV + "configs/wifi/jbr_wifi_pm.sh", JBR_WIFI_PM_SH, 0o755)

    patch_file(
        DEV + "goldenve3g.mk",
        "configs/wifi/jbr_wifi_pm.sh",
        [(
            "# WI-FI\n"
            "PRODUCT_COPY_FILES += \\\n"
            "    $(LOCAL_PATH)/configs/wpa_supplicant.conf:system/etc/wifi/wpa_supplicant.conf",
            "# WI-FI\n"
            "PRODUCT_COPY_FILES += \\\n"
            "    $(LOCAL_PATH)/configs/wpa_supplicant.conf:system/etc/wifi/wpa_supplicant.conf \\\n"
            "    $(LOCAL_PATH)/configs/wifi/mef.conf:system/etc/wifi/mef.conf \\\n"
            "    $(LOCAL_PATH)/configs/wifi/mef_off.conf:system/etc/wifi/mef_off.conf \\\n"
            "    $(LOCAL_PATH)/configs/wifi/jbr_wifi_pm.sh:system/etc/wifi/jbr_wifi_pm.sh",
        )],
    )

    patch_file(
        DEV + "rootdir/init.pxa988.rc",
        "jbr [C108]",
        [(
            "on property:persist.sys.jbr_adb_tcp=0\n"
            "    setprop service.adb.tcp.port 0\n"
            "    restart jbr_adbd",
            "on property:persist.sys.jbr_adb_tcp=0\n"
            "    setprop service.adb.tcp.port 0\n"
            "    restart jbr_adbd\n\n"
            "# jbr [C108]: SD8787 Wi-Fi screen-off/screen-on power management (pscfg + MEF + multicast)\n"
            "service jbr_wifi_ps_on /system/bin/sh /system/etc/wifi/jbr_wifi_pm.sh 1\n"
            "    class main\n"
            "    disabled\n"
            "    oneshot\n\n"
            "service jbr_wifi_ps_off /system/bin/sh /system/etc/wifi/jbr_wifi_pm.sh 0\n"
            "    class main\n"
            "    disabled\n"
            "    oneshot\n\n"
            "on property:sys.jbr_wifi_ps=1\n"
            "    stop jbr_wifi_ps_off\n"
            "    start jbr_wifi_ps_on\n\n"
            "on property:sys.jbr_wifi_ps=0\n"
            "    stop jbr_wifi_ps_on\n"
            "    start jbr_wifi_ps_off",
        )],
    )

    patch_file(
        FB + "wifi/java/android/net/wifi/WifiStateMachine.java",
        "sys.jbr_wifi_ps",
        [
            (
                "    private void setSuspendOptimizationsNative(int reason, boolean enabled) {\n"
                "        if (DBG) log(\"setSuspendOptimizationsNative: \" + reason + \" \" + enabled);\n"
                "        if (enabled) {\n"
                "            mSuspendOptNeedsDisabled &= ~reason;\n"
                "            /* None of dhcp, screen or highperf need it disabled and user wants it enabled */\n"
                "            if (mSuspendOptNeedsDisabled == 0 && mUserWantsSuspendOpt.get()) {\n"
                "                mWifiNative.setSuspendOptimizations(true);\n"
                "            }\n"
                "        } else {\n"
                "            mSuspendOptNeedsDisabled |= reason;\n"
                "            mWifiNative.setSuspendOptimizations(false);\n"
                "        }\n"
                "    }",
                "    private void applySuspendOptimizations(boolean enabled) {\n"
                "        mWifiNative.setSuspendOptimizations(enabled);\n"
                "        SystemProperties.set(\"sys.jbr_wifi_ps\", enabled ? \"1\" : \"0\");\n"
                "    }\n\n"
                "    private void setSuspendOptimizationsNative(int reason, boolean enabled) {\n"
                "        if (DBG) log(\"setSuspendOptimizationsNative: \" + reason + \" \" + enabled);\n"
                "        if (enabled) {\n"
                "            mSuspendOptNeedsDisabled &= ~reason;\n"
                "            /* None of dhcp, screen or highperf need it disabled and user wants it enabled */\n"
                "            if (mSuspendOptNeedsDisabled == 0 && mUserWantsSuspendOpt.get()) {\n"
                "                applySuspendOptimizations(true);\n"
                "            }\n"
                "        } else {\n"
                "            mSuspendOptNeedsDisabled |= reason;\n"
                "            applySuspendOptimizations(false);\n"
                "        }\n"
                "    }",
            ),
            (
                "    class DriverUnloadedState extends State {\n"
                "        @Override\n"
                "        public void enter() {\n"
                "            if (DBG) log(getName() + \"\\n\");\n"
                "            EventLog.writeEvent(EVENTLOG_WIFI_STATE_CHANGED, getName());\n"
                "        }",
                "    class DriverUnloadedState extends State {\n"
                "        @Override\n"
                "        public void enter() {\n"
                "            if (DBG) log(getName() + \"\\n\");\n"
                "            EventLog.writeEvent(EVENTLOG_WIFI_STATE_CHANGED, getName());\n"
                "            SystemProperties.set(\"sys.jbr_wifi_ps\", \"0\");\n"
                "        }",
            ),
            (
                "            } else {\n"
                "                // Set the right suspend mode settings\n"
                "                mWifiNative.setSuspendOptimizations(mSuspendOptNeedsDisabled == 0\n"
                "                        && mUserWantsSuspendOpt.get());\n"
                "            }",
                "            } else {\n"
                "                // Set the right suspend mode settings\n"
                "                applySuspendOptimizations(mSuspendOptNeedsDisabled == 0\n"
                "                        && mUserWantsSuspendOpt.get());\n"
                "            }",
            ),
            (
                "                    mWakeLock.acquire();\n"
                "                    mWifiNative.stopDriver();",
                "                    mWakeLock.acquire();\n"
                "                    SystemProperties.set(\"sys.jbr_wifi_ps\", \"0\");\n"
                "                    mWifiNative.stopDriver();",
            ),
        ],
    )

    patch_file(
        FB + "services/java/com/android/server/power/PowerManagerService.java",
        "jbr [C108]",
        [
            (
                "import java.io.FileDescriptor;\nimport java.io.IOException;",
                "import java.io.File;\nimport java.io.FileDescriptor;\nimport java.io.FileInputStream;\nimport java.io.FileOutputStream;\nimport java.io.IOException;",
            ),
            (
                "    private final class DisplayBlankerImpl implements DisplayBlanker {\n"
                "        private boolean mBlanked;\n\n"
                "        @Override\n"
                "        public void blankAllDisplays() {\n"
                "            synchronized (this) {\n"
                "                mBlanked = true;\n"
                "                mDisplayManagerService.blankAllDisplaysFromPowerManager();\n"
                "                nativeSetInteractive(false);\n"
                "                nativeSetAutoSuspend(true);\n"
                "            }\n"
                "        }\n\n"
                "        @Override\n"
                "        public void unblankAllDisplays() {\n"
                "            synchronized (this) {\n"
                "                nativeSetAutoSuspend(false);\n"
                "                nativeSetInteractive(true);\n"
                "                mDisplayManagerService.unblankAllDisplaysFromPowerManager();\n"
                "                mBlanked = false;\n"
                "            }\n"
                "        }",
                "    private static final String JBR_MAG_NAME_PATH = \"/sys/class/input/input7/name\";\n"
                "    private static final String JBR_MAG_POLL_PATH = \"/sys/class/input/input7/poll\";\n"
                "    private boolean mJbrMagPollChecked;\n"
                "    private boolean mJbrHasMagPoll;\n\n"
                "    private void setMagneticPollInterval(String pollMs) {\n"
                "        if (!mJbrMagPollChecked) {\n"
                "            mJbrMagPollChecked = true;\n"
                "            File nameFile = new File(JBR_MAG_NAME_PATH);\n"
                "            if (nameFile.exists() && new File(JBR_MAG_POLL_PATH).exists()) {\n"
                "                FileInputStream fis = null;\n"
                "                try {\n"
                "                    fis = new FileInputStream(nameFile);\n"
                "                    byte[] buf = new byte[32];\n"
                "                    int n = fis.read(buf);\n"
                "                    if (n > 0 && new String(buf, 0, n).trim().equals(\"magnetic_sensor\")) {\n"
                "                        mJbrHasMagPoll = true;\n"
                "                    }\n"
                "                } catch (IOException e) {\n"
                "                } finally {\n"
                "                    if (fis != null) {\n"
                "                        try { fis.close(); } catch (IOException ignored) {}\n"
                "                    }\n"
                "                }\n"
                "            }\n"
                "        }\n"
                "        if (!mJbrHasMagPoll) {\n"
                "            return;\n"
                "        }\n"
                "        FileOutputStream fos = null;\n"
                "        try {\n"
                "            fos = new FileOutputStream(JBR_MAG_POLL_PATH);\n"
                "            fos.write(pollMs.getBytes());\n"
                "        } catch (IOException e) {\n"
                "        } finally {\n"
                "            if (fos != null) {\n"
                "                try { fos.close(); } catch (IOException ignored) {}\n"
                "            }\n"
                "        }\n"
                "    }\n\n"
                "    private final class DisplayBlankerImpl implements DisplayBlanker {\n"
                "        private boolean mBlanked;\n\n"
                "        @Override\n"
                "        public void blankAllDisplays() {\n"
                "            synchronized (this) {\n"
                "                mBlanked = true;\n"
                "                mDisplayManagerService.blankAllDisplaysFromPowerManager();\n"
                "                nativeSetInteractive(false);\n"
                "                nativeSetAutoSuspend(true);\n"
                "                setMagneticPollInterval(\"0\"); // jbr [C108]\n"
                "            }\n"
                "        }\n\n"
                "        @Override\n"
                "        public void unblankAllDisplays() {\n"
                "            synchronized (this) {\n"
                "                setMagneticPollInterval(\"200\"); // jbr [C108]\n"
                "                nativeSetAutoSuspend(false);\n"
                "                nativeSetInteractive(true);\n"
                "                mDisplayManagerService.unblankAllDisplaysFromPowerManager();\n"
                "                mBlanked = false;\n"
                "            }\n"
                "        }",
            ),
        ],
    )


if __name__ == "__main__":
    main()
