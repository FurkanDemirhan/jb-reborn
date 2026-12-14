/* Licensed under the Apache License, Version 2.0. */

package android.view.inspector;

import java.util.Set;
import java.util.function.IntFunction;

/**
 * jbr [compat API 29]: hand-written overlay of the generated stub (overlay wins over
 * scripts/api-stubgen-classes.py output). Default behaviour only: nothing in this ROM
 * maps inspector properties, and no implementor of this interface exists in the tree.
 * The two enum/flag mappers were added here; the generated methods are unchanged.
 * @hide
 */
public interface PropertyMapper {
    int mapBoolean(String p0, int p1);
    int mapByte(String p0, int p1);
    int mapChar(String p0, int p1);
    int mapColor(String p0, int p1);
    int mapDouble(String p0, int p1);
    int mapFloat(String p0, int p1);
    int mapGravity(String p0, int p1);
    int mapInt(String p0, int p1);
    int mapLong(String p0, int p1);
    int mapObject(String p0, int p1);
    int mapResourceId(String p0, int p1);
    int mapShort(String p0, int p1);

    /** jbr [compat API 29]: maps an int attribute whose values are names from a mapping. */
    int mapIntEnum(String name, int attributeId, IntFunction<String> mapping);

    /** jbr [compat API 29]: maps an int attribute whose bits are named by a mapping. */
    int mapIntFlag(String name, int attributeId, IntFunction<Set<String>> mapping);

    /**
     * jbr [compat stub]. @hide
     */
    public static class PropertyConflictException extends java.lang.RuntimeException {
        public PropertyConflictException(String p0, String p1, String p2) { }
    }
}
