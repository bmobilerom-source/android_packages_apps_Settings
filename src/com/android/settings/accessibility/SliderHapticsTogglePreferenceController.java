/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */

package com.android.settings.accessibility;

import android.content.Context;

import com.android.settings.accessibility.SliderHapticsIntensityPreferenceController.SliderHapticsVibrationPreferenceConfig;

/** On/off control for slider haptics on devices without intensity levels. */
public class SliderHapticsTogglePreferenceController extends VibrationTogglePreferenceController {

    public SliderHapticsTogglePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey, new SliderHapticsVibrationPreferenceConfig(context));
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }
}
