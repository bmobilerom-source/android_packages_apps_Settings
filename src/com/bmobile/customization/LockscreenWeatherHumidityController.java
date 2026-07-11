/*
 * Copyright (C) 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.bmobile.customization;

import android.content.Context;
import android.provider.Settings;

public class LockscreenWeatherHumidityController extends LockscreenWeatherSecureToggleController {

    public LockscreenWeatherHumidityController(Context context, String preferenceKey) {
        super(context, preferenceKey, Settings.Secure.LOCK_SCREEN_WEATHER_HUMIDITY_INFO, 0);
    }
}
