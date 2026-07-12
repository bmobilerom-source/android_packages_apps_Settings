/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Opens Study Helper file picker to import any GGUF (Custom study mode). */
public class StudyHelperImportController extends BasePreferenceController
        implements Preference.OnPreferenceClickListener {

    public StudyHelperImportController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return StudyHelperPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref != null) {
            pref.setOnPreferenceClickListener(this);
        }
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        int mask = Settings.System.getInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_MODEL_INSTALLED_MODE, 0);
        if (StudyHelperSettings.isModeBitSet(mask, StudyHelperSettings.MODE_CUSTOM)) {
            preference.setSummary(R.string.study_helper_import_summary_ready);
        } else {
            preference.setSummary(R.string.study_helper_import_summary);
        }
    }

    @Override
    public boolean onPreferenceClick(Preference preference) {
        Intent intent = new Intent("com.bmobile.tutor.action.IMPORT_GGUF");
        intent.setPackage(StudyHelperSettings.PACKAGE_NAME);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            mContext.startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
