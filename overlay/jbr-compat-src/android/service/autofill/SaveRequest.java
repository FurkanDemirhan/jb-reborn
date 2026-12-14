/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.os.Bundle;

import java.util.Collections;
import java.util.List;

/**
 * jbr [compat API 26]: value holder of a save request. No request is ever delivered on this ROM.
 * @hide
 */
public final class SaveRequest {
    private final List<FillContext> mContexts;
    private final Bundle mClientState;

    public SaveRequest(List<FillContext> fillContexts, Bundle clientState) {
        mContexts = fillContexts == null ? Collections.<FillContext>emptyList()
                : Collections.unmodifiableList(fillContexts);
        mClientState = clientState;
    }

    public List<FillContext> getFillContexts() {
        return mContexts;
    }

    public Bundle getClientState() {
        return mClientState;
    }
}
