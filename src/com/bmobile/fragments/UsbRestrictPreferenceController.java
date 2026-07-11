/*
 * Copyright (C) 2026 BashaMobile
 *
 * Wires Lineage Trust USB data signaling restrict (charge-only style when locked).
 */
package com.bmobile.fragments;

import android.content.Context;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class UsbRestrictPreferenceController extends BasePreferenceController
        implements Preference.OnPreferenceChangeListener {

    public UsbRestrictPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return PrivacySecurityHelper.isUsbRestrictAvailable(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        Preference pref = screen.findPreference(getPreferenceKey());
        if (pref instanceof ListPreference) {
            ListPreference list = (ListPreference) pref;
            list.setEntries(R.array.bmobile_usb_restrict_entries);
            list.setEntryValues(R.array.bmobile_usb_restrict_values);
            list.setOnPreferenceChangeListener(this);
            updateState(list);
        }
    }

    @Override
    public void updateState(Preference preference) {
        if (!(preference instanceof ListPreference)) {
            return;
        }
        ListPreference list = (ListPreference) preference;
        String value = String.valueOf(PrivacySecurityHelper.getUsbRestrictMode(mContext));
        list.setValue(value);
        CharSequence entry = list.getEntry();
        if (entry != null) {
            list.setSummary(entry);
        }
        preference.setEnabled(getAvailabilityStatus() == AVAILABLE);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        int mode;
        try {
            mode = Integer.parseInt(String.valueOf(newValue));
        } catch (NumberFormatException e) {
            return false;
        }
        boolean ok = PrivacySecurityHelper.setUsbRestrictMode(mContext, mode);
        // #region agent log
        try {
            AgentDebugLog.log("C", "UsbRestrictPreferenceController.onPreferenceChange",
                    "usb_restrict_change",
                    new org.json.JSONObject().put("mode", mode).put("ok", ok)
                            .put("available", getAvailabilityStatus() == AVAILABLE));
        } catch (Throwable ignored) {
        }
        // #endregion
        if (ok) {
            updateState(preference);
        }
        return ok;
    }
}
