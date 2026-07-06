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
import android.util.Log;

import androidx.core.content.ContextCompat;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class InboxAiSmsPermissionController extends BasePreferenceController {

    private static final String TAG = "InboxAiSmsPerm";

    public InboxAiSmsPermissionController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    public static boolean hasSmsPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void updateState(Preference preference) {
        super.updateState(preference);
        if (hasSmsPermission(mContext)) {
            preference.setSummary(mContext.getString(
                    R.string.inbox_ai_sms_permission_granted));
        } else {
            preference.setSummary(mContext.getString(R.string.inbox_ai_sms_permission_summary));
        }
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        if (hasSmsPermission(mContext)) {
            openAppDetails();
            return true;
        }
        Intent manage = new Intent("android.intent.action.MANAGE_APP_PERMISSION");
        manage.putExtra(Intent.EXTRA_PACKAGE_NAME, InboxAiSettings.PACKAGE_NAME);
        manage.putExtra(Intent.EXTRA_PERMISSION_NAME, Manifest.permission.READ_SMS);
        manage.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            mContext.startActivity(manage);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "MANAGE_APP_PERMISSION failed, using app details", e);
        }
        openAppDetails();
        return true;
    }

    private void openAppDetails() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + InboxAiSettings.PACKAGE_NAME));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        mContext.startActivity(intent);
    }
}
