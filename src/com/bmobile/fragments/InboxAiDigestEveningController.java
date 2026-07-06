/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.bmobile.customization.AbstractIntListPreferenceController;

public class InboxAiDigestEveningController extends AbstractIntListPreferenceController {

    public InboxAiDigestEveningController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    protected int getDefaultValue() {
        return InboxAiSettings.DEFAULT_DIGEST_EVENING;
    }

    @Override
    protected String getSettingKey() {
        return InboxAiSettings.KEY_DIGEST_EVENING;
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
            list.setEntries(R.array.inbox_ai_digest_hour_entries);
            list.setEntryValues(R.array.inbox_ai_digest_hour_values);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        boolean ok = super.onPreferenceChange(preference, newValue);
        if (ok) {
            InboxAiSettingsNotify.ping(mContext);
        }
        return ok;
    }
}
