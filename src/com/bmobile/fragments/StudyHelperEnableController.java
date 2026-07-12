/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.core.TogglePreferenceController;

public class StudyHelperEnableController extends TogglePreferenceController {

    private PreferenceScreen mScreen;

    public StudyHelperEnableController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return StudyHelperPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return Settings.System.getInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_ENABLED, 0) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        try {
            final boolean success = Settings.System.putInt(mContext.getContentResolver(),
                    StudyHelperSettings.KEY_ENABLED, isChecked ? 1 : 0);
            if (success) {
                notifyTutorApp();
                refreshDependentPreferences();
                if (isChecked && !StudyHelperTutorBridge.canTutorDrawOverlays(mContext)) {
                    StudyHelperTutorBridge.openOverlayPermissionSettings(mContext);
                }
            }
            return success;
        } catch (RuntimeException e) {
            android.util.Log.w("StudyHelperEnable", "setChecked failed", e);
            return false;
        }
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mScreen = screen;
        refreshDependentPreferences();
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        refreshDependentPreferences();
    }

    private void refreshDependentPreferences() {
        if (mScreen == null) {
            return;
        }
        final boolean enabled = isChecked();
        setPreferenceEnabled("study_helper_erase", enabled);
    }

    private void setPreferenceEnabled(String key, boolean enabled) {
        Preference pref = mScreen.findPreference(key);
        if (pref != null) {
            pref.setEnabled(enabled);
        }
    }

    private void notifyTutorApp() {
        if (isChecked()) {
            StudyHelperTutorBridge.syncOverlay(mContext);
        } else {
            StudyHelperTutorBridge.stopOverlay(mContext);
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
