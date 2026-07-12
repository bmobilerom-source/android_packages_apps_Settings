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

/** Inbox AI — customer hub. */
public class InboxAiSettingsFragment extends SystemAiDashboardFragment {

    private static final String TAG = "InboxAiSettings";

    private InboxAiEnableController mEnableController;
    private InboxAiRecentSummariesController mRecentSummariesController;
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
        mEnableController = new InboxAiEnableController(context, "inbox_ai_enable");
        controllers.add(mEnableController);
        controllers.add(new InboxAiJournalController(context, "inbox_ai_journal"));
        mRecentSummariesController = new InboxAiRecentSummariesController(context, "inbox_ai_feed");
        controllers.add(mRecentSummariesController);
        controllers.add(new InboxAiSummarizeHubController(context, "inbox_ai_summarize_hub"));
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
            try {
                requireContext().unregisterReceiver(mFeedReceiver);
            } catch (IllegalArgumentException ignored) {
            }
        }
        super.onStop();
    }

    @Override
    public void onResume() {
        super.onResume();
        android.provider.Settings.System.putInt(requireContext().getContentResolver(),
                InboxAiSettings.KEY_OUT_AOD, 0);
        refreshLiveState();
    }

    private void refreshLiveState() {
        mHandler.post(() -> {
            if (!isAdded() || getContext() == null || getPreferenceScreen() == null) {
                return;
            }
            if (mEnableController != null) {
                mEnableController.updateState(
                        getPreferenceScreen().findPreference("inbox_ai_enable"));
            }
            if (mRecentSummariesController != null) {
                mRecentSummariesController.refreshSummary();
            }
        });
    }
}
