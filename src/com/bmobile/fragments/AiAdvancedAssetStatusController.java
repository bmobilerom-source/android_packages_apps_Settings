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

abstract class AiAdvancedAssetStatusController extends BasePreferenceController {

    private PreferenceScreen mScreen;

    AiAdvancedAssetStatusController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    abstract String kind();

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
        AiAssetBridge.AssetRow match = null;
        for (AiAssetBridge.AssetRow row : AiAssetBridge.readAdvancedAssets(mContext)) {
            if (kind().equals(row.kind)) {
                match = row;
                break;
            }
        }
        if (match == null) {
            pref.setSummary(R.string.ai_advanced_gated);
            return;
        }
        if (!match.downloadable) {
            pref.setSummary(R.string.ai_advanced_not_pinned);
        } else if (match.installed) {
            pref.setSummary(R.string.ai_advanced_ready);
        } else {
            pref.setSummary(R.string.ai_advanced_missing);
        }
    }
}
