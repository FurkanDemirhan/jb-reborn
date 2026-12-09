#!/bin/sh
# usage: devicetree-check.sh <device tree dir>  -> completeness report (read-only)
D=$1; cd "$D" || exit 1
echo "last commit: $(git log -1 --format='%h %ad' --date=short 2>/dev/null) | files: $(git ls-files | wc -l | tr -d ' ')"
B=$(ls BoardConfig*.mk 2>/dev/null | tr '\n' ' ')
g(){ grep -hE "^[[:space:]]*$1" $B 2>/dev/null | head -1 | sed 's/[[:space:]]\+/ /g' | cut -c1-90; }
echo "board: $(g TARGET_BOARD_PLATFORM) | $(g TARGET_KERNEL_SOURCE) | $(g TARGET_KERNEL_CONFIG) | $(g TARGET_PREBUILT_KERNEL)"
echo "stubs: camera_stub=[$(g USE_CAMERA_STUB)] generic_audio=[$(g BOARD_USES_GENERIC_AUDIO)] egl=[$(g BOARD_EGL_CFG)] wlan=[$(g BOARD_WLAN_DEVICE)] bt=[$(g BOARD_HAVE_BLUETOOTH)] ril=[$(g BOARD_RIL_CLASS)]"
echo "configs: $(git ls-files | grep -iE 'audio_policy|mixer|media_codecs|media_profiles|wpa_supplicant|p2p_supplicant|gps|egl.cfg|bt_vendor|sec_config|keylayout|\.idc$|thermal|nfc' | sed 's#.*/##' | sort -u | tr '\n' ' ' | cut -c1-300)"
echo "overlay files: $(git ls-files | grep -c '^overlay/') | init/ueventd rc: $(git ls-files | grep -E '\.rc$' | sed 's#.*/##' | tr '\n' ' ')"
echo "HAL sources in tree: $(git ls-files | grep -E '\.(c|cpp)$' | sed 's#/[^/]*$##' | sort -u | tr '\n' ' ' | cut -c1-250)"
echo "java (RIL class etc.): $(git ls-files | grep -E '\.java$' | sed 's#.*/##' | tr '\n' ' ' | cut -c1-150)"
P=$(git ls-files | grep -E 'proprietary-files.*\.txt$' | head -1); echo "proprietary list: ${P:-none} $( [ -n "$P" ] && grep -vcE '^#|^$' $P) entries | makefiles: $(git ls-files | grep -E '\.mk$' | sed 's#.*/##' | tr '\n' ' ' | cut -c1-200)"
