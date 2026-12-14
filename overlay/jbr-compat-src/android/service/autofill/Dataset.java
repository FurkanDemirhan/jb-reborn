/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.view.autofill.AutofillId;
import android.view.autofill.AutofillValue;
import android.widget.RemoteViews;

/**
 * jbr [compat API 26]: API shape only. Datasets are only sent to an autofill client, which this ROM
 * does not have, so the Builder keeps nothing.
 * @hide
 */
public final class Dataset {
    private Dataset() {
    }

    /**
     * Builder for {@link Dataset} objects. Every setter is accepted and ignored.
     * @hide jbr [compat API 26]: stub.
     */
    public static final class Builder {
        public Builder() {
        }

        public Builder(RemoteViews presentation) {
        }

        public Builder setValue(AutofillId id, AutofillValue value) {
            return this;
        }

        public Builder setValue(AutofillId id, AutofillValue value, RemoteViews presentation) {
            return this;
        }

        public Dataset build() {
            return new Dataset();
        }
    }
}
