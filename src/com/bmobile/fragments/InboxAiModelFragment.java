/*
 * Copyright (C) 2026 BMobile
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

import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

public class InboxAiModelFragment extends SystemAiDashboardFragment {
    private InboxAiDownloadController mDownloadController;
    private InboxAiModelModeController mModelModeController;
    private BroadcastReceiver mRefreshReceiver;
    private final Handler mHandler = new Handler(Looper.getMainLooper());

    @Override
    public int getMetricsCategory() { return MetricsEvent.CUSTOM_SETTINGS; }
    @Override
    protected String getLogTag() { return "InboxAiModel"; }
    @Override
    protected int getPreferenceScreenResId() { return R.xml.inbox_ai_model_settings; }
    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        List<AbstractPreferenceController> c = new ArrayList<>();
        mModelModeController = new InboxAiModelModeController(context, "inbox_ai_model_mode");
        c.add(mModelModeController);
        mDownloadController = new InboxAiDownloadController(context, "inbox_ai_download");
        c.add(mDownloadController);
        return c;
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
        requireContext().registerReceiver(mRefreshReceiver,
                new IntentFilter(InboxAiSettings.ACTION_MODEL_DOWNLOAD_COMPLETE),
                Context.RECEIVER_NOT_EXPORTED);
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
            if (!isAdded() || getContext() == null) {
                return;
            }
            if (mDownloadController != null) {
                mDownloadController.refreshSummary();
            }
            if (mModelModeController != null && getPreferenceScreen() != null) {
                mModelModeController.updateState(
                        getPreferenceScreen().findPreference("inbox_ai_model_mode"));
            }
        });
    }
}
