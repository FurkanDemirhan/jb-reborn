/*
 * jbr [compat API 28]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.telephony.mbms;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * jbr [compat API 28]: describes one service of an MBMS session. Real value type. This ROM has no MBMS
 * middleware, so an app never receives one from the platform; apps can still construct and parcel it.
 * @hide
 */
public class ServiceInfo implements Parcelable {
    // arbitrary limit on the number of locale -> name pairs (same as the platform)
    private static final int MAP_LIMIT = 1000;

    private final Map<Locale, String> names;
    private final String className;
    private final List<Locale> locales;
    private final String serviceId;
    private final Date sessionStartTime;
    private final Date sessionEndTime;

    public ServiceInfo(Map<Locale, String> newNames, String newClassName, List<Locale> newLocales,
            String newServiceId, Date start, Date end) {
        if (newNames == null || newClassName == null || newLocales == null || newServiceId == null
                || start == null || end == null) {
            throw new IllegalArgumentException("Bad ServiceInfo construction");
        }
        if (newNames.size() > MAP_LIMIT) {
            throw new RuntimeException("bad map length " + newNames.size());
        }
        if (newLocales.size() > MAP_LIMIT) {
            throw new RuntimeException("bad list length " + newLocales.size());
        }
        names = new HashMap<Locale, String>(newNames);
        className = newClassName;
        locales = new ArrayList<Locale>(newLocales);
        serviceId = newServiceId;
        sessionStartTime = new Date(start.getTime());
        sessionEndTime = new Date(end.getTime());
    }

    private ServiceInfo(Parcel in) {
        int nameCount = in.readInt();
        if (nameCount < 0 || nameCount > MAP_LIMIT) {
            throw new RuntimeException("bad map length " + nameCount);
        }
        Map<Locale, String> map = new HashMap<Locale, String>();
        for (int i = 0; i < nameCount; i++) {
            Locale locale = (Locale) in.readSerializable();
            map.put(locale, in.readString());
        }
        names = map;
        className = in.readString();
        int localeCount = in.readInt();
        if (localeCount < 0 || localeCount > MAP_LIMIT) {
            throw new RuntimeException("bad list length " + localeCount);
        }
        List<Locale> list = new ArrayList<Locale>();
        for (int i = 0; i < localeCount; i++) {
            list.add((Locale) in.readSerializable());
        }
        locales = list;
        serviceId = in.readString();
        sessionStartTime = new Date(in.readLong());
        sessionEndTime = new Date(in.readLong());
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(names.size());
        for (Map.Entry<Locale, String> entry : names.entrySet()) {
            dest.writeSerializable(entry.getKey());
            dest.writeString(entry.getValue());
        }
        dest.writeString(className);
        dest.writeInt(locales.size());
        for (Locale locale : locales) {
            dest.writeSerializable(locale);
        }
        dest.writeString(serviceId);
        dest.writeLong(sessionStartTime.getTime());
        dest.writeLong(sessionEndTime.getTime());
    }

    public static final Parcelable.Creator<ServiceInfo> CREATOR = new Parcelable.Creator<ServiceInfo>() {
        @Override
        public ServiceInfo createFromParcel(Parcel in) {
            return new ServiceInfo(in);
        }

        @Override
        public ServiceInfo[] newArray(int size) {
            return new ServiceInfo[size];
        }
    };

    /** Returns the name of the service in the given locale; throws if there is none. */
    public CharSequence getNameForLocale(Locale locale) {
        String name = names.get(locale);
        if (name == null) {
            throw new NoSuchElementException("No name for locale " + locale);
        }
        return name;
    }

    public Set<Locale> getNamedContentLocales() {
        return Collections.unmodifiableSet(new HashSet<Locale>(names.keySet()));
    }

    public String getServiceClassName() {
        return className;
    }

    public List<Locale> getLocales() {
        return Collections.unmodifiableList(locales);
    }

    public String getServiceId() {
        return serviceId;
    }

    public Date getSessionStartTime() {
        return new Date(sessionStartTime.getTime());
    }

    public Date getSessionEndTime() {
        return new Date(sessionEndTime.getTime());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServiceInfo)) {
            return false;
        }
        ServiceInfo other = (ServiceInfo) o;
        return names.equals(other.names)
                && className.equals(other.className)
                && locales.equals(other.locales)
                && serviceId.equals(other.serviceId)
                && sessionStartTime.equals(other.sessionStartTime)
                && sessionEndTime.equals(other.sessionEndTime);
    }

    @Override
    public int hashCode() {
        return serviceId.hashCode() * 31 + className.hashCode();
    }
}
