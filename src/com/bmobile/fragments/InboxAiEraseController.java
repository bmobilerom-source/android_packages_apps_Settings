/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

public class InboxAiEraseController extends BasePreferenceController {

    public InboxAiEraseController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return InboxAiPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        Intent intent = new Intent(InboxAiSettings.ACTION_ERASE_ALL);
        intent.setPackage(InboxAiSettings.PACKAGE_NAME);
        if (android.provider.Settings.System.getInt(mContext.getContentResolver(),
                InboxAiSettings.KEY_ERASE_DELETE_MODELS, 0) == 1) {
            intent.putExtra("delete_models", true);
        }
        mContext.sendBroadcast(intent);
        Toast.makeText(mContext, R.string.inbox_ai_erase_started, Toast.LENGTH_SHORT).show();
        return true;
    }
}
