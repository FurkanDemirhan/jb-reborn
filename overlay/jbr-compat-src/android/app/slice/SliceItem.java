/*
 * jbr [compat API 28]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.app.slice;

import java.util.Collections;
import java.util.List;

/**
 * jbr [compat API 28]: API shape only. Slices never reach an app on this ROM, so no SliceItem is
 * ever created; the getters report nothing.
 * @hide
 */
public final class SliceItem {
    private SliceItem() {
    }

    /** Always null on this ROM. */
    public String getFormat() {
        return null;
    }

    /** Always null on this ROM. */
    public String getSubType() {
        return null;
    }

    /** Always empty on this ROM. */
    public List<String> getHints() {
        return Collections.emptyList();
    }
}
