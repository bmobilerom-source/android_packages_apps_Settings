/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.applications.specialaccess;

import android.content.Context;

import androidx.preference.Preference;
import androidx.preference.SwitchPreference;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

public class OhubParentMasterController extends TogglePreferenceController {

    public OhubParentMasterController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return OhubHelper.isInstalled(mContext) ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (!(preference instanceof SwitchPreference)) {
            return;
        }
        final SwitchPreference switchPreference = (SwitchPreference) preference;
        switchPreference.setChecked(isChecked());
        final boolean consent = OhubHelper.isConsentAcknowledged(mContext);
        switchPreference.setEnabled(consent);
        if (!consent) {
            switchPreference.setSummary(R.string.appsec_ohub_master_need_consent);
        } else {
            switchPreference.setSummary(R.string.appsec_ohub_master_summary);
        }
    }

    @Override
    public boolean isChecked() {
        return OhubHelper.isParentEnabled(mContext);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if (!OhubHelper.isConsentAcknowledged(mContext) && isChecked) {
            return false;
        }
        return OhubPermissionGranter.setParentEnabled(mContext, isChecked);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
