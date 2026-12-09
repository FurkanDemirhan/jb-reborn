#!/usr/bin/env python3
"""C31 (staged): MediaSession -> RemoteControlClient bridge (4.2 lock-screen transport controls) + AudioManager
registerMediaButtonEventReceiver(PendingIntent) real (API 18). Apply between builds."""
import os, shutil
ROOT = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
shutil.copy("/Volumes/Android-Source/overlay/jbr-compat-src/android/media/session/MediaSession.java",
            ROOT + "/aosp-4.2.2/frameworks/base/core/java/android/media/session/MediaSession.java")
p = ROOT + "/aosp-4.2.2/frameworks/base/media/java/android/media/AudioManager.java"; s = open(p).read()
for old, new in (("    public void registerMediaButtonEventReceiver(android.app.PendingIntent p0) {  }",
                  '    public void registerMediaButtonEventReceiver(android.app.PendingIntent p0) { if (p0 != null) registerMediaButtonIntent(p0, new android.content.ComponentName(mContext.getPackageName(), "jbr.MediaButtonPendingIntent"));   /* API 18: the component only names the registration */ }'),
                 ("    public void unregisterMediaButtonEventReceiver(android.app.PendingIntent p0) {  }",
                  '    public void unregisterMediaButtonEventReceiver(android.app.PendingIntent p0) { if (p0 != null) unregisterMediaButtonIntent(p0, new android.content.ComponentName(mContext.getPackageName(), "jbr.MediaButtonPendingIntent")); }')):
    if new not in s:
        assert old in s, old; s = s.replace(old, new, 1)
open(p, "w").write(s); print("C31 applied")
