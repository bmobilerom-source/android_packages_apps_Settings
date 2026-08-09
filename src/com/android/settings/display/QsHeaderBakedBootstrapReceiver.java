/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.display;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.util.Log;

/**
 * Clears leftover animated QS header settings on boot.
 * Animated packs were removed — first boot / reopen should use static SystemUI headers.
 */
public class QsHeaderBakedBootstrapReceiver extends BroadcastReceiver {
    private static final String TAG = "QsHeaderBakedBootstrap";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        final String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_PRE_BOOT_COMPLETED.equals(action)) {
            return;
        }
        try {
            final ContentResolver resolver = context.getContentResolver();
            final String provider = Settings.System.getString(
                    resolver, Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER);
            final String filePath = Settings.System.getString(
                    resolver, Settings.System.STATUS_BAR_FILE_HEADER_IMAGE);
            final boolean looksAnimated = "file".equals(provider)
                    || (filePath != null && (filePath.contains("qs_header/animated")
                    || filePath.startsWith("android.resource://")));
            if (looksAnimated) {
                Settings.System.putString(resolver,
                        Settings.System.STATUS_BAR_CUSTOM_HEADER_PROVIDER, "static");
                Settings.System.putString(resolver,
                        Settings.System.STATUS_BAR_FILE_HEADER_IMAGE, null);
                Settings.System.putString(resolver,
                        Settings.System.STATUS_BAR_CUSTOM_HEADER_IMAGE,
                        "com.android.systemui/qs_header_image_101");
                Settings.System.putInt(resolver,
                        Settings.System.STATUS_BAR_CUSTOM_HEADER, 1);
                Log.i(TAG, "Migrated animated QS header settings to static qs_header_image_101");
            } else {
                Log.i(TAG, "Animated QS bootstrap skipped (static headers only)");
            }
        } catch (Exception e) {
            Log.w(TAG, "QS header migration failed", e);
        }
    }
}
