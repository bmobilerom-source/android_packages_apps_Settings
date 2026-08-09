/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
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

/** Launches DigiPaws (KidsSafe screen time / wellness) when the prebuilt app is installed. */
public class DigipawsController extends BasePreferenceController {

    private static final String TAG = "DigipawsController";

    public static final String PACKAGE_NAME = "nethical.digipaws";
    public static final String LAUNCHER_ACTIVITY = "nethical.digipaws.ui.activity.MainActivity";

    public DigipawsController(Context context, String preferenceKey) {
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
            final PackageManager pm = context.getPackageManager();
            Intent intent = pm.getLaunchIntentForPackage(PACKAGE_NAME);
            if (intent == null) {
                intent = new Intent(Intent.ACTION_MAIN);
                intent.addCategory(Intent.CATEGORY_LAUNCHER);
                intent.setClassName(PACKAGE_NAME, LAUNCHER_ACTIVITY);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch DigiPaws", e);
            Toast.makeText(context, R.string.digipaws_not_installed, Toast.LENGTH_SHORT).show();
        }
    }
}
