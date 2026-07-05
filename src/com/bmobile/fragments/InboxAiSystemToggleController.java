/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import com.android.settings.core.TogglePreferenceController;

abstract class InboxAiSystemToggleController extends TogglePreferenceController {

    private final String mSettingsKey;
    private final int mDefaultValue;

    InboxAiSystemToggleController(Context context, String preferenceKey,
            String settingsKey, int defaultValue) {
        super(context, preferenceKey);
        mSettingsKey = settingsKey;
        mDefaultValue = defaultValue;
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        return Settings.System.getInt(mContext.getContentResolver(), mSettingsKey, mDefaultValue) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.System.putInt(mContext.getContentResolver(),
                mSettingsKey, isChecked ? 1 : 0);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }

    static boolean isNotificationListenerEnabled(Context context) {
        String flat = Settings.Secure.getString(context.getContentResolver(),
                "enabled_notification_listeners");
        if (TextUtils.isEmpty(flat)) {
            return false;
        }
        ComponentName cn = new ComponentName(InboxAiSettings.PACKAGE_NAME,
                "com.bmobile.inboxai.ingest.MessageNotificationListenerService");
        String[] names = flat.split(":");
        for (String name : names) {
            ComponentName enabled = ComponentName.unflattenFromString(name);
            if (cn.equals(enabled)) {
                return true;
            }
        }
        return false;
    }
}
