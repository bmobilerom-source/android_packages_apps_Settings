/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Downloads MiniLM / Whisper when their toggles are on. */
public class AiAdvancedDownloadOptionalController extends BasePreferenceController {

    private static final String TAG = "AiAdvDownloadOptional";

    public AiAdvancedDownloadOptionalController(Context context, String preferenceKey) {
        super(context, preferenceKey);
    }

    @Override
    public int getAvailabilityStatus() {
        return StudyHelperPreferenceController.isInstalled(mContext)
                ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (!getPreferenceKey().equals(preference.getKey())) {
            return super.handlePreferenceTreeClick(preference);
        }
        if (AiAssetBridge.isHardOffline(mContext)) {
            Toast.makeText(mContext, R.string.ai_download_all_hard_offline, Toast.LENGTH_LONG)
                    .show();
            return true;
        }
        try {
            Intent intent = new Intent("com.bmobile.tutor.action.DOWNLOAD_ALL_AI_ASSETS");
            intent.setComponent(new ComponentName(
                    StudyHelperSettings.PACKAGE_NAME,
                    "com.bmobile.tutor.download.AiAssetOrchestratorService"));
            intent.putExtra("include_packs", false);
            intent.putExtra("include_optional", true);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mContext.startForegroundService(intent);
            } else {
                mContext.startService(intent);
            }
            Toast.makeText(mContext, R.string.ai_advanced_download_optional_started,
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.w(TAG, "Optional download failed", e);
            Toast.makeText(mContext, R.string.system_ai_tool_unavailable, Toast.LENGTH_SHORT)
                    .show();
        }
        return true;
    }
}
