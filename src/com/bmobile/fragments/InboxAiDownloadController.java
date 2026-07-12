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

/** Download verified on-device model for the selected Inbox AI tier. */
public class InboxAiDownloadController extends BasePreferenceController {

    private PreferenceScreen mScreen;

    public InboxAiDownloadController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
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
        if (!InboxAiPreferenceController.isInstalled(mContext)) {
            Toast.makeText(mContext, R.string.inbox_ai_not_installed, Toast.LENGTH_SHORT).show();
            return true;
        }
        if (InboxAiBridge.isDownloadInProgress(mContext)) {
            Toast.makeText(mContext, R.string.inbox_ai_download_in_progress, Toast.LENGTH_SHORT)
                    .show();
            return true;
        }
        int modelMode = Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_MODEL_MODE, InboxAiSettings.DEFAULT_MODEL_MODE);
        modelMode = InboxAiDeviceProfile.sanitizeModelMode(mContext, modelMode);
        String modeLabel = InboxAiModeLabels.label(modelMode);
        // Fresh status resyncs disk → mask (another tier / tutor share must not block this mode).
        InboxAiBridge.InboxStatus status = InboxAiBridge.readStatus(mContext);
        if (InboxAiSettings.isModeBitSet(status.installedModesMask, modelMode)
                && status.modelReady
                && status.modelMode == modelMode) {
            Toast.makeText(mContext, R.string.inbox_ai_download_already_ready, Toast.LENGTH_SHORT)
                    .show();
            return true;
        }
        if (StudyHelperTutorBridge.isTutorInstalled(mContext)) {
            StudyHelperTutorBridge.TutorStatus tutor = StudyHelperTutorBridge.readStatus(mContext);
            if (StudyHelperSettings.isModeBitSet(tutor.installedModesMask, modelMode)) {
                InboxAiBridge.syncSharedModelFromTutor(mContext, modelMode);
                Toast.makeText(mContext, R.string.inbox_ai_download_shared_sync, Toast.LENGTH_LONG)
                        .show();
                refreshSummary();
                return true;
            }
            if (InboxAiBridge.isLowRamDevice(mContext) && modelMode == InboxAiSettings.MODE_TINY) {
                StudyHelperTutorBridge.startDownload(mContext, StudyHelperSettings.MODE_TINY);
                Toast.makeText(mContext, R.string.inbox_ai_download_shared_study_helper,
                        Toast.LENGTH_LONG).show();
                refreshSummary();
                return true;
            }
        }
        // Never block downloads — warn only. User may close apps before first load.
        android.app.ActivityManager am = mContext.getSystemService(android.app.ActivityManager.class);
        if (am != null) {
            android.app.ActivityManager.MemoryInfo mem = new android.app.ActivityManager.MemoryInfo();
            am.getMemoryInfo(mem);
            if (InboxAiModelSizes.exceedsAvailableRam(mem.availMem, modelMode)) {
                Toast.makeText(mContext,
                        mContext.getString(R.string.inbox_ai_download_low_memory,
                                modeLabel, InboxAiModeLabels.label(InboxAiSettings.MODE_TINY)),
                        Toast.LENGTH_LONG).show();
            }
        }
        InboxAiBridge.startDownload(mContext, modelMode);
        Toast.makeText(mContext, R.string.inbox_ai_download_started, Toast.LENGTH_SHORT).show();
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
        int modelMode = Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_MODEL_MODE, InboxAiSettings.DEFAULT_MODEL_MODE);
        String modeLabel = InboxAiModeLabels.label(modelMode);
        InboxAiBridge.InboxStatus status = InboxAiBridge.readStatus(mContext);

        if (status.downloadState == 1) {
            pref.setEnabled(false);
            if (status.downloadProgress > 0 && status.downloadProgress < 100) {
                pref.setSummary(mContext.getString(
                        R.string.inbox_ai_download_resuming, status.downloadProgress));
            } else {
                pref.setSummary(mContext.getString(
                        R.string.inbox_ai_download_progress, status.downloadProgress));
            }
            return;
        }
        pref.setEnabled(true);

        if (status.downloadState == 3 && status.downloadError != null
                && !status.downloadError.isEmpty()) {
            pref.setSummary(mContext.getString(
                    R.string.inbox_ai_download_failed_detail, status.downloadError));
            return;
        }

        if (status.modelBytes > 0 && status.installedModesMask == 0) {
            pref.setSummary(mContext.getString(R.string.inbox_ai_download_corrupt));
            return;
        }

        if (InboxAiSettings.isModeBitSet(status.installedModesMask, modelMode)
                && status.modelReady) {
            pref.setSummary(mContext.getString(
                    R.string.inbox_ai_download_ready,
                    modeLabel,
                    formatSize(status.modelBytes)));
            return;
        }

        if (status.modelBytes > 0
                && !InboxAiSettings.isModeBitSet(status.installedModesMask, modelMode)) {
            pref.setSummary(mContext.getString(R.string.inbox_ai_download_corrupt));
            return;
        }

        String base = mContext.getString(R.string.inbox_ai_download_summary, modeLabel);
        android.app.ActivityManager am = mContext.getSystemService(android.app.ActivityManager.class);
        if (am != null) {
            android.app.ActivityManager.MemoryInfo mem = new android.app.ActivityManager.MemoryInfo();
            am.getMemoryInfo(mem);
            if (InboxAiModelSizes.exceedsAvailableRam(mem.availMem, modelMode)) {
                base = mContext.getString(R.string.inbox_ai_download_low_memory_hint,
                        modeLabel, InboxAiModeLabels.label(InboxAiSettings.MODE_TINY));
            }
        }
        pref.setSummary(buildDownloadSummary(base));
    }

    private String buildDownloadSummary(String base) {
        if (StudyHelperTutorBridge.isTutorInstalled(mContext)) {
            return base + "\n" + mContext.getString(R.string.inbox_ai_download_shared_hint);
        }
        return base;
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
