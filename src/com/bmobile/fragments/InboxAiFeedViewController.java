/*
 * Copyright (C) 2026 BMobile
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class InboxAiFeedViewController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    public InboxAiFeedViewController(Context context, String preferenceKey) {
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
        if (!(preference instanceof ListPreference)) {
            return;
        }
        ListPreference list = (ListPreference) preference;
        String value = Settings.System.getString(mContext.getContentResolver(),
                InboxAiSettings.KEY_FEED_VIEW);
        if (TextUtils.isEmpty(value)) {
            value = InboxAiSettings.DEFAULT_FEED_VIEW;
        }
        list.setValue(value);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        Settings.System.putString(mContext.getContentResolver(),
                InboxAiSettings.KEY_FEED_VIEW, String.valueOf(newValue));
        mContext.sendBroadcast(new android.content.Intent(InboxAiSettings.ACTION_FEED_CHANGED)
                .setPackage(InboxAiSettings.PACKAGE_NAME));
        return true;
    }
}
