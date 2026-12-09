#!/system/bin/sh
# JB-Reborn: install the bundled apps (/system/jbr-apps/*.apk) once, as normal user apps, after the first complete boot.
# User apps keep their own native libraries (/data/app-lib) and stay updatable; an app the user uninstalls is not reinstalled
# (marker per app in /data/system/jbr-apps). Started by init on sys.boot_completed=1 (service jbr-apps, system/core/rootdir/init.rc).
D=/system/jbr-apps
M=/data/system/jbr-apps
[ -d $D ] || exit 0
mkdir -p $M
for apk in $D/*.apk; do
    n=${apk##*/}
    n=${n%.apk}
    [ -e $M/$n ] && continue
    # already installed (e.g. /data kept across a reflash, marker lost): never "pm install -r" over a running app
    case $n in
        10-microg-gsfproxy) p=com.google.android.gsf ;;
        20-microg-gmscore) p=com.google.android.gms ;;
        30-microg-fakestore) p=com.android.vending ;;
        40-fdroid) p=org.fdroid.fdroid ;;
        50-aurora-store) p=com.aurora.store ;;
        *) p= ;;
    esac
    if [ -n "$p" ] && pm path $p 2>/dev/null | grep -q "^package:/data/app"; then
        touch $M/$n
        log -t jbr-apps "already installed: $n"
        continue
    fi
    if pm install -r "$apk" 2>&1 | grep -q Success; then
        touch $M/$n
        log -t jbr-apps "installed $n"
    else
        log -t jbr-apps "install failed: $n (retried next boot)"
    fi
done

# Aurora Store: make the custom device profile "Android 7 (API 24)" selectable in Settings -> Spoof manager -> Device (Play then serves versions
# that support Android 7: lighter, fewer modern APIs). It is only copied; the user picks it once (docs: README.md). Idempotent.
P=/system/jbr-apps/profiles/jbr-android7.properties
A=com.aurora.store
if [ -f $P ] && pm path $A 2>/dev/null | grep -q "^package:/data/app"; then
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
