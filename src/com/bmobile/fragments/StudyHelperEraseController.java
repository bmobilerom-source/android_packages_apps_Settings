/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Erases downloaded models and resets install state. */
public class StudyHelperEraseController extends BasePreferenceController {

    public StudyHelperEraseController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return StudyHelperPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        Intent intent = new Intent(StudyHelperSettings.ACTION_ERASE_ALL_DATA);
        intent.setPackage(StudyHelperSettings.PACKAGE_NAME);
        mContext.sendBroadcast(intent);
        android.provider.Settings.System.putInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_MODEL_INSTALLED_MODE, 0);
        Toast.makeText(mContext, R.string.study_helper_erase_started, Toast.LENGTH_SHORT).show();
        return true;
    }
}
