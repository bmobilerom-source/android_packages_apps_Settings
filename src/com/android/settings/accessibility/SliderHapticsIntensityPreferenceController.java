/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */

package com.android.settings.accessibility;

import android.content.Context;
import android.os.VibrationAttributes;
import android.os.Vibrator;
import android.provider.Settings;

/** SeekBar for brightness/volume slider haptic intensity. */
public class SliderHapticsIntensityPreferenceController
        extends VibrationIntensityPreferenceController {

    /** Settings config for {@link Settings.System#SLIDER_HAPTICS_INTENSITY}. */
    public static final class SliderHapticsVibrationPreferenceConfig
            extends VibrationPreferenceConfig {

        public SliderHapticsVibrationPreferenceConfig(Context context) {
            super(context, Settings.System.SLIDER_HAPTICS_INTENSITY,
                    VibrationAttributes.USAGE_TOUCH);
        }

        @Override
        public int getDefaultIntensity() {
            return Vibrator.VIBRATION_INTENSITY_MEDIUM;
        }
    }

    public SliderHapticsIntensityPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey, new SliderHapticsVibrationPreferenceConfig(context));
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }
}
