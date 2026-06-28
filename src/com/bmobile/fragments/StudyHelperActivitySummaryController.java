/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Read-only local activity summary — no network. */
public class StudyHelperActivitySummaryController extends BasePreferenceController {

    private PreferenceScreen mScreen;

    public StudyHelperActivitySummaryController(Context context, String preferenceKey) {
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
        mScreen = screen;
        refreshSummary();
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        refreshSummary();
    }

    public void refreshSummary() {
        if (mScreen == null) {
            return;
        }
        Preference pref = mScreen.findPreference(getPreferenceKey());
        if (pref == null) {
            return;
        }
        StudyHelperTutorBridge.TutorStatus status = StudyHelperTutorBridge.readStatus(mContext);
        pref.setSummary(mContext.getString(
                R.string.study_helper_activity_summary,
                status.questionsToday,
                status.questionsWeek,
                status.flashcardCount));
    }
}
