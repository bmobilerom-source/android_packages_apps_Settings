/*
 * Copyright (C) 2026 BashaMobile
 *
 * Disables a small allowlist of known analytics packages when present.
 * Does not claim to block modem/vendor telemetry.
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.util.Log;

import com.android.settings.core.TogglePreferenceController;

public class TelemetryBlockerSwitchController extends TogglePreferenceController {

    private static final String TAG = "TelemetryBlockerSwitch";
    private static final String PREF_KEY = "bmobile_telemetry_packages_disabled";

    /** Packages disabled when the switch is on (only if installed). */
    private static final String[] TARGET_PACKAGES = new String[] {
            "com.google.android.partnersetup",
            "com.google.android.apps.turbo",
            "com.android.traceur",
    };

    public TelemetryBlockerSwitchController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public boolean isChecked() {
        return Settings.Secure.getInt(mContext.getContentResolver(), PREF_KEY, 0) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        PackageManager pm = mContext.getPackageManager();
        int state = isChecked
                ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
                : PackageManager.COMPONENT_ENABLED_STATE_DEFAULT;
        for (String pkg : TARGET_PACKAGES) {
            try {
                pm.getApplicationInfo(pkg, 0);
                pm.setApplicationEnabledSetting(pkg, state, 0);
            } catch (PackageManager.NameNotFoundException e) {
                // Not installed — skip
            } catch (Exception e) {
                Log.w(TAG, "Failed to set enabled state for " + pkg, e);
            }
        }
        return Settings.Secure.putInt(mContext.getContentResolver(), PREF_KEY, isChecked ? 1 : 0);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return 0;
    }
}
