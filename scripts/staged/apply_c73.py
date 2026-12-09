#!/usr/bin/env python3
"""C73: opt-in expandable volume panel on this voice-capable phone (user ask via device agent; user confirmed order 2026-12-06).
VolumePanel only shows the "more" button when !config_voice_capable (tablets), so on the GT-I8200 the popup has one slider.
With Settings.System jbr_volume_expand=1 (JB-Reborn settings > Sound, default OFF = stock) the popup gets the button; expanded it
lists Media, Ringer (the notification control, drawn as ringer: ring and notification are linked on phones) and Alarm.
The setting is re-read each time the popup is about to show while hidden, so no reboot is needed.
frameworks/base core/java/android/view/VolumePanel.java; packages/apps/Settings JbrSettings.java (copied from overlay)."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = R + "/aosp-4.2.2/frameworks/base/core/java/android/view/VolumePanel.java"
s = open(p).read()
if "jbr [C73]" in s:
    print("already: VolumePanel.java")
else:
    pairs = [
        ("""import android.os.Message;
""", """import android.os.Message;
import android.provider.Settings;
"""),
        ("""    private boolean mVoiceCapable;
""", """    private boolean mVoiceCapable;
    private boolean mJbrExpand;       // jbr [C73]: opt-in "more" button on a voice-capable phone
    private boolean mJbrUseMaster;
"""),
        ("""        mShowCombinedVolumes = !mVoiceCapable && !useMasterVolume;
""", """        mJbrUseMaster = useMasterVolume;
        mJbrExpand = mVoiceCapable && jbrWantsExpand();   // jbr [C73]
        mShowCombinedVolumes = (!mVoiceCapable || mJbrExpand) && !useMasterVolume;
"""),
        ("""    private void addOtherVolumes() {""", """    private boolean jbrWantsExpand() {
        return Settings.System.getInt(mContext.getContentResolver(), "jbr_volume_expand", 0) == 1;
    }

    /** jbr [C73]: pick up a changed setting while the popup is hidden; true if the layout must be rebuilt. */
    private boolean jbrRefreshExpand() {
        if (!mVoiceCapable || mDialog.isShowing()) return false;
        boolean want = jbrWantsExpand();
        if (want == mJbrExpand) return false;
        mJbrExpand = want;
        mShowCombinedVolumes = want && !mJbrUseMaster;
        mMoreButton.setVisibility(mShowCombinedVolumes ? View.VISIBLE : View.GONE);
        mDivider.setVisibility(mShowCombinedVolumes ? View.VISIBLE : View.GONE);
        mMoreButton.setOnClickListener(mShowCombinedVolumes ? this : null);
        return true;
    }

    private void addOtherVolumes() {"""),
        ("""            if (!STREAMS[i].show || streamType == mActiveStreamType) {
                continue;
            }""", """            // jbr [C73]: with the opt-in on a phone the list is Media + Ringer (notification control) + Alarm
            boolean show = STREAMS[i].show || (mJbrExpand && streamType == AudioManager.STREAM_ALARM);
            if (mJbrExpand && streamType == AudioManager.STREAM_NOTIFICATION
                    && mActiveStreamType == AudioManager.STREAM_RING) show = false;   // would duplicate the ringer slider
            if (!show || streamType == mActiveStreamType) {
                continue;
            }"""),
        ("""                if (mActiveStreamType != streamType) {
                    reorderSliders(streamType);
                }
                onShowVolumeChanged(streamType, flags);""", """                if (jbrRefreshExpand() || mActiveStreamType != streamType) {   // jbr [C73]
                    reorderSliders(streamType);
                }
                onShowVolumeChanged(streamType, flags);"""),
    ]
    for old, new in pairs:
        assert s.count(old) == 1, (old[:60], s.count(old))
        s = s.replace(old, new)
    open(p, "w").write(s)
    print("patched: VolumePanel.java")
dst = R + "/aosp-4.2.2/packages/apps/Settings/src/com/android/settings/JbrSettings.java"
shutil.copy(os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../overlay/jbr-settings-src/JbrSettings.java"), dst)
print("copied JbrSettings.java (C45+C50+C69+C73)")
