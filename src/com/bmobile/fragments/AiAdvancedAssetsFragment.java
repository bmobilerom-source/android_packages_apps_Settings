/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

/** Customer extras: voice input + homework photo (download when on). */
public class AiAdvancedAssetsFragment extends SystemAiDashboardFragment {

    private static final String TAG = "AiAdvancedAssets";

    private ContentObserver mObserver;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mRefresh = this::updatePreferenceStates;

    @Override
    public int getMetricsCategory() {
        return MetricsEvent.CUSTOM_SETTINGS;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.ai_advanced_assets_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> list = new ArrayList<>();
        list.add(new AiAdvancedWhisperToggleController(context, "ai_advanced_whisper_toggle"));
        list.add(new AiAdvancedOcrToggleController(context, "ai_advanced_ocr_toggle"));
        list.add(new AiAdvancedDownloadOptionalController(context,
                "ai_advanced_download_optional"));
        return list;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mObserver == null) {
            mObserver = new ContentObserver(mHandler) {
                @Override
                public void onChange(boolean selfChange) {
                    mHandler.removeCallbacks(mRefresh);
                    mHandler.postDelayed(mRefresh, 300L);
                }
            };
        }
        getContext().getContentResolver().registerContentObserver(
                AiAssetBridge.ASSET_PROGRESS_URI, true, mObserver);
    }

    @Override
    public void onStop() {
        if (mObserver != null) {
            getContext().getContentResolver().unregisterContentObserver(mObserver);
        }
        super.onStop();
    }

    @Override
    public void onResume() {
        super.onResume();
        updatePreferenceStates();
    }
}
