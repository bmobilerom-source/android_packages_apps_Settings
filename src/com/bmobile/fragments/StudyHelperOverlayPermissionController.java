/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/** Enable switch — opens Study Helper overlay toggle directly (not the system app list). */
public class StudyHelperOverlayPermissionController extends TogglePreferenceController {

    public StudyHelperOverlayPermissionController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return StudyHelperPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return StudyHelperTutorBridge.canTutorDrawOverlays(mContext);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if (isChecked && !StudyHelperTutorBridge.canTutorDrawOverlays(mContext)) {
            StudyHelperTutorBridge.openOverlayPermissionSettings(mContext);
            return false;
        }
        if (!isChecked && StudyHelperTutorBridge.canTutorDrawOverlays(mContext)) {
            StudyHelperTutorBridge.openOverlayPermissionSettings(mContext);
            return true;
        }
        return isChecked();
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference == null) {
            return;
        }
        if (StudyHelperTutorBridge.canTutorDrawOverlays(mContext)) {
            preference.setSummary(mContext.getString(
                    R.string.study_helper_overlay_permission_granted));
            if (Settings.System.getInt(mContext.getContentResolver(),
                    StudyHelperSettings.KEY_ENABLED, 0) == 1) {
                StudyHelperTutorBridge.syncOverlay(mContext);
            }
        } else {
            preference.setSummary(mContext.getString(
                    R.string.study_helper_overlay_permission_enable_hint));
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
