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

/** P6 — one-button Download all AI assets. */
public class AiDownloadAllFragment extends SystemAiDashboardFragment {

    private static final String TAG = "AiDownloadAll";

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
        return R.xml.ai_download_all_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> list = new ArrayList<>();
        list.add(new AiDownloadAllStatusController(context, "ai_download_all_status"));
        list.add(new AiDownloadAllController(context, "ai_download_all_button"));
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
