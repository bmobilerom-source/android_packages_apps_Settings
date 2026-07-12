/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.preference.Preference;

import com.android.settings.core.BasePreferenceController;

/** Launches the Photo Check home screen. */
public final class PhotoCheckOpenAppController extends BasePreferenceController {

    private static final String TAG = "PhotoCheckOpenApp";

    public PhotoCheckOpenAppController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return PhotoCheckPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        Intent intent = mContext.getPackageManager().getLaunchIntentForPackage(
                PhotoCheckSettings.PACKAGE_NAME);
        if (intent == null) {
            intent = new Intent();
            intent.setClassName(PhotoCheckSettings.PACKAGE_NAME,
                    PhotoCheckSettings.PACKAGE_NAME + ".ui.PhotoCheckActivity");
        } else {
            // getLaunchIntentForPackage adds NEW_TASK — clear so Back returns to Settings.
            intent.setFlags(0);
        }
        if (!(mContext instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        PackageManager pm = mContext.getPackageManager();
        if (intent.resolveActivity(pm) == null) {
            return true;
        }
        try {
            mContext.startActivity(intent);
        } catch (Exception e) {
            Log.w(TAG, "Failed to open Photo Check", e);
        }
        return true;
    }
}
