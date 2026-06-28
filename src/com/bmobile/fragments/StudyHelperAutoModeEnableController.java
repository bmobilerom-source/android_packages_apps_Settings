/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;

import com.android.settings.core.TogglePreferenceController;

/** When off, study mode lists individual models only — no offline-then-AI Auto routing. */
public class StudyHelperAutoModeEnableController extends TogglePreferenceController {

    public StudyHelperAutoModeEnableController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return StudyHelperPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return StudyHelperAutoMode.isEnabled(mContext);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if (!Settings.System.putInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_AUTO_MODE_ENABLED, isChecked ? 1 : 0)) {
            return false;
        }
        if (!isChecked) {
            StudyHelperAutoMode.migrateOffAuto(mContext);
        }
        StudyHelperTutorBridge.notifySettingsChanged(mContext);
        return true;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (!StudyHelperAutoMode.isEnabled(mContext)) {
            StudyHelperAutoMode.migrateOffAuto(mContext);
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
