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

/** Full-screen list of recent Inbox AI summaries. */
public class InboxAiFeedFragment extends DashboardFragment {

    private static final String TAG = "InboxAiFeed";

    private InboxAiFeedListController mFeedListController;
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
        return R.xml.inbox_ai_feed_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        mFeedListController = new InboxAiFeedListController(context, "inbox_ai_feed_items");
        controllers.add(mFeedListController);
        controllers.add(new InboxAiFeedViewController(context, "inbox_ai_feed_view"));
        return controllers;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mFeedReceiver == null) {
            mFeedReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    refreshFeed();
                }
            };
        }
        IntentFilter filter = new IntentFilter(InboxAiSettings.ACTION_FEED_CHANGED);
        requireContext().registerReceiver(mFeedReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        refreshFeed();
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
        refreshFeed();
    }

    private void refreshFeed() {
        mHandler.post(() -> {
            if (mFeedListController != null) {
                mFeedListController.rebuildFeed(getPreferenceScreen());
            }
        });
    }
}
