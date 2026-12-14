/*
 * jbr [compat API 19]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.media.audiofx;

import java.util.UUID;

/**
 * jbr [compat API 19]: loudness enhancer effect. The effect type UUID is held here because
 * AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER is a null placeholder in this tree. Whether the
 * constructor succeeds depends on the effect library, exactly as on a device without it.
 * @hide
 */
public class LoudnessEnhancer extends AudioEffect {
    private static final UUID EFFECT_TYPE_LOUDNESS = UUID.fromString("fe3199be-aed0-413f-87bb-11260eb63cf1");

    /** Parameter ID for getParameter() / setParameter(): target gain in millibels. */
    public static final int PARAM_TARGET_GAIN_MB = 0;

    /**
     * Creates a LoudnessEnhancer and attaches it to the given audio session.
     *
     * @param audioSession system wide unique audio session identifier.
     */
    public LoudnessEnhancer(int audioSession) {
        this(0, audioSession);
    }

    /**
     * Creates a LoudnessEnhancer with the given priority and attaches it to the audio session.
     *
     * @param priority the priority level requested by the application.
     * @param audioSession system wide unique audio session identifier.
     */
    public LoudnessEnhancer(int priority, int audioSession) {
        super(EFFECT_TYPE_LOUDNESS, EFFECT_TYPE_NULL, priority, audioSession);
    }

    /**
     * Sets the target gain of the enhancer.
     *
     * @param gainmB the target gain in millibels.
     */
    public void setTargetGain(int gainmB) throws IllegalStateException {
        checkStatus(setParameter(PARAM_TARGET_GAIN_MB, gainmB));
    }

    /**
     * Returns the target gain of the enhancer in millibels.
     */
    public float getTargetGain() throws IllegalStateException {
        int[] value = new int[1];
        checkStatus(getParameter(PARAM_TARGET_GAIN_MB, value));
        return value[0];
    }
}
