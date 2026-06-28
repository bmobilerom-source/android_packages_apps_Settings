/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Parent button to download the verified study model for the selected mode. */
public class StudyHelperDownloadController extends BasePreferenceController {

    private PreferenceScreen mScreen;

    public StudyHelperDownloadController(Context context, String preferenceKey) {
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

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        if (!StudyHelperPreferenceController.isInstalled(mContext)) {
            Toast.makeText(mContext, R.string.study_helper_not_installed, Toast.LENGTH_SHORT).show();
            return true;
        }
        if (StudyHelperTutorBridge.isDownloadInProgress(mContext)) {
            Toast.makeText(mContext, R.string.study_helper_download_in_progress, Toast.LENGTH_SHORT)
                    .show();
            return true;
        }
        int studyMode = Settings.System.getInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_STUDY_MODE, StudyHelperSettings.DEFAULT_STUDY_MODE);
        StudyHelperTutorBridge.TutorStatus status = StudyHelperTutorBridge.readStatus(mContext);
        int downloadMode = resolveDownloadMode(studyMode, status.installedModesMask);
        if (downloadMode == StudyHelperSettings.MODE_NONE) {
            Toast.makeText(mContext, R.string.study_helper_download_already_ready, Toast.LENGTH_SHORT)
                    .show();
            return true;
        }
        if (status.modelReady && studyMode != StudyHelperSettings.MODE_AUTO
                && status.modelMode == studyMode) {
            Toast.makeText(mContext, R.string.study_helper_download_already_ready, Toast.LENGTH_SHORT)
                    .show();
            return true;
        }
        StudyHelperTutorBridge.startDownload(mContext, downloadMode);
        Toast.makeText(mContext, R.string.study_helper_download_started, Toast.LENGTH_SHORT).show();
        refreshSummary();
        return true;
    }

    public void refreshSummary() {
        if (mScreen == null) {
            return;
        }
        Preference pref = mScreen.findPreference(getPreferenceKey());
        if (pref == null) {
            return;
        }
        int studyMode = Settings.System.getInt(mContext.getContentResolver(),
                StudyHelperSettings.KEY_STUDY_MODE, StudyHelperSettings.DEFAULT_STUDY_MODE);
        String modeLabel = StudyHelperModeLabels.label(studyMode);
        StudyHelperTutorBridge.TutorStatus status = StudyHelperTutorBridge.readStatus(mContext);

        if (status.downloadState == 1) {
            pref.setEnabled(false);
            pref.setSummary(mContext.getString(
                    R.string.study_helper_download_progress, status.downloadProgress));
            return;
        }
        pref.setEnabled(true);

        if (status.downloadState == 3 && status.downloadError != null
                && !status.downloadError.isEmpty()) {
            pref.setSummary(mContext.getString(
                    R.string.study_helper_download_failed_detail, status.downloadError));
            return;
        }

        if (status.modelBytes > 0 && status.installedModesMask == 0) {
            pref.setSummary(mContext.getString(R.string.study_helper_download_corrupt));
            return;
        }

        if (status.modelBytes > 0 && !status.modelReady
                && !StudyHelperSettings.isModeBitSet(status.installedModesMask, studyMode)
                && studyMode != StudyHelperSettings.MODE_AUTO) {
            pref.setSummary(mContext.getString(R.string.study_helper_download_corrupt));
            return;
        }

        if (studyMode == StudyHelperSettings.MODE_AUTO) {
            if (status.modelReady) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_ready));
                return;
            }
            int missing = resolveDownloadMode(studyMode, status.installedModesMask);
            if (missing == StudyHelperSettings.MODE_ULTIMATE) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_ultimate));
            } else if (missing == StudyHelperSettings.MODE_SUPER) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_super));
            } else if (missing == StudyHelperSettings.MODE_SMART) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_smart));
            } else if (missing == StudyHelperSettings.MODE_BETTER) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_better));
            } else if (missing == StudyHelperSettings.MODE_LOGIC) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_swift));
            } else if (missing == StudyHelperSettings.MODE_FACTS) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_plus));
            } else if (missing == StudyHelperSettings.MODE_TINY) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_tiny));
            } else if (missing == StudyHelperSettings.MODE_FLASH) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_flash));
            } else if (missing == StudyHelperSettings.MODE_QUICK) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_quick));
            } else if (missing == StudyHelperSettings.MODE_HISTORIAN) {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_historian));
            } else {
                pref.setSummary(mContext.getString(R.string.study_helper_download_auto_smart));
            }
            return;
        }

        if (status.modelReady && status.modelMode == studyMode) {
            pref.setSummary(mContext.getString(
                    R.string.study_helper_download_ready,
                    modeLabel,
                    formatSize(status.modelBytes)));
            return;
        }

        if (status.modelBytes > 0 && status.installedModesMask == 0) {
            pref.setSummary(mContext.getString(R.string.study_helper_download_corrupt));
            return;
        }

        if (StudyHelperSettings.isModeBitSet(status.installedModesMask, studyMode)) {
            pref.setSummary(mContext.getString(
                    R.string.study_helper_download_ready, modeLabel, ""));
            return;
        }

        final int otherCount = countOtherInstalledModes(status.installedModesMask, studyMode);
        if (otherCount > 0) {
            pref.setSummary(mContext.getString(
                    R.string.study_helper_download_with_others, modeLabel));
            return;
        }

        pref.setSummary(mContext.getString(R.string.study_helper_download_summary, modeLabel));
    }

    private int resolveDownloadMode(int studyMode, int installedMask) {
        if (studyMode != StudyHelperSettings.MODE_AUTO) {
            if (!StudyHelperDeviceProfile.isStudyModeSupported(mContext, studyMode)) {
                return StudyHelperSettings.MODE_SMART;
            }
            return studyMode;
        }
        return StudyHelperDeviceProfile.resolveAutoDownloadMode(mContext, installedMask);
    }

    private static int countOtherInstalledModes(int mask, int currentMode) {
        int count = 0;
        for (int mode = StudyHelperSettings.MODE_QUICK;
                mode <= StudyHelperSettings.MODE_HIGHEST_CATALOG; mode++) {
            if (mode != currentMode && StudyHelperSettings.isModeBitSet(mask, mode)) {
                count++;
            }
        }
        return count;
    }

    private static String formatSize(long bytes) {
        if (bytes <= 0) {
            return "";
        }
        if (bytes >= 1_000_000_000L) {
            return String.format(" (%.1f GB)", bytes / 1_000_000_000f);
        }
        if (bytes >= 1_000_000L) {
            return String.format(" (%.0f MB)", bytes / 1_000_000f);
        }
        return " (" + bytes + " B)";
    }
}
