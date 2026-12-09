/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package java.util;

/**
 * jbr [J1f]: COMPILE-ONLY stub so that javac 7 can compile java.util.Arrays.stream/spliterator. Deleted from core.jar before
 * dexing (libcore/jbr-java8/overlap.list); the real type comes from java8.jar.
 * @hide
 */
public interface Spliterator<T> {
    /** @hide */
    public interface OfInt extends Spliterator<Integer> { }
    /** @hide */
    public interface OfLong extends Spliterator<Long> { }
    /** @hide */
    public interface OfDouble extends Spliterator<Double> { }
}
