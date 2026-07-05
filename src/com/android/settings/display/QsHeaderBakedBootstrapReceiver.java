/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.android.settings.display;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * Installs the APK-bundled animated QS header on boot (no network).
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
        QsAnimatedHeaderSync.ensureBakedHeaderInstalled(context.getApplicationContext());
        try {
            QsAnimatedHeaderSync.ensureBundledAnimatedHeadersInstalled(context.getApplicationContext());
        } catch (Exception e) {
            Log.e(TAG, "Boot bundled header install failed", e);
        }
        QsAnimatedHeaderSync.revalidatePersistedFileHeader(context.getApplicationContext());
    }
}
