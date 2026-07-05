/*
 * Copyright (C) 2025 LineageOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/**
 * Testing entry points for SafeAlert under bMobile settings (not the public emergency UI).
 */
public class SafeAlertTestPreferenceController extends BasePreferenceController {

    private static final String TAG = "SafeAlertTestPref";

    public static final String KEY_SOS_MODE = "bmobile_safealert_sos_mode";
    public static final String KEY_FULL_SETTINGS = "bmobile_safealert_settings";

    private static final String EMERGENCY_INFO_PACKAGE = "com.android.emergency";
    private static final String SAFEALERT_SETTINGS_ACTIVITY =
            "com.bmobile.safealert.ui.SafeAlertSettingsActivity";
    private static final String ACTION_OPEN_SETTINGS = "com.bmobile.safealert.OPEN_SETTINGS";
    private static final String EXTRA_INITIAL_SCREEN =
            "com.bmobile.safealert.extra.INITIAL_SCREEN";
    private static final String SCREEN_SOS_MODE = "sos_mode";

    private final boolean mOpenSosMode;

    public SafeAlertTestPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
        mOpenSosMode = KEY_SOS_MODE.equals(preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return isEmergencyInfoInstalled() ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        if (!isEmergencyInfoInstalled()) {
            Toast.makeText(mContext, R.string.bmobile_safealert_not_installed,
                    Toast.LENGTH_LONG).show();
            return true;
        }
        try {
            Intent intent = new Intent(ACTION_OPEN_SETTINGS);
            intent.setClassName(EMERGENCY_INFO_PACKAGE, SAFEALERT_SETTINGS_ACTIVITY);
            if (mOpenSosMode) {
                intent.putExtra(EXTRA_INITIAL_SCREEN, SCREEN_SOS_MODE);
            }
            mContext.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to open SafeAlert", e);
            Toast.makeText(mContext, R.string.bmobile_safealert_open_failed,
                    Toast.LENGTH_LONG).show();
        }
        return true;
    }

    private boolean isEmergencyInfoInstalled() {
        try {
            mContext.getPackageManager().getPackageInfo(EMERGENCY_INFO_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
