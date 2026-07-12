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
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Opens the Photo Check safety report without leaving the Settings task. */
public final class PhotoCheckOpenReportController extends BasePreferenceController {

    private static final String TAG = "PhotoCheckOpenReport";

    public PhotoCheckOpenReportController(Context context, String preferenceKey) {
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
        Intent intent = new Intent(PhotoCheckSettings.ACTION_OPEN_REPORT);
        intent.setPackage(PhotoCheckSettings.PACKAGE_NAME);
        // Stay in Settings back stack so Back returns here (do not use NEW_TASK).
        if (!(mContext instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        PackageManager pm = mContext.getPackageManager();
        if (intent.resolveActivity(pm) == null) {
            intent = new Intent();
            intent.setClassName(PhotoCheckSettings.PACKAGE_NAME,
                    PhotoCheckSettings.PACKAGE_NAME + ".ui.ReportActivity");
            if (!(mContext instanceof Activity)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            if (intent.resolveActivity(pm) == null) {
                Toast.makeText(mContext, R.string.photo_check_open_report_failed, Toast.LENGTH_SHORT)
                        .show();
                return true;
            }
        }
        try {
            mContext.startActivity(intent);
        } catch (Exception e) {
            Log.w(TAG, "Failed to open Photo Check report", e);
            Toast.makeText(mContext, R.string.photo_check_open_report_failed, Toast.LENGTH_SHORT)
                    .show();
        }
        return true;
    }
}
