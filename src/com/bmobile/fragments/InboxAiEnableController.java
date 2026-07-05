/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.core.TogglePreferenceController;

public class InboxAiEnableController extends TogglePreferenceController {

    private PreferenceScreen mScreen;

    public InboxAiEnableController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_ENABLED, 0) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.System.putInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_ENABLED, isChecked ? 1 : 0);
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mScreen = screen;
        refreshDependents();
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        refreshDependents();
    }

    private void refreshDependents() {
        if (mScreen == null) {
            return;
        }
        final boolean enabled = isChecked();
        setEnabled("inbox_ai_erase", enabled);
        setEnabled("inbox_ai_feed", enabled);
        setEnabled("inbox_ai_status", enabled);
        setEnabled("inbox_ai_download", enabled);
        setEnabled("inbox_ai_model_mode", enabled);
        setEnabled("inbox_ai_out_notif", enabled);
        setEnabled("inbox_ai_out_feed", enabled);
        setEnabled("inbox_ai_feed_saved_only", enabled);
        setEnabled("inbox_ai_ingest_calls", enabled);
        setEnabled("inbox_ai_ingest_incoming", enabled);
        setEnabled("inbox_ai_allowlist_enable", enabled);
        setEnabled("inbox_ai_package_allowlist", enabled);
        setEnabled("inbox_ai_retention_days", enabled);
        setEnabled("inbox_ai_export_saved", enabled);
        setEnabled("inbox_ai_erase_delete_models", enabled);
        setEnabled("inbox_ai_out_aod", enabled);
        setEnabled("inbox_ai_out_overlay", enabled);
        setEnabled("inbox_ai_overlay_permission", enabled);
    }

    private void setEnabled(String key, boolean enabled) {
        Preference pref = mScreen.findPreference(key);
        if (pref != null) {
            pref.setEnabled(enabled);
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
