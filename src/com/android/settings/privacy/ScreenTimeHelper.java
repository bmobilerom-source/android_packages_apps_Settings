/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.privacy;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.settings.R;

/** Screen Time (com.atharok.screentime) package helpers. */
public final class ScreenTimeHelper {

    private static final String TAG = "ScreenTimeHelper";

    public static final String PACKAGE_NAME = "com.atharok.screentime";
    public static final String MAIN_ACTIVITY =
            "com.atharok.screentime.presentation.activities.MainActivity";

    private ScreenTimeHelper() {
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
        if (!isInstalled(context)) {
            Toast.makeText(context, R.string.screentime_not_installed, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            final Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setClassName(PACKAGE_NAME, MAIN_ACTIVITY);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch Screen Time", e);
            Toast.makeText(context, R.string.screentime_not_installed, Toast.LENGTH_SHORT).show();
        }
    }
}
