/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

/** Opens a preinstalled package from Settings (for launcher-hidden apps). */
public class LaunchPackagePreferenceController extends BasePreferenceController {

    private final String mPackageName;
    @StringRes
    private final int mNotInstalledToastRes;

    public LaunchPackagePreferenceController(Context context, String preferenceKey,
            String packageName, @StringRes int notInstalledToastRes) {
        super(context, preferenceKey);
        mPackageName = packageName;
        mNotInstalledToastRes = notInstalledToastRes;
    }

    @Override
    public int getAvailabilityStatus() {
        return isPackageInstalled(mContext, mPackageName)
                ? AVAILABLE
                : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        if (!isPackageInstalled(mContext, mPackageName)) {
            Toast.makeText(mContext, mNotInstalledToastRes, Toast.LENGTH_SHORT).show();
            return true;
        }
        if (launchApp()) {
            return true;
        }
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + mPackageName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            mContext.startActivity(intent);
            return true;
        } catch (Exception e) {
            return super.handlePreferenceTreeClick(preference);
        }
    }

    private boolean launchApp() {
        try {
            Intent intent = mContext.getPackageManager().getLaunchIntentForPackage(mPackageName);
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

    public static boolean isPackageInstalled(Context context, String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
