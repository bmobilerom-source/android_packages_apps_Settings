/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.EditTextPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Comma- or newline-separated package names when allowlist is enabled. */
public class InboxAiPackageAllowlistController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    private static final String DEFAULT_LIST =
            "com.android.mms,com.google.android.apps.messaging,com.whatsapp,"
                    + "com.android.dialer,com.google.android.dialer,com.android.email,"
                    + "com.google.android.gm,org.telegram.messenger,org.thoughtcrime.securesms";

    public InboxAiPackageAllowlistController(Context context, String preferenceKey) {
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
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref != null) {
            pref.setOnPreferenceChangeListener(this);
        }
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (!(preference instanceof EditTextPreference)) {
            return;
        }
        EditTextPreference edit = (EditTextPreference) preference;
        String value = Settings.System.getString(mContext.getContentResolver(),
                InboxAiSettings.KEY_PACKAGE_ALLOWLIST);
        if (TextUtils.isEmpty(value)) {
            edit.setText(DEFAULT_LIST.replace(',', '\n'));
            edit.setSummary(mContext.getString(R.string.inbox_ai_allowlist_default_summary));
        } else {
            edit.setText(value.replace(',', '\n'));
            edit.setSummary(mContext.getString(R.string.inbox_ai_allowlist_custom_summary));
        }
        boolean enabled = Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_ALLOWLIST_ENABLED, 0) == 1;
        preference.setEnabled(enabled);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (!(preference instanceof EditTextPreference)) {
            return false;
        }
        String text = String.valueOf(newValue).trim();
        text = text.replace('\n', ',').replace(" ", "");
        Settings.System.putString(mContext.getContentResolver(),
                InboxAiSettings.KEY_PACKAGE_ALLOWLIST, text);
        EditTextPreference edit = (EditTextPreference) preference;
        edit.setText(text.replace(',', '\n'));
        edit.setSummary(mContext.getString(R.string.inbox_ai_allowlist_custom_summary));
        return true;
    }
}
