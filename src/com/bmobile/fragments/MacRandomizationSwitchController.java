/*
 * Copyright (C) 2026 BashaMobile
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.settings.core.TogglePreferenceController;

public class MacRandomizationSwitchController extends TogglePreferenceController {

    public MacRandomizationSwitchController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return PrivacySecurityHelper.isMacRandomizationEnabled(mContext);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return PrivacySecurityHelper.setMacRandomizationEnabled(mContext, isChecked);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
