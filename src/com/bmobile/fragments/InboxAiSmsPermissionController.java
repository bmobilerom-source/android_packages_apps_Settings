/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

import androidx.core.content.ContextCompat;
import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

public class InboxAiSmsPermissionController extends BasePreferenceController {

    public InboxAiSmsPermissionController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (hasSmsPermission()) {
            preference.setSummary(mContext.getString(
                    com.android.settings.R.string.accessibility_feature_state_on));
        } else {
            preference.setSummary(mContext.getString(
                    com.android.settings.R.string.accessibility_feature_state_off));
        }
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + InboxAiSettings.PACKAGE_NAME));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        mContext.startActivity(intent);
        return true;
    }

    private boolean hasSmsPermission() {
        return ContextCompat.checkSelfPermission(mContext, Manifest.permission.READ_SMS)
                == PackageManager.PERMISSION_GRANTED;
    }
}
