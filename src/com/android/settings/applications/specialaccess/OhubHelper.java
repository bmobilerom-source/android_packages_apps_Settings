/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.applications.specialaccess;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.SystemProperties;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.settings.R;

/** RustDesk (BMobile OHUB slot) integration constants. */
public final class OhubHelper {

    private static final String TAG = "OhubHelper";

    public static final String PACKAGE_NAME = "com.carriez.flutter_hbb";
    public static final String MAIN_ACTIVITY = "com.carriez.flutter_hbb.MainActivity";

    public static final String SECURE_PARENT_ENABLED = "appsec_ohub_parent_enabled";
    public static final String SECURE_CONSENT_ACK = "appsec_ohub_consent_ack";

    /** Set in vendor/bmobile/ohub/config.mk when BMOBILE_INCLUDE_OHUB is true. */
    private static final String PROP_OHUB_INCLUDED = "ro.bmobile.ohub.included";

    private OhubHelper() {
    }

    /** True when this product makefile shipped the OHUB Soong modules. */
    public static boolean isIncludedInProductBuild() {
        return SystemProperties.getBoolean(PROP_OHUB_INCLUDED, false);
    }

    /** Show App Sec entry when the app is present or the image declares OHUB. */
    public static boolean shouldShowAppSecEntry(@NonNull Context context) {
        return isInstalled(context) || isIncludedInProductBuild();
    }

    public static boolean isInstalled(@NonNull Context context) {
        try {
            context.getPackageManager().getPackageInfo(PACKAGE_NAME, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Master toggle; default off until consent + enable. */
    public static boolean isParentEnabled(@NonNull Context context) {
        return android.provider.Settings.Secure.getInt(
                context.getContentResolver(), SECURE_PARENT_ENABLED, 0) == 1;
    }

    public static boolean isConsentAcknowledged(@NonNull Context context) {
        return android.provider.Settings.Secure.getInt(
                context.getContentResolver(), SECURE_CONSENT_ACK, 0) == 1;
    }

    public static boolean canLaunch(@NonNull Context context) {
        return isInstalled(context)
                && isParentEnabled(context)
                && isConsentAcknowledged(context);
    }

    public static void launch(@Nullable Context context) {
        if (context == null) {
            return;
        }
        if (!canLaunch(context)) {
            Toast.makeText(context, R.string.appsec_ohub_launch_blocked, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            final Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setClassName(PACKAGE_NAME, MAIN_ACTIVITY);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception e) {
            Log.e(TAG, "Failed to launch RustDesk", e);
            Toast.makeText(context, R.string.appsec_ohub_not_installed, Toast.LENGTH_SHORT).show();
        }
    }
}
