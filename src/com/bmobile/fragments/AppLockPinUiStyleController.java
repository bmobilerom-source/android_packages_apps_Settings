/*
 * Copyright (C) 2026 BashaMobile
 */

package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.core.BasePreferenceController;
import com.android.settings.R;

import android.app.applock.AppLockManager;

public class AppLockPinUiStyleController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    public AppLockPinUiStyleController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference preference = screen.findPreference(getPreferenceKey());
        if (preference != null) {
            preference.setOnPreferenceChangeListener(this);
        }
    }

    @Override
    public void updateState(Preference preference) {
        if (!(preference instanceof ListPreference)) {
            return;
        }
        ListPreference list = (ListPreference) preference;
        AppLockHelper helper = AppLockHelper.get(mContext);
        if (helper == null) {
            preference.setEnabled(false);
            return;
        }
        preference.setEnabled(true);
        String style = helper.getPinUiStyle();
        list.setValue(style != null ? style : AppLockManager.PIN_UI_STYLE_PASSCODE_VIEW);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        AppLockHelper helper = AppLockHelper.get(mContext);
        if (helper == null || !(newValue instanceof String)) {
            return false;
        }
        helper.setPinUiStyle((String) newValue);
        return true;
    }
}
