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

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

/** Shared toggle for Advanced AI feature flags (status folded into summary). */
abstract class AiAdvancedFlagToggleController extends TogglePreferenceController {

    AiAdvancedFlagToggleController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    abstract String settingsKey();

    abstract int defaultValue();

    /** Catalog kind for install status, or null if no model file. */
    String assetKind() {
        return null;
    }

    abstract int baseSummaryRes();

    @Override
    public int getAvailabilityStatus() {
        return StudyHelperPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return Settings.System.getInt(mContext.getContentResolver(),
                settingsKey(), defaultValue()) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        final boolean success = Settings.System.putInt(mContext.getContentResolver(),
                settingsKey(), isChecked ? 1 : 0);
        if (success) {
            StudyHelperTutorBridge.notifySettingsChanged(mContext);
        }
        return success;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        preference.setSummary(buildSummary());
    }

    private CharSequence buildSummary() {
        String base = mContext.getString(baseSummaryRes());
        String kind = assetKind();
        if (TextUtils.isEmpty(kind)) {
            return base;
        }
        String status = mContext.getString(R.string.ai_advanced_missing);
        for (AiAssetBridge.AssetRow row : AiAssetBridge.readAdvancedAssets(mContext)) {
            if (!kind.equals(row.kind)) {
                continue;
            }
            if (!row.downloadable) {
                status = mContext.getString(R.string.ai_advanced_not_pinned);
            } else if (row.installed) {
                status = mContext.getString(R.string.ai_advanced_ready);
            } else {
                status = mContext.getString(R.string.ai_advanced_missing);
            }
            break;
        }
        return mContext.getString(R.string.ai_advanced_toggle_summary, base, status);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
