/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.bmobile.customization.AbstractIntListPreferenceController;

/** Prefer speed (Quick backup) vs accuracy (Historian for history) when Auto mode is on. */
public class StudyHelperAutoProfileController extends AbstractIntListPreferenceController {

    public StudyHelperAutoProfileController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref instanceof ListPreference) {
            StudyHelperDeviceProfile.applyAutoProfileEntries(mContext, (ListPreference) pref);
        }
    }

    @Override
    protected int getDefaultValue() {
        return StudyHelperSettings.AUTO_PROFILE_SPEED;
    }

    @Override
    protected String getSettingKey() {
        return StudyHelperSettings.KEY_AUTO_PROFILE;
    }

    @Override
    protected boolean isSecure() {
        return false;
    }

    @Override
    public int getAvailabilityStatus() {
        if (!StudyHelperPreferenceController.isInstalled(mContext)) {
            return UNSUPPORTED_ON_DEVICE;
        }
        if (!StudyHelperAutoMode.isEnabled(mContext)) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        if (StudyHelperDeviceProfile.isLowRamDevice(mContext)) {
            return CONDITIONALLY_UNAVAILABLE;
        }
        int mode = Settings.System.getInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_STUDY_MODE, StudyHelperSettings.DEFAULT_STUDY_MODE);
        return mode == StudyHelperSettings.MODE_AUTO ? AVAILABLE : CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        if (preference instanceof ListPreference) {
            StudyHelperDeviceProfile.applyAutoProfileEntries(mContext, (ListPreference) preference);
        }
        super.updateState(preference);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final boolean changed = super.onPreferenceChange(preference, newValue);
        if (changed) {
            StudyHelperTutorBridge.notifySettingsChanged(mContext);
        }
        return changed;
    }
}
