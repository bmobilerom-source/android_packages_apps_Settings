/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Opens DAVx⁵ accounts UI from bMobile settings. */
public class DavPreferenceController extends BasePreferenceController {

    private static final String TAG = "DavPreferenceController";
    public static final String KEY = "dav";

    private static final String PACKAGE = "at.bitfire.davdroid";
    private static final String ACCOUNTS_ACTIVITY = "at.bitfire.davdroid.ui.AccountsActivity";

    public DavPreferenceController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return isInstalled() ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        if (!isInstalled()) {
            Toast.makeText(mContext, R.string.dav_not_installed, Toast.LENGTH_LONG).show();
            return true;
        }
        if (launchAccountsActivity()) {
            return true;
        }
        if (launchLauncherIntent()) {
            return true;
        }
        Toast.makeText(mContext, R.string.dav_open_failed, Toast.LENGTH_LONG).show();
        return true;
    }

    private boolean launchAccountsActivity() {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.setClassName(PACKAGE, ACCOUNTS_ACTIVITY);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            mContext.startActivity(intent);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "Failed to open DAVx⁵ accounts activity", e);
            return false;
        }
    }

    private boolean launchLauncherIntent() {
        try {
            Intent intent = mContext.getPackageManager().getLaunchIntentForPackage(PACKAGE);
            if (intent == null) {
                return false;
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            mContext.startActivity(intent);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "Failed to open DAVx⁵ launcher intent", e);
            return false;
        }
    }

    private boolean isInstalled() {
        try {
            return mContext.getPackageManager().getPackageInfo(PACKAGE, 0) != null;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
