/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import com.android.settings.core.TogglePreferenceController;

public class StudyHelperTopicShortcutsController extends TogglePreferenceController {

    public StudyHelperTopicShortcutsController(Context context, String preferenceKey) {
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
                StudyHelperSettings.KEY_TOPIC_SHORTCUTS, 1) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        final boolean success = Settings.System.putInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_TOPIC_SHORTCUTS, isChecked ? 1 : 0);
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
