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

/** Parent settings for BMobile Inbox AI. */
public class InboxAiSettingsFragment extends DashboardFragment {

    private static final String TAG = "InboxAiSettings";

    private InboxAiStatusController mStatusController;
    private InboxAiFeedController mFeedController;
    private InboxAiDownloadController mDownloadController;
    private InboxAiModelModeController mModelModeController;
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
        controllers.add(new InboxAiNotificationAccessController(context,
                "inbox_ai_notification_access"));
        controllers.add(new InboxAiSmsPermissionController(context, "inbox_ai_sms_permission"));
        controllers.add(new InboxAiOverlayPermissionController(context,
                "inbox_ai_overlay_permission"));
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
        controllers.add(new InboxAiOutOverlayController(context, "inbox_ai_out_overlay"));
        mStatusController = new InboxAiStatusController(context, "inbox_ai_status");
        controllers.add(mStatusController);
        mFeedController = new InboxAiFeedController(context, "inbox_ai_feed");
        controllers.add(mFeedController);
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
            if (mFeedController != null) {
                mFeedController.refreshSummary();
            }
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
