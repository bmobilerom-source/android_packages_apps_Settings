/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Launches Usage Glow (edge awareness) when the product package is installed. */
public class UsageGlowController extends BasePreferenceController {

    private static final String TAG = "UsageGlowController";

    public static final String PACKAGE_NAME = "com.bmobile.usageglow";
    public static final String SETTINGS_ACTION = "com.bmobile.usageglow.SETTINGS";
    public static final String LAUNCHER_ACTIVITY = "com.bmobile.usageglow.MainActivity";

    public UsageGlowController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return isInstalled(mContext) ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(androidx.preference.Preference preference) {
        if (TextUtils.equals(preference.getKey(), getPreferenceKey())) {
            launch(mContext);
            return true;
        }
        return super.handlePreferenceTreeClick(preference);
    }

    public static boolean isInstalled(@NonNull Context context) {
        try {
            context.getPackageManager().getPackageInfo(PACKAGE_NAME, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static void launch(@Nullable Context context) {
        if (context == null) {
            return;
        }
        try {
            Intent intent = new Intent(SETTINGS_ACTION);
            intent.setPackage(PACKAGE_NAME);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (intent.resolveActivity(context.getPackageManager()) == null) {
                intent = new Intent();
                intent.setClassName(PACKAGE_NAME, LAUNCHER_ACTIVITY);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch Usage Glow", e);
            Toast.makeText(context, R.string.usage_glow_not_installed, Toast.LENGTH_SHORT).show();
        }
    }
}
