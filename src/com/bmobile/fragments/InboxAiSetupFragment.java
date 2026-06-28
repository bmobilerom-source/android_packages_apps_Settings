/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

/** Notification, SMS, and overlay permissions for Inbox AI. */
public class InboxAiSetupFragment extends DashboardFragment {

    private static final String TAG = "InboxAiSetup";

    private InboxAiNotificationAccessController mNotificationController;
    private InboxAiSmsPermissionController mSmsController;
    private InboxAiOverlayPermissionController mOverlayController;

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
        return R.xml.inbox_ai_setup_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        mNotificationController = new InboxAiNotificationAccessController(context,
                "inbox_ai_notification_access");
        controllers.add(mNotificationController);
        mSmsController = new InboxAiSmsPermissionController(context, "inbox_ai_sms_permission");
        controllers.add(mSmsController);
        mOverlayController = new InboxAiOverlayPermissionController(context,
                "inbox_ai_overlay_permission");
        controllers.add(mOverlayController);
        return controllers;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mNotificationController != null) {
            mNotificationController.updateState(
                    getPreferenceScreen().findPreference("inbox_ai_notification_access"));
        }
        if (mSmsController != null) {
            mSmsController.updateState(
                    getPreferenceScreen().findPreference("inbox_ai_sms_permission"));
        }
        if (mOverlayController != null) {
            mOverlayController.updateState(
                    getPreferenceScreen().findPreference("inbox_ai_overlay_permission"));
        }
    }
}
