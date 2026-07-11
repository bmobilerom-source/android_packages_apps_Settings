/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Opens the Find My Device app (de.nulide.findmydevice). */
public class FindMyDevicePreferenceController extends BasePreferenceController {

    public FindMyDevicePreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return FmdSecureSettingsGrantController.isPackageInstalled(mContext)
                ? AVAILABLE
                : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        if (!FmdSecureSettingsGrantController.isPackageInstalled(mContext)) {
            Toast.makeText(mContext, R.string.fmd_secure_settings_not_installed,
                    Toast.LENGTH_SHORT).show();
            return true;
        }
        if (launchApp()) {
            return true;
        }
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + FmdSecureSettingsGrantController.PACKAGE_NAME));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            mContext.startActivity(intent);
            return true;
        } catch (Exception e) {
            return super.handlePreferenceTreeClick(preference);
        }
    }

    private boolean launchApp() {
        try {
            Intent intent = mContext.getPackageManager().getLaunchIntentForPackage(
                    FmdSecureSettingsGrantController.PACKAGE_NAME);
            if (intent == null) {
                return false;
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            mContext.startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
