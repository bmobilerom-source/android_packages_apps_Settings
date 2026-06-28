/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.Preference;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.core.SubSettingLauncher;

/** Opens model, filters, and optional output settings. */
public class InboxAiAdvancedHubController extends BasePreferenceController {

    public InboxAiAdvancedHubController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        new SubSettingLauncher(mContext)
                .setDestination(InboxAiAdvancedFragment.class.getName())
                .setTitleRes(R.string.inbox_ai_advanced_title)
                .setSourceMetricsCategory(MetricsEvent.CUSTOM_SETTINGS)
                .launch();
        return true;
    }
}
