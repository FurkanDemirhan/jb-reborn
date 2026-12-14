/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.app.assist.AssistStructure;
import android.view.autofill.AutofillId;

/**
 * jbr [compat API 26]: value holder of one request context. Never created on this ROM.
 * @hide
 */
public final class FillContext {
    private final int mRequestId;
    private final AssistStructure mStructure;
    private final AutofillId mFocusedId;

    public FillContext(int requestId, AssistStructure structure, AutofillId focusedId) {
        mRequestId = requestId;
        mStructure = structure;
        mFocusedId = focusedId;
    }

    public int getRequestId() {
        return mRequestId;
    }

    public AssistStructure getStructure() {
        return mStructure;
    }

    public AutofillId getFocusedId() {
        return mFocusedId;
    }
}
