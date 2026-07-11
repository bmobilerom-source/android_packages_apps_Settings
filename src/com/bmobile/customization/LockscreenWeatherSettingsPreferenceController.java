/*
 * Copyright (C) 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.bmobile.customization;

import android.content.Context;
import android.content.pm.PackageManager;

import com.android.settings.core.BasePreferenceController;

public class LockscreenWeatherSettingsPreferenceController extends BasePreferenceController {

    private static final String OMNIAWS_PACKAGE = "org.omnirom.omnijaws";

    public LockscreenWeatherSettingsPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        try {
            mContext.getPackageManager().getPackageInfo(OMNIAWS_PACKAGE, 0);
            return AVAILABLE;
        } catch (PackageManager.NameNotFoundException e) {
            return CONDITIONALLY_UNAVAILABLE;
        }
    }
}
