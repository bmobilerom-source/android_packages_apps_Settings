/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;
import android.widget.Toast;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.bmobile.customization.AbstractIntListPreferenceController;

public class StudyHelperStudyModeController extends AbstractIntListPreferenceController {

    public StudyHelperStudyModeController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref instanceof ListPreference) {
            applyDeviceProfile((ListPreference) pref);
        }
    }

    @Override
    protected int getDefaultValue() {
        return StudyHelperSettings.DEFAULT_STUDY_MODE;
    }

    @Override
    protected String getSettingKey() {
        return StudyHelperSettings.KEY_STUDY_MODE;
    }

    @Override
    protected boolean isSecure() {
        return false;
    }

    @Override
    public int getAvailabilityStatus() {
        return StudyHelperPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void updateState(Preference preference) {
        if (preference instanceof ListPreference) {
            ListPreference list = (ListPreference) preference;
            applyDeviceProfile(list);
            migrateUnsupportedMode(list);
        }
        super.updateState(preference);
        if (!(preference instanceof ListPreference)) {
            return;
        }
        int mode = Settings.System.getInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_STUDY_MODE, StudyHelperSettings.DEFAULT_STUDY_MODE);
        StudyHelperTutorBridge.TutorStatus status = StudyHelperTutorBridge.readStatus(mContext);
        String modeLabel = StudyHelperModeLabels.label(mode);

        if (StudyHelperDeviceProfile.isLowRamDevice(mContext)) {
            preference.setSummary(mContext.getString(
                    R.string.study_helper_study_mode_summary_low_ram));
        } else if (!StudyHelperAutoMode.isEnabled(mContext)) {
            preference.setSummary(mContext.getString(
                    R.string.study_helper_study_mode_manual_summary));
        } else if (mode == StudyHelperSettings.MODE_AUTO && status.modelReady) {
            preference.setSummary(mContext.getString(
                    R.string.study_helper_study_mode_auto_active));
        } else if (status.modelReady) {
            preference.setSummary(mContext.getString(
                    R.string.study_helper_study_mode_active, modeLabel));
        } else if (status.installedModesMask != 0) {
            preference.setSummary(mContext.getString(
                    R.string.study_helper_study_mode_switch, modeLabel));
        } else {
            preference.setSummary(mContext.getString(R.string.study_helper_study_mode_summary));
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        try {
            int mode = Integer.parseInt(String.valueOf(newValue));
            StudyHelperAutoMode.rememberManualStudyMode(mContext, mode);
        } catch (NumberFormatException ignored) {
        }
        final boolean changed = super.onPreferenceChange(preference, newValue);
        if (!changed) {
            Toast.makeText(mContext, R.string.study_helper_study_mode_save_failed,
                    Toast.LENGTH_SHORT).show();
            return false;
        }
        StudyHelperTutorBridge.notifySettingsChanged(mContext);
        return true;
    }

    private static String modeLabel(int mode) {
        return StudyHelperModeLabels.label(mode);
    }

    private void applyDeviceProfile(ListPreference list) {
        StudyHelperDeviceProfile.applyStudyModeEntries(mContext, list);
    }

    /** Hidden heavy modes on 4 GB → Tiny/Smart default. */
    private void migrateUnsupportedMode(ListPreference list) {
        int mode = Settings.System.getInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_STUDY_MODE, StudyHelperSettings.DEFAULT_STUDY_MODE);
        int safe = StudyHelperDeviceProfile.sanitizeStudyMode(mContext, mode);
        if (safe == mode) {
            return;
        }
        Settings.System.putInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_STUDY_MODE, safe);
        list.setValue(String.valueOf(safe));
        StudyHelperTutorBridge.notifySettingsChanged(mContext);
    }
}
