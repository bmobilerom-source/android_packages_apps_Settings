/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * SPDX-License-Identifier: Apache-2.0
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

/** Opens Working Space hub from bMobile settings. */
public class WorkingSpacePreferenceController extends BasePreferenceController {

    private static final String TAG = "WorkingSpacePref";
    public static final String KEY = "bmobile_workingspace_settings";

    private static final String PACKAGE = "com.bmobile.workingspace";
    private static final String SETTINGS_ACTIVITY =
            "com.bmobile.workingspace.settings.SettingsActivity";
    private static final String ACTION_OPEN_SETTINGS = "com.bmobile.workingspace.OPEN_SETTINGS";

    public WorkingSpacePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        // Hidden from System Applications; preference retained for restore.
        return UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        if (!isInstalled()) {
            Toast.makeText(mContext, R.string.bmobile_workingspace_not_installed,
                    Toast.LENGTH_LONG).show();
            return true;
        }
        try {
            Intent intent = new Intent(ACTION_OPEN_SETTINGS);
            intent.setClassName(PACKAGE, SETTINGS_ACTIVITY);
            mContext.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to open Working Space", e);
            Toast.makeText(mContext, R.string.bmobile_workingspace_open_failed,
                    Toast.LENGTH_LONG).show();
        }
        return true;
    }

    private boolean isInstalled() {
        try {
            return mContext.getPackageManager().getPackageInfo(PACKAGE, 0) != null;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
