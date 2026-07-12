/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.Preference;

import com.bmobile.customization.AbstractIntListPreferenceController;

/** Balanced / Fast / Quality answer profile — affects tokens, threads, temperature. */
public class StudyHelperAnswerProfileController extends AbstractIntListPreferenceController {

    public StudyHelperAnswerProfileController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    protected int getDefaultValue() {
        return StudyHelperSettings.ANSWER_PROFILE_BALANCED;
    }

    @Override
    protected String getSettingKey() {
        return StudyHelperSettings.KEY_ANSWER_PROFILE;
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
            StudyHelperTutorBridge.notifySettingsChanged(mContext);
        }
        return changed;
    }
}
