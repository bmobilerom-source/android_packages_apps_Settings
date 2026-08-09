/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.core.SubSettingLauncher;

/**
 * Exported bridge so Kids Hub (separate product APK) can open Settings fragments
 * that live behind non-exported {@code SubSettings}.
 */
public class KidsHubSettingsBridgeActivity extends Activity {

    private static final String TAG = "KidsHubBridge";

    public static final String EXTRA_FRAGMENT = "com.bmobile.kidshub.extra.FRAGMENT";
    public static final String EXTRA_TITLE = "com.bmobile.kidshub.extra.TITLE";

    private static final String CALLER_KIDSHUB = "com.bmobile.kidshub";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final String launchedFrom = getLaunchedFromPackage();
        if (!TextUtils.isEmpty(launchedFrom)
                && !CALLER_KIDSHUB.equals(launchedFrom)
                && !"com.android.shell".equals(launchedFrom)
                && !"com.android.settings".equals(launchedFrom)) {
            Log.w(TAG, "Reject launch from " + launchedFrom);
            finish();
            return;
        }

        final String fragment = getIntent() != null
                ? getIntent().getStringExtra(EXTRA_FRAGMENT) : null;
        if (TextUtils.isEmpty(fragment) || !isAllowed(fragment)) {
            Log.w(TAG, "Missing/disallowed fragment: " + fragment);
            finish();
            return;
        }

        final CharSequence title = getIntent().getCharSequenceExtra(EXTRA_TITLE);
        try {
            SubSettingLauncher launcher = new SubSettingLauncher(this)
                    .setDestination(fragment)
                    .setSourceMetricsCategory(MetricsProto.MetricsEvent.VIEW_UNKNOWN);
            if (!TextUtils.isEmpty(title)) {
                launcher.setTitleText(title);
            }
            launcher.launch();
        } catch (Exception e) {
            Log.e(TAG, "Failed to open " + fragment, e);
        }
        finish();
    }

    private static boolean isAllowed(String fragment) {
        return "com.bmobile.fragments.AntiForensicSettings".equals(fragment)
                || "com.bmobile.fragments.AppLockSettings".equals(fragment)
                || "com.android.settings.deviceinfo.BMobileAccountsFragment".equals(fragment)
                || "com.android.settings.accounts.AccountDashboardFragment".equals(fragment)
                || "com.android.settings.applications.specialaccess.AppSecSettings".equals(fragment)
                || "com.bmobile.fragments.CustomDashboardSettings".equals(fragment)
                || "com.bmobile.fragments.SystemApplicationSettings".equals(fragment)
                || "com.android.settings.location.BLocationSettings".equals(fragment);
    }
}
