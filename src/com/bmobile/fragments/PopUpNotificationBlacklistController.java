/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.EditTextPreference;
import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

public class PopUpNotificationBlacklistController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    public PopUpNotificationBlacklistController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(androidx.preference.PreferenceScreen screen) {
        super.displayPreference(screen);
        final Preference preference = screen.findPreference(getPreferenceKey());
        if (preference != null) {
            preference.setOnPreferenceChangeListener(this);
        }
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (!(preference instanceof EditTextPreference)) {
            return;
        }
        final EditTextPreference edit = (EditTextPreference) preference;
        final String value = Settings.System.getString(mContext.getContentResolver(),
                Settings.System.POP_UP_NOTIFICATION_BLACKLIST);
        edit.setText(value != null ? value : "");
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final String text = newValue != null ? String.valueOf(newValue).trim() : "";
        return Settings.System.putString(mContext.getContentResolver(),
                Settings.System.POP_UP_NOTIFICATION_BLACKLIST,
                TextUtils.isEmpty(text) ? null : text);
    }
}
