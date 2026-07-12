/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.bmobile.customization.AbstractIntListPreferenceController;

public class InboxAiRetentionController extends AbstractIntListPreferenceController {

    public InboxAiRetentionController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    protected int getDefaultValue() {
        return InboxAiSettings.DEFAULT_RETENTION_DAYS;
    }

    @Override
    protected String getSettingKey() {
        return InboxAiSettings.KEY_RETENTION_DAYS;
    }

    @Override
    protected boolean isSecure() {
        return false;
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref instanceof ListPreference) {
            ListPreference list = (ListPreference) pref;
            list.setEntries(R.array.inbox_ai_retention_entries);
            list.setEntryValues(R.array.inbox_ai_retention_values);
        }
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference == null) {
            return;
        }
        int days = Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_RETENTION_DAYS, InboxAiSettings.DEFAULT_RETENTION_DAYS);
        long lastErase = Settings.System.getLong(mContext.getContentResolver(),
                InboxAiSettings.KEY_LAST_ERASE_MS, 0L);
        if (lastErase > 0L) {
            CharSequence when = android.text.format.DateUtils.getRelativeTimeSpanString(
                    lastErase, System.currentTimeMillis(),
                    android.text.format.DateUtils.MINUTE_IN_MILLIS);
            preference.setSummary(mContext.getString(
                    R.string.inbox_ai_retention_summary_with_erase, days, when));
        } else {
            preference.setSummary(mContext.getString(
                    R.string.inbox_ai_retention_summary, days));
        }
    }
}
