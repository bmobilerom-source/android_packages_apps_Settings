/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.Preference;

import com.bmobile.customization.AbstractIntListPreferenceController;

public class StudyHelperLauncherStyleController extends AbstractIntListPreferenceController {

    public StudyHelperLauncherStyleController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    protected int getDefaultValue() {
        return StudyHelperSettings.STYLE_FAB;
    }

    @Override
    protected String getSettingKey() {
        return StudyHelperSettings.KEY_LAUNCHER_STYLE;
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
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final boolean changed = super.onPreferenceChange(preference, newValue);
        if (changed) {
            notifyTutorApp();
        }
        return changed;
    }

    private void notifyTutorApp() {
        StudyHelperTutorBridge.syncOverlay(mContext);
    }
}
