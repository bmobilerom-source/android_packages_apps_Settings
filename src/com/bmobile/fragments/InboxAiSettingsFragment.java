/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

/** Main Inbox AI settings — compact hub with setup and advanced sub-pages. */
public class InboxAiSettingsFragment extends DashboardFragment {

    private static final String TAG = "InboxAiSettings";

    private InboxAiStatusController mStatusController;
    private InboxAiRecentSummariesController mRecentSummariesController;
    private InboxAiSetupHubController mSetupHubController;
    private BroadcastReceiver mFeedReceiver;
    private final Handler mHandler = new Handler(Looper.getMainLooper());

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
        return R.xml.inbox_ai_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new InboxAiEnableController(context, "inbox_ai_enable"));
        mSetupHubController = new InboxAiSetupHubController(context, "inbox_ai_setup");
        controllers.add(mSetupHubController);
        controllers.add(new InboxAiOutOverlayController(context, "inbox_ai_out_overlay"));
        mStatusController = new InboxAiStatusController(context, "inbox_ai_status");
        controllers.add(mStatusController);
        mRecentSummariesController = new InboxAiRecentSummariesController(context, "inbox_ai_feed");
        controllers.add(mRecentSummariesController);
        controllers.add(new InboxAiAdvancedHubController(context, "inbox_ai_advanced"));
        controllers.add(new InboxAiExportSavedController(context, "inbox_ai_export_saved"));
        controllers.add(new InboxAiEraseModelsController(context, "inbox_ai_erase_delete_models"));
        controllers.add(new InboxAiEraseController(context, "inbox_ai_erase"));
        return controllers;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mFeedReceiver == null) {
            mFeedReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refreshLiveState();
                }
            };
        }
        IntentFilter filter = new IntentFilter();
        filter.addAction(InboxAiSettings.ACTION_FEED_CHANGED);
        filter.addAction(InboxAiSettings.ACTION_MODEL_DOWNLOAD_COMPLETE);
        requireContext().registerReceiver(mFeedReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        refreshLiveState();
    }

    @Override
    public void onStop() {
        if (mFeedReceiver != null) {
            requireContext().unregisterReceiver(mFeedReceiver);
        }
        super.onStop();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshLiveState();
    }

    private void refreshLiveState() {
        mHandler.post(() -> {
            if (mStatusController != null) {
                mStatusController.refreshSummary();
            }
            if (mRecentSummariesController != null) {
                mRecentSummariesController.refreshSummary();
            }
            if (mSetupHubController != null) {
                mSetupHubController.refreshSummary();
            }
        });
    }
}
