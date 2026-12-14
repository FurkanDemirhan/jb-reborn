/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.content.IntentSender;
import android.view.autofill.AutofillId;

/**
 * jbr [compat API 26]: API shape only. Save information is only read by an autofill client, which this
 * ROM does not have, so the Builder keeps nothing except the type and flags it is given.
 * @hide
 */
public final class SaveInfo {
    public static final int SAVE_DATA_TYPE_GENERIC = 0x0;
    public static final int SAVE_DATA_TYPE_PASSWORD = 0x01;
    public static final int SAVE_DATA_TYPE_ADDRESS = 0x02;
    public static final int SAVE_DATA_TYPE_CREDIT_CARD = 0x04;
    public static final int SAVE_DATA_TYPE_USERNAME = 0x08;
    public static final int SAVE_DATA_TYPE_EMAIL_ADDRESS = 0x10;

    public static final int NEGATIVE_BUTTON_STYLE_CANCEL = 0;
    public static final int NEGATIVE_BUTTON_STYLE_REJECT = 1;

    public static final int FLAG_SAVE_ON_ALL_VIEWS_INVISIBLE = 0x1;
    public static final int FLAG_DONT_SAVE_ON_FINISH = 0x2;
    public static final int FLAG_DELAY_SAVE = 0x4;

    private final int mType;
    private final int mFlags;

    private SaveInfo(int type, int flags) {
        mType = type;
        mFlags = flags;
    }

    public int getType() {
        return mType;
    }

    public int getFlags() {
        return mFlags;
    }

    /**
     * Builder for {@link SaveInfo} objects. Only the type and flags are kept.
     * @hide jbr [compat API 26]: stub.
     */
    public static final class Builder {
        private final int mType;
        private int mFlags;

        public Builder(int type, AutofillId[] requiredIds) {
            mType = type;
        }

        public Builder setOptionalIds(AutofillId[] ids) {
            return this;
        }

        public Builder setNegativeAction(int style, IntentSender listener) {
            return this;
        }

        public Builder setFlags(int flags) {
            mFlags = flags;
            return this;
        }

        public Builder setTriggerId(AutofillId id) {
            return this;
        }

        public SaveInfo build() {
            return new SaveInfo(mType, mFlags);
        }
    }
}
