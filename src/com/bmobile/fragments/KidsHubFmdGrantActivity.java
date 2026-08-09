/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Process;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import com.android.settings.R;

/**
 * Privileged FMD WRITE_SECURE_SETTINGS grant/revoke for Kids Hub Permissions.
 * Kids Hub (product APK) cannot grant signature permissions itself.
 */
public class KidsHubFmdGrantActivity extends Activity {

    private static final String TAG = "KidsHubFmdGrant";

    public static final String EXTRA_ENABLE = "com.bmobile.kidshub.extra.FMD_ENABLE";
    public static final String EXTRA_SUCCESS = "com.bmobile.kidshub.extra.FMD_SUCCESS";

    private static final String CALLER_KIDSHUB = "com.bmobile.kidshub";
    private static final String FMD_PACKAGE = FmdSecureSettingsGrantController.PACKAGE_NAME;
    private static final String PERMISSION = Manifest.permission.WRITE_SECURE_SETTINGS;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final String launchedFrom = getLaunchedFromPackage();
        if (!TextUtils.isEmpty(launchedFrom)
                && !CALLER_KIDSHUB.equals(launchedFrom)
                && !"com.android.shell".equals(launchedFrom)
                && !"com.android.settings".equals(launchedFrom)) {
            Log.w(TAG, "Reject launch from " + launchedFrom);
            finishWith(false);
            return;
        }

        if (!FmdSecureSettingsGrantController.isPackageInstalled(this)) {
            Toast.makeText(this, R.string.fmd_secure_settings_not_installed,
                    Toast.LENGTH_SHORT).show();
            finishWith(false);
            return;
        }
        if (!FmdSecureSettingsGrantController.isPermissionRequested(this)) {
            Toast.makeText(this, R.string.fmd_secure_settings_not_requested,
                    Toast.LENGTH_SHORT).show();
            finishWith(false);
            return;
        }

        final boolean enable = getIntent() != null
                && getIntent().getBooleanExtra(EXTRA_ENABLE, false);
        final PackageManager pm = getPackageManager();
        final UserHandle user = Process.myUserHandle();
        try {
            if (enable) {
                pm.grantRuntimePermission(FMD_PACKAGE, PERMISSION, user);
            } else {
                pm.revokeRuntimePermission(FMD_PACKAGE, PERMISSION, user);
            }
            final boolean ok = FmdSecureSettingsGrantController.isPermissionGranted(this) == enable;
            if (!ok) {
                Toast.makeText(this, R.string.fmd_secure_settings_grant_failed,
                        Toast.LENGTH_LONG).show();
            }
            finishWith(ok);
        } catch (SecurityException | IllegalArgumentException e) {
            Log.e(TAG, "grant/revoke failed", e);
            Toast.makeText(this, R.string.fmd_secure_settings_grant_failed,
                    Toast.LENGTH_LONG).show();
            finishWith(false);
        }
    }

    private void finishWith(boolean success) {
        Intent data = new Intent();
        data.putExtra(EXTRA_SUCCESS, success);
        setResult(success ? RESULT_OK : RESULT_CANCELED, data);
        finish();
    }
}
