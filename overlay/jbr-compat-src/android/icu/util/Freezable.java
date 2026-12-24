/* jbr [compat API 24]: an object that can be made immutable. */
package android.icu.util;

public interface Freezable<T> extends Cloneable {
    boolean isFrozen();
    T freeze();
    T cloneAsThawed();
}
