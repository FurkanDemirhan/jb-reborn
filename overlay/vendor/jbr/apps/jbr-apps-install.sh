#!/system/bin/sh
# JB-Reborn: first-boot settings of the bundled apps (system apps, see README.md). Started by init on sys.boot_completed=1.

# Aurora Store: make the custom device profile "Android 7 (API 24)" selectable in Settings -> Spoof manager -> Device (Play then serves versions
# that support Android 7: lighter, fewer modern APIs). It is only copied; the user picks it once (docs: README.md). Idempotent.
P=/system/jbr-apps/profiles/jbr-android7.properties
A=com.aurora.store
if [ -f $P ] && pm path $A 2>/dev/null | grep -q "^package:"; then
    S=/data/data/$A/files/SpoofConfigs
    if [ ! -f $S/jbr-android7.properties ]; then
        line=$(dumpsys package $A | grep -m1 "userId=")
        u=${line#*userId=}
        u=${u%% *}
        mkdir -p $S
        cat $P > $S/jbr-android7.properties
        chmod 660 $S/jbr-android7.properties
        [ -n "$u" ] && chown $u.$u /data/data/$A/files $S $S/jbr-android7.properties
        log -t jbr-apps "aurora: device profile jbr-android7 installed (uid $u)"
    fi
    # first install only: pre-select the profile (never touch preferences the user already has)
    SP=/data/data/$A/shared_prefs
    if [ ! -f $SP/${A}_preferences.xml ] && [ -f /system/jbr-apps/profiles/com.aurora.store_preferences.xml ]; then
        line=$(dumpsys package $A | grep -m1 "userId=")
        u=${line#*userId=}
        u=${u%% *}
        mkdir -p $SP
        cat /system/jbr-apps/profiles/com.aurora.store_preferences.xml > $SP/${A}_preferences.xml
        chmod 660 $SP/${A}_preferences.xml
        [ -n "$u" ] && chown $u.$u $SP $SP/${A}_preferences.xml
        log -t jbr-apps "aurora: device profile Android 7 (API 24) pre-selected"
    fi
fi
