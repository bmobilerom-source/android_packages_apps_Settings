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

/** Parent picks which downloaded model Auto mode uses for AI answers. */
public class StudyHelperAutoLlmController extends AbstractIntListPreferenceController {

    public StudyHelperAutoLlmController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref instanceof ListPreference) {
            StudyHelperDeviceProfile.applyAutoLlmEntries(mContext, (ListPreference) pref);
        }
    }

    @Override
    protected int getDefaultValue() {
        return StudyHelperSettings.DEFAULT_AUTO_LLM_MODE;
    }

    @Override
    protected String getSettingKey() {
        return StudyHelperSettings.KEY_AUTO_LLM_MODE;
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
        int mode = Settings.System.getInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_STUDY_MODE, StudyHelperSettings.DEFAULT_STUDY_MODE);
        return mode == StudyHelperSettings.MODE_AUTO ? AVAILABLE : CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    public void updateState(Preference preference) {
        if (preference instanceof ListPreference) {
            ListPreference list = (ListPreference) preference;
            StudyHelperDeviceProfile.applyAutoLlmEntries(mContext, list);
            migrateUnsupportedMode(list);
        }
        super.updateState(preference);
        if (preference instanceof ListPreference) {
            preference.setSummary(mContext.getString(
                    R.string.study_helper_auto_llm_summary,
                    StudyHelperModeLabels.label(readAutoLlmMode())));
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final boolean changed = super.onPreferenceChange(preference, newValue);
        if (changed) {
            StudyHelperTutorBridge.notifySettingsChanged(mContext);
        }
        return changed;
    }

    private int readAutoLlmMode() {
        int mode = Settings.System.getInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_AUTO_LLM_MODE,
                StudyHelperSettings.DEFAULT_AUTO_LLM_MODE);
        return StudyHelperDeviceProfile.sanitizeAutoLlmMode(mContext, mode);
    }

    private void migrateUnsupportedMode(ListPreference list) {
        int mode = Settings.System.getInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_AUTO_LLM_MODE,
                StudyHelperSettings.DEFAULT_AUTO_LLM_MODE);
        int safe = StudyHelperDeviceProfile.sanitizeAutoLlmMode(mContext, mode);
        if (safe == mode) {
            return;
        }
        Settings.System.putInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_AUTO_LLM_MODE, safe);
        list.setValue(String.valueOf(safe));
        StudyHelperTutorBridge.notifySettingsChanged(mContext);
    }
}
