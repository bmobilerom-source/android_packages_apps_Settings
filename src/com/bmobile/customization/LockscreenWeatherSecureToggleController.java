/*
 * Copyright (C) 2026 The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.bmobile.customization;

import android.content.Context;
import android.os.UserHandle;
import android.provider.Settings;

import com.android.settings.core.TogglePreferenceController;

abstract class LockscreenWeatherSecureToggleController extends TogglePreferenceController {

    private final String mSecureKey;
    private final int mDefaultValue;

    LockscreenWeatherSecureToggleController(
            Context context,
            String preferenceKey,
            String secureKey,
            int defaultValue) {
        super(context, preferenceKey);
        mSecureKey = secureKey;
        mDefaultValue = defaultValue;
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getIntForUser(
                mContext.getContentResolver(),
                mSecureKey,
                mDefaultValue,
                UserHandle.USER_CURRENT) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.Secure.putIntForUser(
                mContext.getContentResolver(),
                mSecureKey,
                isChecked ? 1 : 0,
                UserHandle.USER_CURRENT);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
