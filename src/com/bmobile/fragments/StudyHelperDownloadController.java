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
        // Fresh status resyncs disk → installed_modes_mask (never trust stale Settings alone).
        StudyHelperTutorBridge.TutorStatus status = StudyHelperTutorBridge.readStatus(mContext);
        int downloadMode = resolveDownloadMode(studyMode, status.installedModesMask);
        if (downloadMode == StudyHelperSettings.MODE_NONE) {
            // Auto only: every required Auto tier is already present.
            Toast.makeText(mContext, R.string.study_helper_download_already_ready, Toast.LENGTH_SHORT)
                    .show();
            return true;
        }
        // Only the *target* catalog bit counts — another installed tier must not block this mode.
        if (StudyHelperSettings.isModeBitSet(status.installedModesMask, downloadMode)) {
            Toast.makeText(mContext, R.string.study_helper_download_already_ready, Toast.LENGTH_SHORT)
                    .show();
            return true;
        }
        // Corrupt / orphan bytes — clear by starting a fresh download of the target mode.
        if (status.modelBytes > 0 && status.installedModesMask == 0) {
            StudyHelperTutorBridge.startDownload(mContext, downloadMode);
            Toast.makeText(mContext, R.string.study_helper_download_corrupt, Toast.LENGTH_LONG)
                    .show();
            refreshSummary();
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
            if (status.downloadProgress > 0 && status.downloadProgress < 100) {
                pref.setSummary(mContext.getString(
                        R.string.study_helper_download_resuming, status.downloadProgress));
            } else {
                pref.setSummary(mContext.getString(
                        R.string.study_helper_download_progress, status.downloadProgress));
            }
            return;
        }
        pref.setEnabled(true);

        if (status.downloadState == 3 && status.downloadError != null
                && !status.downloadError.isEmpty()) {
            pref.setSummary(mContext.getString(
                    R.string.study_helper_download_failed_detail, status.downloadError));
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

        if (StudyHelperSettings.isModeBitSet(status.installedModesMask, studyMode)
                && status.modelReady) {
            pref.setSummary(mContext.getString(
                    R.string.study_helper_download_ready,
                    modeLabel,
                    formatSize(status.modelBytes)));
            return;
        }

        // Truncated/partial file for this mode without a valid install bit.
        if (status.modelBytes > 0
                && !StudyHelperSettings.isModeBitSet(status.installedModesMask, studyMode)) {
            pref.setSummary(mContext.getString(R.string.study_helper_download_corrupt));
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

    public static void requestDownloadFromUi(Context context) {
        if (!StudyHelperPreferenceController.isInstalled(context)) {
            Toast.makeText(context, R.string.study_helper_not_installed, Toast.LENGTH_SHORT).show();
            return;
        }
        if (StudyHelperTutorBridge.isDownloadInProgress(context)) {
            Toast.makeText(context, R.string.study_helper_download_in_progress, Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        int studyMode = Settings.System.getInt(context.getContentResolver(),
                StudyHelperSettings.KEY_STUDY_MODE, StudyHelperSettings.DEFAULT_STUDY_MODE);
        StudyHelperTutorBridge.TutorStatus status = StudyHelperTutorBridge.readStatus(context);
        int downloadMode = resolveDownloadModeStatic(context, studyMode, status.installedModesMask);
        if (downloadMode == StudyHelperSettings.MODE_NONE) {
            Toast.makeText(context, R.string.study_helper_download_already_ready, Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        if (StudyHelperSettings.isModeBitSet(status.installedModesMask, downloadMode)) {
            Toast.makeText(context, R.string.study_helper_download_already_ready, Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        StudyHelperTutorBridge.startDownload(context, downloadMode);
        Toast.makeText(context, R.string.study_helper_download_started, Toast.LENGTH_SHORT).show();
    }

    private static int resolveDownloadModeStatic(Context context, int studyMode, int installedMask) {
        if (studyMode != StudyHelperSettings.MODE_AUTO) {
            if (!StudyHelperDeviceProfile.isStudyModeSupported(context, studyMode)) {
                return StudyHelperSettings.MODE_SMART;
            }
            return studyMode;
        }
        return StudyHelperDeviceProfile.resolveAutoDownloadMode(context, installedMask);
    }

    private int resolveDownloadMode(int studyMode, int installedMask) {
        return resolveDownloadModeStatic(mContext, studyMode, installedMask);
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
