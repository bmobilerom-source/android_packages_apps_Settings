/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.text.TextUtils;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class AiDownloadAllStatusController extends BasePreferenceController {

    private PreferenceScreen mScreen;

    public AiDownloadAllStatusController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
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

    private void refreshSummary() {
        if (mScreen == null) {
            return;
        }
        Preference pref = mScreen.findPreference(getPreferenceKey());
        if (pref == null) {
            return;
        }
        int state = AiAssetBridge.getAssetState(mContext);
        int progress = AiAssetBridge.getAssetProgress(mContext);
        String message = AiAssetBridge.getAssetMessage(mContext);
        String current = AiAssetBridge.getAssetCurrent(mContext);
        switch (state) {
            case AiAssetBridge.STATE_RUNNING:
                String detail = TextUtils.isEmpty(current) ? message : current;
                pref.setSummary(mContext.getString(R.string.ai_download_all_status_running,
                        progress, TextUtils.isEmpty(detail) ? "…" : detail));
                break;
            case AiAssetBridge.STATE_DONE:
                pref.setSummary(mContext.getString(R.string.ai_download_all_status_done,
                        TextUtils.isEmpty(message) ? "OK" : message));
                break;
            case AiAssetBridge.STATE_FAIL:
                pref.setSummary(mContext.getString(R.string.ai_download_all_status_fail,
                        TextUtils.isEmpty(message) ? "error" : message));
                break;
            default:
                pref.setSummary(R.string.ai_download_all_status_idle);
                break;
        }
    }
}
