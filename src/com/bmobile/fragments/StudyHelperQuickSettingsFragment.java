/*
 * Copyright (C) 2026 BMobile
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.bmobile.fragments;

import android.content.Context;
import android.provider.Settings;

import com.android.internal.logging.nano.MetricsProto.MetricsEvent;
import com.android.settings.R;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settingslib.core.AbstractPreferenceController;

import java.util.ArrayList;
import java.util.List;

/** Quick Study Helper controls — System grid entry (enable, style, chat, erase). */
public class StudyHelperQuickSettingsFragment extends DashboardFragment {

    private static final String TAG = "StudyHelperQuick";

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
        return R.xml.study_helper_quick_settings;
    }

    @Override
    protected List<AbstractPreferenceController> createPreferenceControllers(Context context) {
        final List<AbstractPreferenceController> controllers = new ArrayList<>();
        controllers.add(new StudyHelperQuickEnableController(context, "study_helper_enable"));
        controllers.add(new StudyHelperLauncherStyleController(context, "study_helper_launcher_style"));
        controllers.add(new StudyHelperEraseController(context, "study_helper_erase"));
        return controllers;
    }

    @Override
    public void onResume() {
        super.onResume();
        maybeSyncOverlay();
    }

    private void maybeSyncOverlay() {
        if (!StudyHelperPreferenceController.isInstalled(getContext())) {
            return;
        }
        final boolean enabled = Settings.System.getInt(getContext().getContentResolver(),
                StudyHelperSettings.KEY_ENABLED, 0) == 1;
        if (enabled && StudyHelperTutorBridge.canTutorDrawOverlays(getContext())) {
            StudyHelperTutorBridge.syncOverlay(getContext());
        }
    }
}
