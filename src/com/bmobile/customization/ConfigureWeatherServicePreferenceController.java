/*
 * Copyright (C) 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.bmobile.customization;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

public class ConfigureWeatherServicePreferenceController extends BasePreferenceController {

    private static final String OMNIAWS_PACKAGE = "org.omnirom.omnijaws";
    private static final String OMNIAWS_SETTINGS_ACTIVITY =
            "org.omnirom.omnijaws.SettingsActivity";

    public ConfigureWeatherServicePreferenceController(Context context, String preferenceKey) {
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

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return false;
        }
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.setClassName(OMNIAWS_PACKAGE, OMNIAWS_SETTINGS_ACTIVITY);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        mContext.startActivity(intent);
        return true;
    }
}
