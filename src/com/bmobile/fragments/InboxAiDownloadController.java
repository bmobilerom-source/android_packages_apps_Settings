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
        InboxAiBridge.InboxStatus status = InboxAiBridge.readStatus(mContext);
        if (status.modelReady && status.modelMode == modelMode) {
            Toast.makeText(mContext, R.string.inbox_ai_download_already_ready, Toast.LENGTH_SHORT)
                    .show();
            return true;
        }
        if (InboxAiSettings.isModeBitSet(status.installedModesMask, modelMode)) {
            Toast.makeText(mContext, R.string.inbox_ai_download_already_ready, Toast.LENGTH_SHORT)
                    .show();
            return true;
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
            pref.setSummary(mContext.getString(
                    R.string.inbox_ai_download_progress, status.downloadProgress));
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

        if (status.modelReady && status.modelMode == modelMode) {
            pref.setSummary(mContext.getString(
                    R.string.inbox_ai_download_ready,
                    modeLabel,
                    formatSize(status.modelBytes)));
            return;
        }

        if (InboxAiSettings.isModeBitSet(status.installedModesMask, modelMode)) {
            pref.setSummary(mContext.getString(
                    R.string.inbox_ai_download_ready, modeLabel, ""));
            return;
        }

        pref.setSummary(mContext.getString(R.string.inbox_ai_download_summary, modeLabel));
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
