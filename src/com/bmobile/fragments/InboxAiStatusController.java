/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class InboxAiStatusController extends BasePreferenceController {

    private PreferenceScreen mScreen;

    public InboxAiStatusController(Context context, String preferenceKey) {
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

    public void refreshSummary() {
        if (mScreen == null) {
            return;
        }
        Preference pref = mScreen.findPreference(getPreferenceKey());
        if (pref == null) {
            return;
        }
        if (Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_ENABLED, 0) != 1) {
            pref.setSummary(mContext.getString(R.string.inbox_ai_status_disabled));
            return;
        }
        InboxAiBridge.InboxStatus status = InboxAiBridge.readStatus(mContext);
        if (status.downloadState == 1) {
            pref.setSummary(mContext.getString(
                    R.string.inbox_ai_status_downloading, status.downloadProgress));
            return;
        }
        if (status.modelReady || status.modelLoadable) {
            String label = !TextUtils.isEmpty(status.modelLabel)
                    ? status.modelLabel
                    : InboxAiModeLabels.label(status.modelMode);
            int resId = status.modelLoaded
                    ? R.string.inbox_ai_status_model_ready_loaded
                    : R.string.inbox_ai_status_model_ready;
            pref.setSummary(mContext.getString(resId, status.countToday, label));
            return;
        }
        pref.setSummary(mContext.getString(
                R.string.inbox_ai_status_model_missing, status.countToday));
    }
}
