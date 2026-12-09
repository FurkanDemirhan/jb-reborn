/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package java.lang;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * jbr [J1e, Java 7 API / Android 14]: lazily computed per-class values (kotlinx.serialization, Kotlin reflect, Guava caches).
 * shortcut: one synchronized WeakHashMap per ClassValue (OpenJDK keeps the table on the Class); fine for the few lookups apps make.
 */
public abstract class ClassValue<T> {
    private final Map<Class<?>, Object> values = new WeakHashMap<>();
    private static final Object NULL = new Object();

    protected ClassValue() { }

    protected abstract T computeValue(Class<?> type);

    @SuppressWarnings("unchecked")
    public T get(Class<?> type) {
        if (type == null) throw new NullPointerException();
        Object v;
        synchronized (values) { v = values.get(type); }
        if (v == null) {
            T computed = computeValue(type);          // outside the lock: computeValue may call get() for other classes
            synchronized (values) {
                v = values.get(type);
                if (v == null) { v = computed == null ? NULL : computed; values.put(type, v); }
            }
        }
        return v == NULL ? null : (T) v;
    }

    public void remove(Class<?> type) {
        synchronized (values) { values.remove(type); }
    }
}
