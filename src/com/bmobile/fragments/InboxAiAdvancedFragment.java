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

/** Model, filters, and optional output channels for Inbox AI. */
public class InboxAiAdvancedFragment extends DashboardFragment {

    private static final String TAG = "InboxAiAdvanced";

    private InboxAiDownloadController mDownloadController;
    private InboxAiModelModeController mModelModeController;
    private BroadcastReceiver mRefreshReceiver;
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
        return R.xml.inbox_ai_advanced_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        mModelModeController = new InboxAiModelModeController(context, "inbox_ai_model_mode");
        controllers.add(mModelModeController);
        mDownloadController = new InboxAiDownloadController(context, "inbox_ai_download");
        controllers.add(mDownloadController);
        controllers.add(new InboxAiOutNotifController(context, "inbox_ai_out_notif"));
        controllers.add(new InboxAiOutFeedController(context, "inbox_ai_out_feed"));
        controllers.add(new InboxAiSavedFeedController(context, "inbox_ai_feed_saved_only"));
        controllers.add(new InboxAiIngestCallsController(context, "inbox_ai_ingest_calls"));
        controllers.add(new InboxAiIngestIncomingController(context, "inbox_ai_ingest_incoming"));
        controllers.add(new InboxAiAllowlistEnableController(context, "inbox_ai_allowlist_enable"));
        controllers.add(new InboxAiPackageAllowlistController(context, "inbox_ai_package_allowlist"));
        controllers.add(new InboxAiRetentionController(context, "inbox_ai_retention_days"));
        controllers.add(new InboxAiOutAodController(context, "inbox_ai_out_aod"));
        return controllers;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mRefreshReceiver == null) {
            mRefreshReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refreshLiveState();
                }
            };
        }
        IntentFilter filter = new IntentFilter(InboxAiSettings.ACTION_MODEL_DOWNLOAD_COMPLETE);
        requireContext().registerReceiver(mRefreshReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        refreshLiveState();
    }

    @Override
    public void onStop() {
        if (mRefreshReceiver != null) {
            requireContext().unregisterReceiver(mRefreshReceiver);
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
            if (mDownloadController != null) {
                mDownloadController.refreshSummary();
            }
            if (mModelModeController != null) {
                mModelModeController.updateState(
                        getPreferenceScreen().findPreference("inbox_ai_model_mode"));
            }
        });
    }
}
