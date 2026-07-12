/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import com.android.settings.core.TogglePreferenceController;

/** Blocks new AI model downloads; installed models keep working offline. */
public class StudyHelperHardOfflineController extends TogglePreferenceController {

    public StudyHelperHardOfflineController(Context context, String preferenceKey) {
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
                StudyHelperSettings.KEY_HARD_OFFLINE, 0) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        final boolean success = Settings.System.putInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_HARD_OFFLINE, isChecked ? 1 : 0);
        if (success) {
            StudyHelperTutorBridge.notifySettingsChanged(mContext);
        }
        return success;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
