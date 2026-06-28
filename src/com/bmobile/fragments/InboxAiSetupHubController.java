/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.core.SubSettingLauncher;

/** Opens the access setup page; shows live permission status on the main screen. */
public class InboxAiSetupHubController extends BasePreferenceController {

    private PreferenceScreen mScreen;

    public InboxAiSetupHubController(Context context, String preferenceKey) {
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
        new SubSettingLauncher(mContext)
                .setDestination(InboxAiSetupFragment.class.getName())
                .setTitleRes(R.string.inbox_ai_setup_title)
                .setSourceMetricsCategory(MetricsEvent.CUSTOM_SETTINGS)
                .launch();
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
        int granted = 0;
        if (InboxAiSystemToggleController.isNotificationListenerEnabled(mContext)) {
            granted++;
        }
        if (InboxAiSmsPermissionController.hasSmsPermission(mContext)) {
            granted++;
        }
        if (InboxAiBridge.canDrawOverlays(mContext)) {
            granted++;
        }
        if (granted == 3) {
            pref.setSummary(mContext.getString(R.string.inbox_ai_setup_summary_ready));
        } else {
            pref.setSummary(mContext.getString(R.string.inbox_ai_setup_summary_progress,
                    granted));
        }
    }
}
