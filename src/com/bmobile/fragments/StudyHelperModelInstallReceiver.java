/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/** Syncs tutor download state into Settings.System for the parent UI. */
public class StudyHelperModelInstallReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null
                || !StudyHelperSettings.ACTION_MODEL_DOWNLOAD_COMPLETE.equals(intent.getAction())) {
            return;
        }
        if (intent.hasExtra("installed_modes_mask")) {
            Settings.System.putInt(context.getContentResolver(),
                    StudyHelperSettings.KEY_MODEL_INSTALLED_MODE,
                    intent.getIntExtra("installed_modes_mask", 0));
            return;
        }
        if (intent.getBooleanExtra("success", false)) {
            int mode = intent.getIntExtra("study_mode", StudyHelperSettings.MODE_NONE);
            if (mode >= StudyHelperSettings.MODE_QUICK
                    && mode <= StudyHelperSettings.MODE_HIGHEST_CATALOG) {
                int mask = Settings.System.getInt(context.getContentResolver(),
                        StudyHelperSettings.KEY_MODEL_INSTALLED_MODE, 0);
                if (mask >= StudyHelperSettings.MODE_QUICK && mask <= StudyHelperSettings.MODE_MAX
                        && Integer.bitCount(mask) <= 1 && mask == mode) {
                    mask = StudyHelperSettings.modeToBit(mode);
                } else {
                    mask |= StudyHelperSettings.modeToBit(mode);
                }
                Settings.System.putInt(context.getContentResolver(),
                        StudyHelperSettings.KEY_MODEL_INSTALLED_MODE, mask);
            }
        }
        // Do not clear other models on a single-mode download failure.
    }
}
