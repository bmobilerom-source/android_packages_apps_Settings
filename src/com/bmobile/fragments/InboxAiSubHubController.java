/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;
import com.android.settings.core.SubSettingLauncher;

import androidx.preference.Preference;

abstract class InboxAiSubHubController extends BasePreferenceController {

    private final Class<?> mDestination;
    private final int mTitleRes;

    InboxAiSubHubController(Context context, String preferenceKey,
            Class<?> destination, int titleRes) {
        super(context, preferenceKey);
        mDestination = destination;
        mTitleRes = titleRes;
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
                .setDestination(mDestination.getName())
                .setTitleRes(mTitleRes)
                .setSourceMetricsCategory(MetricsEvent.CUSTOM_SETTINGS)
                .launch();
        return true;
    }
}
