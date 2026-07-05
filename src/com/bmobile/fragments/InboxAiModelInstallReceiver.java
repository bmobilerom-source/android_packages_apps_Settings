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

/** Syncs Inbox AI download state into Settings.System for the parent UI. */
public class InboxAiModelInstallReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null
                || !InboxAiSettings.ACTION_MODEL_DOWNLOAD_COMPLETE.equals(intent.getAction())) {
            return;
        }
        if (intent.hasExtra("installed_modes_mask")) {
            Settings.System.putInt(context.getContentResolver(),
                    InboxAiSettings.KEY_MODEL_INSTALLED_MASK,
                    intent.getIntExtra("installed_modes_mask", 0));
            return;
        }
        if (intent.getBooleanExtra("success", false)) {
            int mode = intent.getIntExtra("model_mode", InboxAiSettings.MODE_NONE);
            if (mode >= InboxAiSettings.MODE_QUICK
                    && mode <= InboxAiSettings.MODE_HIGHEST_CATALOG) {
                int mask = Settings.System.getInt(context.getContentResolver(),
                        InboxAiSettings.KEY_MODEL_INSTALLED_MASK, 0);
                mask |= InboxAiSettings.modeToBit(mode);
                Settings.System.putInt(context.getContentResolver(),
                        InboxAiSettings.KEY_MODEL_INSTALLED_MASK, mask);
            }
        }
    }
}
