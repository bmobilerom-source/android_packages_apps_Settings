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

/** Live status: model download + floating button readiness. */
public class StudyHelperStatusController extends BasePreferenceController {

    private PreferenceScreen mScreen;

    public StudyHelperStatusController(Context context, String preferenceKey) {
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
        if (!status.enabled) {
            pref.setSummary(mContext.getString(R.string.study_helper_status_disabled));
            return;
        }
        if (status.downloadState == 1) {
            pref.setSummary(mContext.getString(
                    R.string.study_helper_status_downloading, status.downloadProgress));
            return;
        }
        if (status.downloadState == 3 && status.downloadError != null
                && !status.downloadError.isEmpty()) {
            pref.setSummary(mContext.getString(R.string.study_helper_status_failed));
            return;
        }
        if (!status.overlayGranted) {
            pref.setSummary(mContext.getString(R.string.study_helper_status_need_overlay));
            return;
        }
        if (status.modelReady) {
            String label = status.modelLabel;
            if (status.modelMode == StudyHelperSettings.MODE_AUTO) {
                label = StudyHelperModeLabels.label(StudyHelperSettings.MODE_AUTO);
            }
            if (status.modelLoaded) {
                pref.setSummary(mContext.getString(
                        R.string.study_helper_status_ready_loaded, label,
                        status.questionsToday));
            } else {
                pref.setSummary(mContext.getString(R.string.study_helper_status_ready, label));
            }
        } else if (status.modelBytes > 0 && status.installedModesMask == 0) {
            pref.setSummary(mContext.getString(R.string.study_helper_download_corrupt));
        } else if (status.installedModesMask != 0) {
            int studyMode = android.provider.Settings.System.getInt(
                    mContext.getContentResolver(),
                    StudyHelperSettings.KEY_STUDY_MODE,
                    StudyHelperSettings.DEFAULT_STUDY_MODE);
            pref.setSummary(mContext.getString(
                    R.string.study_helper_status_switch_mode,
                    StudyHelperModeLabels.label(studyMode)));
        } else if (status.overlayGranted) {
            pref.setSummary(mContext.getString(R.string.study_helper_status_overlay_only));
        } else {
            pref.setSummary(mContext.getString(R.string.study_helper_status_no_model));
        }
    }
}
