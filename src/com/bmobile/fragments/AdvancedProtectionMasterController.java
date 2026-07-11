/*
 * Copyright (C) 2026 BashaMobile
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.TwoStatePreference;

import com.android.settings.core.TogglePreferenceController;

/** Master switch: enables the core protection set and reveals child toggles. */
public class AdvancedProtectionMasterController extends TogglePreferenceController {

    private static final String[] DEPENDENT_KEYS = {
            "ap_customize_category",
            "ap_strict_pin_lockout",
            "ap_block_unknown_sources",
            "ap_usb_data_locked",
            "ap_auto_reboot",
            "ap_disable_2g",
            "ap_disable_3g",
            "ap_block_profile_loopback",
    };

    private PreferenceScreen mScreen;

    public AdvancedProtectionMasterController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return AdvancedProtectionHelper.isMasterEnabled(mContext);
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        final boolean ok = AdvancedProtectionHelper.setMasterEnabled(mContext, isChecked);
        // #region agent log
        try {
            AgentDebugLog.log("UI", "AdvancedProtectionMasterController.setChecked",
                    "master_ui_toggle",
                    new org.json.JSONObject()
                            .put("enabled", isChecked)
                            .put("ok", ok)
                            .put("childrenVisible", isChecked));
        } catch (Throwable ignored) {
        }
        // #endregion
        refreshDependentVisibility();
        return ok;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mScreen = screen;
        refreshDependentVisibility();
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (preference != null) {
            preference.setSummary(null);
        }
        refreshDependentVisibility();
    }

    private void refreshDependentVisibility() {
        if (mScreen == null) {
            return;
        }
        final boolean on = AdvancedProtectionHelper.isMasterEnabled(mContext);
        for (String key : DEPENDENT_KEYS) {
            final Preference pref = mScreen.findPreference(key);
            if (pref == null) {
                continue;
            }
            pref.setVisible(on);
            if (on && pref instanceof TwoStatePreference) {
                final String secureKey = secureKeyForPref(key);
                if (secureKey != null) {
                    ((TwoStatePreference) pref).setChecked(
                            AdvancedProtectionHelper.isChildEnabled(mContext, secureKey));
                }
            }
        }
    }

    private static String secureKeyForPref(String prefKey) {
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
                return null;
        }
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
