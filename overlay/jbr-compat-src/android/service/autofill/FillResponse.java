/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.os.Bundle;
import android.view.autofill.AutofillId;

/**
 * jbr [compat API 26]: API shape only. Responses are only sent to an autofill client, which this ROM
 * does not have, so the Builder keeps nothing and the getters report defaults.
 * @hide
 */
public final class FillResponse {
    public static final int FLAG_TRACK_CONTEXT_COMMITED = 0x1;
    public static final int FLAG_DISABLE_ACTIVITY_ONLY = 0x2;

    private FillResponse() {
    }

    public int getFlags() {
        return 0;
    }

    public int getRequestId() {
        return 0;
    }

    /**
     * Builder for {@link FillResponse} objects. Every setter is accepted and ignored.
     * @hide jbr [compat API 26]: stub.
     */
    public static final class Builder {
        public Builder() {
        }

        public Builder addDataset(Dataset dataset) {
            return this;
        }

        public Builder setSaveInfo(SaveInfo saveInfo) {
            return this;
        }

        public Builder setClientState(Bundle clientState) {
            return this;
        }

        public Builder setIgnoredIds(AutofillId... ids) {
            return this;
        }

        public Builder setFlags(int flags) {
            return this;
        }

        public FillResponse build() {
            return new FillResponse();
        }
    }
}
