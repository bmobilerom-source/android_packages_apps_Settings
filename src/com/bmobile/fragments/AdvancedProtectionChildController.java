/*
 * Copyright (C) 2026 BashaMobile
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;

import com.android.settings.core.TogglePreferenceController;

/**
 * Generic child toggle for hardened protection. Preference key must match a
 * {@link Settings.Secure} BMOBILE_AP_* key.
 */
public class AdvancedProtectionChildController extends TogglePreferenceController {

    private final String mSecureKey;

    public AdvancedProtectionChildController(Context context, String preferenceKey) {
        super(context, preferenceKey);
        mSecureKey = mapPrefKeyToSecure(preferenceKey);
    }

    private static String mapPrefKeyToSecure(String prefKey) {
        if (TextUtils.isEmpty(prefKey)) {
            return prefKey;
        }
        switch (prefKey) {
            case "ap_strict_pin_lockout":
                return Settings.Secure.BMOBILE_AP_STRICT_PIN_LOCKOUT;
            case "ap_block_unknown_sources":
                return Settings.Secure.BMOBILE_AP_BLOCK_UNKNOWN_SOURCES;
            case "ap_usb_data_locked":
                return Settings.Secure.BMOBILE_AP_USB_DATA_LOCKED;
            case "ap_auto_reboot":
                return Settings.Secure.BMOBILE_AP_AUTO_REBOOT;
            case "ap_disable_2g":
                return Settings.Secure.BMOBILE_AP_DISABLE_2G;
            case "ap_disable_3g":
                return Settings.Secure.BMOBILE_AP_DISABLE_3G;
            case "ap_block_profile_loopback":
                return Settings.Secure.BMOBILE_AP_BLOCK_PROFILE_LOOPBACK;
            default:
                return prefKey;
        }
    }

    @Override
    public int getAvailabilityStatus() {
        // Hide individual toggles until the master switch is on.
        return AdvancedProtectionHelper.isMasterEnabled(mContext)
                ? AVAILABLE
                : CONDITIONALLY_UNAVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return AdvancedProtectionHelper.isChildEnabled(mContext, mSecureKey);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return AdvancedProtectionHelper.setChild(mContext, mSecureKey, isChecked);
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
